-- Seed data matching the allblue interactive app fixtures (idempotent for clean re-runs on empty DB)
begin;

with ins_users as (
  insert into users (external_auth_id, full_name, role, phone, email, city, preferred_lang)
  values
    ('demo-priya', 'Priya Mehta', 'family', '+6591234567', 'priya.demo@allbluehealth.com', 'Singapore', 'en'),
    ('demo-kamala', 'Kamala Mehta', 'parent', '+919876544120', 'kamala.demo@allbluehealth.com', 'Banjara Hills, Hyderabad', 'en'),
    ('demo-ananya', 'Ananya Reddy', 'fhm', '+919876544121', 'ananya.demo@allbluehealth.com', 'Hyderabad', 'te'),
    ('demo-khan', 'Dr. A. Khan', 'doctor', '+919876544122', 'dr.khan.demo@allbluehealth.com', 'Hyderabad', 'en')
  on conflict (external_auth_id) do nothing
  returning id, external_auth_id
),
u as (
  select id, external_auth_id from ins_users
  union all
  select id, external_auth_id from users
  where external_auth_id in ('demo-priya', 'demo-kamala', 'demo-ananya', 'demo-khan')
    and not exists (select 1 from ins_users iu where iu.external_auth_id = users.external_auth_id)
),
ins_circle as (
  insert into care_circles (title, plan_tier, city, primary_fhm_id)
  select 'Mehta Family Circle', 'standard', 'Banjara Hills, Hyderabad',
         (select id from u where external_auth_id = 'demo-ananya' limit 1)
  where not exists (select 1 from care_circles where title = 'Mehta Family Circle')
  returning id
),
c as (
  select id from ins_circle
  union all
  select id from care_circles where title = 'Mehta Family Circle' limit 1
)
insert into circle_members (circle_id, user_id, relation_label, is_primary_contact)
select c.id, u.id,
       case u.external_auth_id
         when 'demo-priya' then 'Daughter'
         when 'demo-kamala' then 'Mother'
         when 'demo-ananya' then 'FHM'
         else 'Doctor'
       end,
       (u.external_auth_id = 'demo-priya')
from c cross join u
on conflict (circle_id, user_id) do nothing;

insert into parent_profiles (circle_id, user_id, age, address_line, conditions)
select c.id, u.id, 74, 'Banjara Hills, Hyderabad', array['Hypertension', 'Early osteoarthritis', 'Mild cataract']
from care_circles c
join users u on u.external_auth_id = 'demo-kamala'
where c.title = 'Mehta Family Circle'
on conflict (user_id) do nothing;

insert into parent_consents (parent_id, share_vitals, share_medicines, share_care_notes, share_mood, share_photos)
select id, true, true, true, false, true
from users where external_auth_id = 'demo-kamala'
on conflict (parent_id) do nothing;

insert into medications (parent_id, name, dose, slots, with_food, notes)
select u.id, v.name, v.dose, v.slots, v.with_food, v.notes
from users u
cross join (values
  ('Telmisartan', '40 mg', array['morning'], false, 'Blood pressure. Take with water before breakfast.'),
  ('Refresh Tears', '1 drop each eye', array['morning', 'night'], false, 'Cataract comfort. Do not touch the dropper to the eye.'),
  ('Calcium + D3', '500 mg', array['afternoon'], true, 'With lunch. Knee comfort.'),
  ('Atorvastatin', '10 mg', array['night'], false, 'Cholesterol. After dinner.')
) as v(name, dose, slots, with_food, notes)
where u.external_auth_id = 'demo-kamala'
  and not exists (select 1 from medications m where m.parent_id = u.id);

insert into vitals (parent_id, recorded_by_user_id, systolic, diastolic, heart_rate, glucose_mg_dl, weight_kg, recorded_at)
select p.id, f.id, v.sys, v.dia, v.hr, v.glu, v.wt, now() - (v.days_ago || ' days')::interval
from users p
cross join users f
cross join (values
  (6, 129, 83, 70, 104, 61.4),
  (4, 138, 88, 76, 124, 61.4),
  (2, 134, 86, 74, 118, 61.5),
  (0, 131, 84, 72, 108, 61.4)
) as v(days_ago, sys, dia, hr, glu, wt)
where p.external_auth_id = 'demo-kamala'
  and f.external_auth_id = 'demo-ananya'
  and not exists (select 1 from vitals vt where vt.parent_id = p.id);

insert into lab_reports (parent_id, name, kind, cadence, status, summary, reported_on)
select u.id, r.name, r.kind, r.cadence, r.status, r.summary, r.reported_on
from users u
cross join (values
  ('Lipid profile', 'blood', 'Once a year', 'watch', 'LDL 132 mg/dL — slightly high. Statin continued.', date '2026-09-12'),
  ('Complete blood count', 'blood', 'Once a year', 'normal', 'Haemoglobin 12.4 g/dL. In range.', date '2026-09-12'),
  ('Kidney function', 'blood', 'Once a year', 'normal', 'Creatinine 0.9 mg/dL · eGFR 72 — stable.', date '2026-09-12'),
  ('Vitamin D', 'blood', 'Once a year', 'due', 'Scheduled with next home blood collection.', null::date),
  ('Ophthalmology review', 'review', 'As needed', 'watch', 'Immature cataract, right eye. Review in 6 months.', date '2026-08-03')
) as r(name, kind, cadence, status, summary, reported_on)
where u.external_auth_id = 'demo-kamala'
  and not exists (select 1 from lab_reports lr where lr.parent_id = u.id);

insert into care_notes (circle_id, parent_id, author_id, author_name, author_role, title, body, mood, created_at)
select c.id, p.id, a.id, n.author_name, n.author_role, n.title, n.body, n.mood, now() - (n.days_ago || ' days')::interval
from care_circles c
join users p on p.external_auth_id = 'demo-kamala'
left join users a on a.external_auth_id = 'demo-ananya'
cross join (values
  (0, 'Ananya Reddy', 'FHM', 'Morning check-in', 'Kamala slept 6.5 hours. Walked to the park for 18 minutes and came back talking about the hibiscus. Right knee on the stairs — ice this evening.', 'good'),
  (3, 'Meera Iyer', 'Yoga', 'Seated practice', 'Twenty-five gentle minutes: breath, a side stretch, and chair balance. She laughed at the wobble and asked to do it again in 45 days.', 'good'),
  (20, 'Dr. Leela Rao', 'Life coach', 'Quarterly hour', 'We talked about the quiet afternoons. She wants one outing a week that isn''t a clinic. Gita circle is now on the Wednesday plan.', 'ok')
) as n(days_ago, author_name, author_role, title, body, mood)
where c.title = 'Mehta Family Circle'
  and not exists (select 1 from care_notes cn where cn.circle_id = c.id);

insert into care_visits (circle_id, parent_id, service_name, category, kind, provider_label, scheduled_at, status, included_in_plan, price_usd)
select c.id, p.id, v.svc, v.cat, v.kind, v.prov, now() + (v.day_offset || ' days')::interval, v.status, v.inc, v.usd
from care_circles c
join users p on p.external_auth_id = 'demo-kamala'
cross join (values
  ('Ophthalmologist — specialty visit', 'Specialty', 'specialty', 'Dr. S. Rao · Ananya accompanies', 4, 'scheduled', true, 0),
  ('Yoga at home', 'Yoga', 'yoga', 'Meera Iyer', 12, 'scheduled', true, 0),
  ('Family bonding — mango pickle hour', 'Bonding', 'bonding', 'Ananya hosts · Priya joins from Singapore', 21, 'scheduled', true, 0),
  ('Life coach visit', 'Life coach', 'life', 'Dr. Leela Rao', 38, 'scheduled', true, 0),
  ('Physiotherapy at home', 'Extra', 'extra', 'Kiran P., PT', -6, 'completed', false, 45),
  ('Paramedic home visit', 'FHM', 'fhm', 'Ananya Reddy', -10, 'completed', true, 0),
  ('Online consultation — blood pressure', 'Online', 'online', 'Dr. A. Khan · Priya joined', -18, 'completed', true, 0)
) as v(svc, cat, kind, prov, day_offset, status, inc, usd)
where c.title = 'Mehta Family Circle'
  and not exists (select 1 from care_visits cv where cv.circle_id = c.id);

insert into feed_posts (circle_id, author_name, relation_label, caption, photo_alt, created_at)
select c.id, fp.author_name, fp.relation_label, fp.caption, fp.photo_alt, now() - (fp.days_ago || ' days')::interval
from care_circles c
cross join (values
  (0, 'Kamala', 'Mother', 'The hibiscus opened. Ananya says that counts as a good day.', 'Morning tea and flowering plants on Kamala''s sunlit balcony'),
  (3, 'Meera', 'Yoga', 'Today''s shape: a side stretch she can do beside the sofa. We''ll meet again in 45 days.', 'Gentle seated yoga practice at home beside the sofa'),
  (5, 'Priya', 'Daughter', 'Made your mango pickle in a tiny Singapore kitchen. Saving the real batch for our hour.', 'Cooking mango pickle in Priya''s Singapore kitchen'),
  (8, 'Ananya', 'FHM', 'Tea with Sita from next door. Mood up. Groceries done.', 'Ananya sharing visit notes at Kamala''s home in Hyderabad')
) as fp(days_ago, author_name, relation_label, caption, photo_alt)
where c.title = 'Mehta Family Circle'
  and not exists (select 1 from feed_posts f where f.circle_id = c.id);

commit;
