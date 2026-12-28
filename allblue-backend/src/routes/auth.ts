import { Hono } from "hono";
import { and, asc, desc, eq, gt, isNull, lt, sql } from "drizzle-orm";
import {
  authChallenges,
  authSessions,
  careCircles,
  circleMembers,
  getDb,
  parentConsents,
  parentProfiles,
  users,
} from "../db/index.js";
import {
  generateOtpCode,
  normalizeIdentifier,
  safeEqualHex,
  sha256Hex,
  signSignupTicket,
  verifySignupTicket,
} from "../lib/crypto.js";
import { sendOtpChallenge } from "../lib/otpProvider.js";
import { issueSession, resolveUserCircleId } from "../lib/sessions.js";
import { type AuthEnv, requireAuth } from "../middleware/auth.js";

const CONSUMER_ROLES = new Set(["family", "parent"]);
const MAX_OTP_ATTEMPTS = 5;
const OTP_RATE_LIMIT_WINDOW_MS = 15 * 60 * 1000;
const OTP_MAX_PER_WINDOW = 5;
const OTP_RESEND_COOLDOWN_MS = 30 * 1000;
const VALID_LANGS = new Set(["en", "hi", "te"]);

function serializeUser(u: {
  id: number;
  fullName: string;
  role: string;
  city: string | null;
  preferredLang: string;
  email: string | null;
  phone: string | null;
}) {
  return {
    id: u.id,
    fullName: u.fullName,
    role: u.role,
    city: u.city,
    preferredLang: u.preferredLang,
    hasRecoveryContact: Boolean(u.email || u.phone),
  };
}

async function findUserByIdentifier(
  db: ReturnType<typeof getDb>,
  channel: "phone" | "email",
  identifier: string
) {
  const [user] = await db
    .select()
    .from(users)
    .where(channel === "email" ? eq(users.email, identifier) : eq(users.phone, identifier))
    .limit(1);
  return user ?? null;
}

function isUniqueViolation(err: unknown): boolean {
  if (!err || typeof err !== "object") return false;
  const e = err as { code?: unknown; cause?: { code?: unknown } };
  return e.code === "23505" || e.cause?.code === "23505";
}

async function ensureConsumerCircle(
  db: ReturnType<typeof getDb>,
  params: {
    userId: number;
    fullName: string;
    role: "family" | "parent";
    city: string;
    parentNameHint: string | null;
    parentCity: string;
    existingFhmId?: number | null;
  }
): Promise<number> {
  const existingCircleId = await resolveUserCircleId(db, params.userId);
  if (existingCircleId) return existingCircleId;

  let fhmId = params.existingFhmId;
  if (fhmId === undefined) {
    const [existingDemoFhm] = await db
      .select({ id: users.id })
      .from(users)
      .where(eq(users.role, "fhm"))
      .orderBy(asc(users.id))
      .limit(1);
    fhmId = existingDemoFhm?.id ?? null;
  }

  const [createdCircle] = await db
    .insert(careCircles)
    .values({
      title: `${params.fullName.split(" ")[0]}'s Family Circle`,
      planTier: "standard",
      city: params.parentCity,
      parentNameHint: params.role === "parent" ? params.fullName : params.parentNameHint,
      primaryFhmId: fhmId,
    })
    .returning();

  const tasks: Promise<unknown>[] = [
    db.insert(circleMembers).values({
      circleId: createdCircle.id,
      userId: params.userId,
      relationLabel: params.role === "parent" ? "Parent" : "Family",
      isPrimaryContact: params.role === "family",
    }),
  ];

  if (params.role === "parent") {
    tasks.push(
      db.insert(parentProfiles).values({
        circleId: createdCircle.id,
        userId: params.userId,
        age: 70,
        addressLine: params.city,
        conditions: [],
      }),
      db.insert(parentConsents).values({
        parentId: params.userId,
        shareVitals: true,
        shareMedicines: true,
        shareCareNotes: true,
        shareMood: false,
        sharePhotos: true,
      })
    );
  }

  await Promise.all(tasks);
  return createdCircle.id;
}

export function createAuthRouter() {
  const app = new Hono<AuthEnv>();

  app.post("/request-otp", async (c) => {
    const body = await c.req.json<{ identifier?: string }>().catch(() => null);
    if (!body) {
      return c.json({ error: "Invalid request body." }, 400);
    }
    const parsed = normalizeIdentifier(body.identifier || "");
    if (!parsed) {
      return c.json({ error: "Enter a valid phone number or email address." }, 400);
    }

    const db = getDb();
    const now = Date.now();
    const recentChallenges = await db
      .select({ createdAt: authChallenges.createdAt })
      .from(authChallenges)
      .where(
        and(
          eq(authChallenges.identifier, parsed.identifier),
          gt(authChallenges.createdAt, new Date(now - OTP_RATE_LIMIT_WINDOW_MS))
        )
      )
      .orderBy(desc(authChallenges.createdAt))
      .limit(OTP_MAX_PER_WINDOW);

    const latest = recentChallenges[0];
    if (latest && now - latest.createdAt.getTime() < OTP_RESEND_COOLDOWN_MS) {
      return c.json({ error: "Please wait a moment before requesting another code." }, 429);
    }
    if (recentChallenges.length >= OTP_MAX_PER_WINDOW) {
      return c.json({ error: "Too many codes requested. Please try again in 15 minutes." }, 429);
    }

    const code = generateOtpCode();
    const expiresAt = new Date(now + 10 * 60 * 1000);

    // Expire any older unconsumed codes for this identifier so only the latest works.
    await db
      .update(authChallenges)
      .set({ consumedAt: new Date() })
      .where(and(eq(authChallenges.identifier, parsed.identifier), isNull(authChallenges.consumedAt)));

    const [insertedChallenge] = await db
      .insert(authChallenges)
      .values({
        identifier: parsed.identifier,
        channel: parsed.channel,
        codeHash: sha256Hex(code),
        expiresAt,
      })
      .returning({ id: authChallenges.id });

    let delivery;
    try {
      delivery = await sendOtpChallenge({
        identifier: parsed.identifier,
        channel: parsed.channel,
        code,
      });
    } catch (err) {
      await db.delete(authChallenges).where(eq(authChallenges.id, insertedChallenge.id)).catch(() => {});
      const msg = err instanceof Error ? err.message : "Failed to send verification code.";
      return c.json({ error: msg }, 502);
    }

    const isProd = process.env.NODE_ENV === "production";
    const exposeDevOtp =
      !isProd &&
      (process.env.AUTH_DEV_EXPOSE_OTP === "true" ||
        (!delivery.delivered && process.env.AUTH_DEV_EXPOSE_OTP !== "false"));

    return c.json({
      ok: true,
      identifier: parsed.identifier,
      channel: parsed.channel,
      deliveryProvider: delivery.provider,
      expiresInSec: 600,
      ...(exposeDevOtp ? { devCode: code } : {}),
    });
  });

  app.post("/verify-otp", async (c) => {
    const body = await c.req
      .json<{ identifier?: string; code?: string; deviceLabel?: string }>()
      .catch(() => ({ identifier: "", code: "", deviceLabel: undefined }));

    const parsed = normalizeIdentifier(body.identifier || "");
    const code = (body.code || "").trim();
    if (!parsed || !/^\d{6}$/.test(code)) {
      return c.json({ error: "Enter a valid phone/email and 6-digit code." }, 400);
    }

    const db = getDb();
    const [challenge] = await db
      .select()
      .from(authChallenges)
      .where(
        and(
          eq(authChallenges.identifier, parsed.identifier),
          isNull(authChallenges.consumedAt),
          gt(authChallenges.expiresAt, new Date())
        )
      )
      .orderBy(desc(authChallenges.createdAt))
      .limit(1);

    if (!challenge) {
      return c.json({ error: "Code expired or not found. Request a new code." }, 400);
    }

    if (challenge.attempts >= MAX_OTP_ATTEMPTS) {
      return c.json({ error: "Too many attempts. Request a new code." }, 429);
    }

    const submittedHash = sha256Hex(code);
    if (!safeEqualHex(submittedHash, challenge.codeHash)) {
      const [incremented] = await db
        .update(authChallenges)
        .set({ attempts: sql`${authChallenges.attempts} + 1` })
        .where(
          and(
            eq(authChallenges.id, challenge.id),
            isNull(authChallenges.consumedAt),
            lt(authChallenges.attempts, MAX_OTP_ATTEMPTS)
          )
        )
        .returning({ attempts: authChallenges.attempts });
      if (!incremented) {
        return c.json({ error: "Too many attempts. Request a new code." }, 429);
      }
      return c.json({ error: "Incorrect code. Please check and try again." }, 401);
    }

    const [consumed] = await db
      .update(authChallenges)
      .set({ consumedAt: new Date() })
      .where(
        and(
          eq(authChallenges.id, challenge.id),
          isNull(authChallenges.consumedAt),
          lt(authChallenges.attempts, MAX_OTP_ATTEMPTS)
        )
      )
      .returning({ id: authChallenges.id });

    if (!consumed) {
      return c.json({ error: "Code expired or not found. Request a new code." }, 400);
    }

    const existingUser = await findUserByIdentifier(db, parsed.channel, parsed.identifier);

    if (!existingUser) {
      const signupTicket = signSignupTicket(parsed.identifier, parsed.channel);
      return c.json({
        ok: true,
        needsProfile: true,
        identifier: parsed.identifier,
        channel: parsed.channel,
        signupTicket,
      });
    }

    if (!CONSUMER_ROLES.has(existingUser.role)) {
      return c.json(
        { error: "Staff accounts must sign in using the dedicated Staff app." },
        403
      );
    }

    const existingRole = existingUser.role === "parent" ? "parent" : "family";
    const [circleId, token] = await Promise.all([
      ensureConsumerCircle(db, {
        userId: existingUser.id,
        fullName: existingUser.fullName,
        role: existingRole,
        city: existingUser.city || (existingRole === "parent" ? "Hyderabad" : "Singapore"),
        parentNameHint: null,
        parentCity: existingUser.city || "Hyderabad",
      }),
      issueSession(db, existingUser.id, body.deviceLabel),
    ]);

    return c.json({
      ok: true,
      needsProfile: false,
      token,
      circleId,
      user: serializeUser(existingUser),
    });
  });

  app.post("/complete-signup", async (c) => {
    const body = await c.req
      .json<{
        signupTicket?: string;
        fullName?: string;
        role?: string;
        city?: string;
        parentName?: string;
        parentCity?: string;
        deviceLabel?: string;
      }>()
      .catch(() => ({
        signupTicket: "",
        fullName: "",
        role: "",
        city: "",
        parentName: "",
        parentCity: "",
        deviceLabel: undefined,
      }));

    const ticket = verifySignupTicket(body.signupTicket || "");
    if (!ticket) {
      return c.json({ error: "Signup session expired. Please verify your code again." }, 401);
    }

    const fullName = (body.fullName || "").trim();
    const role = body.role === "parent" ? "parent" : body.role === "family" ? "family" : null;
    if (!fullName || !role) {
      return c.json({ error: "Full name and role (family or parent) are required." }, 400);
    }

    const db = getDb();
    const city = (body.city || "").trim() || (role === "parent" ? "Hyderabad" : "Singapore");
    const parentNameHint = (body.parentName || "").trim() || null;
    const parentCity = (body.parentCity || "").trim() || (role === "parent" ? city : "Hyderabad");

    let user = await findUserByIdentifier(db, ticket.channel, ticket.identifier);
    let alreadyExisted = Boolean(user);
    let existingDemoFhmId: number | null | undefined = undefined;

    if (!user) {
      try {
        const [[insertedUser], [demoFhm]] = await Promise.all([
          db
            .insert(users)
            .values({
              fullName,
              role,
              phone: ticket.channel === "phone" ? ticket.identifier : null,
              email: ticket.channel === "email" ? ticket.identifier : null,
              city,
              preferredLang: "en",
            })
            .returning(),
          db
            .select({ id: users.id })
            .from(users)
            .where(eq(users.role, "fhm"))
            .orderBy(asc(users.id))
            .limit(1),
        ]);
        user = insertedUser;
        existingDemoFhmId = demoFhm?.id ?? null;
      } catch (err) {
        if (!isUniqueViolation(err)) throw err;
        user = await findUserByIdentifier(db, ticket.channel, ticket.identifier);
        alreadyExisted = true;
      }
    }

    if (!user) {
      return c.json({ error: "Could not create account. Please try again." }, 500);
    }

    if (!CONSUMER_ROLES.has(user.role)) {
      return c.json(
        { error: "Staff accounts must sign in using the dedicated Staff app." },
        403
      );
    }

    const userRole = user.role === "parent" ? "parent" : "family";
    const [circleId, token] = await Promise.all([
      ensureConsumerCircle(db, {
        userId: user.id,
        fullName: user.fullName,
        role: userRole,
        city: user.city || city,
        parentNameHint,
        parentCity,
        existingFhmId: existingDemoFhmId,
      }),
      issueSession(db, user.id, body.deviceLabel),
    ]);

    return c.json(
      {
        ok: true,
        token,
        circleId,
        user: serializeUser(user),
      },
      alreadyExisted ? 200 : 201
    );
  });

  app.post("/demo-login", async (c) => {
    const isProd = process.env.NODE_ENV === "production";
    const demoAllowed = isProd
      ? process.env.ALLOW_DEMO_AUTH === "true"
      : process.env.ALLOW_DEMO_AUTH !== "false";
    if (!demoAllowed) {
      return c.json({ error: "Demo sign-in is disabled in this environment." }, 403);
    }

    const body = await c.req
      .json<{ role?: string; deviceLabel?: string }>()
      .catch(() => ({ role: "family", deviceLabel: undefined }));
    const externalId = body.role === "parent" ? "demo-kamala" : "demo-priya";

    const db = getDb();
    const [demoUser] = await db
      .select()
      .from(users)
      .where(eq(users.externalAuthId, externalId))
      .limit(1);

    if (!demoUser) {
      return c.json({ error: "Demo users not seeded yet. Run npm run db:seed." }, 404);
    }

    const token = await issueSession(db, demoUser.id, body.deviceLabel);
    const circleId = await resolveUserCircleId(db, demoUser.id);

    return c.json({
      ok: true,
      token,
      circleId,
      user: serializeUser(demoUser),
    });
  });

  app.get("/me", requireAuth, async (c) => {
    const auth = c.get("auth");
    return c.json({
      ok: true,
      circleId: auth.circleId,
      user: {
        id: auth.userId,
        fullName: auth.fullName,
        role: auth.role,
        city: auth.city,
        preferredLang: auth.preferredLang,
        hasRecoveryContact: Boolean(auth.email || auth.phone),
      },
    });
  });

  app.post("/language", requireAuth, async (c) => {
    const auth = c.get("auth");
    const body = await c.req.json<{ language?: string }>().catch(() => null);
    const lang = body?.language?.trim().toLowerCase() || "";
    if (!VALID_LANGS.has(lang)) {
      return c.json({ error: "Invalid language (expected en, hi, or te)." }, 400);
    }
    const db = getDb();
    await db
      .update(users)
      .set({ preferredLang: lang, updatedAt: new Date() })
      .where(eq(users.id, auth.userId));
    return c.json({ ok: true, preferredLang: lang });
  });

  app.post("/logout", requireAuth, async (c) => {
    const auth = c.get("auth");
    const db = getDb();
    await db
      .update(authSessions)
      .set({ revokedAt: new Date() })
      .where(eq(authSessions.id, auth.sessionId));
    return c.json({ ok: true });
  });

  return app;
}
