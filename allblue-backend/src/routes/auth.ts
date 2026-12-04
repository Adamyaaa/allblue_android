import { Hono } from "hono";
import { and, asc, desc, eq, gt, isNull } from "drizzle-orm";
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
  generateSessionToken,
  normalizeIdentifier,
  safeEqualHex,
  sha256Hex,
  signSignupTicket,
  verifySignupTicket,
} from "../lib/crypto.js";
import { type AuthEnv, requireAuth } from "../middleware/auth.js";

const CONSUMER_ROLES = new Set(["family", "parent"]);
const MAX_OTP_ATTEMPTS = 5;
const SESSION_DAYS = 30;

async function issueSession(
  db: ReturnType<typeof getDb>,
  userId: number,
  deviceLabel: string | undefined
) {
  const rawToken = generateSessionToken();
  const expiresAt = new Date(Date.now() + SESSION_DAYS * 24 * 60 * 60 * 1000);
  await db.insert(authSessions).values({
    userId,
    tokenHash: sha256Hex(rawToken),
    deviceLabel: deviceLabel?.slice(0, 80) || "Android",
    expiresAt,
  });
  return rawToken;
}

async function resolveUserCircleId(db: ReturnType<typeof getDb>, userId: number): Promise<number | null> {
  const [member] = await db
    .select({ circleId: circleMembers.circleId })
    .from(circleMembers)
    .where(eq(circleMembers.userId, userId))
    .orderBy(asc(circleMembers.id))
    .limit(1);
  return member?.circleId ?? null;
}

export function createAuthRouter() {
  const app = new Hono<AuthEnv>();

  app.post("/request-otp", async (c) => {
    const body = await c.req.json<{ identifier?: string }>().catch(() => ({ identifier: "" }));
    const parsed = normalizeIdentifier(body.identifier || "");
    if (!parsed) {
      return c.json({ error: "Enter a valid phone number or email address." }, 400);
    }

    const code = generateOtpCode();
    const expiresAt = new Date(Date.now() + 10 * 60 * 1000);
    const db = getDb();

    await db.insert(authChallenges).values({
      identifier: parsed.identifier,
      channel: parsed.channel,
      codeHash: sha256Hex(code),
      expiresAt,
    });

    const exposeDevOtp =
      process.env.AUTH_DEV_EXPOSE_OTP !== "false" && process.env.NODE_ENV !== "production";

    return c.json({
      ok: true,
      identifier: parsed.identifier,
      channel: parsed.channel,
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
      await db
        .update(authChallenges)
        .set({ attempts: challenge.attempts + 1 })
        .where(eq(authChallenges.id, challenge.id));
      return c.json({ error: "Incorrect code. Please check and try again." }, 401);
    }

    await db
      .update(authChallenges)
      .set({ consumedAt: new Date() })
      .where(eq(authChallenges.id, challenge.id));

    const [existingUser] = await db
      .select()
      .from(users)
      .where(
        parsed.channel === "email"
          ? eq(users.email, parsed.identifier)
          : eq(users.phone, parsed.identifier)
      )
      .limit(1);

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

    const token = await issueSession(db, existingUser.id, body.deviceLabel);
    const circleId = await resolveUserCircleId(db, existingUser.id);

    return c.json({
      ok: true,
      needsProfile: false,
      token,
      circleId,
      user: {
        id: existingUser.id,
        fullName: existingUser.fullName,
        role: existingUser.role,
        city: existingUser.city,
        preferredLang: existingUser.preferredLang,
      },
    });
  });

  app.post("/complete-signup", async (c) => {
    const body = await c.req
      .json<{
        signupTicket?: string;
        fullName?: string;
        role?: string;
        city?: string;
        deviceLabel?: string;
      }>()
      .catch(() => ({
        signupTicket: "",
        fullName: "",
        role: "",
        city: "",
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

    const [createdUser] = await db
      .insert(users)
      .values({
        fullName,
        role,
        phone: ticket.channel === "phone" ? ticket.identifier : null,
        email: ticket.channel === "email" ? ticket.identifier : null,
        city,
        preferredLang: "en",
      })
      .returning();

    // Link new consumer user to a care circle (or seed/create a household circle)
    const [existingDemoFhm] = await db
      .select()
      .from(users)
      .where(eq(users.role, "fhm"))
      .orderBy(asc(users.id))
      .limit(1);

    const [createdCircle] = await db
      .insert(careCircles)
      .values({
        title: `${fullName.split(" ")[0]}'s Family Circle`,
        planTier: "standard",
        city: role === "parent" ? city : "Hyderabad",
        primaryFhmId: existingDemoFhm?.id ?? null,
      })
      .returning();

    await db.insert(circleMembers).values({
      circleId: createdCircle.id,
      userId: createdUser.id,
      relationLabel: role === "parent" ? "Parent" : "Family",
      isPrimaryContact: role === "family",
    });

    if (role === "parent") {
      await db.insert(parentProfiles).values({
        circleId: createdCircle.id,
        userId: createdUser.id,
        age: 70,
        addressLine: city,
        conditions: [],
      });
      await db.insert(parentConsents).values({
        parentId: createdUser.id,
        shareVitals: true,
        shareMedicines: true,
        shareCareNotes: true,
        shareMood: false,
        sharePhotos: true,
      });
    } else {
      // Seed a placeholder parent profile linked to this new circle so the dashboard works cleanly
      const [demoParent] = await db
        .select()
        .from(users)
        .where(eq(users.role, "parent"))
        .orderBy(asc(users.id))
        .limit(1);
      if (demoParent) {
        await db
          .insert(circleMembers)
          .values({
            circleId: createdCircle.id,
            userId: demoParent.id,
            relationLabel: "Mother",
            isPrimaryContact: false,
          })
          .onConflictDoNothing();
      }
    }

    const token = await issueSession(db, createdUser.id, body.deviceLabel);

    return c.json(
      {
        ok: true,
        token,
        circleId: createdCircle.id,
        user: {
          id: createdUser.id,
          fullName: createdUser.fullName,
          role: createdUser.role,
          city: createdUser.city,
          preferredLang: createdUser.preferredLang,
        },
      },
      201
    );
  });

  app.post("/demo-login", async (c) => {
    if (process.env.ALLOW_DEMO_AUTH === "false") {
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
      user: {
        id: demoUser.id,
        fullName: demoUser.fullName,
        role: demoUser.role,
        city: demoUser.city,
        preferredLang: demoUser.preferredLang,
      },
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
      },
    });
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
