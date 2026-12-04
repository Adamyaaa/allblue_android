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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onUpdateIdentifier: (String) -> Unit,
    onRequestOtp: () -> Unit,
    onVerifyOtp: (String) -> Unit,
    onCompleteSignup: (fullName: String, role: AppRole, city: String) -> Unit,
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
    var signupRole by rememberSaveable { mutableStateOf(AppRole.FAMILY_NRI) }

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
                signupRole = signupRole,
                onSignupRoleChange = { signupRole = it },
                onUpdateIdentifier = onUpdateIdentifier,
                onRequestOtp = {
                    otpCode = ""
                    onRequestOtp()
                },
                onVerifyOtp = { onVerifyOtp(otpCode) },
                onCompleteSignup = { onCompleteSignup(signupName, signupRole, signupCity) },
                onStepBackAuth = onStepBackAuth
            )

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
    signupRole: AppRole,
    onSignupRoleChange: (AppRole) -> Unit,
    onUpdateIdentifier: (String) -> Unit,
    onRequestOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onCompleteSignup: () -> Unit,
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
                            value = state.authIdentifier,
                            onValueChange = onUpdateIdentifier,
                            label = { Text(copy.phoneOrEmailLabel) },
                            placeholder = { Text(copy.phoneOrEmailHint, color = AllblueMuted) },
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

                    AuthStep.SIGNUP_PROFILE -> {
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

                        Text(
                            text = copy.createProfileTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = AllblueInk
                        )

                        OutlinedTextField(
                            value = signupName,
                            onValueChange = onSignupNameChange,
                            label = { Text(copy.fullNameLabel) },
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
                            label = { Text(copy.cityLabel) },
                            singleLine = true,
                            enabled = !state.authBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SignupRoleChip(
                                label = copy.forYouTitle,
                                selected = signupRole == AppRole.FAMILY_NRI,
                                onClick = { onSignupRoleChange(AppRole.FAMILY_NRI) },
                                modifier = Modifier.weight(1f)
                            )
                            SignupRoleChip(
                                label = copy.forThemTitle,
                                selected = signupRole == AppRole.PARENT_ELDER,
                                onClick = { onSignupRoleChange(AppRole.PARENT_ELDER) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        AuthErrorBanner(
                            errorText = state.authError,
                            networkError = state.authNetworkError,
                            copy = copy
                        )

                        PrimaryAuthButton(
                            label = copy.createAccountLabel,
                            busy = state.authBusy,
                            enabled = signupName.isNotBlank() && !state.authBusy,
                            onClick = onCompleteSignup
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignupRoleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AllblueWash else AllblueGround,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) AllbluePrimary else AllblueBorder
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) AllbluePrimary else AllblueInk
            )
        }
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
