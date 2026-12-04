import type { MiddlewareHandler } from "hono";
import { and, asc, eq, gt, isNull } from "drizzle-orm";
import { authSessions, circleMembers, getDb, users } from "../db/index.js";
import { sha256Hex } from "../lib/crypto.js";

export interface AuthContext {
  sessionId: number;
  userId: number;
  fullName: string;
  role: "family" | "parent" | "fhm" | "doctor" | "desk";
  phone: string | null;
  email: string | null;
  city: string | null;
  preferredLang: "en" | "hi" | "te";
  circleId: number;
}

export type AuthEnv = {
  Variables: {
    auth: AuthContext;
  };
};

export const requireAuth: MiddlewareHandler<AuthEnv> = async (c, next) => {
  const header = c.req.header("Authorization") || "";
  const match = header.match(/^Bearer\s+(.+)$/i);
  const rawToken = match?.[1]?.trim();

  if (!rawToken) {
    return c.json({ error: "Authentication required" }, 401);
  }

  const tokenHash = sha256Hex(rawToken);
  const db = getDb();

  const [row] = await db
    .select({
      sessionId: authSessions.id,
      userId: users.id,
      fullName: users.fullName,
      role: users.role,
      phone: users.phone,
      email: users.email,
      city: users.city,
      preferredLang: users.preferredLang,
    })
    .from(authSessions)
    .innerJoin(users, eq(authSessions.userId, users.id))
    .where(
      and(
        eq(authSessions.tokenHash, tokenHash),
        isNull(authSessions.revokedAt),
        gt(authSessions.expiresAt, new Date())
      )
    )
    .limit(1);

  if (!row) {
    return c.json({ error: "Invalid or expired session" }, 401);
  }

  const [membership] = await db
    .select({ circleId: circleMembers.circleId })
    .from(circleMembers)
    .where(eq(circleMembers.userId, row.userId))
    .orderBy(asc(circleMembers.id))
    .limit(1);

  if (!membership) {
    return c.json({ error: "User is not assigned to a care circle" }, 403);
  }

  c.set("auth", {
    sessionId: row.sessionId,
    userId: row.userId,
    fullName: row.fullName,
    role: row.role as AuthContext["role"],
    phone: row.phone,
    email: row.email,
    city: row.city,
    preferredLang: (row.preferredLang as AuthContext["preferredLang"]) || "en",
    circleId: membership.circleId,
  });

  await next();
};
