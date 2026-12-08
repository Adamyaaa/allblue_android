package com.allbluehealth.app.model

import androidx.annotation.DrawableRes

enum class AppRole {
    FAMILY_NRI,
    PARENT_ELDER
}

enum class AppLanguage(val code: String, val shortLabel: String, val displayName: String) {
    EN("en", "EN", "English"),
    HI("hi", "हिं", "हिन्दी"),
    TE("te", "తె", "తెలుగు")
}

enum class MedSlot(val defaultTime: String) {
    MORNING("08:00"),
    AFTERNOON("13:30"),
    NIGHT("21:00")
}

data class Medication(
    val id: String,
    val dbId: Long = 0L,
    val name: String,
    val dose: String,
    val slots: List<MedSlot>,
    val withFood: Boolean,
    val notes: String
)

data class MedDoseItem(
    val key: String,
    val medication: Medication,
    val slot: MedSlot,
    val time: String,
    val isTaken: Boolean
)

data class VitalReading(
    val dateLabel: String,
    val systolic: Int,
    val diastolic: Int,
    val heartRate: Int,
    val glucoseMgDl: Int,
    val weightKg: Double
)

enum class ReportStatus { NORMAL, WATCH, DUE }

data class LabReport(
    val id: String,
    val name: String,
    val date: String,
    val status: ReportStatus,
    val summary: String
)

data class CareNote(
    val id: String,
    val dateLabel: String,
    val author: String,
    val role: String,
    @DrawableRes val authorPhotoRes: Int? = null,
    val title: String,
    val body: String
)

enum class VisitStatus { SCHEDULED, COMPLETED }

data class CareVisit(
    val id: String,
    val dbId: Long = 0L,
    val service: String,
    val category: String,
    val dateLabel: String,
    val time: String,
    val provider: String,
    @DrawableRes val providerPhotoRes: Int? = null,
    val status: VisitStatus,
    val includedInPlan: Boolean
)

data class BookableService(
    val id: String,
    val name: String,
    val detail: String,
    val provider: String,
    val priceUsd: Int
)

data class PlanCadence(
    val id: String,
    val name: String,
    val cadence: String,
    val note: String
)

data class FeedPost(
    val id: String,
    val dbId: Long = 0L,
    val author: String,
    val relation: String,
    @DrawableRes val authorPhotoRes: Int? = null,
    @DrawableRes val photoRes: Int? = null,
    val photoAlt: String = "",
    val caption: String,
    val timeAgo: String,
    val hearts: List<String>
)

data class DailyHabits(
    val water: Boolean = true,
    val walk: Boolean = false,
    val stretch: Boolean = false,
    val celebrated: Boolean = false
)

enum class ConsentKind {
    VITALS,
    MEDICINES,
    CARE_NOTES,
    MOOD,
    PHOTOS
}

data class ParentConsent(
    val vitals: Boolean = true,
    val medicines: Boolean = true,
    val careNotes: Boolean = true,
    val mood: Boolean = false,
    val photos: Boolean = true
)

enum class EmergencyStatus {
    IDLE,
    DISPATCHED,
    EN_ROUTE,
    ON_SCENE,
    RESOLVED
}

enum class SyncMode {
    CONNECTING,
    LIVE_NEON,
    OFFLINE_DEMO
}

enum class AuthStep {
    IDENTIFIER,
    OTP,
    FAMILY_REGISTER,
    PARENT_INVITE_CODE,
    PARENT_INVITE_REGISTER
}

data class ParentInviteCreated(
    val code: String,
    val shareUrl: String,
    val appUrl: String,
    val circleTitle: String,
    val familyName: String,
    val parentNameHint: String?,
    val parentCityHint: String?
)

data class ParentInvitePreview(
    val code: String,
    val circleTitle: String,
    val familyName: String,
    val parentNameHint: String?,
    val parentCityHint: String?
)

data class AuthUserSummary(
    val id: Long,
    val fullName: String,
    val role: AppRole,
    val city: String,
    val preferredLang: AppLanguage
)

data class OtpChallengeResult(
    val identifier: String,
    val channel: String,
    val devCode: String?,
    val deliveryProvider: String? = null
)

data class VerifyOtpResult(
    val needsProfile: Boolean,
    val token: String?,
    val circleId: Long?,
    val user: AuthUserSummary?,
    val identifier: String?,
    val channel: String?,
    val signupTicket: String?
)

data class AuthSessionResult(
    val token: String,
    val circleId: Long?,
    val user: AuthUserSummary
)

data class ChatMessage(
    val id: String,
    val senderName: String,
    val body: String,
    val timeLabel: String
)
