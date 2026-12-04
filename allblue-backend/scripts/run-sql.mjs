import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { Pool } from "@neondatabase/serverless";

const files = process.argv.slice(2);
if (files.length === 0) {
  console.error("Usage: node scripts/run-sql.mjs <path-to-sql> [...]");
  process.exit(1);
}

const connectionString = process.env.DIRECT_DATABASE_URL || process.env.DATABASE_URL;
if (!connectionString) {
  console.error("Missing DIRECT_DATABASE_URL or DATABASE_URL in .env");
  process.exit(1);
}

const pool = new Pool({ connectionString });

try {
  for (const fileArg of files) {
    const sqlText = readFileSync(resolve(fileArg), "utf8");
    await pool.query(sqlText);
    console.log(`Applied ${fileArg} successfully.`);
  }
} finally {
  await pool.end();
}
