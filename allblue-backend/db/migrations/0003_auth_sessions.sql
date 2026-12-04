-- Auth challenges (OTP codes hashed with SHA-256) and bearer sessions (tokens hashed with SHA-256)

create table if not exists auth_challenges (
  id bigint generated always as identity primary key,
  identifier text not null,
  channel text not null check (channel in ('phone', 'email')),
  code_hash text not null,
  attempts smallint not null default 0 check (attempts >= 0),
  expires_at timestamptz not null,
  consumed_at timestamptz,
  created_at timestamptz not null default now()
);

create index if not exists auth_challenges_identifier_created_idx
  on auth_challenges (identifier, created_at desc);

create table if not exists auth_sessions (
  id bigint generated always as identity primary key,
  user_id bigint not null references users(id) on delete cascade,
  token_hash text not null unique,
  device_label text,
  expires_at timestamptz not null,
  revoked_at timestamptz,
  created_at timestamptz not null default now(),
  last_seen_at timestamptz not null default now()
);

create index if not exists auth_sessions_user_id_idx on auth_sessions (user_id);
create index if not exists auth_sessions_token_hash_idx on auth_sessions (token_hash);
