package com.allbluehealth.app.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.allbluehealth.app.R
import com.allbluehealth.app.data.AllblueApiClient
import com.allbluehealth.app.data.AllblueFixtures
import com.allbluehealth.app.data.AllblueRemoteApi
import com.allbluehealth.app.data.ApiHttpException
import com.allbluehealth.app.data.PrefsSessionStore
import com.allbluehealth.app.data.SessionStore
import com.allbluehealth.app.data.UnauthorizedException
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.model.AppRole
import com.allbluehealth.app.model.AuthSessionResult
import com.allbluehealth.app.model.AuthStep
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
import com.allbluehealth.app.model.MedDoseItem
import com.allbluehealth.app.model.Medication
import com.allbluehealth.app.model.ParentConsent
import com.allbluehealth.app.model.ParentInviteCreated
import com.allbluehealth.app.model.ParentInvitePreview
import com.allbluehealth.app.model.SyncMode
import com.allbluehealth.app.model.VisitStatus
import com.allbluehealth.app.model.VitalReading
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HabitKind { WATER, WALK, STRETCH }

enum class FamilyTab { HOME, HEALTH, MEDS, VISITS, SOS }

enum class ParentTab { TODAY, MEDS, PHOTOS, HELP }

data class AllblueUiState(
    val signedIn: Boolean = false,
    val role: AppRole = AppRole.FAMILY_NRI,
    val language: AppLanguage = AppLanguage.EN,
    val authStep: AuthStep = AuthStep.IDENTIFIER,
    val authToken: String? = null,
    val authIdentifier: String = "",
    val authPhoneInput: String = "",
    val authEmailInput: String = "",
    val authChannel: String = "phone",
    val devOtpHint: String? = null,
    val otpDeliveryProvider: String? = null,
    val signupTicket: String? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val authNetworkError: Boolean = false,
    val userDisplayName: String? = null,
    val parentJoined: Boolean = true,
    val showOnboardingInvitePrompt: Boolean = false,
    val activeInvite: ParentInviteCreated? = null,
    val inviteBusy: Boolean = false,
    val inviteError: String? = null,
    val inviteInputCode: String = "",
    val invitePreview: ParentInvitePreview? = null,
    val pendingDeepLinkSwitchCode: String? = null,
    val deepLinkSwitchBusy: Boolean = false,
    val deepLinkSwitchError: String? = null,
    val familyBackStack: List<FamilyTab> = listOf(FamilyTab.HOME),
    val parentBackStack: List<ParentTab> = listOf(ParentTab.TODAY),
    val navDirection: Int = 1,
    val syncMode: SyncMode = SyncMode.OFFLINE_DEMO,
    val syncEndpoint: String? = null,
    val familyName: String = AllblueFixtures.FAMILY_USER_NAME,
    val familyCity: String = AllblueFixtures.FAMILY_USER_CITY,
    val parentName: String = AllblueFixtures.PARENT_NAME,
    val parentAge: Int = AllblueFixtures.PARENT_AGE,
    val parentCity: String = AllblueFixtures.PARENT_CITY,
    val parentConditions: List<String> = AllblueFixtures.PARENT_CONDITIONS,
    val fhmName: String = AllblueFixtures.FHM_NAME,
    val fhmPhone: String = AllblueFixtures.FHM_PHONE,
    val fhmRole: String = AllblueFixtures.FHM_ROLE,
    val medications: List<Medication> = AllblueFixtures.medications,
    val takenDoseKeys: Set<String> = emptySet(),
    val vitals: List<VitalReading> = AllblueFixtures.vitals,
    val reports: List<LabReport> = AllblueFixtures.reports,
    val notes: List<CareNote> = AllblueFixtures.notes,
    val visits: List<CareVisit> = AllblueFixtures.initialVisits,
    val habits: DailyHabits = DailyHabits(),
    val feedPosts: List<FeedPost> = AllblueFixtures.initialFeed,
    val consent: ParentConsent = ParentConsent(),
    val emergencyStatus: EmergencyStatus = EmergencyStatus.IDLE,
    val messages: List<ChatMessage> = emptyList(),
    val callbackRequested: Boolean = false
) {
    val currentFamilyTab: FamilyTab
        get() = familyBackStack.lastOrNull() ?: FamilyTab.HOME

    val currentParentTab: ParentTab
        get() = parentBackStack.lastOrNull() ?: ParentTab.TODAY

    val doses: List<MedDoseItem>
        get() = medications.flatMap { med ->
            med.slots.map { slot ->
                val key = "${med.id}:${slot.name}"
                MedDoseItem(
                    key = key,
                    medication = med,
                    slot = slot,
                    time = slot.defaultTime,
                    isTaken = key in takenDoseKeys
                )
            }
        }

    val nextPendingDose: MedDoseItem?
        get() = doses.firstOrNull { !it.isTaken }

    val nextScheduledVisit: CareVisit?
        get() = visits.firstOrNull { it.status == VisitStatus.SCHEDULED }

    fun canPopTab(): Boolean = if (role == AppRole.FAMILY_NRI) {
        familyBackStack.size > 1
    } else {
        parentBackStack.size > 1
    }
}

class AllblueViewModel @JvmOverloads constructor(
    private val remoteApi: AllblueRemoteApi? = AllblueApiClient(),
    private val sessionStore: SessionStore? = null,
    private val ioScope: CoroutineScope? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(AllblueUiState())
    val uiState: StateFlow<AllblueUiState> = _uiState.asStateFlow()

    private val scope: CoroutineScope
        get() = ioScope ?: viewModelScope

    init {
        val savedLanguage = sessionStore?.getLanguage()
        val savedToken = sessionStore?.getToken()
        val savedRole = sessionStore?.getRole()

        if (savedLanguage != null) {
            _uiState.update { it.copy(language = savedLanguage) }
        }

        if (savedToken != null && remoteApi != null) {
            remoteApi.setAuthToken(savedToken)
            _uiState.update {
                it.copy(
                    authToken = savedToken,
                    role = savedRole ?: it.role,
                    signedIn = savedRole != null,
                    syncMode = SyncMode.CONNECTING
                )
            }
            restoreSession(savedToken)
        } else if (savedToken != null && savedRole != null) {
            _uiState.update {
                it.copy(
                    authToken = savedToken,
                    role = savedRole,
                    signedIn = true,
                    syncMode = SyncMode.OFFLINE_DEMO
                )
            }
        }
    }

    private fun restoreSession(token: String) {
        val api = remoteApi ?: return
        scope.launch {
            try {
                api.setAuthToken(token)
                val session = api.fetchMe()
                applyAuthenticatedSession(session, loadCircle = true)
            } catch (_: UnauthorizedException) {
                clearStoredAuth("Your session expired. Please sign in again.")
            } catch (_: Exception) {
                _uiState.update { it.copy(syncMode = SyncMode.OFFLINE_DEMO) }
            }
        }
    }

    private fun applyAuthenticatedSession(session: AuthSessionResult, loadCircle: Boolean) {
        val token = session.token.ifBlank { _uiState.value.authToken.orEmpty() }
        if (token.isNotBlank()) {
            remoteApi?.setAuthToken(token)
            sessionStore?.saveSession(token, session.user.role)
        }
        val preferredLanguage = sessionStore?.getLanguage() ?: session.user.preferredLang
        _uiState.update { state ->
            state.copy(
                signedIn = true,
                role = session.user.role,
                language = preferredLanguage,
                authToken = token.ifBlank { null },
                authStep = AuthStep.IDENTIFIER,
                devOtpHint = null,
                signupTicket = null,
                authBusy = false,
                authError = null,
                authNetworkError = false,
                userDisplayName = session.user.fullName,
                parentJoined = if (session.user.role == AppRole.PARENT_ELDER) true else state.parentJoined,
                pendingDeepLinkSwitchCode = null,
                deepLinkSwitchBusy = false,
                deepLinkSwitchError = null,
                familyName = if (session.user.role == AppRole.FAMILY_NRI) session.user.fullName else state.familyName,
                familyCity = if (session.user.role == AppRole.FAMILY_NRI && session.user.city.isNotBlank()) {
                    session.user.city
                } else {
                    state.familyCity
                },
                parentName = if (session.user.role == AppRole.PARENT_ELDER) session.user.fullName else state.parentName,
                parentCity = if (session.user.role == AppRole.PARENT_ELDER && session.user.city.isNotBlank()) {
                    session.user.city
                } else {
                    state.parentCity
                },
                familyBackStack = listOf(FamilyTab.HOME),
                parentBackStack = listOf(ParentTab.TODAY),
                navDirection = 1
            )
        }
        if (loadCircle) {
            refreshFromServer()
        }
    }

    private fun clearStoredAuth(message: String? = null) {
        remoteApi?.setAuthToken(null)
        sessionStore?.clearSession()
        _uiState.update { state ->
            AllblueUiState(
                language = state.language,
                signedIn = false,
                authStep = AuthStep.IDENTIFIER,
                authError = message,
                syncMode = SyncMode.OFFLINE_DEMO
            )
        }
    }

    fun updateAuthIdentifier(value: String) {
        _uiState.update {
            it.copy(authIdentifier = value, authError = null, authNetworkError = false)
        }
    }

    fun updateAuthPhone(value: String) {
        _uiState.update { state ->
            val clearEmail = value.isNotEmpty()
            state.copy(
                authPhoneInput = value,
                authEmailInput = if (clearEmail) "" else state.authEmailInput,
                authIdentifier = if (value.isNotBlank()) value else state.authEmailInput,
                authError = null,
                authNetworkError = false
            )
        }
    }

    fun updateAuthEmail(value: String) {
        _uiState.update { state ->
            val clearPhone = value.isNotEmpty()
            state.copy(
                authEmailInput = value,
                authPhoneInput = if (clearPhone) "" else state.authPhoneInput,
                authIdentifier = if (value.isNotBlank()) value else state.authPhoneInput,
                authError = null,
                authNetworkError = false
            )
        }
    }

    fun requestOtp() {
        if (_uiState.value.authBusy) return
        val identifier = _uiState.value.authIdentifier.trim()
        if (identifier.isEmpty()) {
            _uiState.update { it.copy(authError = "Enter your email address.") }
            return
        }
        val api = remoteApi ?: run {
            _uiState.update { it.copy(authNetworkError = true) }
            return
        }
        _uiState.update { it.copy(authBusy = true, authError = null, authNetworkError = false) }
        scope.launch {
            try {
                val res = api.requestOtp(identifier)
                _uiState.update {
                    it.copy(
                        authStep = AuthStep.OTP,
                        authIdentifier = res.identifier,
                        authChannel = res.channel,
                        devOtpHint = res.devCode,
                        otpDeliveryProvider = res.deliveryProvider,
                        authBusy = false,
                        authError = null,
                        authNetworkError = false
                    )
                }
            } catch (e: ApiHttpException) {
                _uiState.update { it.copy(authBusy = false, authError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(authBusy = false, authNetworkError = true) }
            }
        }
    }

    fun verifyOtp(code: String) {
        if (_uiState.value.authBusy) return
        val cleanCode = code.trim()
        if (cleanCode.length != 6 || cleanCode.any { !it.isDigit() }) {
            _uiState.update { it.copy(authError = "Enter the 6-digit verification code.") }
            return
        }
        val api = remoteApi ?: run {
            _uiState.update { it.copy(authNetworkError = true) }
            return
        }
        val identifier = _uiState.value.authIdentifier
        _uiState.update { it.copy(authBusy = true, authError = null, authNetworkError = false) }
        scope.launch {
            try {
                val res = api.verifyOtp(identifier, cleanCode)
                if (res.needsProfile) {
                    _uiState.update {
                        it.copy(
                            authStep = AuthStep.FAMILY_REGISTER,
                            signupTicket = res.signupTicket,
                            authChannel = res.channel ?: it.authChannel,
                            authBusy = false,
                            authError = null
                        )
                    }
                } else if (res.token != null && res.user != null) {
                    applyAuthenticatedSession(
                        AuthSessionResult(res.token, res.circleId, res.user),
                        loadCircle = true
                    )
                } else {
                    _uiState.update { it.copy(authBusy = false, authError = "Unexpected server response.") }
                }
            } catch (e: ApiHttpException) {
                _uiState.update { it.copy(authBusy = false, authError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(authBusy = false, authNetworkError = true) }
            }
        }
    }

    fun completeSignup(
        fullName: String,
        role: AppRole,
        city: String = "",
        parentName: String = "",
        parentCity: String = ""
    ) {
        if (_uiState.value.authBusy) return
        val trimmedName = fullName.trim()
        val ticket = _uiState.value.signupTicket
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(authError = "Please enter your full name.") }
            return
        }
        if (ticket.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    authStep = AuthStep.IDENTIFIER,
                    authError = "Verification expired. Please request a new code."
                )
            }
            return
        }
        val api = remoteApi ?: run {
            _uiState.update { it.copy(authNetworkError = true) }
            return
        }
        _uiState.update { it.copy(authBusy = true, authError = null, authNetworkError = false) }
        scope.launch {
            try {
                val session = api.completeSignup(
                    signupTicket = ticket,
                    fullName = trimmedName,
                    role = role,
                    city = city.trim(),
                    parentName = parentName.trim(),
                    parentCity = parentCity.trim()
                )
                applyAuthenticatedSession(session, loadCircle = true)
                if (role == AppRole.FAMILY_NRI) {
                    _uiState.update {
                        it.copy(
                            parentJoined = false,
                            showOnboardingInvitePrompt = true,
                            parentName = parentName.trim().ifBlank { "Your Parent" },
                            parentCity = parentCity.trim().ifBlank { it.parentCity }
                        )
                    }
                    createParentInvite()
                }
            } catch (e: ApiHttpException) {
                _uiState.update { it.copy(authBusy = false, authError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(authBusy = false, authNetworkError = true) }
            }
        }
    }

    fun dismissOnboardingInvitePrompt() {
        _uiState.update { it.copy(showOnboardingInvitePrompt = false) }
    }

    fun completeFamilySignup(
        fullName: String,
        city: String,
        parentName: String,
        parentCity: String
    ) {
        completeSignup(
            fullName = fullName,
            role = AppRole.FAMILY_NRI,
            city = city,
            parentName = parentName,
            parentCity = parentCity
        )
    }

    fun openInviteJoin() {
        _uiState.update {
            it.copy(
                signedIn = false,
                authStep = AuthStep.PARENT_INVITE_CODE,
                authError = null,
                authNetworkError = false,
                authBusy = false
            )
        }
    }

    fun updateInviteInputCode(value: String) {
        _uiState.update {
            it.copy(inviteInputCode = value, authError = null, authNetworkError = false)
        }
    }

    fun handleDeepLinkInvite(rawUrlOrCode: String) {
        val extracted = extractInviteToken(rawUrlOrCode)
        if (extracted.isBlank()) return
        val current = _uiState.value
        if (current.signedIn && !current.authToken.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    pendingDeepLinkSwitchCode = extracted,
                    deepLinkSwitchBusy = false,
                    deepLinkSwitchError = null
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                signedIn = false,
                authStep = AuthStep.PARENT_INVITE_CODE,
                inviteInputCode = extracted,
                pendingDeepLinkSwitchCode = null,
                authError = null,
                authNetworkError = false
            )
        }
        lookupInvite(extracted)
    }

    fun confirmDeepLinkInviteSwitch() {
        val code = _uiState.value.pendingDeepLinkSwitchCode ?: return
        signOut()
        _uiState.update {
            it.copy(
                signedIn = false,
                authStep = AuthStep.PARENT_INVITE_CODE,
                inviteInputCode = code,
                pendingDeepLinkSwitchCode = null,
                deepLinkSwitchBusy = false,
                deepLinkSwitchError = null
            )
        }
        lookupInvite(code)
    }

    fun acceptInviteWithCurrentAccount() {
        val code = _uiState.value.pendingDeepLinkSwitchCode ?: return
        if (_uiState.value.deepLinkSwitchBusy) return
        val api = remoteApi ?: run {
            _uiState.update { it.copy(deepLinkSwitchError = "Unable to reach the allblue server right now.") }
            return
        }
        _uiState.update { it.copy(deepLinkSwitchBusy = true, deepLinkSwitchError = null) }
        scope.launch {
            try {
                val session = api.acceptParentInvite(
                    code = code,
                    fullName = _uiState.value.userDisplayName.orEmpty(),
                    city = "",
                    useCurrentAccount = true
                )
                applyAuthenticatedSession(session, loadCircle = true)
            } catch (e: UnauthorizedException) {
                clearStoredAuth(e.message)
            } catch (e: ApiHttpException) {
                _uiState.update { it.copy(deepLinkSwitchBusy = false, deepLinkSwitchError = e.message) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        deepLinkSwitchBusy = false,
                        deepLinkSwitchError = "Unable to reach the allblue server right now."
                    )
                }
            }
        }
    }

    fun dismissDeepLinkInviteSwitch() {
        _uiState.update {
            it.copy(
                pendingDeepLinkSwitchCode = null,
                deepLinkSwitchBusy = false,
                deepLinkSwitchError = null
            )
        }
    }

    fun lookupInvite(overrideCode: String? = null) {
        val code = (overrideCode ?: _uiState.value.inviteInputCode).trim()
        if (code.isEmpty()) {
            _uiState.update { it.copy(authError = "Paste your family invite link or enter the code.") }
            return
        }
        val api = remoteApi ?: run {
            _uiState.update { it.copy(authNetworkError = true) }
            return
        }
        val cleaned = extractInviteToken(code)
        _uiState.update { it.copy(authBusy = true, authError = null, authNetworkError = false) }
        scope.launch {
            try {
                val preview = api.previewParentInvite(cleaned)
                _uiState.update {
                    it.copy(
                        authStep = AuthStep.PARENT_INVITE_REGISTER,
                        inviteInputCode = preview.code,
                        invitePreview = preview,
                        authBusy = false,
                        authError = null,
                        authNetworkError = false
                    )
                }
            } catch (e: ApiHttpException) {
                _uiState.update { it.copy(authBusy = false, authError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(authBusy = false, authNetworkError = true) }
            }
        }
    }

    fun acceptParentInvite(
        fullName: String,
        city: String,
        email: String = "",
        phone: String = ""
    ) {
        if (_uiState.value.authBusy) return
        val code = _uiState.value.inviteInputCode.trim()
        val trimmedName = fullName.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(authError = "Please enter your name.") }
            return
        }
        if (code.isEmpty()) {
            _uiState.update {
                it.copy(
                    authStep = AuthStep.PARENT_INVITE_CODE,
                    authError = "Invite code missing. Paste the link again."
                )
            }
            return
        }
        val api = remoteApi ?: run {
            _uiState.update { it.copy(authNetworkError = true) }
            return
        }
        _uiState.update { it.copy(authBusy = true, authError = null, authNetworkError = false) }
        scope.launch {
            try {
                val session = api.acceptParentInvite(
                    code = code,
                    fullName = trimmedName,
                    city = city.trim(),
                    phone = phone.trim(),
                    email = email.trim()
                )
                applyAuthenticatedSession(session, loadCircle = true)
            } catch (e: ApiHttpException) {
                _uiState.update { it.copy(authBusy = false, authError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(authBusy = false, authNetworkError = true) }
            }
        }
    }

    fun createParentInvite() {
        val api = remoteApi ?: return
        if (_uiState.value.authToken.isNullOrBlank()) {
            _uiState.update { it.copy(inviteError = "Sign in with a live family account to create a parent invite link.") }
            return
        }
        _uiState.update { it.copy(inviteBusy = true, inviteError = null) }
        scope.launch {
            try {
                val hintName = _uiState.value.parentName.takeIf { it.isNotBlank() && it != "Your Parent" } ?: ""
                val hintCity = _uiState.value.parentCity
                val created = api.createParentInvite(parentName = hintName, parentCity = hintCity)
                _uiState.update {
                    it.copy(
                        inviteBusy = false,
                        activeInvite = created,
                        inviteError = null
                    )
                }
            } catch (e: UnauthorizedException) {
                clearStoredAuth(e.message)
            } catch (e: ApiHttpException) {
                _uiState.update { it.copy(inviteBusy = false, inviteError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(inviteBusy = false, inviteError = "Could not reach backend server to create invite link.") }
            }
        }
    }

    private fun extractInviteToken(raw: String): String {
        val trimmed = raw.trim()
        val match = Regex("[?&]code=([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE).find(trimmed)
        if (match != null) return match.groupValues[1].uppercase()
        if (trimmed.contains("/invite/", ignoreCase = true)) {
            val tail = trimmed.substringAfterLast("/").substringBefore("?").trim()
            if (tail.isNotBlank()) return tail.uppercase()
        }
        return trimmed.replace(Regex("[^A-Za-z0-9]"), "").uppercase()
    }

    fun demoSignIn(role: AppRole) {
        val api = remoteApi
        if (api == null) {
            signInAs(role)
            return
        }
        _uiState.update { it.copy(authBusy = true, authError = null, authNetworkError = false) }
        scope.launch {
            try {
                val session = api.demoLogin(role)
                applyAuthenticatedSession(session, loadCircle = true)
            } catch (e: ApiHttpException) {
                _uiState.update { it.copy(authBusy = false, authError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(authBusy = false, syncMode = SyncMode.OFFLINE_DEMO) }
                signInAs(role)
            }
        }
    }

    fun stepBackAuth(): Boolean {
        val current = _uiState.value
        if (current.signedIn) return false
        return when (current.authStep) {
            AuthStep.FAMILY_REGISTER -> {
                _uiState.update {
                    it.copy(
                        authStep = AuthStep.OTP,
                        authError = null,
                        authNetworkError = false,
                        authBusy = false
                    )
                }
                true
            }
            AuthStep.PARENT_INVITE_REGISTER -> {
                _uiState.update {
                    it.copy(
                        authStep = AuthStep.PARENT_INVITE_CODE,
                        authError = null,
                        authNetworkError = false,
                        authBusy = false
                    )
                }
                true
            }
            AuthStep.PARENT_INVITE_CODE, AuthStep.OTP -> {
                _uiState.update {
                    it.copy(
                        authStep = AuthStep.IDENTIFIER,
                        devOtpHint = null,
                        authError = null,
                        authNetworkError = false,
                        authBusy = false
                    )
                }
                true
            }
            AuthStep.IDENTIFIER -> false
        }
    }

    fun refreshFromServer() {
        val api = remoteApi ?: return
        if (_uiState.value.authToken.isNullOrBlank()) return
        if (_uiState.value.syncMode != SyncMode.LIVE_NEON) {
            _uiState.update { it.copy(syncMode = SyncMode.CONNECTING) }
        }
        scope.launch {
            try {
                val payload = api.fetchCircle()
                _uiState.update { state ->
                    state.copy(
                        syncMode = SyncMode.LIVE_NEON,
                        syncEndpoint = payload.endpoint,
                        familyName = payload.familyName,
                        familyCity = payload.familyCity,
                        parentName = payload.parentName,
                        parentAge = payload.parentAge,
                        parentCity = payload.parentCity,
                        parentConditions = payload.parentConditions,
                        fhmName = payload.fhmName,
                        fhmPhone = payload.fhmPhone,
                        fhmRole = payload.fhmRole,
                        parentJoined = payload.parentJoined,
                        consent = payload.consent,
                        medications = payload.medications,
                        takenDoseKeys = payload.takenDoseKeys,
                        vitals = payload.vitals,
                        reports = payload.reports,
                        notes = payload.notes,
                        visits = payload.visits,
                        habits = payload.habits,
                        feedPosts = payload.feedPosts,
                        emergencyStatus = payload.emergencyStatus,
                        messages = payload.messages
                    )
                }
            } catch (e: UnauthorizedException) {
                clearStoredAuth(e.message)
            } catch (_: Exception) {
                _uiState.update { it.copy(syncMode = SyncMode.OFFLINE_DEMO) }
            }
        }
    }

    fun selectLanguage(language: AppLanguage) {
        sessionStore?.saveLanguage(language)
        _uiState.update { it.copy(language = language) }
    }

    fun signInAs(role: AppRole) {
        _uiState.update {
            it.copy(
                role = role,
                signedIn = true,
                familyBackStack = listOf(FamilyTab.HOME),
                parentBackStack = listOf(ParentTab.TODAY),
                navDirection = 1
            )
        }
    }

    fun signOut() {
        val api = remoteApi
        val hadToken = !_uiState.value.authToken.isNullOrBlank()
        clearStoredAuth(null)
        if (api != null && hadToken) {
            scope.launch {
                try {
                    api.logout()
                } finally {
                    api.setAuthToken(null)
                }
            }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val appContext = context.applicationContext
                    return AllblueViewModel(
                        remoteApi = AllblueApiClient(),
                        sessionStore = PrefsSessionStore(appContext)
                    ) as T
                }
            }
    }

    fun openFamilyTab(tab: FamilyTab) {
        _uiState.update { state ->
            if (state.currentFamilyTab == tab) return@update state
            val nextStack = (state.familyBackStack + tab).takeLast(20)
            state.copy(familyBackStack = nextStack, navDirection = 1)
        }
    }

    fun openParentTab(tab: ParentTab) {
        _uiState.update { state ->
            if (state.currentParentTab == tab) return@update state
            val nextStack = (state.parentBackStack + tab).takeLast(20)
            state.copy(parentBackStack = nextStack, navDirection = 1)
        }
    }

    /** Pops the active role's tab history; returns to role select if on the root screen. */
    fun navigateBack(): Boolean {
        val current = _uiState.value
        if (!current.signedIn) return false

        _uiState.update { state ->
            if (state.role == AppRole.FAMILY_NRI) {
                if (state.familyBackStack.size > 1) {
                    state.copy(
                        familyBackStack = state.familyBackStack.dropLast(1),
                        navDirection = -1
                    )
                } else {
                    state.copy(signedIn = false, navDirection = -1)
                }
            } else {
                if (state.parentBackStack.size > 1) {
                    state.copy(
                        parentBackStack = state.parentBackStack.dropLast(1),
                        navDirection = -1
                    )
                } else {
                    state.copy(signedIn = false, navDirection = -1)
                }
            }
        }
        return true
    }

    private inline fun launchRemoteSync(crossinline block: suspend (AllblueRemoteApi) -> Unit) {
        val api = remoteApi ?: return
        if (_uiState.value.authToken.isNullOrBlank()) return
        scope.launch {
            try {
                block(api)
                _uiState.update { it.copy(syncMode = SyncMode.LIVE_NEON) }
            } catch (e: UnauthorizedException) {
                clearStoredAuth(e.message)
            } catch (_: Exception) {
                // Keep optimistic UI state and surface offline badge cleanly
            }
        }
    }

    fun toggleDose(doseKey: String) {
        val dose = _uiState.value.doses.firstOrNull { it.key == doseKey }
        val nextTaken = doseKey !in _uiState.value.takenDoseKeys
        _uiState.update { state ->
            val updated = if (nextTaken) state.takenDoseKeys + doseKey else state.takenDoseKeys - doseKey
            state.copy(takenDoseKeys = updated)
        }
        if (dose != null && dose.medication.dbId > 0L) {
            val actor = _uiState.value.role
            launchRemoteSync { api -> api.toggleDose(dose.medication.dbId, dose.slot, nextTaken, actor) }
        }
    }

    fun markDoseTaken(doseKey: String) {
        val dose = _uiState.value.doses.firstOrNull { it.key == doseKey }
        _uiState.update { state ->
            state.copy(takenDoseKeys = state.takenDoseKeys + doseKey)
        }
        if (dose != null && dose.medication.dbId > 0L) {
            val actor = _uiState.value.role
            launchRemoteSync { api -> api.toggleDose(dose.medication.dbId, dose.slot, true, actor) }
        }
    }

    fun toggleHabit(habit: HabitKind) {
        _uiState.update { state ->
            val h = state.habits
            val toggled = when (habit) {
                HabitKind.WATER -> h.copy(water = !h.water)
                HabitKind.WALK -> h.copy(walk = !h.walk)
                HabitKind.STRETCH -> h.copy(stretch = !h.stretch)
            }
            val shouldCelebrate = toggled.water && toggled.walk && toggled.stretch && !toggled.celebrated
            val finalHabits = if (shouldCelebrate) toggled.copy(celebrated = true) else toggled
            val updatedFeed = if (shouldCelebrate) {
                listOf(
                    FeedPost(
                        id = "post-bloom-${state.feedPosts.size + 1}",
                        author = state.parentName.substringBefore(" "),
                        relation = "Bloom",
                        authorPhotoRes = AllblueFixtures.PARENT_PHOTO,
                        photoRes = R.drawable.feed_yoga_home,
                        photoAlt = "Quiet blue hour practice at home",
                        caption = "Water, a walk, and a stretch. That's a full blue hour.",
                        timeAgo = "Just now",
                        hearts = emptyList()
                    )
                ) + state.feedPosts
            } else {
                state.feedPosts
            }
            state.copy(habits = finalHabits, feedPosts = updatedFeed)
        }

        launchRemoteSync { api ->
            api.toggleHabit(habit)
            refreshFromServer()
        }
    }

    fun toggleHeart(postId: String) {
        val target = _uiState.value.feedPosts.firstOrNull { it.id == postId }
        val actorRole = _uiState.value.role
        _uiState.update { state ->
            val actor = state.userDisplayName?.substringBefore(" ")
                ?: if (actorRole == AppRole.FAMILY_NRI) "Priya" else "Kamala"
            val updated = state.feedPosts.map { post ->
                if (post.id != postId) post
                else {
                    val hearts = if (actor in post.hearts) post.hearts - actor else post.hearts + actor
                    post.copy(hearts = hearts)
                }
            }
            state.copy(feedPosts = updated)
        }

        if (target != null && target.dbId > 0L) {
            launchRemoteSync { api -> api.toggleHeart(target.dbId, actorRole) }
        }
    }

    fun toggleConsent(kind: ConsentKind) {
        val current = _uiState.value.consent
        val nextValue = when (kind) {
            ConsentKind.VITALS -> !current.vitals
            ConsentKind.MEDICINES -> !current.medicines
            ConsentKind.CARE_NOTES -> !current.careNotes
            ConsentKind.MOOD -> !current.mood
            ConsentKind.PHOTOS -> !current.photos
        }
        _uiState.update { state ->
            val c = state.consent
            val updated = when (kind) {
                ConsentKind.VITALS -> c.copy(vitals = nextValue)
                ConsentKind.MEDICINES -> c.copy(medicines = nextValue)
                ConsentKind.CARE_NOTES -> c.copy(careNotes = nextValue)
                ConsentKind.MOOD -> c.copy(mood = nextValue)
                ConsentKind.PHOTOS -> c.copy(photos = nextValue)
            }
            state.copy(consent = updated)
        }

        launchRemoteSync { api -> api.toggleConsent(kind, nextValue) }
    }

    fun requestService(service: BookableService) {
        _uiState.update { state ->
            val visit = CareVisit(
                id = "req-${service.id}-${state.visits.size + 1}",
                service = service.name,
                category = "Extra",
                dateLabel = "Tomorrow",
                time = "10:30",
                provider = service.provider,
                status = VisitStatus.SCHEDULED,
                includedInPlan = false
            )
            state.copy(visits = listOf(visit) + state.visits)
        }

        launchRemoteSync { api ->
            api.bookVisit(service)
            refreshFromServer()
        }
    }

    fun startEmergency() {
        _uiState.update { it.copy(emergencyStatus = EmergencyStatus.DISPATCHED) }
        val actor = _uiState.value.role
        launchRemoteSync { api ->
            val status = api.updateSos("start", actor)
            _uiState.update { it.copy(emergencyStatus = status) }
        }
    }

    fun advanceEmergency() {
        _uiState.update { state ->
            val next = when (state.emergencyStatus) {
                EmergencyStatus.IDLE -> EmergencyStatus.DISPATCHED
                EmergencyStatus.DISPATCHED -> EmergencyStatus.EN_ROUTE
                EmergencyStatus.EN_ROUTE -> EmergencyStatus.ON_SCENE
                EmergencyStatus.ON_SCENE -> EmergencyStatus.RESOLVED
                EmergencyStatus.RESOLVED -> EmergencyStatus.RESOLVED
            }
            state.copy(emergencyStatus = next)
        }
        val actor = _uiState.value.role
        launchRemoteSync { api ->
            val status = api.updateSos("advance", actor)
            _uiState.update { it.copy(emergencyStatus = status) }
        }
    }

    fun clearEmergency() {
        _uiState.update { it.copy(emergencyStatus = EmergencyStatus.IDLE) }
        val actor = _uiState.value.role
        launchRemoteSync { api ->
            val status = api.updateSos("clear", actor)
            _uiState.update { it.copy(emergencyStatus = status) }
        }
    }

    fun toggleCallbackRequest() {
        _uiState.update { it.copy(callbackRequested = !it.callbackRequested) }
    }
}
