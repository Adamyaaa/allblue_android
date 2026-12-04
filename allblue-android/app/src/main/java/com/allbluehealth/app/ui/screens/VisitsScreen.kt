package com.allbluehealth.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.data.AllblueFixtures
import com.allbluehealth.app.model.BookableService
import com.allbluehealth.app.model.VisitStatus
import com.allbluehealth.app.ui.components.AllblueCard
import com.allbluehealth.app.ui.components.SectionKicker
import com.allbluehealth.app.ui.components.StatusPill
import com.allbluehealth.app.ui.motion.AllblueEaseOut
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.state.AllblueUiState
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueIce
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllblueOk
import com.allbluehealth.app.ui.theme.AllblueOkSoft
import com.allbluehealth.app.ui.theme.AllbluePastel
import com.allbluehealth.app.ui.theme.AllbluePrimary
import com.allbluehealth.app.ui.theme.AllblueTheme

private enum class VisitsTab(val label: String) {
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    YEAR_PLAN("The year"),
    REQUEST("Request")
}

@Composable
fun VisitsScreen(
    state: AllblueUiState,
    onRequestService: (BookableService) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(VisitsTab.UPCOMING) }

    BackHandler(enabled = selectedTab != VisitsTab.UPCOMING) {
        selectedTab = VisitsTab.UPCOMING
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AllblueGround)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Visits & The Year",
            style = MaterialTheme.typography.headlineSmall,
            color = AllblueInk,
            modifier = Modifier.softIn(index = 0)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .softIn(index = 1),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisitsTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    shape = CircleShape,
                    label = { Text(tab.label, fontSize = 13.sp) }
                )
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(tween(240, easing = AllblueEaseOut)) togetherWith fadeOut(tween(160))
            },
            label = "visitsSubTab"
        ) { tab ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (tab) {
                    VisitsTab.UPCOMING -> {
                        val upcoming = state.visits.filter { it.status == VisitStatus.SCHEDULED }
                        upcoming.forEachIndexed { idx, visit ->
                            AllblueCard(modifier = Modifier.softIn(index = idx)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = visit.category,
                                        backgroundColor = if (visit.includedInPlan) AllbluePastel else AllblueIce,
                                        textColor = AllblueInk
                                    )
                                    Text(
                                        text = "${visit.dateLabel} · ${visit.time}",
                                        fontSize = 12.sp,
                                        color = AllblueMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = visit.service,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AllblueInk
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = visit.provider,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AllblueMuted
                                )
                            }
                        }
                    }

                    VisitsTab.COMPLETED -> {
                        val past = state.visits.filter { it.status == VisitStatus.COMPLETED }
                        past.forEachIndexed { idx, visit ->
                            AllblueCard(modifier = Modifier.softIn(index = idx)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = "Completed",
                                        backgroundColor = AllblueOkSoft,
                                        textColor = AllblueOk
                                    )
                                    Text(
                                        text = visit.dateLabel,
                                        fontSize = 12.sp,
                                        color = AllblueMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = visit.service,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AllblueInk
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = visit.provider,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AllblueMuted
                                )
                            }
                        }
                    }

                    VisitsTab.YEAR_PLAN -> {
                        AllblueFixtures.yearlyPlan.forEachIndexed { idx, item ->
                            AllblueCard(modifier = Modifier.softIn(index = idx)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AllblueInk
                                    )
                                    Text(
                                        text = item.cadence,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AllbluePrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AllblueMuted
                                )
                            }
                        }
                    }

                    VisitsTab.REQUEST -> {
                        SectionKicker(text = "Add a visit outside the yearly plan")
                        AllblueFixtures.bookableServices.forEachIndexed { idx, service ->
                            AllblueCard(modifier = Modifier.softIn(index = idx)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = service.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = AllblueInk
                                        )
                                        Text(
                                            text = "${service.provider} · \$${service.priceUsd}",
                                            fontSize = 12.sp,
                                            color = AllblueMuted
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            onRequestService(service)
                                            selectedTab = VisitsTab.UPCOMING
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AllblueInk)
                                    ) {
                                        Text("Book")
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = service.detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AllblueMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab != VisitsTab.REQUEST) {
            OutlinedButton(
                onClick = { selectedTab = VisitsTab.REQUEST },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                Text("Request an extra visit at home")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun VisitsScreenPreview() {
    AllblueTheme {
        VisitsScreen(
            state = AllblueUiState(),
            onRequestService = {}
        )
    }
}
