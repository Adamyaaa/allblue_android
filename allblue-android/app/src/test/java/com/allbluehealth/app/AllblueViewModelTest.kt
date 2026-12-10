package com.allbluehealth.app

import com.allbluehealth.app.data.AllblueFixtures
import com.allbluehealth.app.data.AllblueRemoteApi
import com.allbluehealth.app.data.ApiHttpException
import com.allbluehealth.app.data.InMemorySessionStore
import com.allbluehealth.app.data.RemoteCirclePayload
import com.allbluehealth.app.data.UnauthorizedException
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.model.AppRole
import com.allbluehealth.app.model.AuthSessionResult
import com.allbluehealth.app.model.AuthStep
import com.allbluehealth.app.model.AuthUserSummary
import com.allbluehealth.app.model.BookableService
import com.allbluehealth.app.model.CareVisit
import com.allbluehealth.app.model.ConsentKind
import com.allbluehealth.app.model.DailyHabits
import com.allbluehealth.app.model.EmergencyStatus
import com.allbluehealth.app.model.MedSlot
import com.allbluehealth.app.model.OtpChallengeResult
import com.allbluehealth.app.model.ParentConsent
import com.allbluehealth.app.model.ParentInviteCreated
import com.allbluehealth.app.model.ParentInvitePreview
import com.allbluehealth.app.model.SyncMode
import com.allbluehealth.app.model.VerifyOtpResult
import com.allbluehealth.app.ui.state.AllblueViewModel
import com.allbluehealth.app.ui.state.FamilyTab
import com.allbluehealth.app.ui.state.HabitKind
import com.allbluehealth.app.ui.state.ParentTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AllblueViewModelTest {
    private fun createOfflineVm() = AllblueViewModel(remoteApi = null)

    @Test
    fun `completing all three daily habits celebrates and posts to family feed`() {
        val vm = createOfflineVm()
        val initialPosts = vm.uiState.value.feedPosts.size

        vm.toggleHabit(HabitKind.WALK)
        assertFalse(vm.uiState.value.habits.celebrated)

        vm.toggleHabit(HabitKind.STRETCH)
        assertTrue(vm.uiState.value.habits.celebrated)
        assertEquals(initialPosts + 1, vm.uiState.value.feedPosts.size)
        assertEquals("Bloom", vm.uiState.value.feedPosts.first().relation)
    }

    @Test
    fun `marking dose updates pending dose list`() {
        val vm = createOfflineVm()
        val firstDose = vm.uiState.value.nextPendingDose!!

        vm.markDoseTaken(firstDose.key)
        assertTrue(firstDose.key in vm.uiState.value.takenDoseKeys)
        assertTrue(vm.uiState.value.nextPendingDose?.key != firstDose.key)
    }

    @Test
    fun `emergency workflow progresses through statuses`() {
        val vm = createOfflineVm()
        vm.signInAs(AppRole.FAMILY_NRI)
        vm.startEmergency()
        assertEquals(EmergencyStatus.DISPATCHED, vm.uiState.value.emergencyStatus)

        vm.advanceEmergency()
        assertEquals(EmergencyStatus.EN_ROUTE, vm.uiState.value.emergencyStatus)

        vm.advanceEmergency()
        assertEquals(EmergencyStatus.ON_SCENE, vm.uiState.value.emergencyStatus)

        vm.advanceEmergency()
        assertEquals(EmergencyStatus.RESOLVED, vm.uiState.value.emergencyStatus)

        vm.clearEmergency()
        assertEquals(EmergencyStatus.IDLE, vm.uiState.value.emergencyStatus)
    }

    @Test
    fun `requesting extra service adds scheduled visit at top`() {
        val vm = createOfflineVm()
        val service = AllblueFixtures.bookableServices.first()
        val initialCount = vm.uiState.value.visits.size

        vm.requestService(service)
        assertEquals(initialCount + 1, vm.uiState.value.visits.size)
        assertEquals(service.name, vm.uiState.value.visits.first().service)
    }

    @Test
    fun `toggling parent consent flips individual sharing preferences`() {
        val vm = createOfflineVm()
        assertTrue(vm.uiState.value.consent.vitals)
        assertFalse(vm.uiState.value.consent.mood)

        vm.toggleConsent(ConsentKind.VITALS)
        vm.toggleConsent(ConsentKind.MOOD)

        assertFalse(vm.uiState.value.consent.vitals)
        assertTrue(vm.uiState.value.consent.mood)
    }

    @Test
    fun `back navigation walks back through visited tabs before role select`() {
        val vm = createOfflineVm()
        assertFalse(vm.navigateBack())

        vm.signInAs(AppRole.FAMILY_NRI)
        assertEquals(FamilyTab.HOME, vm.uiState.value.currentFamilyTab)

        vm.openFamilyTab(FamilyTab.MEDS)
        vm.openFamilyTab(FamilyTab.VISITS)
        assertEquals(FamilyTab.VISITS, vm.uiState.value.currentFamilyTab)

        assertTrue(vm.navigateBack())
        assertEquals(FamilyTab.MEDS, vm.uiState.value.currentFamilyTab)

        assertTrue(vm.navigateBack())
        assertEquals(FamilyTab.HOME, vm.uiState.value.currentFamilyTab)

        assertTrue(vm.navigateBack())
        assertFalse(vm.uiState.value.signedIn)
    }

    @Test
    fun `parent back navigation returns to today before role select`() {
        val vm = createOfflineVm()
        vm.signInAs(AppRole.PARENT_ELDER)
        vm.openParentTab(ParentTab.MEDS)
        assertEquals(ParentTab.MEDS, vm.uiState.value.currentParentTab)

        assertTrue(vm.navigateBack())
        assertEquals(ParentTab.TODAY, vm.uiState.value.currentParentTab)
        assertTrue(vm.uiState.value.signedIn)

        assertTrue(vm.navigateBack())
        assertFalse(vm.uiState.value.signedIn)
    }

    @Test
    fun `otp sign-in verifies code persists token and loads live circle`() {
        val store = InMemorySessionStore()
        val fakeApi = FakeAuthRemoteApi()
        val vm = AllblueViewModel(
            remoteApi = fakeApi,
            sessionStore = store,
            ioScope = CoroutineScope(Dispatchers.Unconfined)
        )

        vm.updateAuthIdentifier("priya.demo@allbluehealth.com")
        vm.requestOtp()

        assertEquals(AuthStep.OTP, vm.uiState.value.authStep)
        assertEquals("482910", vm.uiState.value.devOtpHint)

        vm.verifyOtp("482910")

        assertTrue(vm.uiState.value.signedIn)
        assertEquals(AppRole.FAMILY_NRI, vm.uiState.value.role)
        assertEquals("tok-otp-123", store.getToken())
        assertEquals(AppRole.FAMILY_NRI, store.getRole())
        assertEquals(SyncMode.LIVE_NEON, vm.uiState.value.syncMode)

        vm.signOut()
        assertFalse(vm.uiState.value.signedIn)
        assertNull(store.getToken())
        assertTrue(fakeApi.logoutCalled)
    }

    @Test
    fun `new user otp enters signup profile and supports step-back navigation`() {
        val store = InMemorySessionStore()
        val fakeApi = FakeAuthRemoteApi(needsProfileOnVerify = true)
        val vm = AllblueViewModel(
            remoteApi = fakeApi,
            sessionStore = store,
            ioScope = CoroutineScope(Dispatchers.Unconfined)
        )

        vm.updateAuthIdentifier("+919900112233")
        vm.requestOtp()
        assertEquals(AuthStep.OTP, vm.uiState.value.authStep)

        vm.verifyOtp("482910")
        assertEquals(AuthStep.FAMILY_REGISTER, vm.uiState.value.authStep)

        assertTrue(vm.stepBackAuth())
        assertEquals(AuthStep.OTP, vm.uiState.value.authStep)

        vm.verifyOtp("482910")
        vm.completeFamilySignup(
            fullName = "Arjun Rao",
            city = "London",
            parentName = "Lakshmi Rao",
            parentCity = "Vijayawada"
        )

        assertTrue(vm.uiState.value.signedIn)
        assertEquals(AppRole.FAMILY_NRI, vm.uiState.value.role)
        assertEquals("Arjun Rao", vm.uiState.value.userDisplayName)
        assertEquals("tok-signup-456", store.getToken())
        assertTrue(vm.uiState.value.showOnboardingInvitePrompt)
        assertEquals("AB7K9M2P", vm.uiState.value.activeInvite?.code)

        vm.dismissOnboardingInvitePrompt()
        assertFalse(vm.uiState.value.showOnboardingInvitePrompt)
    }

    @Test
    fun `parent invite deep link validates and registers user strictly as parent`() {
        val store = InMemorySessionStore()
        val fakeApi = FakeAuthRemoteApi()
        val vm = AllblueViewModel(
            remoteApi = fakeApi,
            sessionStore = store,
            ioScope = CoroutineScope(Dispatchers.Unconfined)
        )

        vm.handleDeepLinkInvite("https://allbluehealth.com/invite?code=ab7k9m2p")
        assertEquals(AuthStep.PARENT_INVITE_REGISTER, vm.uiState.value.authStep)
        assertEquals("Priya Mehta", vm.uiState.value.invitePreview?.familyName)

        assertTrue(vm.stepBackAuth())
        assertEquals(AuthStep.PARENT_INVITE_CODE, vm.uiState.value.authStep)

        vm.lookupInvite("AB7K9M2P")
        vm.acceptParentInvite(
            fullName = "Kamala Mehta",
            city = "Hyderabad",
            email = "kamala.mehta@example.com",
            phone = "+919876544120"
        )

        assertTrue(vm.uiState.value.signedIn)
        assertEquals(AppRole.PARENT_ELDER, vm.uiState.value.role)
        assertEquals("Kamala Mehta", vm.uiState.value.userDisplayName)
        assertEquals("tok-parent-invite", store.getToken())
        assertEquals("kamala.mehta@example.com", fakeApi.lastAcceptedEmail)
    }

    @Test
    fun `signed-in user can link current account directly to family invite`() {
        val store = InMemorySessionStore()
        val fakeApi = FakeAuthRemoteApi()
        val vm = AllblueViewModel(
            remoteApi = fakeApi,
            sessionStore = store,
            ioScope = CoroutineScope(Dispatchers.Unconfined)
        )

        vm.demoSignIn(AppRole.FAMILY_NRI)
        assertTrue(vm.uiState.value.signedIn)

        vm.handleDeepLinkInvite("https://allblue-android.onrender.com/invite?code=AB7K9M2P")
        assertEquals("AB7K9M2P", vm.uiState.value.pendingDeepLinkSwitchCode)

        vm.acceptInviteWithCurrentAccount()
        assertTrue(vm.uiState.value.signedIn)
        assertEquals(AppRole.PARENT_ELDER, vm.uiState.value.role)
        assertTrue(vm.uiState.value.parentJoined)
        assertNull(vm.uiState.value.pendingDeepLinkSwitchCode)
        assertTrue(fakeApi.lastAcceptUsedCurrentAccount)
    }

    @Test
    fun `opening invite link while signed in prompts before switching to invite flow`() {
        val store = InMemorySessionStore()
        val fakeApi = FakeAuthRemoteApi()
        val vm = AllblueViewModel(
            remoteApi = fakeApi,
            sessionStore = store,
            ioScope = CoroutineScope(Dispatchers.Unconfined)
        )

        vm.demoSignIn(AppRole.FAMILY_NRI)
        assertTrue(vm.uiState.value.signedIn)

        vm.handleDeepLinkInvite("https://allblue-android.onrender.com/invite?code=AB7K9M2P")
        assertTrue(vm.uiState.value.signedIn)
        assertEquals("AB7K9M2P", vm.uiState.value.pendingDeepLinkSwitchCode)

        vm.confirmDeepLinkInviteSwitch()
        assertFalse(vm.uiState.value.signedIn)
        assertNull(vm.uiState.value.pendingDeepLinkSwitchCode)
        assertEquals(AuthStep.PARENT_INVITE_REGISTER, vm.uiState.value.authStep)
    }

    @Test
    fun `expired stored token clears session back to identifier step`() {
        val store = InMemorySessionStore(initialToken = "stale-tok", initialRole = AppRole.PARENT_ELDER)
        val fakeApi = FakeAuthRemoteApi(failMeWithUnauthorized = true)
        val vm = AllblueViewModel(
            remoteApi = fakeApi,
            sessionStore = store,
            ioScope = CoroutineScope(Dispatchers.Unconfined)
        )

        assertFalse(vm.uiState.value.signedIn)
        assertEquals(AuthStep.IDENTIFIER, vm.uiState.value.authStep)
        assertNull(store.getToken())
        assertTrue(vm.uiState.value.authError?.contains("expired", ignoreCase = true) == true)
    }

    @Test
    fun `demo sign-in falls back to offline demo when backend is unreachable`() {
        val store = InMemorySessionStore()
        val fakeApi = FakeAuthRemoteApi(failNetworkOnDemo = true)
        val vm = AllblueViewModel(
            remoteApi = fakeApi,
            sessionStore = store,
            ioScope = CoroutineScope(Dispatchers.Unconfined)
        )

        vm.demoSignIn(AppRole.PARENT_ELDER)

        assertTrue(vm.uiState.value.signedIn)
        assertEquals(AppRole.PARENT_ELDER, vm.uiState.value.role)
        assertEquals(SyncMode.OFFLINE_DEMO, vm.uiState.value.syncMode)
        assertNull(vm.uiState.value.authToken)
    }

    @Test
    fun `demo sign-in shows server error when backend disables demo auth`() {
        val store = InMemorySessionStore()
        val fakeApi = FakeAuthRemoteApi(demoForbiddenError = "Demo sign-in is disabled.")
        val vm = AllblueViewModel(
            remoteApi = fakeApi,
            sessionStore = store,
            ioScope = CoroutineScope(Dispatchers.Unconfined)
        )

        vm.demoSignIn(AppRole.FAMILY_NRI)

        assertFalse(vm.uiState.value.signedIn)
        assertEquals("Demo sign-in is disabled.", vm.uiState.value.authError)
    }

    @Test
    fun `phone and email fields stay mutually exclusive and sync identifier`() {
        val vm = createOfflineVm()
        vm.updateAuthPhone("+919876544120")
        assertEquals("+919876544120", vm.uiState.value.authPhoneInput)
        assertEquals("", vm.uiState.value.authEmailInput)
        assertEquals("+919876544120", vm.uiState.value.authIdentifier)

        vm.updateAuthEmail("priya.demo@allbluehealth.com")
        assertEquals("", vm.uiState.value.authPhoneInput)
        assertEquals("priya.demo@allbluehealth.com", vm.uiState.value.authEmailInput)
        assertEquals("priya.demo@allbluehealth.com", vm.uiState.value.authIdentifier)
    }
}

private class FakeAuthRemoteApi(
    private val needsProfileOnVerify: Boolean = false,
    private val failMeWithUnauthorized: Boolean = false,
    private val failNetworkOnDemo: Boolean = false,
    private val demoForbiddenError: String? = null
) : AllblueRemoteApi {
    var currentToken: String? = null
    var logoutCalled: Boolean = false
    var lastAcceptedEmail: String? = null
    var lastAcceptUsedCurrentAccount: Boolean = false

    override fun setAuthToken(token: String?) {
        currentToken = token
    }

    override suspend fun requestOtp(identifier: String): OtpChallengeResult = OtpChallengeResult(
        identifier = identifier,
        channel = if ("@" in identifier) "email" else "phone",
        devCode = "482910"
    )

    override suspend fun verifyOtp(identifier: String, code: String, deviceLabel: String): VerifyOtpResult =
        if (needsProfileOnVerify) {
            VerifyOtpResult(
                needsProfile = true,
                token = null,
                circleId = null,
                user = null,
                identifier = identifier,
                channel = "phone",
                signupTicket = "ticket-xyz"
            )
        } else {
            VerifyOtpResult(
                needsProfile = false,
                token = "tok-otp-123",
                circleId = 1L,
                user = AuthUserSummary(1L, "Priya Mehta", AppRole.FAMILY_NRI, "Singapore", AppLanguage.EN),
                identifier = null,
                channel = null,
                signupTicket = null
            )
        }

    override suspend fun completeSignup(
        signupTicket: String,
        fullName: String,
        role: AppRole,
        city: String,
        parentName: String,
        parentCity: String,
        deviceLabel: String
    ): AuthSessionResult = AuthSessionResult(
        token = "tok-signup-456",
        circleId = 2L,
        user = AuthUserSummary(2L, fullName, role, city, AppLanguage.EN)
    )

    override suspend fun createParentInvite(parentName: String, parentCity: String): ParentInviteCreated =
        ParentInviteCreated(
            code = "AB7K9M2P",
            shareUrl = "https://allbluehealth.com/invite?code=AB7K9M2P",
            appUrl = "allblue://invite?code=AB7K9M2P",
            circleTitle = "Arjun's Family Circle",
            familyName = "Arjun Rao",
            parentNameHint = parentName.ifBlank { "Lakshmi Rao" },
            parentCityHint = parentCity.ifBlank { "Vijayawada" }
        )

    override suspend fun previewParentInvite(code: String): ParentInvitePreview = ParentInvitePreview(
        code = code.uppercase(),
        circleTitle = "Mehta Family Circle",
        familyName = "Priya Mehta",
        parentNameHint = "Kamala Mehta",
        parentCityHint = "Hyderabad"
    )

    override suspend fun acceptParentInvite(
        code: String,
        fullName: String,
        city: String,
        phone: String,
        email: String,
        deviceLabel: String,
        useCurrentAccount: Boolean
    ): AuthSessionResult {
        lastAcceptedEmail = email
        lastAcceptUsedCurrentAccount = useCurrentAccount
        return AuthSessionResult(
            token = "tok-parent-invite",
            circleId = 1L,
            user = AuthUserSummary(9L, fullName.ifBlank { "Kamala Mehta" }, AppRole.PARENT_ELDER, city, AppLanguage.EN)
        )
    }

    override suspend fun demoLogin(role: AppRole, deviceLabel: String): AuthSessionResult {
        if (demoForbiddenError != null) throw ApiHttpException(403, demoForbiddenError)
        if (failNetworkOnDemo) throw IOException("Connection refused")
        return AuthSessionResult(
            token = "tok-demo-789",
            circleId = 1L,
            user = AuthUserSummary(1L, "Priya Mehta", role, "Singapore", AppLanguage.EN)
        )
    }

    override suspend fun fetchMe(): AuthSessionResult {
        if (failMeWithUnauthorized) throw UnauthorizedException("Session expired")
        return AuthSessionResult(
            token = currentToken ?: "",
            circleId = 1L,
            user = AuthUserSummary(1L, "Priya Mehta", AppRole.FAMILY_NRI, "Singapore", AppLanguage.EN)
        )
    }

    override suspend fun logout() {
        logoutCalled = true
    }

    override suspend fun fetchCircle(): RemoteCirclePayload = RemoteCirclePayload(
        endpoint = "http://127.0.0.1:3001",
        familyName = AllblueFixtures.FAMILY_USER_NAME,
        familyCity = AllblueFixtures.FAMILY_USER_CITY,
        parentName = AllblueFixtures.PARENT_NAME,
        parentAge = AllblueFixtures.PARENT_AGE,
        parentCity = AllblueFixtures.PARENT_CITY,
        parentConditions = AllblueFixtures.PARENT_CONDITIONS,
        fhmName = AllblueFixtures.FHM_NAME,
        fhmPhone = AllblueFixtures.FHM_PHONE,
        fhmRole = AllblueFixtures.FHM_ROLE,
        consent = ParentConsent(),
        medications = AllblueFixtures.medications,
        takenDoseKeys = emptySet(),
        vitals = AllblueFixtures.vitals,
        reports = AllblueFixtures.reports,
        notes = AllblueFixtures.notes,
        visits = AllblueFixtures.initialVisits,
        habits = DailyHabits(),
        feedPosts = AllblueFixtures.initialFeed,
        emergencyStatus = EmergencyStatus.IDLE,
        messages = emptyList()
    )

    override suspend fun toggleDose(medicationId: Long, slot: MedSlot, taken: Boolean, actorRole: AppRole) = Unit
    override suspend fun toggleHabit(habit: HabitKind): DailyHabits = DailyHabits()
    override suspend fun toggleConsent(kind: ConsentKind, value: Boolean) = Unit
    override suspend fun bookVisit(service: BookableService): CareVisit = AllblueFixtures.initialVisits.first()
    override suspend fun toggleHeart(postId: Long, actorRole: AppRole) = Unit
    override suspend fun updateSos(action: String, actorRole: AppRole): EmergencyStatus = EmergencyStatus.IDLE
}
