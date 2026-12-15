// Creates Better Auth's tables and the cabin_activity table. Safe to rerun.
//   DATABASE_URL=postgres://... npm run db:setup
import { readFile } from "node:fs/promises";
import { getMigrations } from "better-auth/db/migration";
import pg from "pg";

const url = process.env.DATABASE_URL;
if (!url) {
  console.error("DATABASE_URL is not set.");
  process.exit(1);
}
const pool = new pg.Pool({ connectionString: url, max: 1 });
try {
  // Schema only depends on the database and plugins; providers don't add tables.
  const { toBeCreated, toBeAdded, runMigrations } = await getMigrations({ database: pool });
  console.log(`auth: ${toBeCreated.length} tables to create, ${toBeAdded.length} to alter`);
  await runMigrations();
  await pool.query(await readFile(new URL("./activity.sql", import.meta.url), "utf8"));
  console.log("activity: ok");
} finally {
  await pool.end();
}
