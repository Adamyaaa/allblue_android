import { neon } from "@neondatabase/serverless";

const sql = neon(process.env.DATABASE_URL);

const counts = await sql`
  select 'users' as tbl, count(*)::int as cnt from users
  union all select 'care_circles', count(*)::int from care_circles
  union all select 'circle_members', count(*)::int from circle_members
  union all select 'parent_profiles', count(*)::int from parent_profiles
  union all select 'parent_consents', count(*)::int from parent_consents
  union all select 'medications', count(*)::int from medications
  union all select 'vitals', count(*)::int from vitals
  union all select 'lab_reports', count(*)::int from lab_reports
  union all select 'care_notes', count(*)::int from care_notes
  union all select 'care_visits', count(*)::int from care_visits
  union all select 'feed_posts', count(*)::int from feed_posts
  union all select 'sos_events', count(*)::int from sos_events
  union all select 'auth_challenges', count(*)::int from auth_challenges
  union all select 'auth_sessions', count(*)::int from auth_sessions
  union all select 'parent_invites', count(*)::int from parent_invites
  order by tbl;
`;

console.table(counts);
