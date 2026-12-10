package com.allbluehealth.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.BuildConfig
import com.allbluehealth.app.data.AllblueFixtures
import com.allbluehealth.app.data.AppCopy
import com.allbluehealth.app.data.LocalizedCopy
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.model.AppRole
import com.allbluehealth.app.model.AuthStep
import com.allbluehealth.app.ui.components.AllblueCard
import com.allbluehealth.app.ui.components.AllblueLogoMark
import com.allbluehealth.app.ui.components.AvatarBadge
import com.allbluehealth.app.ui.components.LanguagePill
import com.allbluehealth.app.ui.components.openUrl
import com.allbluehealth.app.ui.motion.AllblueEaseOut
import com.allbluehealth.app.ui.motion.BreathingHalo
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.state.AllblueUiState
import com.allbluehealth.app.ui.theme.AllblueBorder
import com.allbluehealth.app.ui.theme.AllblueDisplayFamily
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueIce
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMonoFamily
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllbluePastel
import com.allbluehealth.app.ui.theme.AllbluePrimary
import com.allbluehealth.app.ui.theme.AllblueSos
import com.allbluehealth.app.ui.theme.AllblueSosSoft
import com.allbluehealth.app.ui.theme.AllblueWash

@Composable
fun RoleSelectScreen(
    state: AllblueUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUpdatePhone: (String) -> Unit,
    onUpdateEmail: (String) -> Unit,
    onRequestOtp: () -> Unit,
    onVerifyOtp: (String) -> Unit,
    onCompleteFamilySignup: (fullName: String, city: String, parentName: String, parentCity: String) -> Unit,
    onOpenInviteJoin: () -> Unit,
    onUpdateInviteCode: (String) -> Unit,
    onLookupInvite: () -> Unit,
    onAcceptParentInvite: (fullName: String, city: String, phone: String) -> Unit,
    onStepBackAuth: () -> Unit,
    onDemoSignIn: (AppRole) -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = AppCopy.forLanguage(state.language)
    val context = LocalContext.current
    val scroll = rememberScrollState()

    var otpCode by rememberSaveable { mutableStateOf("") }
    var signupName by rememberSaveable { mutableStateOf("") }
    var signupCity by rememberSaveable { mutableStateOf("") }
    var signupParentName by rememberSaveable { mutableStateOf("") }
    var signupParentCity by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AllblueWash, AllblueGround, AllblueGround)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .softIn(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center) {
                        BreathingHalo(
                            color = AllbluePastel,
                            size = 52.dp
                        )
                        AllblueLogoMark(size = 36.dp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "allblue",
                        fontFamily = AllblueDisplayFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = AllblueInk
                    )
                }

                LanguagePill(
                    selected = state.language,
                    onSelect = onSelectLanguage
                )
            }

            Column(
                modifier = Modifier.softIn(1),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = copy.tagline,
                    style = MaterialTheme.typography.headlineLarge,
                    color = AllblueInk
                )
                Text(
                    text = copy.roleIntro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }

            AuthCard(
                state = state,
                copy = copy,
                otpCode = otpCode,
                onOtpCodeChange = { next ->
                    if (next.length <= 6 && next.all { it.isDigit() }) {
                        otpCode = next
                    }
                },
                signupName = signupName,
                onSignupNameChange = { signupName = it },
                signupCity = signupCity,
                onSignupCityChange = { signupCity = it },
                signupParentName = signupParentName,
                onSignupParentNameChange = { signupParentName = it },
                signupParentCity = signupParentCity,
                onSignupParentCityChange = { signupParentCity = it },
                onUpdatePhone = onUpdatePhone,
                onUpdateEmail = onUpdateEmail,
                onRequestOtp = {
                    otpCode = ""
                    onRequestOtp()
                },
                onVerifyOtp = { onVerifyOtp(otpCode) },
                onCompleteFamilySignup = {
                    onCompleteFamilySignup(signupName, signupCity, signupParentName, signupParentCity)
                },
                onUpdateInviteCode = onUpdateInviteCode,
                onLookupInvite = onLookupInvite,
                onAcceptParentInvite = onAcceptParentInvite,
                onStepBackAuth = onStepBackAuth
            )

            if (state.authStep == AuthStep.IDENTIFIER) {
                AllblueCard(
                    modifier = Modifier.softIn(3),
                    containerColor = AllblueWash,
                    borderColor = AllbluePrimary.copy(alpha = 0.25f),
                    shadowElevation = 1.dp,
                    onClick = if (!state.authBusy) onOpenInviteJoin else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(1.dp, AllblueBorder),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = AllbluePrimary
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = copy.haveInviteTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = AllblueInk
                            )
                            Text(
                                text = copy.haveInviteSub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AllblueMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = AllbluePrimary
                        )
                    }
                }
            }

            if (BuildConfig.SHOW_DEMO_MODE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .softIn(3),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = AllblueBorder)
                    Text(
                        text = copy.orTryDemoLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AllblueMuted
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = AllblueBorder)
                }

                RoleOptionCard(
                    title = "${AllblueFixtures.FAMILY_USER_NAME} · ${copy.forYouTitle}",
                    subtitle = "Singapore · Checking on Kamala in Hyderabad",
                    initials = "PM",
                    photoRes = AllblueFixtures.FAMILY_PHOTO,
                    badgeText = copy.forYouTitle,
                    enabled = !state.authBusy,
                    onClick = { onDemoSignIn(AppRole.FAMILY_NRI) },
                    modifier = Modifier.softIn(4)
                )

                RoleOptionCard(
                    title = "${AllblueFixtures.PARENT_NAME} · ${copy.forThemTitle}",
                    subtitle = "Banjara Hills · Large text, simple taps & SOS",
                    initials = "KM",
                    photoRes = AllblueFixtures.PARENT_PHOTO,
                    badgeText = copy.forThemTitle,
                    enabled = !state.authBusy,
                    onClick = { onDemoSignIn(AppRole.PARENT_ELDER) },
                    modifier = Modifier.softIn(5)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(
                    onClick = { openUrl(context, AllblueFixtures.PRIVACY_URL) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(copy.privacyPolicy, color = AllbluePrimary, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = { openUrl(context, AllblueFixtures.TERMS_URL) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(copy.termsLabel, color = AllbluePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AuthCard(
    state: AllblueUiState,
    copy: LocalizedCopy,
    otpCode: String,
    onOtpCodeChange: (String) -> Unit,
    signupName: String,
    onSignupNameChange: (String) -> Unit,
    signupCity: String,
    onSignupCityChange: (String) -> Unit,
    signupParentName: String,
    onSignupParentNameChange: (String) -> Unit,
    signupParentCity: String,
    onSignupParentCityChange: (String) -> Unit,
    onUpdatePhone: (String) -> Unit,
    onUpdateEmail: (String) -> Unit,
    onRequestOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onCompleteFamilySignup: () -> Unit,
    onUpdateInviteCode: (String) -> Unit,
    onLookupInvite: () -> Unit,
    onAcceptParentInvite: (fullName: String, city: String, phone: String) -> Unit,
    onStepBackAuth: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AllbluePrimary,
        unfocusedBorderColor = AllblueBorder,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        focusedTextColor = AllblueInk,
        unfocusedTextColor = AllblueInk
    )

    AllblueCard(
        modifier = Modifier.softIn(2),
        containerColor = Color.White,
        borderColor = AllblueBorder,
        shadowElevation = 3.dp
    ) {
        AnimatedContent(
            targetState = state.authStep,
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                val dir = if (forward) 1 else -1
                (slideInHorizontally(
                    animationSpec = tween(280, easing = AllblueEaseOut),
                    initialOffsetX = { (it / 4) * dir }
                ) + fadeIn(tween(240, easing = AllblueEaseOut)))
                    .togetherWith(
                        slideOutHorizontally(
                            animationSpec = tween(200, easing = AllblueEaseOut),
                            targetOffsetX = { -(it / 6) * dir }
                        ) + fadeOut(tween(160))
                    )
            },
            label = "authStepTransition"
        ) { step ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    AuthStep.IDENTIFIER -> {
                        Text(
                            text = copy.signInTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = AllblueInk
                        )

                        OutlinedTextField(
                            value = state.authPhoneInput,
                            onValueChange = onUpdatePhone,
                            label = {
                                Text(
                                    text = copy.phoneLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = {
                                Text(
                                    text = copy.phoneHint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = AllblueMuted.copy(alpha = 0.72f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = AllblueMuted
                                )
                            },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onRequestOtp() }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = AllblueBorder)
                            Surface(
                                shape = CircleShape,
                                color = AllblueGround,
                                border = BorderStroke(1.dp, AllblueBorder)
                            ) {
                                Text(
                                    text = copy.orLabel.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AllblueMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            HorizontalDivider(modifier = Modifier.weight(1f), color = AllblueBorder)
                        }

                        OutlinedTextField(
                            value = state.authEmailInput,
                            onValueChange = onUpdateEmail,
                            label = {
                                Text(
                                    text = copy.emailLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = {
                                Text(
                                    text = copy.emailHint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = AllblueMuted.copy(alpha = 0.72f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = AllblueMuted
                                )
                            },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onRequestOtp() }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        AuthErrorBanner(
                            errorText = state.authError,
                            networkError = state.authNetworkError,
                            copy = copy
                        )

                        PrimaryAuthButton(
                            label = copy.sendCodeLabel,
                            busy = state.authBusy,
                            enabled = state.authIdentifier.isNotBlank() && !state.authBusy,
                            onClick = onRequestOtp
                        )
                    }

                    AuthStep.OTP -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = onStepBackAuth,
                                enabled = !state.authBusy,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = copy.backLabel,
                                    tint = AllbluePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = copy.backLabel,
                                    color = AllbluePrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = AllblueIce,
                                border = BorderStroke(1.dp, AllblueBorder)
                            ) {
                                Text(
                                    text = state.authIdentifier,
                                    fontFamily = AllblueMonoFamily,
                                    fontSize = 12.sp,
                                    color = AllblueInk,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Text(
                            text = copy.enterOtpLabel,
                            style = MaterialTheme.typography.titleLarge,
                            color = AllblueInk
                        )

                        val hint = state.devOtpHint
                        if (!hint.isNullOrBlank()) {
                            Surface(
                                onClick = { onOtpCodeChange(hint) },
                                shape = RoundedCornerShape(14.dp),
                                color = AllblueWash,
                                border = BorderStroke(1.dp, AllbluePrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${copy.devOtpHintLabel}: $hint",
                                        fontFamily = AllblueMonoFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = AllbluePrimary
                                    )
                                    Text(
                                        text = "Tap to fill",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AllblueInk
                                    )
                                }
                            }
                        } else if (!state.otpDeliveryProvider.isNullOrBlank() && state.otpDeliveryProvider != "dev") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AllblueWash,
                                border = BorderStroke(1.dp, AllblueBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (state.authChannel == "email") copy.otpSentEmailHint else copy.otpSentSmsHint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AllblueInk,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = onOtpCodeChange,
                            label = { Text(copy.enterOtpLabel) },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = AllblueMonoFamily,
                                letterSpacing = 4.sp,
                                textAlign = TextAlign.Center
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = {
                                if (otpCode.length == 6) onVerifyOtp()
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        AuthErrorBanner(
                            errorText = state.authError,
                            networkError = state.authNetworkError,
                            copy = copy
                        )

                        PrimaryAuthButton(
                            label = copy.verifyLabel,
                            busy = state.authBusy,
                            enabled = otpCode.length == 6 && !state.authBusy,
                            onClick = onVerifyOtp
                        )
                    }

                    AuthStep.FAMILY_REGISTER -> {
                        AuthBackButton(label = copy.backLabel, enabled = !state.authBusy, onClick = onStepBackAuth)

                        Text(
                            text = copy.createProfileTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = AllblueInk
                        )

                        OutlinedTextField(
                            value = signupName,
                            onValueChange = onSignupNameChange,
                            label = { Text(copy.fullNameLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = signupCity,
                            onValueChange = onSignupCityChange,
                            label = { Text(copy.cityLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = signupParentName,
                            onValueChange = onSignupParentNameChange,
                            label = { Text(copy.parentNameLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = signupParentCity,
                            onValueChange = onSignupParentCityChange,
                            label = { Text(copy.parentCityLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = {
                                if (signupName.isNotBlank()) onCompleteFamilySignup()
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        AuthErrorBanner(
                            errorText = state.authError,
                            networkError = state.authNetworkError,
                            copy = copy
                        )

                        PrimaryAuthButton(
                            label = copy.createAccountLabel,
                            busy = state.authBusy,
                            enabled = signupName.isNotBlank() && !state.authBusy,
                            onClick = onCompleteFamilySignup
                        )
                    }

                    AuthStep.PARENT_INVITE_CODE -> {
                        AuthBackButton(label = copy.backLabel, enabled = !state.authBusy, onClick = onStepBackAuth)

                        Text(
                            text = copy.haveInviteTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = AllblueInk
                        )

                        Text(
                            text = copy.haveInviteSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AllblueMuted
                        )

                        OutlinedTextField(
                            value = state.inviteInputCode,
                            onValueChange = onUpdateInviteCode,
                            label = { Text(copy.enterInviteCodeLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            placeholder = {
                                Text(
                                    text = copy.enterInviteCodeHint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = AllblueMuted.copy(alpha = 0.72f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = AllblueMuted
                                )
                            },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onLookupInvite() }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        AuthErrorBanner(
                            errorText = state.authError,
                            networkError = state.authNetworkError,
                            copy = copy
                        )

                        PrimaryAuthButton(
                            label = copy.continueLabel,
                            busy = state.authBusy,
                            enabled = state.inviteInputCode.isNotBlank() && !state.authBusy,
                            onClick = onLookupInvite
                        )
                    }

                    AuthStep.PARENT_INVITE_REGISTER -> {
                        val preview = state.invitePreview
                        var parentName by rememberSaveable(preview?.code) {
                            mutableStateOf(preview?.parentNameHint.orEmpty())
                        }
                        var parentCity by rememberSaveable(preview?.code) {
                            mutableStateOf(preview?.parentCityHint.orEmpty())
                        }
                        var parentPhone by rememberSaveable(preview?.code) { mutableStateOf("") }

                        AuthBackButton(label = copy.backLabel, enabled = !state.authBusy, onClick = onStepBackAuth)

                        if (preview != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AllblueWash,
                                border = BorderStroke(1.dp, AllbluePrimary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${copy.invitedByLabel} ${preview.familyName}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AllbluePrimary
                                    )
                                    Text(
                                        text = "${preview.circleTitle} · ${copy.forThemTitle}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AllblueInk
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = parentName,
                            onValueChange = { parentName = it },
                            label = { Text(copy.parentNameLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = parentCity,
                            onValueChange = { parentCity = it },
                            label = { Text(copy.cityLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = parentPhone,
                            onValueChange = { parentPhone = it },
                            label = { Text(copy.optionalPhoneHintLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            placeholder = {
                                Text(
                                    text = copy.phoneHint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = AllblueMuted.copy(alpha = 0.72f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = AllblueMuted
                                )
                            },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = {
                                if (parentName.isNotBlank()) onAcceptParentInvite(parentName, parentCity, parentPhone)
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        AuthErrorBanner(
                            errorText = state.authError,
                            networkError = state.authNetworkError,
                            copy = copy
                        )

                        PrimaryAuthButton(
                            label = copy.joinAsParentLabel,
                            busy = state.authBusy,
                            enabled = parentName.isNotBlank() && !state.authBusy,
                            onClick = { onAcceptParentInvite(parentName, parentCity, parentPhone) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthBackButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = label,
            tint = AllbluePrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = AllbluePrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AuthErrorBanner(
    errorText: String?,
    networkError: Boolean,
    copy: LocalizedCopy
) {
    val display = when {
        !errorText.isNullOrBlank() -> errorText
        networkError -> copy.serverRequiredForOtp
        else -> null
    } ?: return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (networkError) AllblueWash else AllblueSosSoft,
        border = BorderStroke(
            1.dp,
            if (networkError) AllblueBorder else AllblueSos.copy(alpha = 0.25f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = display,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = if (networkError) AllblueInk else AllblueSos,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun PrimaryAuthButton(
    label: String,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = AllbluePrimary,
            contentColor = Color.White,
            disabledContainerColor = AllblueBorder,
            disabledContentColor = AllblueMuted
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
        } else {
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    initials: String,
    photoRes: Int,
    badgeText: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AllblueCard(
        modifier = modifier,
        onClick = if (enabled) onClick else null,
        containerColor = Color.White,
        borderColor = AllblueBorder,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AvatarBadge(
                initials = initials,
                photoRes = photoRes,
                contentDescription = title,
                size = 54.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AllblueIce
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AllbluePrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AllblueInk
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = AllblueMuted
            )
        }
    }
}
