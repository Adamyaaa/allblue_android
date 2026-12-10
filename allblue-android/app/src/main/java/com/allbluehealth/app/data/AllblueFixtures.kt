package com.allbluehealth.app.data

import androidx.annotation.DrawableRes
import com.allbluehealth.app.R
import com.allbluehealth.app.model.BookableService
import com.allbluehealth.app.model.CareNote
import com.allbluehealth.app.model.CareVisit
import com.allbluehealth.app.model.FeedPost
import com.allbluehealth.app.model.LabReport
import com.allbluehealth.app.model.MedSlot
import com.allbluehealth.app.model.Medication
import com.allbluehealth.app.model.PlanCadence
import com.allbluehealth.app.model.ReportStatus
import com.allbluehealth.app.model.VisitStatus
import com.allbluehealth.app.model.VitalReading

object AllblueFixtures {
    const val PRIVACY_URL = "https://allbluehealth.com/#site/privacy"
    const val TERMS_URL = "https://allbluehealth.com/#site/terms"

    const val FAMILY_USER_NAME = "Priya Mehta"
    const val FAMILY_USER_CITY = "Singapore"
    val FAMILY_PHOTO = R.drawable.avatar_priya

    const val PARENT_NAME = "Kamala Mehta"
    const val PARENT_AGE = 74
    const val PARENT_CITY = "Banjara Hills, Hyderabad"
    val PARENT_PHOTO = R.drawable.avatar_kamala
    val PARENT_CONDITIONS = listOf("Hypertension", "Early osteoarthritis", "Mild cataract")

    const val FHM_NAME = "Ananya Reddy"
    const val FHM_ROLE = "Paramedic · Family Health Manager"
    const val FHM_PHONE = "+91 98765 44120"
    val FHM_PHOTO = R.drawable.avatar_ananya

    @DrawableRes
    fun avatarForPerson(name: String): Int? = when {
        name.contains("Kamala", ignoreCase = true) -> R.drawable.avatar_kamala
        name.contains("Priya", ignoreCase = true) -> R.drawable.avatar_priya
        name.contains("Ananya", ignoreCase = true) -> R.drawable.avatar_ananya
        name.contains("Meera", ignoreCase = true) -> R.drawable.avatar_meera
        name.contains("Leela", ignoreCase = true) -> R.drawable.avatar_leela
        else -> null
    }

    fun initialsFor(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "AB"
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }

    @DrawableRes
    fun photoForFeedPost(author: String, relation: String, caption: String): Int = when {
        relation.equals("Bloom", ignoreCase = true) || author.contains("Meera", ignoreCase = true) -> R.drawable.feed_yoga_home
        author.contains("Priya", ignoreCase = true) || caption.contains("pickle", ignoreCase = true) -> R.drawable.feed_bonding_kitchen
        author.contains("Ananya", ignoreCase = true) -> R.drawable.feed_fhm_visit
        else -> R.drawable.feed_morning_balcony
    }

    val medications = listOf(
        Medication(
            id = "telmi",
            dbId = 1L,
            name = "Telmisartan",
            dose = "40 mg",
            slots = listOf(MedSlot.MORNING),
            withFood = false,
            notes = "Blood pressure. Take with water before breakfast."
        ),
        Medication(
            id = "drops",
            dbId = 2L,
            name = "Refresh Tears",
            dose = "1 drop each eye",
            slots = listOf(MedSlot.MORNING, MedSlot.NIGHT),
            withFood = false,
            notes = "Cataract comfort. Do not touch the dropper to the eye."
        ),
        Medication(
            id = "cal",
            dbId = 3L,
            name = "Calcium + D3",
            dose = "500 mg",
            slots = listOf(MedSlot.AFTERNOON),
            withFood = true,
            notes = "With lunch. Knee comfort."
        ),
        Medication(
            id = "atorva",
            dbId = 4L,
            name = "Atorvastatin",
            dose = "10 mg",
            slots = listOf(MedSlot.NIGHT),
            withFood = false,
            notes = "Cholesterol. After dinner."
        )
    )

    val vitals = listOf(
        VitalReading("6 days ago", 129, 83, 70, 104, 61.4),
        VitalReading("4 days ago", 138, 88, 76, 124, 61.4),
        VitalReading("2 days ago", 134, 86, 74, 118, 61.5),
        VitalReading("Today", 131, 84, 72, 108, 61.4)
    )

    val reports = listOf(
        LabReport("lipid", "Lipid profile", "12 Sep 2026", ReportStatus.WATCH, "LDL 132 mg/dL — slightly high. Statin continued."),
        LabReport("cbc", "Complete blood count", "12 Sep 2026", ReportStatus.NORMAL, "Haemoglobin 12.4 g/dL. In range."),
        LabReport("kft", "Kidney function", "12 Sep 2026", ReportStatus.NORMAL, "Creatinine 0.9 mg/dL · eGFR 72 — stable."),
        LabReport("vitd", "Vitamin D", "Due this month", ReportStatus.DUE, "Scheduled with next home blood collection."),
        LabReport("eye", "Ophthalmology review", "3 Aug 2026", ReportStatus.WATCH, "Immature cataract, right eye. Review in 6 months.")
    )

    val notes = listOf(
        CareNote(
            id = "n1",
            dateLabel = "Today · 9:45 am IST",
            author = "Ananya Reddy",
            role = "FHM",
            authorPhotoRes = R.drawable.avatar_ananya,
            title = "Morning check-in",
            body = "Kamala slept 6.5 hours. Walked to the park for 18 minutes and came back talking about the hibiscus. Right knee on the stairs — ice this evening."
        ),
        CareNote(
            id = "n2",
            dateLabel = "3 days ago",
            author = "Meera Iyer",
            role = "Yoga",
            authorPhotoRes = R.drawable.avatar_meera,
            title = "Seated practice",
            body = "Twenty-five gentle minutes: breath, a side stretch, and chair balance. She laughed at the wobble and asked to do it again in 45 days."
        ),
        CareNote(
            id = "n3",
            dateLabel = "20 days ago",
            author = "Dr. Leela Rao",
            role = "Life coach",
            authorPhotoRes = R.drawable.avatar_leela,
            title = "Quarterly hour",
            body = "We talked about the quiet afternoons. She wants one outing a week that isn't a clinic. Gita circle is now on the Wednesday plan."
        )
    )

    val initialVisits = listOf(
        CareVisit(
            id = "b-eye",
            dbId = 1L,
            service = "Ophthalmologist — specialty visit",
            category = "Specialty",
            dateLabel = "In 4 days",
            time = "16:30",
            provider = "Dr. S. Rao · Ananya accompanies",
            providerPhotoRes = R.drawable.avatar_ananya,
            status = VisitStatus.SCHEDULED,
            includedInPlan = true
        ),
        CareVisit(
            id = "b-yoga",
            dbId = 2L,
            service = "Yoga at home",
            category = "Yoga",
            dateLabel = "In 12 days",
            time = "09:30",
            provider = "Meera Iyer",
            providerPhotoRes = R.drawable.avatar_meera,
            status = VisitStatus.SCHEDULED,
            includedInPlan = true
        ),
        CareVisit(
            id = "b-bond",
            dbId = 3L,
            service = "Family bonding — mango pickle hour",
            category = "Bonding",
            dateLabel = "In 21 days",
            time = "18:30",
            provider = "Ananya hosts · Priya joins from Singapore",
            providerPhotoRes = R.drawable.avatar_ananya,
            status = VisitStatus.SCHEDULED,
            includedInPlan = true
        ),
        CareVisit(
            id = "b-life",
            dbId = 4L,
            service = "Life coach visit",
            category = "Life coach",
            dateLabel = "In 38 days",
            time = "11:00",
            provider = "Dr. Leela Rao",
            providerPhotoRes = R.drawable.avatar_leela,
            status = VisitStatus.SCHEDULED,
            includedInPlan = true
        ),
        CareVisit(
            id = "b-physio",
            dbId = 5L,
            service = "Physiotherapy at home",
            category = "Extra",
            dateLabel = "6 days ago",
            time = "17:00",
            provider = "Kiran P., PT",
            status = VisitStatus.COMPLETED,
            includedInPlan = false
        ),
        CareVisit(
            id = "b-fhm",
            dbId = 6L,
            service = "Paramedic home visit",
            category = "FHM",
            dateLabel = "10 days ago",
            time = "10:30",
            provider = "Ananya Reddy",
            providerPhotoRes = R.drawable.avatar_ananya,
            status = VisitStatus.COMPLETED,
            includedInPlan = true
        ),
        CareVisit(
            id = "b-online",
            dbId = 7L,
            service = "Online consultation — blood pressure",
            category = "Online",
            dateLabel = "18 days ago",
            time = "19:00",
            provider = "Dr. A. Khan · Priya joined",
            status = VisitStatus.COMPLETED,
            includedInPlan = true
        )
    )

    val yearlyPlan = listOf(
        PlanCadence("fhm", "Paramedic home visit", "Once a month", "Ananya visits, logs vitals, checks medicines."),
        PlanCadence("yoga", "Yoga at home", "Every 45 days", "Age-right seated & balance practice with Meera Iyer."),
        PlanCadence("life", "Life coach", "Every 3 months", "Mood, sleep, and quiet afternoons — not a clinic."),
        PlanCadence("longevity", "Longevity coach", "Twice a year", "Walking, nutrition, and strength for the decade ahead."),
        PlanCadence("specialty", "Specialty doctors", "6 a year", "Ananya accompanies Kamala to every appointment."),
        PlanCadence("preventive", "Preventive doctor", "4 a year", "Annual bloods, vaccines, and fall prevention.")
    )

    val bookableServices = listOf(
        BookableService("physio", "Physiotherapy at home", "Knee and gait work on request.", "Kiran P., PT", 18),
        BookableService("lab", "Home blood collection", "Reports land straight in Health.", "Home lab", 10),
        BookableService("nurse", "Nurse at home", "Injection, dressing, or BP check.", "Home nurse", 16),
        BookableService("meds-round", "Medicine round", "Refill check and filled weekly organiser.", FHM_NAME, 20),
        BookableService("safety", "Home safety check", "Bathroom grab bars, lights, and stairs.", FHM_NAME, 35)
    )

    val initialFeed = listOf(
        FeedPost(
            id = "f1",
            dbId = 1L,
            author = "Kamala",
            relation = "Mother",
            authorPhotoRes = R.drawable.avatar_kamala,
            photoRes = R.drawable.feed_morning_balcony,
            photoAlt = "Morning tea and flowering plants on Kamala's sunlit balcony",
            caption = "The hibiscus opened. Ananya says that counts as a good day.",
            timeAgo = "Today",
            hearts = listOf("Priya", "Ananya")
        ),
        FeedPost(
            id = "f2",
            dbId = 2L,
            author = "Meera",
            relation = "Yoga",
            authorPhotoRes = R.drawable.avatar_meera,
            photoRes = R.drawable.feed_yoga_home,
            photoAlt = "Gentle seated yoga practice at home beside the sofa",
            caption = "Today's shape: a side stretch she can do beside the sofa. We'll meet again in 45 days.",
            timeAgo = "3 days ago",
            hearts = listOf("Kamala", "Priya")
        ),
        FeedPost(
            id = "f3",
            dbId = 3L,
            author = "Priya",
            relation = "Daughter",
            authorPhotoRes = R.drawable.avatar_priya,
            photoRes = R.drawable.feed_bonding_kitchen,
            photoAlt = "Cooking mango pickle in Priya's Singapore kitchen",
            caption = "Made your mango pickle in a tiny Singapore kitchen. Saving the real batch for our hour.",
            timeAgo = "5 days ago",
            hearts = listOf("Kamala")
        ),
        FeedPost(
            id = "f4",
            dbId = 4L,
            author = "Ananya",
            relation = "FHM",
            authorPhotoRes = R.drawable.avatar_ananya,
            photoRes = R.drawable.feed_fhm_visit,
            photoAlt = "Ananya sharing visit notes at Kamala's home in Hyderabad",
            caption = "Tea with Sita from next door. Mood up. Groceries done.",
            timeAgo = "8 days ago",
            hearts = listOf("Priya")
        )
    )
}
