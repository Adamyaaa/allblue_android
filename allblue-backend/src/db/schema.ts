import {
  bigint,
  boolean,
  date,
  index,
  jsonb,
  numeric,
  pgTable,
  primaryKey,
  smallint,
  text,
  timestamp,
  unique,
} from "drizzle-orm/pg-core";

export const users = pgTable("users", {
  id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
  externalAuthId: text("external_auth_id").unique(),
  fullName: text("full_name").notNull(),
  role: text("role").notNull(),
  phone: text("phone").unique(),
  email: text("email").unique(),
  city: text("city"),
  preferredLang: text("preferred_lang").notNull().default("en"),
  avatarUrl: text("avatar_url"),
  createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  updatedAt: timestamp("updated_at", { withTimezone: true }).notNull().defaultNow(),
});

export const careCircles = pgTable(
  "care_circles",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    title: text("title").notNull(),
    planTier: text("plan_tier").notNull().default("standard"),
    city: text("city").notNull(),
    parentNameHint: text("parent_name_hint"),
    primaryFhmId: bigint("primary_fhm_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
    planStartsOn: date("plan_starts_on").notNull().defaultNow(),
    planEndsOn: date("plan_ends_on"),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index("care_circles_primary_fhm_id_idx").on(t.primaryFhmId)]
);

export const circleMembers = pgTable(
  "circle_members",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    circleId: bigint("circle_id", { mode: "number" })
      .notNull()
      .references(() => careCircles.id, { onDelete: "cascade" }),
    userId: bigint("user_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    relationLabel: text("relation_label").notNull(),
    isPrimaryContact: boolean("is_primary_contact").notNull().default(false),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    unique().on(t.circleId, t.userId),
    index("circle_members_circle_id_idx").on(t.circleId),
    index("circle_members_user_id_idx").on(t.userId),
  ]
);

export const parentProfiles = pgTable(
  "parent_profiles",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    circleId: bigint("circle_id", { mode: "number" })
      .notNull()
      .references(() => careCircles.id, { onDelete: "cascade" }),
    userId: bigint("user_id", { mode: "number" })
      .notNull()
      .unique()
      .references(() => users.id, { onDelete: "cascade" }),
    age: smallint("age"),
    addressLine: text("address_line"),
    conditions: text("conditions").array().notNull().default([]),
    bloodGroup: text("blood_group"),
    emergencyNote: text("emergency_note"),
    updatedAt: timestamp("updated_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index("parent_profiles_circle_id_idx").on(t.circleId)]
);

export const parentConsents = pgTable("parent_consents", {
  parentId: bigint("parent_id", { mode: "number" })
    .primaryKey()
    .references(() => users.id, { onDelete: "cascade" }),
  shareVitals: boolean("share_vitals").notNull().default(true),
  shareMedicines: boolean("share_medicines").notNull().default(true),
  shareCareNotes: boolean("share_care_notes").notNull().default(true),
  shareMood: boolean("share_mood").notNull().default(false),
  sharePhotos: boolean("share_photos").notNull().default(true),
  updatedAt: timestamp("updated_at", { withTimezone: true }).notNull().defaultNow(),
});

export const medications = pgTable(
  "medications",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    parentId: bigint("parent_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    name: text("name").notNull(),
    dose: text("dose").notNull(),
    slots: text("slots").array().notNull().default([]),
    slotTimes: jsonb("slot_times")
      .$type<Record<string, string>>()
      .notNull()
      .default({ morning: "08:00", afternoon: "13:30", night: "21:00" }),
    withFood: boolean("with_food").notNull().default(false),
    notes: text("notes"),
    prescriptionImageUrl: text("prescription_image_url"),
    isActive: boolean("is_active").notNull().default(true),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp("updated_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index("medications_parent_id_active_idx").on(t.parentId, t.isActive)]
);

export const doseLogs = pgTable(
  "dose_logs",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    medicationId: bigint("medication_id", { mode: "number" })
      .notNull()
      .references(() => medications.id, { onDelete: "cascade" }),
    parentId: bigint("parent_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    doseDate: date("dose_date").notNull().defaultNow(),
    slot: text("slot").notNull(),
    taken: boolean("taken").notNull().default(true),
    takenAt: timestamp("taken_at", { withTimezone: true }).defaultNow(),
    loggedByUserId: bigint("logged_by_user_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
  },
  (t) => [
    unique().on(t.medicationId, t.doseDate, t.slot),
    index("dose_logs_parent_date_idx").on(t.parentId, t.doseDate),
    index("dose_logs_logged_by_idx").on(t.loggedByUserId),
  ]
);

export const vitals = pgTable(
  "vitals",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    parentId: bigint("parent_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    recordedByUserId: bigint("recorded_by_user_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
    systolic: smallint("systolic"),
    diastolic: smallint("diastolic"),
    heartRate: smallint("heart_rate"),
    glucoseMgDl: smallint("glucose_mg_dl"),
    weightKg: numeric("weight_kg", { precision: 5, scale: 2 }),
    recordedAt: timestamp("recorded_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    index("vitals_parent_recorded_idx").on(t.parentId, t.recordedAt),
    index("vitals_recorded_by_idx").on(t.recordedByUserId),
  ]
);

export const labReports = pgTable(
  "lab_reports",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    parentId: bigint("parent_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    name: text("name").notNull(),
    kind: text("kind").notNull(),
    cadence: text("cadence"),
    status: text("status").notNull(),
    summary: text("summary").notNull(),
    reportUrl: text("report_url"),
    reportedOn: date("reported_on"),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index("lab_reports_parent_id_idx").on(t.parentId, t.reportedOn)]
);

export const careNotes = pgTable(
  "care_notes",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    circleId: bigint("circle_id", { mode: "number" })
      .notNull()
      .references(() => careCircles.id, { onDelete: "cascade" }),
    parentId: bigint("parent_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    authorId: bigint("author_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
    authorName: text("author_name").notNull(),
    authorRole: text("author_role").notNull(),
    title: text("title").notNull(),
    body: text("body").notNull(),
    mood: text("mood"),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    index("care_notes_circle_created_idx").on(t.circleId, t.createdAt),
    index("care_notes_parent_id_idx").on(t.parentId),
    index("care_notes_author_id_idx").on(t.authorId),
  ]
);

export const careVisits = pgTable(
  "care_visits",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    circleId: bigint("circle_id", { mode: "number" })
      .notNull()
      .references(() => careCircles.id, { onDelete: "cascade" }),
    parentId: bigint("parent_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    assignedStaffId: bigint("assigned_staff_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
    serviceName: text("service_name").notNull(),
    category: text("category").notNull(),
    kind: text("kind").notNull(),
    providerLabel: text("provider_label").notNull(),
    scheduledAt: timestamp("scheduled_at", { withTimezone: true }).notNull(),
    status: text("status").notNull().default("scheduled"),
    includedInPlan: boolean("included_in_plan").notNull().default(true),
    priceUsd: numeric("price_usd", { precision: 10, scale: 2 }).notNull().default("0"),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    index("care_visits_circle_status_sched_idx").on(t.circleId, t.status, t.scheduledAt),
    index("care_visits_parent_id_idx").on(t.parentId),
    index("care_visits_staff_id_idx").on(t.assignedStaffId),
  ]
);

export const dailyHabits = pgTable(
  "daily_habits",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    parentId: bigint("parent_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    habitDate: date("habit_date").notNull().defaultNow(),
    water: boolean("water").notNull().default(false),
    walk: boolean("walk").notNull().default(false),
    stretch: boolean("stretch").notNull().default(false),
    celebrated: boolean("celebrated").notNull().default(false),
    updatedAt: timestamp("updated_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    unique().on(t.parentId, t.habitDate),
    index("daily_habits_parent_date_idx").on(t.parentId, t.habitDate),
  ]
);

export const feedPosts = pgTable(
  "feed_posts",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    circleId: bigint("circle_id", { mode: "number" })
      .notNull()
      .references(() => careCircles.id, { onDelete: "cascade" }),
    authorId: bigint("author_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
    authorName: text("author_name").notNull(),
    relationLabel: text("relation_label").notNull(),
    caption: text("caption").notNull(),
    photoUrl: text("photo_url"),
    photoAlt: text("photo_alt"),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    index("feed_posts_circle_created_idx").on(t.circleId, t.createdAt),
    index("feed_posts_author_id_idx").on(t.authorId),
  ]
);

export const feedHearts = pgTable(
  "feed_hearts",
  {
    postId: bigint("post_id", { mode: "number" })
      .notNull()
      .references(() => feedPosts.id, { onDelete: "cascade" }),
    userId: bigint("user_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    primaryKey({ columns: [t.postId, t.userId] }),
    index("feed_hearts_user_id_idx").on(t.userId),
  ]
);

export const sosEvents = pgTable(
  "sos_events",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    circleId: bigint("circle_id", { mode: "number" })
      .notNull()
      .references(() => careCircles.id, { onDelete: "cascade" }),
    parentId: bigint("parent_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    triggeredByUserId: bigint("triggered_by_user_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
    responderUserId: bigint("responder_user_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
    status: text("status").notNull().default("dispatched"),
    note: text("note"),
    startedAt: timestamp("started_at", { withTimezone: true }).notNull().defaultNow(),
    resolvedAt: timestamp("resolved_at", { withTimezone: true }),
  },
  (t) => [
    index("sos_events_circle_status_idx").on(t.circleId, t.status, t.startedAt),
    index("sos_events_parent_id_idx").on(t.parentId),
    index("sos_events_triggered_by_idx").on(t.triggeredByUserId),
    index("sos_events_responder_id_idx").on(t.responderUserId),
  ]
);

export const messages = pgTable(
  "messages",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    circleId: bigint("circle_id", { mode: "number" })
      .notNull()
      .references(() => careCircles.id, { onDelete: "cascade" }),
    senderId: bigint("sender_id", { mode: "number" }).references(() => users.id, {
      onDelete: "set null",
    }),
    senderName: text("sender_name").notNull(),
    body: text("body").notNull(),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    index("messages_circle_created_idx").on(t.circleId, t.createdAt),
    index("messages_sender_id_idx").on(t.senderId),
  ]
);

export const authChallenges = pgTable(
  "auth_challenges",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    identifier: text("identifier").notNull(),
    channel: text("channel").notNull(),
    codeHash: text("code_hash").notNull(),
    attempts: smallint("attempts").notNull().default(0),
    expiresAt: timestamp("expires_at", { withTimezone: true }).notNull(),
    consumedAt: timestamp("consumed_at", { withTimezone: true }),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index("auth_challenges_identifier_created_idx").on(t.identifier, t.createdAt)]
);

export const authSessions = pgTable(
  "auth_sessions",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    userId: bigint("user_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    tokenHash: text("token_hash").notNull().unique(),
    deviceLabel: text("device_label"),
    expiresAt: timestamp("expires_at", { withTimezone: true }).notNull(),
    revokedAt: timestamp("revoked_at", { withTimezone: true }),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
    lastSeenAt: timestamp("last_seen_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    index("auth_sessions_user_id_idx").on(t.userId),
    index("auth_sessions_token_hash_idx").on(t.tokenHash),
  ]
);

export const parentInvites = pgTable(
  "parent_invites",
  {
    id: bigint({ mode: "number" }).generatedAlwaysAsIdentity().primaryKey(),
    circleId: bigint("circle_id", { mode: "number" })
      .notNull()
      .references(() => careCircles.id, { onDelete: "cascade" }),
    createdByUserId: bigint("created_by_user_id", { mode: "number" })
      .notNull()
      .references(() => users.id, { onDelete: "cascade" }),
    inviteCode: text("invite_code").notNull().unique(),
    parentNameHint: text("parent_name_hint"),
    parentCityHint: text("parent_city_hint"),
    expiresAt: timestamp("expires_at", { withTimezone: true }).notNull(),
    acceptedAt: timestamp("accepted_at", { withTimezone: true }),
    acceptedByUserId: bigint("accepted_by_user_id", { mode: "number" }).references(
      () => users.id,
      { onDelete: "set null" }
    ),
    createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    index("parent_invites_circle_id_idx").on(t.circleId),
    index("parent_invites_created_by_idx").on(t.createdByUserId),
    index("parent_invites_accepted_by_idx").on(t.acceptedByUserId),
  ]
);
