package com.allbluehealth.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.motion.springPressScale
import com.allbluehealth.app.ui.state.AllblueUiState
import com.allbluehealth.app.ui.state.HabitKind
import com.allbluehealth.app.ui.theme.AllblueBorder
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllblueOk
import com.allbluehealth.app.ui.theme.AllblueOkSoft
import com.allbluehealth.app.ui.theme.AllbluePastel
import com.allbluehealth.app.ui.theme.AllbluePrimary
import com.allbluehealth.app.ui.theme.AllblueTheme

@Composable
fun ParentHomeScreen(
    state: AllblueUiState,
    onMarkDoseTaken: (String) -> Unit,
    onToggleHabit: (HabitKind) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = AppCopy.forLanguage(state.language)
    val nextDose = state.nextPendingDose
    val nextVisit = state.nextScheduledVisit
    val parentFirstName = state.parentName.substringBefore(" ")
    val familyFirstName = state.familyName.substringBefore(" ")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AllblueGround)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .softIn(index = 0),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarBadge(
                initials = AllblueFixtures.initialsFor(state.parentName),
                photoRes = AllblueFixtures.avatarForPerson(state.parentName),
                contentDescription = state.parentName,
                size = 58.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = copy.greetingFor(parentFirstName),
                    style = MaterialTheme.typography.headlineLarge,
                    color = AllblueInk
                )
                Text(
                    text = state.parentCity,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AllblueMuted
                )
            }
        }

        AllblueCard(
            modifier = Modifier.softIn(index = 1),
            containerColor = if (nextDose != null) AllbluePastel else AllblueOkSoft,
            borderColor = if (nextDose != null) AllbluePrimary else AllblueOk,
            shadowElevation = 4.dp
        ) {
            SectionKicker(text = copy.nextMedicine)
            Spacer(modifier = Modifier.height(8.dp))
            AnimatedContent(
                targetState = nextDose,
                transitionSpec = {
                    fadeIn(tween(260, easing = AllblueEaseOut)) togetherWith fadeOut(tween(180))
                },
                label = "nextMedicineTransition"
            ) { dose ->
                if (dose != null) {
                    Column {
                        Text(
                            text = "${dose.medication.name} · ${dose.medication.dose}",
                            fontSize = 23.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.Bold,
                            color = AllblueInk
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${copy.slotLabel(dose.slot)} · ${dose.time}",
                            fontSize = 18.sp,
                            color = AllblueMuted
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { onMarkDoseTaken(dose.key) },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AllblueInk,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = copy.markTaken,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Text(
                        text = copy.allMedsTaken,
                        fontSize = 20.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AllblueOk
                    )
                }
            }
        }

        AllblueCard(modifier = Modifier.softIn(index = 2)) {
            SectionKicker(text = copy.blueHourToday)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HabitButton(
                    label = copy.water,
                    done = state.habits.water,
                    doneLabel = copy.doneState,
                    notDoneLabel = copy.notDoneState,
                    onClick = { onToggleHabit(HabitKind.WATER) },
                    modifier = Modifier.weight(1f)
                )
                HabitButton(
                    label = copy.walk,
                    done = state.habits.walk,
                    doneLabel = copy.doneState,
                    notDoneLabel = copy.notDoneState,
                    onClick = { onToggleHabit(HabitKind.WALK) },
                    modifier = Modifier.weight(1f)
                )
                HabitButton(
                    label = copy.stretch,
                    done = state.habits.stretch,
                    doneLabel = copy.doneState,
                    notDoneLabel = copy.notDoneState,
                    onClick = { onToggleHabit(HabitKind.STRETCH) },
                    modifier = Modifier.weight(1f)
                )
            }
            AnimatedVisibility(
                visible = state.habits.celebrated,
                enter = fadeIn(tween(300, easing = AllblueEaseOut)) + expandVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    StatusPill(
                        text = copy.postedToFeedFor(familyFirstName),
                        backgroundColor = AllblueOkSoft,
                        textColor = AllblueOk
                    )
                }
            }
        }

        if (nextVisit != null) {
            AllblueCard(modifier = Modifier.softIn(index = 3)) {
                SectionKicker(text = copy.nextAtDoor)
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarBadge(
                        initials = nextVisit.provider.take(1),
                        photoRes = nextVisit.providerPhotoRes,
                        contentDescription = nextVisit.provider,
                        size = 50.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = nextVisit.service,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AllblueInk
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${nextVisit.dateLabel} · ${nextVisit.time} · ${nextVisit.provider}",
                            fontSize = 17.sp,
                            lineHeight = 24.sp,
                            color = AllblueMuted
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.softIn(index = 4),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onOpenHelp,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AllbluePrimary)
            ) {
                Text(
                    text = "${copy.needUs} ${copy.callMe}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onOpenPrivacy,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = copy.privacyTitleFor(familyFirstName),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun HabitButton(
    label: String,
    done: Boolean,
    doneLabel: String,
    notDoneLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val checkScale by animateFloatAsState(
        targetValue = if (done) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "habitCheckScale"
    )

    Surface(
        modifier = modifier
            .springPressScale(interactionSource)
            .heightIn(min = 84.dp)
            .semantics {
                role = Role.Checkbox
                stateDescription = if (done) doneLabel else notDoneLabel
            },
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = if (done) AllblueOkSoft else Color.White,
        border = BorderStroke(1.dp, if (done) AllblueOk else AllblueBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (done) AllblueOk else AllblueMuted,
                modifier = Modifier.graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = if (done) AllblueOk else AllblueInk
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ParentHomeScreenPreview() {
    AllblueTheme {
        ParentHomeScreen(
            state = AllblueUiState(),
            onMarkDoseTaken = {},
            onToggleHabit = {},
            onOpenHelp = {},
            onOpenPrivacy = {}
        )
    }
}
