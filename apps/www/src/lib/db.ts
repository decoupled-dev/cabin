import "server-only";
import { Pool } from "pg";

/*
 * One pool per server instance. Null until DATABASE_URL is set (the Neon
 * integration provisions it), so the public pages keep working without it.
 */
const globalForDb = globalThis as unknown as { cabinPool?: Pool | null };

export function db(): Pool | null {
  if (globalForDb.cabinPool === undefined) {
    const url = process.env.DATABASE_URL;
    globalForDb.cabinPool = url ? new Pool({ connectionString: url, max: 3 }) : null;
  }
  return globalForDb.cabinPool;
}
