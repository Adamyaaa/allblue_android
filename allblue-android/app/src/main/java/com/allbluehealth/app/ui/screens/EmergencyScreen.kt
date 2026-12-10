package com.allbluehealth.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.data.AllblueFixtures
import com.allbluehealth.app.data.AppCopy
import com.allbluehealth.app.model.EmergencyStatus
import com.allbluehealth.app.ui.components.AllblueCard
import com.allbluehealth.app.ui.components.AvatarBadge
import com.allbluehealth.app.ui.components.SectionKicker
import com.allbluehealth.app.ui.components.StatusPill
import com.allbluehealth.app.ui.motion.AllblueEaseOut
import com.allbluehealth.app.ui.motion.BreathingHalo
import com.allbluehealth.app.ui.motion.LivePulseDot
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.state.AllblueUiState
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllblueOk
import com.allbluehealth.app.ui.theme.AllblueOkSoft
import com.allbluehealth.app.ui.theme.AllblueSos
import com.allbluehealth.app.ui.theme.AllblueSosSoft
import com.allbluehealth.app.ui.theme.AllblueTheme

@Composable
fun EmergencyScreen(
    state: AllblueUiState,
    elderMode: Boolean,
    onStartEmergency: () -> Unit,
    onAdvanceEmergency: () -> Unit,
    onClearEmergency: () -> Unit,
    onToggleCallback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val copy = AppCopy.forLanguage(state.language)
    val fhmFirst = state.fhmName.substringBefore(" ")
    val familyFirst = state.familyName.substringBefore(" ")
    val parentFirst = state.parentName.substringBefore(" ")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AllblueGround)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.softIn(index = 0)) {
            Text(
                text = if (elderMode) copy.needUs else "Emergency & Escalation",
                style = if (elderMode) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall,
                color = AllblueInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (elderMode) copy.pressOnce else "Immediate coordination between ${state.parentCity} Care Desk, $fhmFirst, and $familyFirst.",
                style = MaterialTheme.typography.bodyLarge,
                color = AllblueMuted
            )
        }

        AnimatedContent(
            targetState = state.emergencyStatus,
            transitionSpec = {
                fadeIn(tween(280, easing = AllblueEaseOut)) togetherWith fadeOut(tween(180))
            },
            label = "emergencyCardTransition",
            modifier = Modifier.softIn(index = 1)
        ) { status ->
            if (status == EmergencyStatus.IDLE) {
                AllblueCard(containerColor = AllblueSosSoft, borderColor = AllblueSos) {
                    SectionKicker(text = "Urgent response")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Alert $fhmFirst, the ${state.parentCity} desk, and $familyFirst at once.",
                        style = MaterialTheme.typography.titleMedium,
                        color = AllblueInk
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onStartEmergency,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AllblueSos,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(imageVector = Icons.Rounded.Warning, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = copy.sendSos,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                val statusMessage = when (status) {
                    EmergencyStatus.DISPATCHED -> "Alert sent to $fhmFirst, the ${state.parentCity} desk, and $familyFirst."
                    EmergencyStatus.EN_ROUTE -> "$fhmFirst is on the way to ${state.parentCity}."
                    EmergencyStatus.ON_SCENE -> "$fhmFirst is with $parentFirst. You are on the line."
                    EmergencyStatus.RESOLVED -> "Steady. Incident marked resolved."
                    EmergencyStatus.IDLE -> ""
                }
                val isResolved = status == EmergencyStatus.RESOLVED

                AllblueCard(
                    containerColor = if (isResolved) AllblueOkSoft else AllblueSosSoft,
                    borderColor = if (isResolved) AllblueOk else AllblueSos
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isResolved) {
                            Box(contentAlignment = Alignment.Center) {
                                BreathingHalo(color = AllblueSos, size = 28.dp)
                                LivePulseDot(color = AllblueSos, size = 8.dp)
                            }
                        }
                        StatusPill(
                            text = status.name.replace('_', ' '),
                            backgroundColor = if (isResolved) AllblueOk else AllblueSos,
                            textColor = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.titleLarge,
                        color = AllblueInk
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    if (!isResolved) {
                        Button(
                            onClick = onAdvanceEmergency,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AllblueInk)
                        ) {
                            Text("Simulate next status")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = onClearEmergency,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text(if (isResolved) copy.closeLabel else "Cancel alert")
                    }
                }
            }
        }

        AllblueCard(modifier = Modifier.softIn(index = 2)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarBadge(
                    initials = AllblueFixtures.initialsFor(state.fhmName),
                    photoRes = AllblueFixtures.avatarForPerson(state.fhmName),
                    contentDescription = state.fhmName,
                    size = 50.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    SectionKicker(text = "Direct line · ${state.fhmName}")
                    Text(
                        text = state.fhmRole,
                        style = MaterialTheme.typography.titleMedium,
                        color = AllblueInk
                    )
                    Text(
                        text = state.fhmPhone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AllblueMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${state.fhmPhone}"))
                    context.startActivity(intent)
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (elderMode) 58.dp else 50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AllblueInk)
            ) {
                Icon(imageVector = Icons.Rounded.Call, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = copy.callAnanya,
                    fontSize = if (elderMode) 18.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (elderMode) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onToggleCallback,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) {
                    Text(
                        text = if (state.callbackRequested) copy.callingYou else copy.callMe,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun EmergencyScreenPreview() {
    AllblueTheme {
        EmergencyScreen(
            state = AllblueUiState(emergencyStatus = EmergencyStatus.EN_ROUTE),
            elderMode = false,
            onStartEmergency = {},
            onAdvanceEmergency = {},
            onClearEmergency = {},
            onToggleCallback = {}
        )
    }
}
