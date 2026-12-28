import { Hono } from "hono";
import { and, desc, eq, gt, isNull, ne } from "drizzle-orm";
import {
  authSessions,
  careCircles,
  circleMembers,
  getDb,
  parentConsents,
  parentInvites,
  parentProfiles,
  users,
} from "../db/index.js";
import { generateInviteCode, normalizeInviteCode, sha256Hex } from "../lib/crypto.js";
import { issueSession } from "../lib/sessions.js";
import { type AuthEnv, requireAuth } from "../middleware/auth.js";

const INVITE_DAYS = 7;
const DEFAULT_APP_CERT_SHA256 = [
  "62:0B:09:81:90:1F:B5:99:F2:E3:F7:81:75:6E:7E:88:4A:B3:3A:2F:34:E4:50:F4:97:94:A1:08:CB:B4:10:F9", // debug
  "9C:50:72:22:C8:DB:A7:32:D2:09:90:EB:1F:9F:74:94:6F:CF:21:01:EF:78:CD:22:AD:B3:93:D2:7C:13:C4:D4", // release
];

function escapeHtml(value: string): string {
  return value
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function getInviteWebBaseUrl(): string {
  return (process.env.INVITE_WEB_BASE_URL || "https://allblue-android.onrender.com")
    .trim()
    .replace(/\/+$/, "");
}

async function lookupInvitePreviewByCode(db: ReturnType<typeof getDb>, code: string) {
  const [row] = await db
    .select({
      inviteId: parentInvites.id,
      circleId: parentInvites.circleId,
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
  return row ?? null;
}

export function createInvitesRouter() {
  const app = new Hono<AuthEnv>();

  app.post("/parent", requireAuth, async (c) => {
    const auth = c.get("auth");
    if (auth.role !== "family") {
      return c.json({ error: "Only a family account can create a parent invite link." }, 403);
    }

    const body = await c.req
      .json<{ parentName?: string; parentCity?: string; regenerate?: boolean }>()
      .catch(() => ({ parentName: undefined, parentCity: undefined, regenerate: false }));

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

    const now = new Date();
    if (!body.regenerate) {
      const [existingActive] = await db
        .select()
        .from(parentInvites)
        .where(
          and(
            eq(parentInvites.circleId, circle.id),
            isNull(parentInvites.acceptedAt),
            gt(parentInvites.expiresAt, now)
          )
        )
        .orderBy(desc(parentInvites.createdAt))
        .limit(1);

      if (existingActive) {
        if (
          parentNameHint !== existingActive.parentNameHint ||
          parentCityHint !== existingActive.parentCityHint
        ) {
          await db
            .update(parentInvites)
            .set({ parentNameHint, parentCityHint })
            .where(eq(parentInvites.id, existingActive.id));
        }
        const code = existingActive.inviteCode;
        return c.json(
          {
            ok: true,
            reused: true,
            code,
            circleId: circle.id,
            shareUrl: `${getInviteWebBaseUrl()}/invite?code=${code}`,
            appUrl: `allblue://invite?code=${code}`,
            circleTitle: circle.title,
            familyName: auth.fullName,
            parentNameHint,
            parentCityHint,
            expiresAt: existingActive.expiresAt.toISOString(),
          },
          200
        );
      }
    } else {
      await db
        .update(parentInvites)
        .set({ expiresAt: now })
        .where(and(eq(parentInvites.circleId, circle.id), isNull(parentInvites.acceptedAt)));
    }

    const code = generateInviteCode(8);
    const expiresAt = new Date(now.getTime() + INVITE_DAYS * 24 * 60 * 60 * 1000);

    await db.insert(parentInvites).values({
      circleId: circle.id,
      createdByUserId: auth.userId,
      inviteCode: code,
      parentNameHint,
      parentCityHint,
      expiresAt,
    });

    const shareUrl = `${getInviteWebBaseUrl()}/invite?code=${code}`;
    const appUrl = `allblue://invite?code=${code}`;

    return c.json(
      {
        ok: true,
        reused: false,
        code,
        circleId: circle.id,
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
    const row = await lookupInvitePreviewByCode(db, code);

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
      circleId: row.circleId,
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
        useCurrentAccount?: boolean;
      }>()
      .catch(() => ({
        code: "",
        fullName: "",
        city: "",
        phone: "",
        email: "",
        deviceLabel: undefined,
        useCurrentAccount: false,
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

    if (body.useCurrentAccount) {
      const header = c.req.header("Authorization") || "";
      const rawToken = header.match(/^Bearer\s+(.+)$/i)?.[1]?.trim();
      if (!rawToken) {
        return c.json({ error: "Sign in first to link your existing account." }, 401);
      }

      const [sessionRow] = await db
        .select({
          userId: users.id,
          fullName: users.fullName,
          role: users.role,
          city: users.city,
          email: users.email,
          phone: users.phone,
          preferredLang: users.preferredLang,
        })
        .from(authSessions)
        .innerJoin(users, eq(authSessions.userId, users.id))
        .where(
          and(
            eq(authSessions.tokenHash, sha256Hex(rawToken)),
            isNull(authSessions.revokedAt),
            gt(authSessions.expiresAt, new Date())
          )
        )
        .limit(1);

      if (!sessionRow) {
        return c.json({ error: "Your session expired. Sign in again to link your account." }, 401);
      }
      if (sessionRow.role !== "family" && sessionRow.role !== "parent") {
        return c.json({ error: "Staff accounts cannot join as a parent." }, 403);
      }

      const existingMemberships = await db
        .select({ circleId: circleMembers.circleId })
        .from(circleMembers)
        .where(eq(circleMembers.userId, sessionRow.userId));

      const alreadyInTarget = existingMemberships.some((m) => m.circleId === invite.circleId);
      if (alreadyInTarget && sessionRow.role === "family") {
        return c.json(
          { error: "You are already the family member in this care circle. Share this link with your parent's phone." },
          409
        );
      }

      if (!alreadyInTarget && existingMemberships.length > 0) {
        for (const membership of existingMemberships) {
          const otherPeers = await db
            .select({ userId: users.id, role: users.role })
            .from(circleMembers)
            .innerJoin(users, eq(circleMembers.userId, users.id))
            .where(
              and(
                eq(circleMembers.circleId, membership.circleId),
                ne(circleMembers.userId, sessionRow.userId)
              )
            );
          if (otherPeers.some((p) => p.role === "family" || p.role === "parent")) {
            return c.json(
              { error: "This account is already linked to another family care circle." },
              409
            );
          }
        }
      }

      const now = new Date();
      const [claimed] = await db
        .update(parentInvites)
        .set({
          acceptedAt: now,
          acceptedByUserId: sessionRow.userId,
        })
        .where(
          and(
            eq(parentInvites.id, invite.id),
            isNull(parentInvites.acceptedAt),
            gt(parentInvites.expiresAt, now)
          )
        )
        .returning({ id: parentInvites.id });

      if (!claimed) {
        return c.json({ error: "This invite link is expired or was just used on another device." }, 409);
      }

      const nextName = (body.fullName || "").trim() || sessionRow.fullName || invite.parentNameHint?.trim() || "Parent";
      const nextCity = (body.city || "").trim() || sessionRow.city || invite.parentCityHint || "Hyderabad";

      await db
        .update(users)
        .set({
          role: "parent",
          fullName: nextName,
          city: nextCity,
          updatedAt: new Date(),
        })
        .where(eq(users.id, sessionRow.userId));

      if (!alreadyInTarget) {
        await db.delete(circleMembers).where(eq(circleMembers.userId, sessionRow.userId));
        for (const membership of existingMemberships) {
          const remaining = await db
            .select({ userId: circleMembers.userId, role: users.role })
            .from(circleMembers)
            .innerJoin(users, eq(circleMembers.userId, users.id))
            .where(eq(circleMembers.circleId, membership.circleId));
          if (!remaining.some((m) => m.role === "family" || m.role === "parent")) {
            await db.delete(careCircles).where(eq(careCircles.id, membership.circleId));
          }
        }
        await db
          .insert(circleMembers)
          .values({
            circleId: invite.circleId,
            userId: sessionRow.userId,
            relationLabel: "Parent",
            isPrimaryContact: false,
          })
          .onConflictDoNothing();
      }

      await db
        .insert(parentProfiles)
        .values({
          circleId: invite.circleId,
          userId: sessionRow.userId,
          age: 70,
          addressLine: nextCity,
          conditions: [],
        })
        .onConflictDoUpdate({
          target: parentProfiles.userId,
          set: {
            circleId: invite.circleId,
            addressLine: nextCity,
            updatedAt: new Date(),
          },
        });

      await db
        .insert(parentConsents)
        .values({
          parentId: sessionRow.userId,
          shareVitals: true,
          shareMedicines: true,
          shareCareNotes: true,
          shareMood: false,
          sharePhotos: true,
        })
        .onConflictDoNothing();

      await db
        .update(careCircles)
        .set({ parentNameHint: nextName })
        .where(eq(careCircles.id, invite.circleId));

      await db
        .update(parentInvites)
        .set({ expiresAt: new Date() })
        .where(
          and(
            eq(parentInvites.circleId, invite.circleId),
            isNull(parentInvites.acceptedAt),
            ne(parentInvites.id, invite.id)
          )
        );

      return c.json({
        ok: true,
        token: rawToken,
        circleId: invite.circleId,
        user: {
          id: sessionRow.userId,
          fullName: nextName,
          role: "parent",
          city: nextCity,
          preferredLang: sessionRow.preferredLang,
          hasRecoveryContact: Boolean(sessionRow.email || sessionRow.phone),
        },
      });
    }

    const fullName = (body.fullName || "").trim() || invite.parentNameHint?.trim() || "";
    if (!fullName) {
      return c.json({ error: "Please enter your name." }, 400);
    }

    const city = (body.city || "").trim() || invite.parentCityHint || "Hyderabad";

    // Strictly enforce parent-only, no-OTP registration for invite acceptance.
    // Never store unverified phone/email on the account so strangers cannot claim someone else's contact info.
    const [createdParent] = await db
      .insert(users)
      .values({
        fullName,
        role: "parent",
        phone: null,
        email: null,
        city,
        preferredLang: "en",
      })
      .returning();

    const now = new Date();
    const [claimed] = await db
      .update(parentInvites)
      .set({
        acceptedAt: now,
        acceptedByUserId: createdParent.id,
      })
      .where(
        and(
          eq(parentInvites.id, invite.id),
          isNull(parentInvites.acceptedAt),
          gt(parentInvites.expiresAt, now)
        )
      )
      .returning({ id: parentInvites.id });

    if (!claimed) {
      await db.delete(users).where(eq(users.id, createdParent.id));
      return c.json({ error: "This invite link is expired or was just used on another device." }, 409);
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

    await db
      .update(parentInvites)
      .set({ expiresAt: now })
      .where(
        and(
          eq(parentInvites.circleId, invite.circleId),
          isNull(parentInvites.acceptedAt),
          ne(parentInvites.id, invite.id)
        )
      );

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
          hasRecoveryContact: false,
        },
      },
      201
    );
  });

  return app;
}

export function createInviteWebRouter() {
  const app = new Hono();

  app.get("/.well-known/assetlinks.json", (c) => {
    const extraFingerprints = (process.env.ANDROID_CERT_SHA256 || "")
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean);
    const fingerprints = Array.from(new Set([...DEFAULT_APP_CERT_SHA256, ...extraFingerprints]));
    return c.json([
      {
        relation: ["delegate_permission/common.handle_all_urls"],
        target: {
          namespace: "android_app",
          package_name: "com.allbluehealth.app",
          sha256_cert_fingerprints: fingerprints,
        },
      },
    ]);
  });

  async function renderInvitePage(c: import("hono").Context, rawCode: string) {
    const code = normalizeInviteCode(rawCode);
    const db = getDb();
    const row = code ? await lookupInvitePreviewByCode(db, code) : null;

    const valid = Boolean(row && !row.acceptedAt && row.expiresAt > new Date());
    const statusText = !code
      ? "Ask your family member to share their 8-character invite code."
      : !row
        ? "This invite link was not found."
        : row.acceptedAt
          ? "This invite link has already been used."
          : row.expiresAt <= new Date()
            ? "This invite link has expired. Ask your family to share a new one."
            : `${row.familyName} invited you to join ${row.circleTitle} as Parent.`;

    const displayCode = row?.inviteCode || code || "—";
    const hasCode = displayCode !== "—";
    const appDeepLink = hasCode
      ? `allblue://invite?code=${encodeURIComponent(displayCode)}`
      : "allblue://invite";

    return c.html(`<!doctype html>
<html lang="en">
  <head>
    <meta charset="utf-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1" />
    <title>Join your family on allblue</title>
    <style>
      body{margin:0;min-height:100vh;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;background:linear-gradient(180deg,#eef4fc 0%,#f7f9fc 60%);color:#0e2a4a;display:flex;align-items:center;justify-content:center;padding:20px}
      .card{width:100%;max-width:440px;background:#fff;border:1px solid #e1e8f3;border-radius:24px;padding:28px 24px;box-shadow:0 12px 32px rgba(14,42,74,.08)}
      .brand{font-size:22px;font-weight:800;letter-spacing:-.02em;color:#0e2a4a;margin-bottom:14px}
      h1{font-size:24px;line-height:1.25;margin:0 0 10px}
      p{font-size:16px;line-height:1.5;color:#4a5b7a;margin:0 0 20px}
      .code-box{background:#eef4fc;border:1px solid #e1e8f3;border-radius:16px;padding:16px;text-align:center;margin-bottom:18px}
      .code-label{font-size:12px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;color:#4a5b7a;margin-bottom:6px}
      .code-value{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:26px;font-weight:700;letter-spacing:4px;color:#0e2a4a}
      .btn{display:flex;align-items:center;justify-content:center;width:100%;min-height:52px;border-radius:999px;font-size:16px;font-weight:600;text-decoration:none;cursor:pointer;border:none;margin-bottom:10px;box-sizing:border-box}
      .btn-primary{background:#1a6bbf;color:#fff}
      .btn-secondary{background:#fff;color:#0e2a4a;border:1px solid #e1e8f3}
    </style>
  </head>
  <body>
    <main class="card">
      <div class="brand">allblue</div>
      <h1>${valid ? "Join your family care circle" : "Family Invite Link"}</h1>
      <p>${escapeHtml(statusText)}</p>
      <div class="code-box">
        <div class="code-label">Parent invite code</div>
        <div class="code-value" id="codeVal">${escapeHtml(displayCode)}</div>
      </div>
      <a class="btn btn-primary" href="${escapeHtml(appDeepLink)}">Open in allblue app</a>
      ${hasCode ? `<button class="btn btn-secondary" type="button" onclick="navigator.clipboard&&navigator.clipboard.writeText('${escapeHtml(displayCode)}').then(()=>{this.textContent='Copied!';this.style.color='#1f7a4d'})">Copy invite code</button>` : ""}
    </main>
  </body>
</html>`);
  }

  app.get("/invite", (c) => renderInvitePage(c, c.req.query("code") || ""));
  app.get("/invite/:code", (c) => renderInvitePage(c, c.req.param("code") || ""));

  return app;
}
