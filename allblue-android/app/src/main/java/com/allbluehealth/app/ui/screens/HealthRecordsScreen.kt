package com.allbluehealth.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.data.AllblueFixtures
import com.allbluehealth.app.data.AppCopy
import com.allbluehealth.app.model.ReportStatus
import com.allbluehealth.app.ui.components.AllblueCard
import com.allbluehealth.app.ui.components.AvatarBadge
import com.allbluehealth.app.ui.components.SectionKicker
import com.allbluehealth.app.ui.components.StatusPill
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.state.AllblueUiState
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueIce
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMonoFamily
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllblueOk
import com.allbluehealth.app.ui.theme.AllblueOkSoft
import com.allbluehealth.app.ui.theme.AllbluePrimary
import com.allbluehealth.app.ui.theme.AllblueTheme
import com.allbluehealth.app.ui.theme.AllblueWarn
import com.allbluehealth.app.ui.theme.AllblueWarnSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthRecordsScreen(
    state: AllblueUiState = AllblueUiState(),
    modifier: Modifier = Modifier
) {
    val copy = AppCopy.forLanguage(state.language)
    val parentFirstName = state.parentName.substringBefore(" ")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AllblueGround)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Health & Records",
            style = MaterialTheme.typography.headlineSmall,
            color = AllblueInk,
            modifier = Modifier.softIn(index = 0)
        )

        AllblueCard(modifier = Modifier.softIn(index = 1)) {
            SectionKicker(text = "Watched conditions")
            Spacer(modifier = Modifier.height(10.dp))
            if (state.parentConditions.isEmpty()) {
                Text(
                    text = "No chronic conditions logged yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.parentConditions.forEach { condition ->
                        StatusPill(text = condition)
                    }
                }
            }
        }

        AllblueCard(modifier = Modifier.softIn(index = 2)) {
            SectionKicker(text = "Recent vitals trend")
            Spacer(modifier = Modifier.height(10.dp))
            if (!state.consent.vitals) {
                Text(
                    text = copy.consentPausedHintFor(parentFirstName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            } else if (state.vitals.isEmpty()) {
                Text(
                    text = "No vitals logged yet. Readings from ${state.fhmName} will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            } else {
                state.vitals.forEachIndexed { index, v ->
                    if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = v.dateLabel,
                                fontSize = 13.sp,
                                color = AllblueMuted,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "BP ${v.systolic}/${v.diastolic}",
                                fontFamily = AllblueMonoFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AllblueInk,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${v.glucoseMgDl} mg/dL",
                                fontFamily = AllblueMonoFamily,
                                fontSize = 13.sp,
                                color = AllblueInk
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val bpRatio = ((v.systolic - 90).coerceIn(10, 80)) / 80f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(AllblueIce)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(bpRatio)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(if (v.systolic > 135) AllblueWarn else AllbluePrimary)
                            )
                        }
                    }
                }
            }
        }

        SectionKicker(
            text = "Lab reports & screenings",
            modifier = Modifier
                .padding(top = 4.dp)
                .softIn(index = 3)
        )

        if (state.reports.isEmpty()) {
            AllblueCard(modifier = Modifier.softIn(index = 4)) {
                Text(
                    text = "No lab reports uploaded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
        }

        state.reports.forEachIndexed { i, report ->
            AllblueCard(modifier = Modifier.softIn(index = 4 + i)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = report.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = AllblueInk
                        )
                        Text(
                            text = report.date,
                            fontSize = 12.sp,
                            color = AllblueMuted
                        )
                    }
                    val (bg, fg, label) = when (report.status) {
                        ReportStatus.NORMAL -> Triple(AllblueOkSoft, AllblueOk, "In range")
                        ReportStatus.WATCH -> Triple(AllblueWarnSoft, AllblueWarn, "Watch")
                        ReportStatus.DUE -> Triple(AllblueIce, AllblueInk, "Due")
                    }
                    StatusPill(text = label, backgroundColor = bg, textColor = fg)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = report.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
        }

        SectionKicker(
            text = "Care team notes",
            modifier = Modifier.padding(top = 4.dp)
        )

        if (!state.consent.careNotes) {
            AllblueCard {
                Text(
                    text = copy.consentPausedHintFor(parentFirstName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
        } else if (state.notes.isEmpty()) {
            AllblueCard {
                Text(
                    text = "No visit notes yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
        } else {
            state.notes.forEach { note ->
                AllblueCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(
                                initials = note.author.take(1),
                                photoRes = note.authorPhotoRes,
                                contentDescription = note.author,
                                size = 38.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${note.author} · ${note.role}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AllblueMuted
                            )
                        }
                        Text(text = note.dateLabel, fontSize = 12.sp, color = AllblueMuted)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = AllblueInk
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = note.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AllblueMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun HealthRecordsScreenPreview() {
    AllblueTheme {
        HealthRecordsScreen()
    }
}
