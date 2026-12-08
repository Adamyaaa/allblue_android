-- 16. Optional parent hint before the parent joins via invite link
alter table care_circles
  add column if not exists parent_name_hint text;

-- 17. Family -> Parent invite links / codes (registers recipient strictly as parent)
create table if not exists parent_invites (
  id bigint generated always as identity primary key,
  circle_id bigint not null references care_circles(id) on delete cascade,
  created_by_user_id bigint not null references users(id) on delete cascade,
  invite_code text not null unique,
  parent_name_hint text,
  parent_city_hint text,
  expires_at timestamptz not null,
  accepted_at timestamptz,
  accepted_by_user_id bigint references users(id) on delete set null,
  created_at timestamptz not null default now()
);

create index if not exists parent_invites_circle_id_idx on parent_invites (circle_id);
create index if not exists parent_invites_created_by_idx on parent_invites (created_by_user_id);
create index if not exists parent_invites_accepted_by_idx on parent_invites (accepted_by_user_id);
