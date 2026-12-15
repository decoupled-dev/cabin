import "server-only";
import { db } from "@/lib/db";

/*
 * Activity of signed-in visitors only: which pages they viewed and which
 * source links they opened. Anonymous traffic is counted by Vercel Web
 * Analytics, which identifies no one. Table: db/activity.sql.
 */

export type ActivityKind = "page" | "source";

const MAX_PATH = 200;

export async function recordActivity(userId: string, kind: ActivityKind, path: string): Promise<void> {
  const pool = db();
  if (!pool) return;
  await pool.query("insert into cabin_activity (user_id, kind, path) values ($1, $2, $3)", [
    userId,
    kind,
    path.slice(0, MAX_PATH),
  ]);
}

export type VisitorSummary = {
  id: string;
  name: string;
  email: string;
  providers: string;
  firstSeen: Date;
  lastSeen: Date | null;
  pageViews: number;
  sourceOpens: number;
  topPages: string;
  activeThisWeek: boolean;
};

export type ActivityRow = { at: Date; name: string; email: string; kind: ActivityKind; path: string };

export async function visitorSummaries(): Promise<VisitorSummary[]> {
  const pool = db();
  if (!pool) return [];
  const { rows } = await pool.query(`
    select u.id, u.name, u.email,
           coalesce((select string_agg(distinct a."providerId", ', ')
                     from account a where a."userId" = u.id), '') as providers,
           u."createdAt" as "firstSeen",
           x."lastSeen", coalesce(x."lastSeen" > now() - interval '7 days', false) as "activeThisWeek",
           coalesce(x."pageViews", 0) as "pageViews",
           coalesce(x."sourceOpens", 0) as "sourceOpens",
           coalesce((
             select string_agg(p.path || ' (' || p.n || ')', ', ' order by p.n desc)
             from (
               select path, count(*) as n from cabin_activity
               where user_id = u.id and kind = 'page'
               group by path order by n desc limit 4
             ) p
           ), '') as "topPages"
    from "user" u
    left join (
      select user_id, max(at) as "lastSeen",
             (count(*) filter (where kind = 'page'))::int as "pageViews",
             (count(*) filter (where kind = 'source'))::int as "sourceOpens"
      from cabin_activity group by user_id
    ) x on x.user_id = u.id
    order by x."lastSeen" desc nulls last`);
  return rows;
}

export async function recentActivity(limit = 100): Promise<ActivityRow[]> {
  const pool = db();
  if (!pool) return [];
  const { rows } = await pool.query(
    `select x.at, u.name, u.email, x.kind, x.path
     from cabin_activity x join "user" u on u.id = x.user_id
     order by x.at desc limit $1`,
    [limit],
  );
  return rows;
}
