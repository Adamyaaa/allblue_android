import { neon } from "@neondatabase/serverless";
import { drizzle } from "drizzle-orm/neon-http";
import * as schema from "./schema.js";

export function getDb(connectionString = process.env.DATABASE_URL) {
  if (!connectionString) {
    throw new Error("DATABASE_URL is not set. Add your Neon connection string to .env");
  }
  const sql = neon(connectionString);
  return drizzle(sql, { schema });
}

export * from "./schema.js";
