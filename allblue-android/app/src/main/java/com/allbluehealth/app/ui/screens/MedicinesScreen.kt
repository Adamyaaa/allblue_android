package com.allbluehealth.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.data.AppCopy
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.model.MedDoseItem
import com.allbluehealth.app.model.MedSlot
import com.allbluehealth.app.ui.components.AllblueCard
import com.allbluehealth.app.ui.components.SectionKicker
import com.allbluehealth.app.ui.components.StatusPill
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.state.AllblueUiState
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMonoFamily
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllblueOk
import com.allbluehealth.app.ui.theme.AllblueOkSoft
import com.allbluehealth.app.ui.theme.AllbluePrimary
import com.allbluehealth.app.ui.theme.AllblueTheme

@Composable
fun MedicinesScreen(
    state: AllblueUiState,
    elderMode: Boolean,
    onToggleDose: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = AppCopy.forLanguage(state.language)
    val parentFirstName = state.parentName.substringBefore(" ")
    val grouped = MedSlot.entries.associateWith { slot ->
        state.doses.filter { it.slot == slot }
    }
    var cardIndex = 1

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AllblueGround)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.softIn(index = 0)) {
            Text(
                text = copy.medTime,
                style = if (elderMode) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall,
                color = AllblueInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = copy.medHint,
                style = if (elderMode) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                color = AllblueMuted
            )
        }

        if (!elderMode && !state.consent.medicines) {
            AllblueCard(modifier = Modifier.softIn(index = 1)) {
                Text(
                    text = copy.consentPausedHintFor(parentFirstName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
        } else if (state.doses.isEmpty()) {
            AllblueCard(modifier = Modifier.softIn(index = 1)) {
                Text(
                    text = "No daily medicines scheduled yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
        } else {
            grouped.forEach { (slot, items) ->
                if (items.isNotEmpty()) {
                    SectionKicker(
                        text = "${copy.slotLabel(slot)} · ${slot.defaultTime}",
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .softIn(index = cardIndex)
                    )
                    items.forEach { dose ->
                        val idx = cardIndex++
                        DoseCard(
                            dose = dose,
                            elderMode = elderMode,
                            takenLabel = copy.taken,
                            markLabel = copy.markTaken,
                            undoLabel = copy.tapToUndo,
                            withFoodLabel = copy.withFood,
                            onToggle = { onToggleDose(dose.key) },
                            modifier = Modifier.softIn(index = idx)
                        )
                    }
                }
            }
        }

        if (!elderMode) {
            AllblueCard(modifier = Modifier.softIn(index = cardIndex)) {
                SectionKicker(text = "Prescription sync")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Next step: wire CameraX + ML Kit text recognition to parse clinic prescriptions into daily reminder slots.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun DoseCard(
    dose: MedDoseItem,
    elderMode: Boolean,
    takenLabel: String,
    markLabel: String,
    undoLabel: String,
    withFoodLabel: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    AllblueCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${dose.medication.name} ${dose.medication.dose}",
                    fontSize = if (elderMode) 20.sp else 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = AllblueInk
                )
                Spacer(modifier = Modifier.height(3.dp))
                val foodTag = if (dose.medication.withFood) " · $withFoodLabel" else ""
                Text(
                    text = "${dose.time}$foodTag",
                    fontFamily = AllblueMonoFamily,
                    fontSize = if (elderMode) 15.sp else 13.sp,
                    color = AllblueMuted
                )
            }
            if (dose.isTaken) {
                StatusPill(
                    text = takenLabel,
                    backgroundColor = AllblueOkSoft,
                    textColor = AllblueOk
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = dose.medication.notes,
            style = if (elderMode) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            color = AllblueMuted
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (dose.isTaken) {
            OutlinedButton(
                onClick = onToggle,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (elderMode) 56.dp else 48.dp)
            ) {
                Text(text = undoLabel, fontSize = if (elderMode) 16.sp else 14.sp)
            }
        } else {
            Button(
                onClick = onToggle,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (elderMode) 58.dp else 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (elderMode) AllbluePrimary else AllblueInk,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = markLabel,
                    fontSize = if (elderMode) 18.sp else 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MedicinesScreenPreview() {
    AllblueTheme {
        MedicinesScreen(
            state = AllblueUiState(language = AppLanguage.EN),
            elderMode = true,
            onToggleDose = {}
        )
    }
}
