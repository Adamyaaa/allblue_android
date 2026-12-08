import { serve } from "@hono/node-server";
import { sql } from "drizzle-orm";
import { Hono } from "hono";
import { cors } from "hono/cors";
import { getDb } from "./db/index.js";
import { createAuthRouter } from "./routes/auth.js";
import { createCircleRouter } from "./routes/circle.js";
import { createInvitesRouter, createInviteWebRouter } from "./routes/invites.js";

const app = new Hono();

app.use("*", cors());

app.onError((err, c) => {
  console.error("[allblue-backend] error:", err);
  return c.json({ error: err.message || "Internal server error" }, 500);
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
