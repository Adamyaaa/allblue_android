package com.allbluehealth.app.data

import com.allbluehealth.app.BuildConfig
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.model.AppRole
import com.allbluehealth.app.model.AuthSessionResult
import com.allbluehealth.app.model.AuthUserSummary
import com.allbluehealth.app.model.BookableService
import com.allbluehealth.app.model.CareNote
import com.allbluehealth.app.model.CareVisit
import com.allbluehealth.app.model.ChatMessage
import com.allbluehealth.app.model.ConsentKind
import com.allbluehealth.app.model.DailyHabits
import com.allbluehealth.app.model.EmergencyStatus
import com.allbluehealth.app.model.FeedPost
import com.allbluehealth.app.model.LabReport
import com.allbluehealth.app.model.MedSlot
import com.allbluehealth.app.model.Medication
import com.allbluehealth.app.model.OtpChallengeResult
import com.allbluehealth.app.model.ParentConsent
import com.allbluehealth.app.model.ParentInviteCreated
import com.allbluehealth.app.model.ParentInvitePreview
import com.allbluehealth.app.model.ReportStatus
import com.allbluehealth.app.model.VerifyOtpResult
import com.allbluehealth.app.model.VisitStatus
import com.allbluehealth.app.model.VitalReading
import com.allbluehealth.app.ui.state.HabitKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class RemoteCirclePayload(
    val endpoint: String,
    val familyName: String,
    val familyCity: String,
    val parentName: String,
    val parentAge: Int,
    val parentCity: String,
    val parentConditions: List<String>,
    val fhmName: String,
    val fhmPhone: String,
    val fhmRole: String,
    val parentJoined: Boolean = true,
    val consent: ParentConsent,
    val medications: List<Medication>,
    val takenDoseKeys: Set<String>,
    val vitals: List<VitalReading>,
    val reports: List<LabReport>,
    val notes: List<CareNote>,
    val visits: List<CareVisit>,
    val habits: DailyHabits,
    val feedPosts: List<FeedPost>,
    val emergencyStatus: EmergencyStatus,
    val messages: List<ChatMessage>
)

open class ApiHttpException(val statusCode: Int, message: String) : IllegalStateException(message)

class UnauthorizedException(message: String) : ApiHttpException(401, message)

interface AllblueRemoteApi {
    fun setAuthToken(token: String?)
    suspend fun requestOtp(identifier: String): OtpChallengeResult
    suspend fun verifyOtp(identifier: String, code: String, deviceLabel: String = "Android"): VerifyOtpResult
    suspend fun completeSignup(
        signupTicket: String,
        fullName: String,
        role: AppRole,
        city: String = "",
        parentName: String = "",
        parentCity: String = "",
        deviceLabel: String = "Android"
    ): AuthSessionResult
    suspend fun createParentInvite(parentName: String = "", parentCity: String = ""): ParentInviteCreated
    suspend fun previewParentInvite(code: String): ParentInvitePreview
    suspend fun acceptParentInvite(
        code: String,
        fullName: String,
        city: String = "",
        phone: String = "",
        email: String = "",
        deviceLabel: String = "Android",
        useCurrentAccount: Boolean = false
    ): AuthSessionResult
    suspend fun demoLogin(role: AppRole, deviceLabel: String = "Android"): AuthSessionResult
    suspend fun fetchMe(): AuthSessionResult
    suspend fun logout()

    suspend fun fetchCircle(): RemoteCirclePayload
    suspend fun toggleDose(medicationId: Long, slot: MedSlot, taken: Boolean, actorRole: AppRole)
    suspend fun toggleHabit(habit: HabitKind): DailyHabits
    suspend fun toggleConsent(kind: ConsentKind, value: Boolean)
    suspend fun bookVisit(service: BookableService): CareVisit
    suspend fun toggleHeart(postId: Long, actorRole: AppRole)
    suspend fun updateSos(action: String, actorRole: AppRole): EmergencyStatus
}

class AllblueApiClient(
    private val candidateUrls: List<String> = defaultCandidateUrls()
) : AllblueRemoteApi {

    private companion object {
        fun defaultCandidateUrls(): List<String> = buildList {
            add("https://allblue-android.onrender.com")
            if (BuildConfig.ALLOW_LOCAL_FALLBACK) {
                add("http://127.0.0.1:3001")
                add("http://10.0.2.2:3001")
            }
        }
    }

    @Volatile
    private var activeBaseUrl: String = candidateUrls.first()

    @Volatile
    private var authToken: String? = null

    override fun setAuthToken(token: String?) {
        authToken = token?.takeIf { it.isNotBlank() }
    }

    override suspend fun requestOtp(identifier: String): OtpChallengeResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("identifier", identifier).toString()
        withReachableBase { baseUrl ->
            val raw = requestJson("POST", "$baseUrl/api/auth/request-otp", payload)
            val json = JSONObject(raw)
            OtpChallengeResult(
                identifier = json.getString("identifier"),
                channel = json.getString("channel"),
                devCode = json.optString("devCode", "").takeIf { it.isNotBlank() && it != "null" },
                deliveryProvider = json.optString("deliveryProvider", "").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }

    override suspend fun verifyOtp(
        identifier: String,
        code: String,
        deviceLabel: String
    ): VerifyOtpResult = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("identifier", identifier)
            .put("code", code)
            .put("deviceLabel", deviceLabel)
            .toString()
        withReachableBase { baseUrl ->
            val raw = requestJson("POST", "$baseUrl/api/auth/verify-otp", payload)
            val json = JSONObject(raw)
            val needsProfile = json.optBoolean("needsProfile", false)
            if (needsProfile) {
                VerifyOtpResult(
                    needsProfile = true,
                    token = null,
                    circleId = null,
                    user = null,
                    identifier = json.optString("identifier", identifier),
                    channel = json.optString("channel", "phone"),
                    signupTicket = json.optString("signupTicket", "").takeIf { it.isNotBlank() }
                )
            } else {
                VerifyOtpResult(
                    needsProfile = false,
                    token = json.getString("token"),
                    circleId = json.optLong("circleId", -1L).takeIf { it > 0L },
                    user = parseAuthUser(json.getJSONObject("user")),
                    identifier = null,
                    channel = null,
                    signupTicket = null
                )
            }
        }
    }

    override suspend fun completeSignup(
        signupTicket: String,
        fullName: String,
        role: AppRole,
        city: String,
        parentName: String,
        parentCity: String,
        deviceLabel: String
    ): AuthSessionResult = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("signupTicket", signupTicket)
            .put("fullName", fullName)
            .put("role", role.apiValue())
            .put("city", city)
            .put("parentName", parentName)
            .put("parentCity", parentCity)
            .put("deviceLabel", deviceLabel)
            .toString()
        withReachableBase { baseUrl ->
            val raw = requestJson("POST", "$baseUrl/api/auth/complete-signup", payload)
            val json = JSONObject(raw)
            AuthSessionResult(
                token = json.getString("token"),
                circleId = json.optLong("circleId", -1L).takeIf { it > 0L },
                user = parseAuthUser(json.getJSONObject("user"))
            )
        }
    }

    override suspend fun createParentInvite(
        parentName: String,
        parentCity: String
    ): ParentInviteCreated = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("parentName", parentName)
            .put("parentCity", parentCity)
            .toString()
        withReachableBase { baseUrl ->
            val raw = requestJson("POST", "$baseUrl/api/invites/parent", payload)
            val json = JSONObject(raw)
            ParentInviteCreated(
                code = json.getString("code"),
                shareUrl = json.getString("shareUrl"),
                appUrl = json.getString("appUrl"),
                circleTitle = json.optString("circleTitle", ""),
                familyName = json.optString("familyName", ""),
                parentNameHint = json.optString("parentNameHint", "").takeIf { it.isNotBlank() && it != "null" },
                parentCityHint = json.optString("parentCityHint", "").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }

    override suspend fun previewParentInvite(code: String): ParentInvitePreview = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(code.trim(), "UTF-8")
        withReachableBase { baseUrl ->
            val raw = requestJson("GET", "$baseUrl/api/invites/$encoded", null)
            val json = JSONObject(raw)
            ParentInvitePreview(
                code = json.getString("code"),
                circleTitle = json.getString("circleTitle"),
                familyName = json.getString("familyName"),
                parentNameHint = json.optString("parentNameHint", "").takeIf { it.isNotBlank() && it != "null" },
                parentCityHint = json.optString("parentCityHint", "").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }

    override suspend fun acceptParentInvite(
        code: String,
        fullName: String,
        city: String,
        phone: String,
        email: String,
        deviceLabel: String,
        useCurrentAccount: Boolean
    ): AuthSessionResult = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("code", code)
            .put("fullName", fullName)
            .put("city", city)
            .put("phone", phone)
            .put("email", email)
            .put("deviceLabel", deviceLabel)
            .put("useCurrentAccount", useCurrentAccount)
            .toString()
        withReachableBase { baseUrl ->
            val raw = requestJson("POST", "$baseUrl/api/invites/accept", payload)
            val json = JSONObject(raw)
            AuthSessionResult(
                token = json.getString("token"),
                circleId = json.optLong("circleId", -1L).takeIf { it > 0L },
                user = parseAuthUser(json.getJSONObject("user"))
            )
        }
    }

    override suspend fun demoLogin(role: AppRole, deviceLabel: String): AuthSessionResult =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("role", role.apiValue())
                .put("deviceLabel", deviceLabel)
                .toString()
            withReachableBase { baseUrl ->
                val raw = requestJson("POST", "$baseUrl/api/auth/demo-login", payload)
                val json = JSONObject(raw)
                AuthSessionResult(
                    token = json.getString("token"),
                    circleId = json.optLong("circleId", -1L).takeIf { it > 0L },
                    user = parseAuthUser(json.getJSONObject("user"))
                )
            }
        }

    override suspend fun fetchMe(): AuthSessionResult = withContext(Dispatchers.IO) {
        withReachableBase { baseUrl ->
            val raw = requestJson("GET", "$baseUrl/api/auth/me", null)
            val json = JSONObject(raw)
            AuthSessionResult(
                token = authToken ?: "",
                circleId = json.optLong("circleId", -1L).takeIf { it > 0L },
                user = parseAuthUser(json.getJSONObject("user"))
            )
        }
    }

    override suspend fun logout() {
        withContext(Dispatchers.IO) {
            try {
                requestJson("POST", "$activeBaseUrl/api/auth/logout", "{}")
            } catch (_: Exception) {
                // Best-effort revocation; local session still clears
            }
        }
    }

    override suspend fun fetchCircle(): RemoteCirclePayload = withContext(Dispatchers.IO) {
        withReachableBase { baseUrl ->
            val raw = requestJson("GET", "$baseUrl/api/circle", null)
            parseCirclePayload(baseUrl, JSONObject(raw))
        }
    }

    private inline fun <T> withReachableBase(block: (baseUrl: String) -> T): T {
        var lastError: Exception? = null
        val urlsToTry = (listOf(activeBaseUrl) + candidateUrls).distinct()

        for (baseUrl in urlsToTry) {
            try {
                val result = block(baseUrl)
                activeBaseUrl = baseUrl
                return result
            } catch (e: ApiHttpException) {
                activeBaseUrl = baseUrl
                throw e
            } catch (e: SocketTimeoutException) {
                activeBaseUrl = baseUrl
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Could not reach allblue-backend")
    }

    override suspend fun toggleDose(
        medicationId: Long,
        slot: MedSlot,
        taken: Boolean,
        actorRole: AppRole
    ) {
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("medicationId", medicationId)
                .put("slot", slot.name.lowercase())
                .put("taken", taken)
                .put("actorRole", actorRole.apiValue())
            requestJson("POST", "$activeBaseUrl/api/meds/toggle", payload.toString())
        }
    }

    override suspend fun toggleHabit(habit: HabitKind): DailyHabits = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("habit", habit.name.lowercase())
        val raw = requestJson("POST", "$activeBaseUrl/api/habits/toggle", payload.toString())
        val h = JSONObject(raw).getJSONObject("habits")
        DailyHabits(
            water = h.optBoolean("water", true),
            walk = h.optBoolean("walk", false),
            stretch = h.optBoolean("stretch", false),
            celebrated = h.optBoolean("celebrated", false)
        )
    }

    override suspend fun toggleConsent(kind: ConsentKind, value: Boolean) {
        withContext(Dispatchers.IO) {
            val field = when (kind) {
                ConsentKind.VITALS -> "vitals"
                ConsentKind.MEDICINES -> "medicines"
                ConsentKind.CARE_NOTES -> "careNotes"
                ConsentKind.MOOD -> "mood"
                ConsentKind.PHOTOS -> "photos"
            }
            val payload = JSONObject()
                .put("field", field)
                .put("value", value)
            requestJson("POST", "$activeBaseUrl/api/consent", payload.toString())
        }
    }

    override suspend fun bookVisit(service: BookableService): CareVisit = withContext(Dispatchers.IO) {
        val payload = JSONObject()
            .put("serviceName", service.name)
            .put("category", "Extra")
            .put("kind", "extra")
            .put("providerLabel", service.provider)
            .put("priceUsd", service.priceUsd)
        val raw = requestJson("POST", "$activeBaseUrl/api/visits", payload.toString())
        val v = JSONObject(raw).getJSONObject("visit")
        parseVisit(v)
    }

    override suspend fun toggleHeart(postId: Long, actorRole: AppRole) {
        withContext(Dispatchers.IO) {
            val payload = JSONObject().put("actorRole", actorRole.apiValue())
            requestJson("POST", "$activeBaseUrl/api/feed/$postId/heart", payload.toString())
        }
    }

    override suspend fun updateSos(action: String, actorRole: AppRole): EmergencyStatus =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("action", action)
                .put("actorRole", actorRole.apiValue())
            val raw = requestJson("POST", "$activeBaseUrl/api/sos", payload.toString())
            parseSosStatus(JSONObject(raw).optString("status", "idle"))
        }

    private fun requestJson(method: String, urlStr: String, body: String?): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10000
            readTimeout = 60000
            setRequestProperty("Accept", "application/json")
            authToken?.let { setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
            if (code !in 200..299) {
                val serverError = try {
                    JSONObject(text).optString("error", "").takeIf { it.isNotBlank() }
                } catch (_: Exception) {
                    null
                }
                val msg = serverError ?: "HTTP $code from $urlStr"
                if (code == 401) {
                    throw UnauthorizedException(msg)
                }
                throw ApiHttpException(code, msg)
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun parseAuthUser(u: JSONObject): AuthUserSummary {
        val rawRole = u.optString("role", "family")
        val role = if (rawRole == "parent") AppRole.PARENT_ELDER else AppRole.FAMILY_NRI
        val lang = when (u.optString("preferredLang", "en")) {
            "hi" -> AppLanguage.HI
            "te" -> AppLanguage.TE
            else -> AppLanguage.EN
        }
        return AuthUserSummary(
            id = u.getLong("id"),
            fullName = u.getString("fullName"),
            role = role,
            city = u.optString("city", ""),
            preferredLang = lang
        )
    }

    private fun parseCirclePayload(endpoint: String, root: JSONObject): RemoteCirclePayload {
        val circle = root.getJSONObject("circle")
        val fhm = circle.optJSONObject("fhm")
        val family = root.getJSONObject("family")
        val parent = root.getJSONObject("parent")
        val consentJson = root.getJSONObject("consent")
        val habitsJson = root.getJSONObject("habits")

        val conditions = mutableListOf<String>()
        val condArray = parent.optJSONArray("conditions") ?: JSONArray()
        for (i in 0 until condArray.length()) {
            conditions.add(condArray.getString(i))
        }

        val meds = mutableListOf<Medication>()
        val medsArr = root.getJSONArray("medications")
        for (i in 0 until medsArr.length()) {
            val m = medsArr.getJSONObject(i)
            val dbId = m.getLong("id")
            val slotsArr = m.getJSONArray("slots")
            val slots = mutableListOf<MedSlot>()
            for (s in 0 until slotsArr.length()) {
                when (slotsArr.getString(s).lowercase()) {
                    "morning" -> slots.add(MedSlot.MORNING)
                    "afternoon" -> slots.add(MedSlot.AFTERNOON)
                    "night" -> slots.add(MedSlot.NIGHT)
                }
            }
            meds.add(
                Medication(
                    id = dbId.toString(),
                    dbId = dbId,
                    name = m.getString("name"),
                    dose = m.getString("dose"),
                    slots = slots,
                    withFood = m.optBoolean("withFood", false),
                    notes = m.optString("notes", "")
                )
            )
        }

        val takenSet = mutableSetOf<String>()
        val takenArr = root.getJSONArray("takenDoseKeys")
        for (i in 0 until takenArr.length()) {
            takenSet.add(takenArr.getString(i))
        }

        val vitals = mutableListOf<VitalReading>()
        val vitalsArr = root.getJSONArray("vitals")
        for (i in 0 until vitalsArr.length()) {
            val v = vitalsArr.getJSONObject(i)
            vitals.add(
                VitalReading(
                    dateLabel = formatRelativeDays(v.getString("recordedAt"), futureAllowed = false),
                    systolic = v.getInt("systolic"),
                    diastolic = v.getInt("diastolic"),
                    heartRate = v.getInt("heartRate"),
                    glucoseMgDl = v.getInt("glucoseMgDl"),
                    weightKg = v.getDouble("weightKg")
                )
            )
        }

        val reports = mutableListOf<LabReport>()
        val repArr = root.getJSONArray("reports")
        for (i in 0 until repArr.length()) {
            val r = repArr.getJSONObject(i)
            val st = when (r.getString("status").lowercase()) {
                "watch" -> ReportStatus.WATCH
                "due", "scheduled" -> ReportStatus.DUE
                else -> ReportStatus.NORMAL
            }
            val dateText = r.optString("reportedOn", "").takeIf { it.isNotBlank() && it != "null" }
                ?: "Due this month"
            reports.add(
                LabReport(
                    id = r.getLong("id").toString(),
                    name = r.getString("name"),
                    date = dateText,
                    status = st,
                    summary = r.getString("summary")
                )
            )
        }

        val notes = mutableListOf<CareNote>()
        val notesArr = root.getJSONArray("notes")
        for (i in 0 until notesArr.length()) {
            val n = notesArr.getJSONObject(i)
            val author = n.getString("author")
            notes.add(
                CareNote(
                    id = n.getLong("id").toString(),
                    dateLabel = formatRelativeDays(n.getString("createdAt"), futureAllowed = false),
                    author = author,
                    role = n.getString("role"),
                    authorPhotoRes = AllblueFixtures.avatarForPerson(author),
                    title = n.getString("title"),
                    body = n.getString("body")
                )
            )
        }

        val visits = mutableListOf<CareVisit>()
        val visitsArr = root.getJSONArray("visits")
        for (i in 0 until visitsArr.length()) {
            visits.add(parseVisit(visitsArr.getJSONObject(i)))
        }

        val posts = mutableListOf<FeedPost>()
        val postsArr = root.getJSONArray("feedPosts")
        for (i in 0 until postsArr.length()) {
            val p = postsArr.getJSONObject(i)
            val heartsArr = p.optJSONArray("hearts") ?: JSONArray()
            val hearts = (0 until heartsArr.length()).map { heartsArr.getString(it) }
            val author = p.getString("author")
            val relation = p.getString("relation")
            val caption = p.getString("caption")
            posts.add(
                FeedPost(
                    id = p.getLong("id").toString(),
                    dbId = p.getLong("id"),
                    author = author,
                    relation = relation,
                    authorPhotoRes = AllblueFixtures.avatarForPerson(author),
                    photoRes = AllblueFixtures.photoForFeedPost(author, relation, caption),
                    photoAlt = p.optString("photoAlt", caption),
                    caption = caption,
                    timeAgo = formatRelativeDays(p.getString("createdAt"), futureAllowed = false),
                    hearts = hearts
                )
            )
        }

        val msgs = mutableListOf<ChatMessage>()
        val msgsArr = root.optJSONArray("messages") ?: JSONArray()
        for (i in 0 until msgsArr.length()) {
            val m = msgsArr.getJSONObject(i)
            msgs.add(
                ChatMessage(
                    id = m.getLong("id").toString(),
                    senderName = m.getString("senderName"),
                    body = m.getString("body"),
                    timeLabel = formatTime(m.getString("createdAt"))
                )
            )
        }

        return RemoteCirclePayload(
            endpoint = endpoint,
            familyName = family.getString("name"),
            familyCity = family.getString("city"),
            parentName = parent.getString("name"),
            parentAge = parent.optInt("age", 74),
            parentCity = parent.getString("city"),
            parentConditions = conditions,
            fhmName = fhm?.optString("name", AllblueFixtures.FHM_NAME) ?: AllblueFixtures.FHM_NAME,
            fhmPhone = fhm?.optString("phone", AllblueFixtures.FHM_PHONE) ?: AllblueFixtures.FHM_PHONE,
            fhmRole = fhm?.optString("role", AllblueFixtures.FHM_ROLE) ?: AllblueFixtures.FHM_ROLE,
            parentJoined = circle.optBoolean("parentJoined", true),
            consent = ParentConsent(
                vitals = consentJson.optBoolean("vitals", true),
                medicines = consentJson.optBoolean("medicines", true),
                careNotes = consentJson.optBoolean("careNotes", true),
                mood = consentJson.optBoolean("mood", false),
                photos = consentJson.optBoolean("photos", true)
            ),
            medications = meds,
            takenDoseKeys = takenSet,
            vitals = vitals,
            reports = reports,
            notes = notes,
            visits = visits,
            habits = DailyHabits(
                water = habitsJson.optBoolean("water", true),
                walk = habitsJson.optBoolean("walk", false),
                stretch = habitsJson.optBoolean("stretch", false),
                celebrated = habitsJson.optBoolean("celebrated", false)
            ),
            feedPosts = posts,
            emergencyStatus = parseSosStatus(root.optString("emergencyStatus", "idle")),
            messages = msgs
        )
    }

    private fun parseVisit(v: JSONObject): CareVisit {
        val dbId = v.getLong("id")
        val provider = v.getString("provider")
        val scheduledAt = v.getString("scheduledAt")
        val status = if (v.getString("status").equals("completed", ignoreCase = true)) {
            VisitStatus.COMPLETED
        } else {
            VisitStatus.SCHEDULED
        }
        return CareVisit(
            id = dbId.toString(),
            dbId = dbId,
            service = v.getString("service"),
            category = v.getString("category"),
            dateLabel = formatRelativeDays(scheduledAt, futureAllowed = true),
            time = formatTime(scheduledAt),
            provider = provider,
            providerPhotoRes = AllblueFixtures.avatarForPerson(provider),
            status = status,
            includedInPlan = v.optBoolean("includedInPlan", true)
        )
    }

    private fun parseSosStatus(raw: String): EmergencyStatus = when (raw.lowercase()) {
        "dispatched" -> EmergencyStatus.DISPATCHED
        "en_route" -> EmergencyStatus.EN_ROUTE
        "on_scene" -> EmergencyStatus.ON_SCENE
        "resolved" -> EmergencyStatus.RESOLVED
        else -> EmergencyStatus.IDLE
    }

    private fun AppRole.apiValue(): String =
        if (this == AppRole.PARENT_ELDER) "parent" else "family"

    private fun formatTime(iso: String): String = try {
        val inst = Instant.parse(iso)
        DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("Asia/Kolkata")).format(inst)
    } catch (_: Exception) {
        "10:30"
    }

    private fun formatRelativeDays(iso: String, futureAllowed: Boolean): String = try {
        val zone = ZoneId.of("Asia/Kolkata")
        val targetDate = Instant.parse(iso).atZone(zone).toLocalDate()
        val today = Instant.now().atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(today, targetDate)
        when {
            days == 0L -> "Today"
            days == 1L && futureAllowed -> "Tomorrow"
            days > 1L && futureAllowed -> "In $days days"
            days == -1L -> "Yesterday"
            days < 0L -> "${-days} days ago"
            else -> targetDate.toString()
        }
    } catch (_: Exception) {
        "Today"
    }
}
