package com.allbluehealth.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.data.AllblueFixtures
import com.allbluehealth.app.data.AppCopy
import com.allbluehealth.app.ui.components.AllblueCard
import com.allbluehealth.app.ui.components.AvatarBadge
import com.allbluehealth.app.ui.components.SectionKicker
import com.allbluehealth.app.ui.components.StatusPill
import com.allbluehealth.app.ui.motion.AllblueEaseOut
import com.allbluehealth.app.ui.motion.LivePulseDot
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.state.AllblueUiState
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueIce
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMonoFamily
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllblueNavy
import com.allbluehealth.app.ui.theme.AllblueOk
import com.allbluehealth.app.ui.theme.AllblueOkSoft
import com.allbluehealth.app.ui.theme.AllbluePrimary
import com.allbluehealth.app.ui.theme.AllblueTheme
import com.allbluehealth.app.ui.theme.AllblueWash

@Composable
fun FamilyHomeScreen(
    state: AllblueUiState,
    onOpenHealth: () -> Unit,
    onOpenMeds: () -> Unit,
    onOpenVisits: () -> Unit,
    onInviteParent: () -> Unit = {},
    onRefreshCircle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val copy = AppCopy.forLanguage(state.language)
    val isLive = !state.authToken.isNullOrBlank()
    val latestVitals = state.vitals.lastOrNull() ?: if (!isLive) AllblueFixtures.vitals.last() else null
    val latestNote = state.notes.firstOrNull() ?: if (!isLive) AllblueFixtures.notes.first() else null
    val parentFirstName = state.parentName.substringBefore(" ")
    val nextVisit = state.nextScheduledVisit
    val takenCount = state.doses.count { it.isTaken }
    val totalDoses = state.doses.size
    val doseProgress by animateFloatAsState(
        targetValue = if (totalDoses == 0) 0f else takenCount.toFloat() / totalDoses.toFloat(),
        animationSpec = tween(durationMillis = 480, easing = AllblueEaseOut),
        label = "doseProgress"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AllblueGround)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AllblueCard(modifier = Modifier.softIn(index = 0)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AvatarBadge(
                        initials = AllblueFixtures.initialsFor(state.parentName),
                        photoRes = AllblueFixtures.avatarForPerson(state.parentName),
                        contentDescription = state.parentName,
                        size = 54.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        SectionKicker(text = copy.caringFor)
                        Text(
                            text = "${state.parentName} · ${state.parentAge}",
                            style = MaterialTheme.typography.titleLarge,
                            color = AllblueInk
                        )
                        Text(
                            text = state.parentCity,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AllblueMuted
                        )
                    }
                }
                StatusPill(
                    text = if (state.parentJoined) "Steady" else "Invite pending",
                    backgroundColor = if (state.parentJoined) AllblueOkSoft else AllblueIce,
                    textColor = if (state.parentJoined) AllblueOk else AllbluePrimary,
                    leadingDot = {
                        LivePulseDot(
                            color = if (state.parentJoined) AllblueOk else AllbluePrimary,
                            size = 7.dp
                        )
                    }
                )
            }
        }

        if (!state.authToken.isNullOrBlank()) {
            AllblueCard(
                modifier = Modifier.softIn(index = 0),
                containerColor = if (state.parentJoined) Color.White else AllblueWash,
                onClick = onInviteParent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (state.parentJoined) {
                                "${state.parentName} · ${copy.linkedWithParentLabel}"
                            } else {
                                copy.inviteParentTitle
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = AllblueInk
                        )
                        Text(
                            text = if (state.parentJoined) copy.inviteParentSub else copy.waitingParentHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AllblueMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    if (state.parentJoined) {
                        OutlinedButton(
                            onClick = onInviteParent,
                            shape = CircleShape,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = copy.shareInviteLinkLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Button(
                            onClick = onInviteParent,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = AllbluePrimary),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = copy.shareInviteLinkLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (!state.parentJoined) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRefreshCircle,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                    ) {
                        Text(
                            text = copy.checkAgainLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AllbluePrimary
                        )
                    }
                }
            }
        }

        AllblueCard(
            modifier = Modifier.softIn(index = 1),
            containerColor = AllblueNavy,
            borderColor = AllblueNavy,
            shadowElevation = 6.dp
        ) {
            if (latestNote != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarBadge(
                        initials = AllblueFixtures.initialsFor(latestNote.author),
                        photoRes = latestNote.authorPhotoRes,
                        contentDescription = latestNote.author,
                        size = 42.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    SectionKicker(
                        text = "Today's check-in · ${latestNote.author}",
                        color = Color(0xFF8FBCEB)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (state.consent.careNotes) latestNote.title else copy.privacyLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    fontSize = 20.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (state.consent.careNotes) latestNote.body else copy.consentPausedHintFor(parentFirstName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFC9D7F2)
                )
            } else {
                SectionKicker(
                    text = "Care circle check-in",
                    color = Color(0xFF8FBCEB)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (state.parentJoined) {
                        "${state.parentName} is connected"
                    } else {
                        "Ready for ${state.parentName} to join"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontSize = 20.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (state.parentJoined) {
                        "Care notes from ${state.fhmName} and daily updates will appear here."
                    } else {
                        "Share the invite link above so ${state.parentName} can link to your circle."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFC9D7F2)
                )
            }
        }

        if (nextVisit != null) {
            AllblueCard(
                modifier = Modifier.softIn(index = 2),
                onClick = onOpenVisits
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionKicker(text = copy.nextAtDoor)
                    StatusPill(text = "${nextVisit.dateLabel} · ${nextVisit.time}")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarBadge(
                        initials = nextVisit.provider.take(1),
                        photoRes = nextVisit.providerPhotoRes,
                        contentDescription = nextVisit.provider,
                        size = 46.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = nextVisit.service,
                            style = MaterialTheme.typography.titleMedium,
                            color = AllblueInk
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = nextVisit.provider,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AllblueMuted
                        )
                    }
                }
            }
        }

        AllblueCard(
            modifier = Modifier.softIn(index = 3),
            onClick = onOpenHealth
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionKicker(
                    text = if (latestVitals != null) "Latest vitals · ${latestVitals.dateLabel}" else "Latest vitals"
                )
                Text(
                    text = "View health",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AllbluePrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (!state.consent.vitals) {
                Text(
                    text = copy.consentPausedHintFor(parentFirstName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            } else if (latestVitals != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VitalTile("BP", "${latestVitals.systolic}/${latestVitals.diastolic}", "mmHg", Modifier.weight(1f))
                        VitalTile("Pulse", "${latestVitals.heartRate}", "bpm", Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VitalTile("Sugar", "${latestVitals.glucoseMgDl}", "mg/dL", Modifier.weight(1f))
                        VitalTile("Weight", "${latestVitals.weightKg}", "kg", Modifier.weight(1f))
                    }
                }
            } else {
                Text(
                    text = "No vitals logged yet. Readings from ${state.fhmName} will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
        }

        AllblueCard(
            modifier = Modifier.softIn(index = 4),
            onClick = onOpenMeds
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionKicker(text = copy.medTime)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (!state.consent.medicines) {
                            copy.consentPausedHintFor(parentFirstName)
                        } else if (totalDoses == 0) {
                            "No medicines scheduled yet"
                        } else {
                            "$takenCount of $totalDoses doses logged today"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = AllblueInk
                    )
                }
                OutlinedButton(
                    onClick = onOpenMeds,
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Open")
                }
            }
            if (state.consent.medicines) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(AllblueIce)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(doseProgress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (takenCount == totalDoses && totalDoses > 0) AllblueOk else AllbluePrimary)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .softIn(index = 5),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onOpenVisits,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AllblueInk)
            ) {
                Text("Book a visit", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onOpenHealth,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
            ) {
                Text("See all notes", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun VitalTile(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AllblueWash)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = AllblueMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontFamily = AllblueMonoFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = AllblueInk
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = unit,
                fontSize = 12.sp,
                color = AllblueMuted
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FamilyHomeScreenPreview() {
    AllblueTheme {
        FamilyHomeScreen(
            state = AllblueUiState(signedIn = true),
            onOpenHealth = {},
            onOpenMeds = {},
            onOpenVisits = {}
        )
    }
}
