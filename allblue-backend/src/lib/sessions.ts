import { asc, eq } from "drizzle-orm";
import { authSessions, circleMembers, getDb } from "../db/index.js";
import { generateSessionToken, sha256Hex } from "./crypto.js";

const SESSION_DAYS = 30;

export async function issueSession(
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

export async function resolveUserCircleId(
  db: ReturnType<typeof getDb>,
  userId: number
): Promise<number | null> {
  const [member] = await db
    .select({ circleId: circleMembers.circleId })
    .from(circleMembers)
    .where(eq(circleMembers.userId, userId))
    .orderBy(asc(circleMembers.id))
    .limit(1);
  return member?.circleId ?? null;
}
