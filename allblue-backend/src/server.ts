import { serve } from "@hono/node-server";
import { sql } from "drizzle-orm";
import { Hono } from "hono";
import { cors } from "hono/cors";
import { getDb } from "./db/index.js";
import { createAuthRouter } from "./routes/auth.js";
import { createCircleRouter } from "./routes/circle.js";
import { createInvitesRouter, createInviteWebRouter } from "./routes/invites.js";

const DEFAULT_ALLOWED_ORIGINS = new Set([
  "https://allbluehealth.com",
  "https://www.allbluehealth.com",
  "https://allblue-android.onrender.com",
]);

function resolveAllowedOrigin(origin: string): string | null {
  if (!origin) return null;
  const configured = (process.env.CORS_ORIGINS || "")
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean);
  if (configured.includes(origin) || DEFAULT_ALLOWED_ORIGINS.has(origin)) {
    return origin;
  }
  if (
    process.env.NODE_ENV !== "production" &&
    /^https?:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/.test(origin)
  ) {
    return origin;
  }
  return null;
}

const app = new Hono();

app.use(
  "*",
  cors({
    origin: (origin) => resolveAllowedOrigin(origin),
  })
);

app.onError((err, c) => {
  console.error("[allblue-backend] error:", err);
  return c.json({ error: "Internal server error" }, 500);
});

app.get("/health", async (c) => {
  const db = getDb();
  await db.execute(sql`select 1`);
  return c.json({ ok: true, service: "allblue-backend", db: "neon-connected" });
});

app.route("/", createInviteWebRouter());
app.route("/api/auth", createAuthRouter());
app.route("/api/invites", createInvitesRouter());
app.route("/api", createCircleRouter());

const port = Number(process.env.PORT || 3001);
const hostname = process.env.HOST || "0.0.0.0";

serve({ fetch: app.fetch, port, hostname }, (info) => {
  console.log(`allblue-backend listening on http://${hostname}:${info.port}`);
});
