import { createHash, createHmac, randomBytes, randomInt, timingSafeEqual } from "node:crypto";

export function sha256Hex(value: string): string {
  return createHash("sha256").update(value, "utf8").digest("hex");
}

export function safeEqualHex(a: string, b: string): boolean {
  const bufA = Buffer.from(a, "hex");
  const bufB = Buffer.from(b, "hex");
  if (bufA.length === 0 || bufA.length !== bufB.length) return false;
  return timingSafeEqual(bufA, bufB);
}

export function generateSessionToken(): string {
  return randomBytes(32).toString("base64url");
}

export function generateOtpCode(): string {
  return randomInt(100000, 1000000).toString();
}

const INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

export function generateInviteCode(length = 8): string {
  let out = "";
  for (let i = 0; i < length; i++) {
    out += INVITE_ALPHABET[randomInt(0, INVITE_ALPHABET.length)];
  }
  return out;
}

export function normalizeInviteCode(raw: string): string | null {
  let candidate = raw.trim();
  if (!candidate) return null;

  // Support pasted URLs like https://allbluehealth.com/invite?code=XXXX or allblue://invite?code=XXXX
  if (candidate.includes("://") || candidate.includes("code=")) {
    try {
      const parsed = new URL(
        candidate.includes("://") ? candidate : `https://allbluehealth.com/invite?${candidate}`
      );
      const param = parsed.searchParams.get("code");
      if (param) {
        candidate = param;
      } else {
        const lastSeg = parsed.pathname.split("/").filter(Boolean).pop();
        if (lastSeg && lastSeg.toLowerCase() !== "invite") {
          candidate = lastSeg;
        }
      }
    } catch {
      const match = candidate.match(/code=([A-Za-z0-9_-]+)/i);
      if (match?.[1]) candidate = match[1];
    }
  }

  const cleaned = candidate.replace(/[^A-Za-z0-9]/g, "").toUpperCase();
  return cleaned.length >= 6 && cleaned.length <= 16 ? cleaned : null;
}

let warnedMissingAuthSecret = false;

function getSigningSecret(): string {
  const configured = process.env.AUTH_SECRET?.trim();
  if (configured) return configured;
  if (process.env.NODE_ENV === "production" && !warnedMissingAuthSecret) {
    warnedMissingAuthSecret = true;
    console.warn(
      "[allblue-backend] AUTH_SECRET is not set in production; falling back to DATABASE_URL hash."
    );
  }
  return sha256Hex(process.env.DATABASE_URL || "allblue-dev-secret");
}

export function signSignupTicket(identifier: string, channel: "phone" | "email"): string {
  const exp = Date.now() + 15 * 60 * 1000;
  const payload = Buffer.from(JSON.stringify({ identifier, channel, exp }), "utf8").toString("base64url");
  const sig = createHmac("sha256", getSigningSecret()).update(payload).digest("base64url");
  return `${payload}.${sig}`;
}

export function verifySignupTicket(
  ticket: string
): { identifier: string; channel: "phone" | "email" } | null {
  const parts = ticket.split(".");
  if (parts.length !== 2) return null;
  const [payload, sig] = parts;
  const expectedSig = createHmac("sha256", getSigningSecret()).update(payload).digest("base64url");
  const a = Buffer.from(sig, "utf8");
  const b = Buffer.from(expectedSig, "utf8");
  if (a.length !== b.length || !timingSafeEqual(a, b)) return null;

  try {
    const data = JSON.parse(Buffer.from(payload, "base64url").toString("utf8")) as {
      identifier?: string;
      channel?: string;
      exp?: number;
    };
    if (!data.identifier || (data.channel !== "phone" && data.channel !== "email")) return null;
    if (!data.exp || Date.now() > data.exp) return null;
    return { identifier: data.identifier, channel: data.channel };
  } catch {
    return null;
  }
}

export function normalizeIdentifier(
  raw: string
): { identifier: string; channel: "phone" | "email" } | null {
  const trimmed = raw.trim();
  if (!trimmed) return null;

  if (trimmed.includes("@")) {
    const email = trimmed.toLowerCase();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return null;
    return { identifier: email, channel: "email" };
  }

  const digits = trimmed.replace(/[^\d+]/g, "");
  if (digits.startsWith("+")) {
    const clean = "+" + digits.slice(1).replace(/\D/g, "");
    return clean.length >= 9 && clean.length <= 16 ? { identifier: clean, channel: "phone" } : null;
  }
  const onlyDigits = digits.replace(/\D/g, "");
  if (onlyDigits.length === 10) {
    return { identifier: `+91${onlyDigits}`, channel: "phone" };
  }
  if (onlyDigits.length >= 8 && onlyDigits.length <= 15) {
    return { identifier: `+${onlyDigits}`, channel: "phone" };
  }
  return null;
}
