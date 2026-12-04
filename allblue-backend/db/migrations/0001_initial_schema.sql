-- allblue PostgreSQL schema (Neon-ready)
-- Covers Consumer App (Family + Parent) and future Staff App (FHM, Doctor, Care Desk).

-- 1. Users (Family abroad, Parents in India, Staff/Clinicians)
create table if not exists users (
  id bigint generated always as identity primary key,
  external_auth_id text unique,
  full_name text not null,
  role text not null check (role in ('family', 'parent', 'fhm', 'doctor', 'desk')),
  phone text unique,
  email text unique,
  city text,
  preferred_lang text not null default 'en' check (preferred_lang in ('en', 'hi', 'te')),
  avatar_url text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. Care circles (a household / care plan shared between family, parents, and assigned FHM)
create table if not exists care_circles (
  id bigint generated always as identity primary key,
  title text not null,
  plan_tier text not null default 'standard' check (plan_tier in ('standard', 'custom')),
  city text not null,
  primary_fhm_id bigint references users(id) on delete set null,
  plan_starts_on date not null default current_date,
  plan_ends_on date,
  created_at timestamptz not null default now()
);

create index if not exists care_circles_primary_fhm_id_idx on care_circles (primary_fhm_id);

-- 3. Membership linking family members, parents, and staff to a care circle
create table if not exists circle_members (
  id bigint generated always as identity primary key,
  circle_id bigint not null references care_circles(id) on delete cascade,
  user_id bigint not null references users(id) on delete cascade,
  relation_label text not null,
  is_primary_contact boolean not null default false,
  created_at timestamptz not null default now(),
  unique (circle_id, user_id)
);

create index if not exists circle_members_circle_id_idx on circle_members (circle_id);
create index if not exists circle_members_user_id_idx on circle_members (user_id);

-- 4. Clinical profile for each parent in a care circle
create table if not exists parent_profiles (
  id bigint generated always as identity primary key,
  circle_id bigint not null references care_circles(id) on delete cascade,
  user_id bigint not null unique references users(id) on delete cascade,
  age smallint check (age > 0 and age < 130),
  address_line text,
  conditions text[] not null default '{}',
  blood_group text,
  emergency_note text,
  updated_at timestamptz not null default now()
);

create index if not exists parent_profiles_circle_id_idx on parent_profiles (circle_id);

-- 5. DPDP-aligned parent sharing consent (controls what family abroad can view)
create table if not exists parent_consents (
  parent_id bigint primary key references users(id) on delete cascade,
  share_vitals boolean not null default true,
  share_medicines boolean not null default true,
  share_care_notes boolean not null default true,
  share_mood boolean not null default false,
  share_photos boolean not null default true,
  updated_at timestamptz not null default now()
);

-- 6. Medications & scheduled slots
create table if not exists medications (
  id bigint generated always as identity primary key,
  parent_id bigint not null references users(id) on delete cascade,
  name text not null,
  dose text not null,
  slots text[] not null default '{}',
  slot_times jsonb not null default '{"morning":"08:00","afternoon":"13:30","night":"21:00"}'::jsonb,
  with_food boolean not null default false,
  notes text,
  prescription_image_url text,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists medications_parent_id_active_idx on medications (parent_id, is_active);

-- 7. Daily medication intake logs (one row per med + date + slot)
create table if not exists dose_logs (
  id bigint generated always as identity primary key,
  medication_id bigint not null references medications(id) on delete cascade,
  parent_id bigint not null references users(id) on delete cascade,
  dose_date date not null default current_date,
  slot text not null check (slot in ('morning', 'afternoon', 'night')),
  taken boolean not null default true,
  taken_at timestamptz default now(),
  logged_by_user_id bigint references users(id) on delete set null,
  unique (medication_id, dose_date, slot)
);

create index if not exists dose_logs_parent_date_idx on dose_logs (parent_id, dose_date);
create index if not exists dose_logs_logged_by_idx on dose_logs (logged_by_user_id);

-- 8. Vitals readings (logged during FHM visits or at home)
create table if not exists vitals (
  id bigint generated always as identity primary key,
  parent_id bigint not null references users(id) on delete cascade,
  recorded_by_user_id bigint references users(id) on delete set null,
  systolic smallint check (systolic between 40 and 300),
  diastolic smallint check (diastolic between 20 and 200),
  heart_rate smallint check (heart_rate between 20 and 250),
  glucose_mg_dl smallint check (glucose_mg_dl between 20 and 800),
  weight_kg numeric(5, 2) check (weight_kg > 0 and weight_kg < 400),
  recorded_at timestamptz not null default now()
);

create index if not exists vitals_parent_recorded_idx on vitals (parent_id, recorded_at desc);
create index if not exists vitals_recorded_by_idx on vitals (recorded_by_user_id);

-- 9. Lab reports & annual preventive screenings
create table if not exists lab_reports (
  id bigint generated always as identity primary key,
  parent_id bigint not null references users(id) on delete cascade,
  name text not null,
  kind text not null check (kind in ('blood', 'scan', 'lab', 'review')),
  cadence text,
  status text not null check (status in ('normal', 'watch', 'due', 'scheduled', 'done')),
  summary text not null,
  report_url text,
  reported_on date,
  created_at timestamptz not null default now()
);

create index if not exists lab_reports_parent_id_idx on lab_reports (parent_id, reported_on desc);

-- 10. Care team notes (FHM, Yoga, Life coach, Doctors)
create table if not exists care_notes (
  id bigint generated always as identity primary key,
  circle_id bigint not null references care_circles(id) on delete cascade,
  parent_id bigint not null references users(id) on delete cascade,
  author_id bigint references users(id) on delete set null,
  author_name text not null,
  author_role text not null,
  title text not null,
  body text not null,
  mood text check (mood in ('good', 'ok', 'watch')),
  created_at timestamptz not null default now()
);

create index if not exists care_notes_circle_created_idx on care_notes (circle_id, created_at desc);
create index if not exists care_notes_parent_id_idx on care_notes (parent_id);
create index if not exists care_notes_author_id_idx on care_notes (author_id);

-- 11. Scheduled, completed, and requested home/online visits
create table if not exists care_visits (
  id bigint generated always as identity primary key,
  circle_id bigint not null references care_circles(id) on delete cascade,
  parent_id bigint not null references users(id) on delete cascade,
  assigned_staff_id bigint references users(id) on delete set null,
  service_name text not null,
  category text not null,
  kind text not null check (kind in ('fhm', 'yoga', 'life', 'longevity', 'specialty', 'preventive', 'online', 'bonding', 'extra')),
  provider_label text not null,
  scheduled_at timestamptz not null,
  status text not null default 'scheduled' check (status in ('scheduled', 'completed', 'cancelled')),
  included_in_plan boolean not null default true,
  price_usd numeric(10, 2) not null default 0,
  created_at timestamptz not null default now()
);

create index if not exists care_visits_circle_status_sched_idx on care_visits (circle_id, status, scheduled_at);
create index if not exists care_visits_parent_id_idx on care_visits (parent_id);
create index if not exists care_visits_staff_id_idx on care_visits (assigned_staff_id);

-- 12. Daily Blue Hour habits (water, walk, stretch)
create table if not exists daily_habits (
  id bigint generated always as identity primary key,
  parent_id bigint not null references users(id) on delete cascade,
  habit_date date not null default current_date,
  water boolean not null default false,
  walk boolean not null default false,
  stretch boolean not null default false,
  celebrated boolean not null default false,
  updated_at timestamptz not null default now(),
  unique (parent_id, habit_date)
);

create index if not exists daily_habits_parent_date_idx on daily_habits (parent_id, habit_date desc);

-- 13. Family moments feed & heart reactions
create table if not exists feed_posts (
  id bigint generated always as identity primary key,
  circle_id bigint not null references care_circles(id) on delete cascade,
  author_id bigint references users(id) on delete set null,
  author_name text not null,
  relation_label text not null,
  caption text not null,
  photo_url text,
  photo_alt text,
  created_at timestamptz not null default now()
);

create index if not exists feed_posts_circle_created_idx on feed_posts (circle_id, created_at desc);
create index if not exists feed_posts_author_id_idx on feed_posts (author_id);

create table if not exists feed_hearts (
  post_id bigint not null references feed_posts(id) on delete cascade,
  user_id bigint not null references users(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (post_id, user_id)
);

create index if not exists feed_hearts_user_id_idx on feed_hearts (user_id);

-- 14. SOS emergency alerts & live dispatch status
create table if not exists sos_events (
  id bigint generated always as identity primary key,
  circle_id bigint not null references care_circles(id) on delete cascade,
  parent_id bigint not null references users(id) on delete cascade,
  triggered_by_user_id bigint references users(id) on delete set null,
  responder_user_id bigint references users(id) on delete set null,
  status text not null default 'dispatched' check (status in ('dispatched', 'en_route', 'on_scene', 'resolved', 'cancelled')),
  note text,
  started_at timestamptz not null default now(),
  resolved_at timestamptz
);

create index if not exists sos_events_circle_status_idx on sos_events (circle_id, status, started_at desc);
create index if not exists sos_events_parent_id_idx on sos_events (parent_id);
create index if not exists sos_events_triggered_by_idx on sos_events (triggered_by_user_id);
create index if not exists sos_events_responder_id_idx on sos_events (responder_user_id);

-- 15. Family <-> FHM direct messages
create table if not exists messages (
  id bigint generated always as identity primary key,
  circle_id bigint not null references care_circles(id) on delete cascade,
  sender_id bigint references users(id) on delete set null,
  sender_name text not null,
  body text not null,
  created_at timestamptz not null default now()
);

create index if not exists messages_circle_created_idx on messages (circle_id, created_at desc);
create index if not exists messages_sender_id_idx on messages (sender_id);
