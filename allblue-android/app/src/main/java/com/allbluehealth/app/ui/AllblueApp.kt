package com.allbluehealth.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.allbluehealth.app.data.AppCopy
import com.allbluehealth.app.model.AppRole
import com.allbluehealth.app.model.AuthStep
import com.allbluehealth.app.ui.components.AllblueTopBar
import com.allbluehealth.app.ui.components.InviteParentDialog
import com.allbluehealth.app.ui.components.PrivacyConsentDialog
import com.allbluehealth.app.ui.motion.AllblueEaseOut
import com.allbluehealth.app.ui.screens.EmergencyScreen
import com.allbluehealth.app.ui.screens.FamilyFeedScreen
import com.allbluehealth.app.ui.screens.FamilyHomeScreen
import com.allbluehealth.app.ui.screens.HealthRecordsScreen
import com.allbluehealth.app.ui.screens.MedicinesScreen
import com.allbluehealth.app.ui.screens.ParentHomeScreen
import com.allbluehealth.app.ui.screens.RoleSelectScreen
import com.allbluehealth.app.ui.screens.VisitsScreen
import com.allbluehealth.app.ui.screens.AllblueSplashScreen
import com.allbluehealth.app.ui.state.AllblueViewModel
import com.allbluehealth.app.ui.state.FamilyTab
import com.allbluehealth.app.ui.state.ParentTab
import com.allbluehealth.app.ui.theme.AllblueBorder
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllbluePrimary
import com.allbluehealth.app.ui.theme.AllblueWash

@Composable
fun AllblueApp(
    pendingInvite: String? = null,
    onInviteConsumed: () -> Unit = {},
    viewModel: AllblueViewModel = viewModel(
        factory = AllblueViewModel.factory(LocalContext.current)
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val copy = AppCopy.forLanguage(state.language)
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }
    var showInviteDialog by rememberSaveable { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(pendingInvite) {
        if (!pendingInvite.isNullOrBlank()) {
            showSplash = false
            viewModel.handleDeepLinkInvite(pendingInvite)
            onInviteConsumed()
        }
    }

    LaunchedEffect(state.showOnboardingInvitePrompt, state.signedIn, state.role) {
        if (state.showOnboardingInvitePrompt && state.signedIn && state.role == AppRole.FAMILY_NRI) {
            showInviteDialog = true
            viewModel.dismissOnboardingInvitePrompt()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state.signedIn, state.authToken) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && state.signedIn && !state.authToken.isNullOrBlank()) {
                viewModel.refreshFromServer()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.signedIn, state.role, state.parentJoined, state.authToken) {
        if (state.signedIn && state.role == AppRole.FAMILY_NRI && !state.parentJoined && !state.authToken.isNullOrBlank()) {
            while (true) {
                delay(8_000L)
                viewModel.refreshFromServer()
            }
        }
    }

    // Walk back through OTP/signup steps or visited dashboard tabs cleanly.
    val handleBack = !showSplash && (
        (state.signedIn && (state.authToken == null || state.canPopTab())) ||
            (!state.signedIn && state.authStep != AuthStep.IDENTIFIER)
        )
    BackHandler(enabled = handleBack) {
        if (state.signedIn) {
            viewModel.navigateBack()
        } else {
            viewModel.stepBackAuth()
        }
    }

    if (showPrivacyDialog) {
        PrivacyConsentDialog(
            copy = copy,
            familyFirstName = state.familyName.substringBefore(" "),
            parentFirstName = state.parentName.substringBefore(" "),
            consent = state.consent,
            syncMode = state.syncMode,
            onRetrySync = viewModel::refreshFromServer,
            onToggleConsent = viewModel::toggleConsent,
            onDismiss = { showPrivacyDialog = false }
        )
    }

    if (showInviteDialog) {
        InviteParentDialog(
            copy = copy,
            invite = state.activeInvite,
            busy = state.inviteBusy,
            error = state.inviteError,
            onRetry = viewModel::createParentInvite,
            onDismiss = { showInviteDialog = false }
        )
    }

    val pendingSwitchCode = state.pendingDeepLinkSwitchCode
    if (!pendingSwitchCode.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = {
                if (!state.deepLinkSwitchBusy) viewModel.dismissDeepLinkInviteSwitch()
            },
            containerColor = Color.White,
            title = {
                Text(
                    text = copy.haveInviteTitle,
                    fontWeight = FontWeight.Bold,
                    color = AllblueInk
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (!state.authToken.isNullOrBlank()) {
                            "Join invite $pendingSwitchCode with your signed-in account, or switch to register a new Parent profile."
                        } else {
                            "Open invite $pendingSwitchCode? This will sign out of your current session so you can register as Parent."
                        },
                        color = AllblueMuted
                    )
                    if (!state.deepLinkSwitchError.isNullOrBlank()) {
                        Text(
                            text = state.deepLinkSwitchError!!,
                            color = Color(0xFFC81E3A),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (!state.authToken.isNullOrBlank()) {
                        Button(
                            onClick = {
                                showInviteDialog = false
                                viewModel.acceptInviteWithCurrentAccount()
                            },
                            enabled = !state.deepLinkSwitchBusy,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = AllbluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            if (state.deepLinkSwitchBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Text(copy.linkCurrentAccountLabel, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                showInviteDialog = false
                                viewModel.confirmDeepLinkInviteSwitch()
                            },
                            enabled = !state.deepLinkSwitchBusy,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(copy.switchAccountForInviteLabel, fontWeight = FontWeight.SemiBold, color = AllblueInk)
                        }
                    }
                }
            },
            confirmButton = {
                if (state.authToken.isNullOrBlank()) {
                    Button(
                        onClick = {
                            showInviteDialog = false
                            viewModel.confirmDeepLinkInviteSwitch()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = AllbluePrimary),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(copy.continueLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissDeepLinkInviteSwitch,
                    enabled = !state.deepLinkSwitchBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(copy.closeLabel, color = AllblueMuted)
                }
            }
        )
    }

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = {
            fadeIn(tween(380, easing = AllblueEaseOut)) togetherWith fadeOut(tween(300, easing = AllblueEaseOut))
        },
        label = "splashTransition"
    ) { splashing ->
        if (splashing) {
            AllblueSplashScreen(
                language = state.language,
                onFinished = { showSplash = false }
            )
        } else {
            AnimatedContent(
                targetState = state.signedIn,
                transitionSpec = {
                    val dir = if (targetState) 1 else -1
                    (slideInHorizontally(
                        animationSpec = tween(360, easing = AllblueEaseOut),
                        initialOffsetX = { fullWidth -> (fullWidth / 4) * dir }
                    ) + fadeIn(tween(320, easing = AllblueEaseOut)))
                        .togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(260, easing = AllblueEaseOut),
                                targetOffsetX = { fullWidth -> -(fullWidth / 6) * dir }
                            ) + fadeOut(tween(220))
                        )
                },
                label = "authShellTransition"
            ) { signedIn ->
        if (!signedIn) {
            Scaffold(containerColor = AllblueGround) { innerPadding ->
                RoleSelectScreen(
                    state = state,
                    onSelectLanguage = viewModel::selectLanguage,
                    onUpdateEmail = viewModel::updateAuthEmail,
                    onRequestOtp = viewModel::requestOtp,
                    onVerifyOtp = viewModel::verifyOtp,
                    onCompleteFamilySignup = viewModel::completeFamilySignup,
                    onOpenInviteJoin = viewModel::openInviteJoin,
                    onUpdateInviteCode = viewModel::updateInviteInputCode,
                    onLookupInvite = { viewModel.lookupInvite() },
                    onAcceptParentInvite = { fullName, city, email ->
                        viewModel.acceptParentInvite(fullName = fullName, city = city, email = email)
                    },
                    onStepBackAuth = { viewModel.stepBackAuth() },
                    onDemoSignIn = viewModel::demoSignIn,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        } else {
            Scaffold(
                containerColor = AllblueGround,
                bottomBar = {
                    Column {
                        HorizontalDivider(color = AllblueBorder, thickness = 1.dp)
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 0.dp
                        ) {
                            val itemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AllbluePrimary,
                                selectedTextColor = AllblueInk,
                                indicatorColor = AllblueWash,
                                unselectedIconColor = AllblueMuted,
                                unselectedTextColor = AllblueMuted
                            )
                            if (state.role == AppRole.FAMILY_NRI) {
                                FamilyTab.entries.forEach { tab ->
                                    val label = when (tab) {
                                        FamilyTab.HOME -> copy.navHome
                                        FamilyTab.HEALTH -> copy.navHealth
                                        FamilyTab.MEDS -> copy.navMeds
                                        FamilyTab.VISITS -> copy.navVisits
                                        FamilyTab.SOS -> copy.navSos
                                    }
                                    val selected = state.currentFamilyTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.openFamilyTab(tab) },
                                        colors = itemColors,
                                        icon = { Icon(familyTabIcon(tab), contentDescription = label) },
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        }
                                    )
                                }
                            } else {
                                ParentTab.entries.forEach { tab ->
                                    val label = when (tab) {
                                        ParentTab.TODAY -> copy.navToday
                                        ParentTab.MEDS -> copy.navMeds
                                        ParentTab.PHOTOS -> copy.navPhotos
                                        ParentTab.HELP -> copy.navHelp
                                    }
                                    val selected = state.currentParentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.openParentTab(tab) },
                                        colors = itemColors,
                                        icon = { Icon(parentTabIcon(tab), contentDescription = label) },
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AllblueTopBar(
                        language = state.language,
                        switchLabel = if (state.authToken != null) copy.signOutAction else copy.signOut,
                        privacyLabel = copy.privacyLabel,
                        onSelectLanguage = viewModel::selectLanguage,
                        onOpenPrivacy = { showPrivacyDialog = true },
                        onSwitchRole = viewModel::signOut
                    )

                    if (state.role == AppRole.FAMILY_NRI) {
                        AnimatedContent(
                            targetState = state.currentFamilyTab,
                            transitionSpec = {
                                val dir = state.navDirection
                                (slideInHorizontally(
                                    animationSpec = tween(320, easing = AllblueEaseOut),
                                    initialOffsetX = { (it / 5) * dir }
                                ) + fadeIn(tween(280, easing = AllblueEaseOut)))
                                    .togetherWith(
                                        slideOutHorizontally(
                                            animationSpec = tween(220, easing = AllblueEaseOut),
                                            targetOffsetX = { -(it / 8) * dir }
                                        ) + fadeOut(tween(180))
                                    )
                            },
                            label = "familyTabTransition"
                        ) { tab ->
                            when (tab) {
                                FamilyTab.HOME -> FamilyHomeScreen(
                                    state = state,
                                    onOpenHealth = { viewModel.openFamilyTab(FamilyTab.HEALTH) },
                                    onOpenMeds = { viewModel.openFamilyTab(FamilyTab.MEDS) },
                                    onOpenVisits = { viewModel.openFamilyTab(FamilyTab.VISITS) },
                                    onInviteParent = {
                                        viewModel.createParentInvite()
                                        showInviteDialog = true
                                    },
                                    onRefreshCircle = viewModel::refreshFromServer
                                )
                                FamilyTab.HEALTH -> HealthRecordsScreen(state = state)
                                FamilyTab.MEDS -> MedicinesScreen(
                                    state = state,
                                    elderMode = false,
                                    onToggleDose = viewModel::toggleDose
                                )
                                FamilyTab.VISITS -> VisitsScreen(
                                    state = state,
                                    onRequestService = viewModel::requestService
                                )
                                FamilyTab.SOS -> EmergencyScreen(
                                    state = state,
                                    elderMode = false,
                                    onStartEmergency = viewModel::startEmergency,
                                    onAdvanceEmergency = viewModel::advanceEmergency,
                                    onClearEmergency = viewModel::clearEmergency,
                                    onToggleCallback = viewModel::toggleCallbackRequest
                                )
                            }
                        }
                    } else {
                        AnimatedContent(
                            targetState = state.currentParentTab,
                            transitionSpec = {
                                val dir = state.navDirection
                                (slideInHorizontally(
                                    animationSpec = tween(320, easing = AllblueEaseOut),
                                    initialOffsetX = { (it / 5) * dir }
                                ) + fadeIn(tween(280, easing = AllblueEaseOut)))
                                    .togetherWith(
                                        slideOutHorizontally(
                                            animationSpec = tween(220, easing = AllblueEaseOut),
                                            targetOffsetX = { -(it / 8) * dir }
                                        ) + fadeOut(tween(180))
                                    )
                            },
                            label = "parentTabTransition"
                        ) { tab ->
                            when (tab) {
                                ParentTab.TODAY -> ParentHomeScreen(
                                    state = state,
                                    onMarkDoseTaken = viewModel::markDoseTaken,
                                    onToggleHabit = viewModel::toggleHabit,
                                    onOpenHelp = { viewModel.openParentTab(ParentTab.HELP) },
                                    onOpenPrivacy = { showPrivacyDialog = true }
                                )
                                ParentTab.MEDS -> MedicinesScreen(
                                    state = state,
                                    elderMode = true,
                                    onToggleDose = viewModel::toggleDose
                                )
                                ParentTab.PHOTOS -> FamilyFeedScreen(
                                    state = state,
                                    onToggleHeart = viewModel::toggleHeart
                                )
                                ParentTab.HELP -> EmergencyScreen(
                                    state = state,
                                    elderMode = true,
                                    onStartEmergency = viewModel::startEmergency,
                                    onAdvanceEmergency = viewModel::advanceEmergency,
                                    onClearEmergency = viewModel::clearEmergency,
                                    onToggleCallback = viewModel::toggleCallbackRequest
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
    }
}

private fun familyTabIcon(tab: FamilyTab): ImageVector = when (tab) {
    FamilyTab.HOME -> Icons.Rounded.Home
    FamilyTab.HEALTH -> Icons.Rounded.Favorite
    FamilyTab.MEDS -> Icons.Rounded.Medication
    FamilyTab.VISITS -> Icons.Rounded.CalendarMonth
    FamilyTab.SOS -> Icons.Rounded.Warning
}

private fun parentTabIcon(tab: ParentTab): ImageVector = when (tab) {
    ParentTab.TODAY -> Icons.Rounded.Home
    ParentTab.MEDS -> Icons.Rounded.Medication
    ParentTab.PHOTOS -> Icons.Rounded.PhotoLibrary
    ParentTab.HELP -> Icons.Rounded.LocalHospital
}
