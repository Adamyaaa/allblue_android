import { Hono } from "hono";
import { and, eq, gt, isNull, or } from "drizzle-orm";
import {
  careCircles,
  circleMembers,
  getDb,
  parentConsents,
  parentInvites,
  parentProfiles,
  users,
} from "../db/index.js";
import {
  generateInviteCode,
  normalizeIdentifier,
  normalizeInviteCode,
} from "../lib/crypto.js";
import { issueSession } from "../lib/sessions.js";
import { type AuthEnv, requireAuth } from "../middleware/auth.js";

const INVITE_DAYS = 7;

export function createInvitesRouter() {
  const app = new Hono<AuthEnv>();

  app.post("/parent", requireAuth, async (c) => {
    const auth = c.get("auth");
    if (auth.role !== "family") {
      return c.json({ error: "Only a family account can create a parent invite link." }, 403);
    }

    const body = await c.req
      .json<{ parentName?: string; parentCity?: string }>()
      .catch(() => ({ parentName: undefined, parentCity: undefined }));

    const db = getDb();
    const [circle] = await db
      .select()
      .from(careCircles)
      .where(eq(careCircles.id, auth.circleId))
      .limit(1);

    if (!circle) {
      return c.json({ error: "Care circle not found." }, 404);
    }

    const parentNameHint = (body.parentName || "").trim() || circle.parentNameHint || null;
    const parentCityHint = (body.parentCity || "").trim() || circle.city;

    if (parentNameHint && parentNameHint !== circle.parentNameHint) {
      await db
        .update(careCircles)
        .set({ parentNameHint })
        .where(eq(careCircles.id, circle.id));
    }

    const code = generateInviteCode(8);
    const expiresAt = new Date(Date.now() + INVITE_DAYS * 24 * 60 * 60 * 1000);

    await db.insert(parentInvites).values({
      circleId: circle.id,
      createdByUserId: auth.userId,
      inviteCode: code,
      parentNameHint,
      parentCityHint,
      expiresAt,
    });

    const shareUrl = `https://allbluehealth.com/invite?code=${code}`;
    const appUrl = `allblue://invite?code=${code}`;

    return c.json(
      {
        ok: true,
        code,
        shareUrl,
        appUrl,
        circleTitle: circle.title,
        familyName: auth.fullName,
        parentNameHint,
        parentCityHint,
        expiresAt: expiresAt.toISOString(),
      },
      201
    );
  });

  app.get("/:code", async (c) => {
    const code = normalizeInviteCode(c.req.param("code") || "");
    if (!code) {
      return c.json({ error: "Invalid invite code or link." }, 400);
    }

    const db = getDb();
    const [row] = await db
      .select({
        inviteId: parentInvites.id,
        inviteCode: parentInvites.inviteCode,
        parentNameHint: parentInvites.parentNameHint,
        parentCityHint: parentInvites.parentCityHint,
        expiresAt: parentInvites.expiresAt,
        acceptedAt: parentInvites.acceptedAt,
        circleTitle: careCircles.title,
        circleCity: careCircles.city,
        familyName: users.fullName,
      })
      .from(parentInvites)
      .innerJoin(careCircles, eq(parentInvites.circleId, careCircles.id))
      .innerJoin(users, eq(parentInvites.createdByUserId, users.id))
      .where(eq(parentInvites.inviteCode, code))
      .limit(1);

    if (!row) {
      return c.json({ error: "Invite link not found." }, 404);
    }
    if (row.acceptedAt) {
      return c.json({ error: "This invite link has already been used." }, 410);
    }
    if (row.expiresAt <= new Date()) {
      return c.json({ error: "This invite link has expired. Ask your family to share a new one." }, 410);
    }

    return c.json({
      ok: true,
      code: row.inviteCode,
      circleTitle: row.circleTitle,
      familyName: row.familyName,
      parentNameHint: row.parentNameHint,
      parentCityHint: row.parentCityHint || row.circleCity,
      expiresAt: row.expiresAt.toISOString(),
    });
  });

  app.post("/accept", async (c) => {
    const body = await c.req
      .json<{
        code?: string;
        fullName?: string;
        city?: string;
        phone?: string;
        email?: string;
        deviceLabel?: string;
      }>()
      .catch(() => ({
        code: "",
        fullName: "",
        city: "",
        phone: "",
        email: "",
        deviceLabel: undefined,
      }));

    const code = normalizeInviteCode(body.code || "");
    if (!code) {
      return c.json({ error: "Enter a valid invite link or code from your family." }, 400);
    }

    const db = getDb();
    const [invite] = await db
      .select()
      .from(parentInvites)
      .where(
        and(
          eq(parentInvites.inviteCode, code),
          isNull(parentInvites.acceptedAt),
          gt(parentInvites.expiresAt, new Date())
        )
      )
      .limit(1);

    if (!invite) {
      return c.json({ error: "Invite link is invalid, expired, or already used." }, 404);
    }

    const fullName = (body.fullName || "").trim() || invite.parentNameHint?.trim() || "";
    if (!fullName) {
      return c.json({ error: "Please enter your name." }, 400);
    }

    const city = (body.city || "").trim() || invite.parentCityHint || "Hyderabad";
    const parsedPhone = body.phone ? normalizeIdentifier(body.phone) : null;
    const parsedEmail = body.email ? normalizeIdentifier(body.email) : null;
    const phone = parsedPhone?.channel === "phone" ? parsedPhone.identifier : null;
    const email = parsedEmail?.channel === "email" ? parsedEmail.identifier : null;

    if (phone || email) {
      const contactFilters = [];
      if (phone) contactFilters.push(eq(users.phone, phone));
      if (email) contactFilters.push(eq(users.email, email));
      const [conflict] = await db
        .select({ id: users.id })
        .from(users)
        .where(contactFilters.length === 2 ? or(contactFilters[0], contactFilters[1]) : contactFilters[0])
        .limit(1);

      if (conflict) {
        return c.json(
          { error: "That phone or email already has an account. Sign in with OTP or leave it blank." },
          409
        );
      }
    }

    // Strictly enforce parent-only registration for invite acceptance
    const [createdParent] = await db
      .insert(users)
      .values({
        fullName,
        role: "parent",
        phone,
        email,
        city,
        preferredLang: "en",
      })
      .returning();

    const [claimed] = await db
      .update(parentInvites)
      .set({
        acceptedAt: new Date(),
        acceptedByUserId: createdParent.id,
      })
      .where(and(eq(parentInvites.id, invite.id), isNull(parentInvites.acceptedAt)))
      .returning({ id: parentInvites.id });

    if (!claimed) {
      await db.delete(users).where(eq(users.id, createdParent.id));
      return c.json({ error: "This invite link was just used on another device." }, 409);
    }

    await db.insert(circleMembers).values({
      circleId: invite.circleId,
      userId: createdParent.id,
      relationLabel: "Parent",
      isPrimaryContact: false,
    });

    await db.insert(parentProfiles).values({
      circleId: invite.circleId,
      userId: createdParent.id,
      age: 70,
      addressLine: city,
      conditions: [],
    });

    await db.insert(parentConsents).values({
      parentId: createdParent.id,
      shareVitals: true,
      shareMedicines: true,
      shareCareNotes: true,
      shareMood: false,
      sharePhotos: true,
    });

    await db
      .update(careCircles)
      .set({ parentNameHint: fullName })
      .where(eq(careCircles.id, invite.circleId));

    const token = await issueSession(db, createdParent.id, body.deviceLabel || "Parent");

    return c.json(
      {
        ok: true,
        token,
        circleId: invite.circleId,
        user: {
          id: createdParent.id,
          fullName: createdParent.fullName,
          role: createdParent.role,
          city: createdParent.city,
          preferredLang: createdParent.preferredLang,
        },
      },
      201
    );
  });

  return app;
}
