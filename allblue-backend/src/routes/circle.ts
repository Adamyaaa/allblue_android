import { Hono } from "hono";
import { and, asc, desc, eq, inArray, ne, sql } from "drizzle-orm";
import {
  careCircles,
  careNotes,
  careVisits,
  circleMembers,
  dailyHabits,
  doseLogs,
  feedHearts,
  feedPosts,
  getDb,
  labReports,
  medications,
  messages,
  parentConsents,
  parentProfiles,
  sosEvents,
  users,
  vitals,
} from "../db/index.js";
import { type AuthContext, type AuthEnv, requireAuth } from "../middleware/auth.js";

const VALID_SLOTS = new Set(["morning", "afternoon", "night"]);
const VALID_HABITS = new Set(["water", "walk", "stretch"]);
const SOS_ORDER = ["dispatched", "en_route", "on_scene", "resolved"] as const;

function istTodayDate(): string {
  const istMs = Date.now() + 5.5 * 60 * 60 * 1000;
  return new Date(istMs).toISOString().slice(0, 10);
}

async function loadCircleForUser(db: ReturnType<typeof getDb>, auth: AuthContext) {
  const [circle] = await db
    .select()
    .from(careCircles)
    .where(eq(careCircles.id, auth.circleId))
    .limit(1);

  if (!circle) {
    throw new Error("Care circle not found.");
  }

  const members = await db
    .select({
      userId: users.id,
      fullName: users.fullName,
      role: users.role,
      phone: users.phone,
      city: users.city,
      preferredLang: users.preferredLang,
      relationLabel: circleMembers.relationLabel,
    })
    .from(circleMembers)
    .innerJoin(users, eq(circleMembers.userId, users.id))
    .where(eq(circleMembers.circleId, circle.id))
    .orderBy(asc(circleMembers.id));

  const parent =
    (auth.role === "parent" ? members.find((m) => m.userId === auth.userId) : null) ??
    members.filter((m) => m.role === "parent").at(-1);
  const family =
    (auth.role === "family" ? members.find((m) => m.userId === auth.userId) : null) ??
    members.find((m) => m.role === "family");
  const fhm =
    members.find((m) => m.role === "fhm") ?? members.find((m) => m.userId === circle.primaryFhmId);

  return { circle, parent, family, fhm, members };
}

export function createCircleRouter() {
  const app = new Hono<AuthEnv>();

  app.use("*", requireAuth);

  app.get("/circle", async (c) => {
    const auth = c.get("auth");
    const db = getDb();
    const ctx = await loadCircleForUser(db, auth);
    const today = istTodayDate();
    const parentId = ctx.parent?.userId ?? auth.userId;

    const [
      [parentProfile],
      [consentRow],
      meds,
      todayLogs,
      vitalRows,
      reportRows,
      noteRows,
      visitRows,
      [habitRow],
      postRows,
      activeSosRows,
      messageRows,
    ] = await Promise.all([
      db.select().from(parentProfiles).where(eq(parentProfiles.userId, parentId)).limit(1),
      db.select().from(parentConsents).where(eq(parentConsents.parentId, parentId)).limit(1),
      db
        .select()
        .from(medications)
        .where(and(eq(medications.parentId, parentId), eq(medications.isActive, true)))
        .orderBy(asc(medications.id)),
      db
        .select()
        .from(doseLogs)
        .where(and(eq(doseLogs.parentId, parentId), eq(doseLogs.doseDate, today), eq(doseLogs.taken, true))),
      db
        .select()
        .from(vitals)
        .where(eq(vitals.parentId, parentId))
        .orderBy(desc(vitals.recordedAt))
        .limit(10),
      db.select().from(labReports).where(eq(labReports.parentId, parentId)).orderBy(asc(labReports.id)),
      db
        .select()
        .from(careNotes)
        .where(eq(careNotes.circleId, ctx.circle.id))
        .orderBy(desc(careNotes.createdAt))
        .limit(20),
      db
        .select()
        .from(careVisits)
        .where(eq(careVisits.circleId, ctx.circle.id))
        .orderBy(asc(careVisits.scheduledAt)),
      db
        .select()
        .from(dailyHabits)
        .where(and(eq(dailyHabits.parentId, parentId), eq(dailyHabits.habitDate, today)))
        .limit(1),
      db
        .select()
        .from(feedPosts)
        .where(eq(feedPosts.circleId, ctx.circle.id))
        .orderBy(desc(feedPosts.createdAt))
        .limit(25),
      db
        .select()
        .from(sosEvents)
        .where(and(eq(sosEvents.circleId, ctx.circle.id), ne(sosEvents.status, "cancelled")))
        .orderBy(desc(sosEvents.startedAt))
        .limit(1),
      db
        .select()
        .from(messages)
        .where(eq(messages.circleId, ctx.circle.id))
        .orderBy(asc(messages.createdAt))
        .limit(50),
    ]);

    const consent = {
      vitals: consentRow?.shareVitals ?? true,
      medicines: consentRow?.shareMedicines ?? true,
      careNotes: consentRow?.shareCareNotes ?? true,
      mood: consentRow?.shareMood ?? false,
      photos: consentRow?.sharePhotos ?? true,
    };

    // Enforce DPDP sharing consent server-side when viewed by family abroad
    const isParent = auth.role === "parent";
    const visibleMeds = isParent || consent.medicines ? meds : [];
    const visibleLogs = isParent || consent.medicines ? todayLogs : [];
    const visibleVitals = isParent || consent.vitals ? [...vitalRows].reverse() : [];
    const visibleReports = isParent || consent.vitals ? reportRows : [];
    const visibleNotes = isParent || consent.careNotes ? noteRows : [];
    const visiblePosts = isParent || consent.photos ? postRows : [];

    const postIds = visiblePosts.map((p) => p.id);
    const heartRows =
      postIds.length > 0
        ? await db
            .select({
              postId: feedHearts.postId,
              fullName: users.fullName,
            })
            .from(feedHearts)
            .innerJoin(users, eq(feedHearts.userId, users.id))
            .where(inArray(feedHearts.postId, postIds))
        : [];

    const heartsByPost = new Map<number, string[]>();
    for (const h of heartRows) {
      const firstName = h.fullName.split(" ")[0] || h.fullName;
      const list = heartsByPost.get(h.postId) ?? [];
      list.push(firstName);
      heartsByPost.set(h.postId, list);
    }

    const activeSos = activeSosRows[0];
    const resolvedRef = activeSos?.resolvedAt ?? activeSos?.startedAt;
    const sosStatus =
      activeSos &&
      (activeSos.status !== "resolved" ||
        (resolvedRef && Date.now() - resolvedRef.getTime() < 5 * 60 * 1000))
        ? activeSos.status
        : "idle";

    return c.json({
      circle: {
        id: ctx.circle.id,
        title: ctx.circle.title,
        planTier: ctx.circle.planTier,
        city: ctx.circle.city,
        parentJoined: Boolean(ctx.parent),
        fhm: ctx.fhm
          ? {
              id: ctx.fhm.userId,
              name: ctx.fhm.fullName,
              phone: ctx.fhm.phone ?? null,
              role: "Paramedic · Family Health Manager",
            }
          : null,
      },
      family: {
        id: ctx.family?.userId ?? auth.userId,
        name: ctx.family?.fullName ?? auth.fullName,
        city: ctx.family?.city ?? "",
      },
      parent: {
        id: parentId,
        name: ctx.parent?.fullName ?? ctx.circle.parentNameHint ?? "Your Parent",
        age: parentProfile?.age ?? 70,
        city: parentProfile?.addressLine ?? ctx.parent?.city ?? ctx.circle.city,
        conditions: parentProfile?.conditions ?? [],
      },
      consent,
      medications: visibleMeds.map((m) => ({
        id: m.id,
        name: m.name,
        dose: m.dose,
        slots: m.slots,
        slotTimes: m.slotTimes,
        withFood: m.withFood,
        notes: m.notes ?? "",
      })),
      takenDoseKeys: visibleLogs.map((l) => `${l.medicationId}:${l.slot.toUpperCase()}`),
      vitals: visibleVitals.map((v) => ({
        id: v.id,
        systolic: v.systolic ?? 120,
        diastolic: v.diastolic ?? 80,
        heartRate: v.heartRate ?? 72,
        glucoseMgDl: v.glucoseMgDl ?? 100,
        weightKg: Number(v.weightKg ?? "60.0"),
        recordedAt: v.recordedAt.toISOString(),
      })),
      reports: visibleReports.map((r) => ({
        id: r.id,
        name: r.name,
        status: r.status,
        summary: r.summary,
        reportedOn: r.reportedOn,
      })),
      notes: visibleNotes.map((n) => ({
        id: n.id,
        author: n.authorName,
        role: n.authorRole,
        title: n.title,
        body: n.body,
        createdAt: n.createdAt.toISOString(),
      })),
      visits: visitRows.map((v) => ({
        id: v.id,
        service: v.serviceName,
        category: v.category,
        provider: v.providerLabel,
        scheduledAt: v.scheduledAt.toISOString(),
        status: v.status,
        includedInPlan: v.includedInPlan,
      })),
      habits: {
        water: habitRow?.water ?? false,
        walk: habitRow?.walk ?? false,
        stretch: habitRow?.stretch ?? false,
        celebrated: habitRow?.celebrated ?? false,
      },
      feedPosts: visiblePosts.map((p) => ({
        id: p.id,
        author: p.authorName,
        relation: p.relationLabel,
        caption: p.caption,
        photoAlt: p.photoAlt ?? p.caption,
        createdAt: p.createdAt.toISOString(),
        hearts: heartsByPost.get(p.id) ?? [],
      })),
      emergencyStatus: sosStatus,
      messages: messageRows.map((m) => ({
        id: m.id,
        senderName: m.senderName,
        body: m.body,
        createdAt: m.createdAt.toISOString(),
      })),
    });
  });

  app.post("/meds/toggle", async (c) => {
    const auth = c.get("auth");
    const body = await c.req
      .json<{ medicationId?: number; slot?: string; taken?: boolean }>()
      .catch(() => null);
    if (!body) {
      return c.json({ error: "Invalid request body" }, 400);
    }

    const slot = body.slot?.toLowerCase() ?? "";
    if (!body.medicationId || !VALID_SLOTS.has(slot)) {
      return c.json({ error: "Invalid medicationId or slot" }, 400);
    }

    const db = getDb();
    const ctx = await loadCircleForUser(db, auth);
    const parentId = ctx.parent?.userId ?? auth.userId;
    const today = istTodayDate();

    const [med] = await db
      .select()
      .from(medications)
      .where(and(eq(medications.id, body.medicationId), eq(medications.parentId, parentId)))
      .limit(1);

    if (!med) {
      return c.json({ error: "Medication not found in your care circle" }, 404);
    }

    const [existing] = await db
      .select()
      .from(doseLogs)
      .where(
        and(
          eq(doseLogs.medicationId, body.medicationId),
          eq(doseLogs.doseDate, today),
          eq(doseLogs.slot, slot)
        )
      )
      .limit(1);

    const nextTaken = body.taken ?? !(existing?.taken ?? false);

    await db
      .insert(doseLogs)
      .values({
        medicationId: body.medicationId,
        parentId,
        doseDate: today,
        slot,
        taken: nextTaken,
        takenAt: nextTaken ? new Date() : null,
        loggedByUserId: auth.userId,
      })
      .onConflictDoUpdate({
        target: [doseLogs.medicationId, doseLogs.doseDate, doseLogs.slot],
        set: {
          taken: nextTaken,
          takenAt: nextTaken ? new Date() : null,
          loggedByUserId: auth.userId,
        },
      });

    return c.json({ ok: true, medicationId: body.medicationId, slot, taken: nextTaken });
  });

  app.post("/habits/toggle", async (c) => {
    const auth = c.get("auth");
    const body = await c.req.json<{ habit?: string }>().catch(() => null);
    if (!body) {
      return c.json({ error: "Invalid request body" }, 400);
    }
    const habit = body.habit?.toLowerCase();
    if (!habit || !VALID_HABITS.has(habit)) {
      return c.json({ error: "Invalid habit (expected water, walk, or stretch)" }, 400);
    }

    const db = getDb();
    const ctx = await loadCircleForUser(db, auth);
    const parentId = ctx.parent?.userId ?? auth.userId;
    const today = istTodayDate();

    const [existing] = await db
      .select()
      .from(dailyHabits)
      .where(and(eq(dailyHabits.parentId, parentId), eq(dailyHabits.habitDate, today)))
      .limit(1);

    const current = {
      water: existing?.water ?? false,
      walk: existing?.walk ?? false,
      stretch: existing?.stretch ?? false,
      celebrated: existing?.celebrated ?? false,
    };

    const next = {
      water: habit === "water" ? !current.water : current.water,
      walk: habit === "walk" ? !current.walk : current.walk,
      stretch: habit === "stretch" ? !current.stretch : current.stretch,
      celebrated: current.celebrated,
    };

    const shouldCelebrate = next.water && next.walk && next.stretch && !next.celebrated;
    if (shouldCelebrate) next.celebrated = true;

    await db
      .insert(dailyHabits)
      .values({
        parentId,
        habitDate: today,
        water: next.water,
        walk: next.walk,
        stretch: next.stretch,
        celebrated: next.celebrated,
      })
      .onConflictDoUpdate({
        target: [dailyHabits.parentId, dailyHabits.habitDate],
        set: {
          water: next.water,
          walk: next.walk,
          stretch: next.stretch,
          celebrated: next.celebrated,
          updatedAt: new Date(),
        },
      });

    let bloomPost = null;
    if (shouldCelebrate) {
      const firstName = ctx.parent?.fullName.split(" ")[0] || "Parent";
      const [inserted] = await db
        .insert(feedPosts)
        .values({
          circleId: ctx.circle.id,
          authorId: parentId,
          authorName: firstName,
          relationLabel: "Bloom",
          caption: "Water, a walk, and a stretch. That's a full blue hour.",
          photoAlt: "Quiet blue hour practice at home",
        })
        .returning();
      bloomPost = inserted;
    }

    return c.json({ ok: true, habits: next, bloomPost });
  });

  app.post("/consent", async (c) => {
    const auth = c.get("auth");
    if (auth.role !== "parent") {
      return c.json({ error: "Only the parent account can change sharing consent." }, 403);
    }

    const body = await c.req.json<{ field?: string; value?: boolean }>().catch(() => null);
    if (!body?.field) {
      return c.json({ error: "Invalid request body" }, 400);
    }
    const db = getDb();

    const [existing] = await db
      .select()
      .from(parentConsents)
      .where(eq(parentConsents.parentId, auth.userId))
      .limit(1);

    const current = {
      shareVitals: existing?.shareVitals ?? true,
      shareMedicines: existing?.shareMedicines ?? true,
      shareCareNotes: existing?.shareCareNotes ?? true,
      shareMood: existing?.shareMood ?? false,
      sharePhotos: existing?.sharePhotos ?? true,
    };

    switch (body.field) {
      case "vitals":
        current.shareVitals = body.value ?? !current.shareVitals;
        break;
      case "medicines":
        current.shareMedicines = body.value ?? !current.shareMedicines;
        break;
      case "careNotes":
        current.shareCareNotes = body.value ?? !current.shareCareNotes;
        break;
      case "mood":
        current.shareMood = body.value ?? !current.shareMood;
        break;
      case "photos":
        current.sharePhotos = body.value ?? !current.sharePhotos;
        break;
      default:
        return c.json({ error: "Unknown consent field" }, 400);
    }

    await db
      .insert(parentConsents)
      .values({
        parentId: auth.userId,
        ...current,
      })
      .onConflictDoUpdate({
        target: parentConsents.parentId,
        set: {
          ...current,
          updatedAt: new Date(),
        },
      });

    return c.json({
      ok: true,
      consent: {
        vitals: current.shareVitals,
        medicines: current.shareMedicines,
        careNotes: current.shareCareNotes,
        mood: current.shareMood,
        photos: current.sharePhotos,
      },
    });
  });

  app.post("/visits", async (c) => {
    const auth = c.get("auth");
    const body = await c.req
      .json<{
        serviceName?: string;
        category?: string;
        kind?: string;
        providerLabel?: string;
        priceUsd?: number;
        scheduledAt?: string;
      }>()
      .catch(() => null);

    const serviceName = body?.serviceName?.trim() || "";
    const providerLabel = body?.providerLabel?.trim() || "";
    if (!serviceName || !providerLabel) {
      return c.json({ error: "serviceName and providerLabel are required" }, 400);
    }

    const rawPrice = body?.priceUsd ?? 0;
    if (typeof rawPrice !== "number" || !Number.isFinite(rawPrice) || rawPrice < 0) {
      return c.json({ error: "priceUsd must be a non-negative number" }, 400);
    }

    const tomorrow = new Date(Date.now() + 24 * 60 * 60 * 1000);
    const scheduledDate = body?.scheduledAt ? new Date(body.scheduledAt) : tomorrow;
    if (Number.isNaN(scheduledDate.getTime())) {
      return c.json({ error: "Invalid scheduledAt timestamp" }, 400);
    }

    const db = getDb();
    const ctx = await loadCircleForUser(db, auth);
    const parentId = ctx.parent?.userId ?? auth.userId;

    const [created] = await db
      .insert(careVisits)
      .values({
        circleId: ctx.circle.id,
        parentId,
        serviceName,
        category: body?.category ?? "Extra",
        kind: body?.kind ?? "extra",
        providerLabel,
        scheduledAt: scheduledDate,
        status: "scheduled",
        includedInPlan: false,
        priceUsd: String(rawPrice),
      })
      .returning();

    return c.json(
      {
        ok: true,
        visit: {
          id: created.id,
          service: created.serviceName,
          category: created.category,
          provider: created.providerLabel,
          scheduledAt: created.scheduledAt.toISOString(),
          status: created.status,
          includedInPlan: created.includedInPlan,
        },
      },
      201
    );
  });

  app.post("/feed/:postId/heart", async (c) => {
    const auth = c.get("auth");
    const postId = Number(c.req.param("postId"));
    if (!Number.isFinite(postId) || postId <= 0) {
      return c.json({ error: "Invalid postId" }, 400);
    }

    const db = getDb();
    const [post] = await db
      .select()
      .from(feedPosts)
      .where(and(eq(feedPosts.id, postId), eq(feedPosts.circleId, auth.circleId)))
      .limit(1);

    if (!post) {
      return c.json({ error: "Post not found in your care circle" }, 404);
    }

    const [existing] = await db
      .select()
      .from(feedHearts)
      .where(and(eq(feedHearts.postId, postId), eq(feedHearts.userId, auth.userId)))
      .limit(1);

    if (existing) {
      await db
        .delete(feedHearts)
        .where(and(eq(feedHearts.postId, postId), eq(feedHearts.userId, auth.userId)));
      return c.json({ ok: true, hearted: false });
    } else {
      await db.insert(feedHearts).values({ postId, userId: auth.userId }).onConflictDoNothing();
      return c.json({ ok: true, hearted: true });
    }
  });

  app.post("/sos", async (c) => {
    const auth = c.get("auth");
    const body = await c.req.json<{ action?: string }>().catch(() => null);
    const action = body?.action;
    if (action !== "start" && action !== "advance" && action !== "clear") {
      return c.json({ error: "Invalid action" }, 400);
    }
    const db = getDb();
    const ctx = await loadCircleForUser(db, auth);
    const parentId = ctx.parent?.userId ?? auth.userId;

    const [latest] = await db
      .select()
      .from(sosEvents)
      .where(and(eq(sosEvents.circleId, ctx.circle.id), ne(sosEvents.status, "cancelled")))
      .orderBy(desc(sosEvents.startedAt))
      .limit(1);

    if (action === "start") {
      if (latest && latest.status !== "resolved") {
        return c.json({ ok: true, status: latest.status });
      }
      const fhmFirst = ctx.fhm?.fullName.split(" ")[0] || "Care Team";
      const familyFirst = ctx.family?.fullName.split(" ")[0] || "your family";
      const deskCity = ctx.parent?.city || ctx.circle.city || "Care";
      const [created] = await db
        .insert(sosEvents)
        .values({
          circleId: ctx.circle.id,
          parentId,
          triggeredByUserId: auth.userId,
          responderUserId: ctx.fhm?.userId ?? null,
          status: "dispatched",
          note: `Alert sent to ${fhmFirst}, the ${deskCity} desk, and ${familyFirst}.`,
        })
        .returning();
      return c.json({ ok: true, status: created.status });
    }

    if (action === "advance") {
      if (!latest || latest.status === "resolved") {
        return c.json({ ok: true, status: latest?.status ?? "idle" });
      }
      const idx = SOS_ORDER.indexOf(latest.status as (typeof SOS_ORDER)[number]);
      const nextStatus = SOS_ORDER[Math.min(idx + 1, SOS_ORDER.length - 1)];
      await db
        .update(sosEvents)
        .set({
          status: nextStatus,
          resolvedAt: nextStatus === "resolved" ? new Date() : null,
        })
        .where(eq(sosEvents.id, latest.id));
      return c.json({ ok: true, status: nextStatus });
    }

    if (action === "clear") {
      if (latest && latest.status !== "resolved") {
        await db
          .update(sosEvents)
          .set({ status: "cancelled", resolvedAt: new Date() })
          .where(eq(sosEvents.id, latest.id));
      } else if (latest && latest.status === "resolved") {
        await db
          .update(sosEvents)
          .set({ status: "cancelled" })
          .where(eq(sosEvents.id, latest.id));
      }
      return c.json({ ok: true, status: "idle" });
    }

    return c.json({ error: "Invalid action" }, 400);
  });

  app.post("/messages", async (c) => {
    const auth = c.get("auth");
    const body = await c.req.json<{ body?: string }>().catch(() => null);
    const trimmed = body?.body?.trim();
    if (!trimmed) {
      return c.json({ error: "Message body cannot be empty" }, 400);
    }

    const db = getDb();
    const [created] = await db
      .insert(messages)
      .values({
        circleId: auth.circleId,
        senderId: auth.userId,
        senderName: auth.fullName,
        body: trimmed,
      })
      .returning();

    return c.json(
      {
        ok: true,
        message: {
          id: created.id,
          senderName: created.senderName,
          body: created.body,
          createdAt: created.createdAt.toISOString(),
        },
      },
      201
    );
  });

  app.get("/health-db", async (c) => {
    const db = getDb();
    await db.execute(sql`select 1`);
    return c.json({ ok: true });
  });

  return app;
}
