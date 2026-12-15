-- Activity of signed-in visitors (apps/www/src/lib/activity.ts).
-- Run after Better Auth's own tables exist: npm run db:setup
create table if not exists cabin_activity (
  id bigserial primary key,
  user_id text not null references "user"(id) on delete cascade,
  kind text not null check (kind in ('page', 'source')),
  path text not null,
  at timestamptz not null default now()
);
create index if not exists cabin_activity_user_at on cabin_activity (user_id, at desc);
create index if not exists cabin_activity_at on cabin_activity (at desc);
