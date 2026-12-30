package com.zeus.tracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zeus.tracker.data.WaterEntry
import com.zeus.tracker.data.ZeusData
import com.zeus.tracker.data.ZeusLogic
import com.zeus.tracker.data.ZeusViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun WaterScreen(viewModel: ZeusViewModel, data: ZeusData, onBack: () -> Unit) {
    val today = ZeusLogic.today()
    val dateIso = ZeusLogic.toIso(today)
    val total = ZeusLogic.waterTotal(data, today)
    val goal = data.waterGoalMl
    val ratio = (total.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val percent = (total * 100) / goal.coerceAtLeast(1)
    val entries = data.water.filter { it.date == dateIso }.sortedBy { it.timeMillis }

    var customAmount by remember { mutableStateOf("") }
    var showGoalDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WaterEntry?>(null) }
    var deleting by remember { mutableStateOf<WaterEntry?>(null) }

    ZeusScreen(
        title = "Water",
        onBack = onBack,
        actions = {
            IconButton(onClick = { showGoalDialog = true }) {
                Icon(Icons.Rounded.Settings, contentDescription = "Daily water goal", tint = ZeusColors.Gold)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SectionLabel("Today's hydration")

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.size(206.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxSize(),
                        color = ZeusColors.IceBlue,
                        trackColor = ZeusColors.CharcoalLight,
                        strokeWidth = 14.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$total ml",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ZeusColors.Ivory
                        )
                        Text("of $goal ml goal", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "$percent%",
                            style = MaterialTheme.typography.labelLarge,
                            color = ZeusColors.Gold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Quick add")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(150, 250, 350, 500).forEach { amount ->
                        ZeusSecondaryButton(
                            text = "+$amount",
                            onClick = { viewModel.addWater(dateIso, amount) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZeusTextField(
                        value = customAmount,
                        onValueChange = { customAmount = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = "Custom ml",
                        placeholder = "e.g. 300",
                        modifier = Modifier.weight(1f)
                    )
                    ZeusPrimaryButton(
                        text = "Add",
                        onClick = {
                            customAmount.toIntOrNull()?.let { amount ->
                                if (amount in 1..2000) {
                                    viewModel.addWater(dateIso, amount)
                                    customAmount = ""
                                }
                            }
                        },
                        enabled = (customAmount.toIntOrNull() ?: 0) in 1..2000
                    )
                }
            }

            SectionLabel(
                "Today's entries",
                trailing = {
                    Text("${entries.size}", style = MaterialTheme.typography.labelMedium, color = ZeusColors.IceBlue)
                }
            )
            if (entries.isEmpty()) {
                EmptyState(
                    Icons.Rounded.WaterDrop,
                    "No water logged",
                    "Use a quick-add button or enter a custom amount."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    entries.forEach { entry ->
                        ZeusCard {
                            ZeusListRow(
                                title = "${entry.amountMl} ml",
                                subtitle = formatTime(entry.timeMillis),
                                leading = {
                                    Icon(
                                        Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = ZeusColors.IceBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                trailing = {
                                    IconButton(onClick = { editing = entry }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit entry", tint = ZeusColors.Muted, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deleting = entry }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = ZeusColors.Muted, modifier = Modifier.size(18.dp))
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showGoalDialog) {
        var goalInput by remember { mutableStateOf(goal.toString()) }
        ZeusDialog(
            title = "Daily water goal",
            onDismiss = { showGoalDialog = false },
            onConfirm = {
                goalInput.toIntOrNull()?.let { viewModel.setWaterGoal(it) }
                showGoalDialog = false
            },
            confirmEnabled = (goalInput.toIntOrNull() ?: 0) in 250..10000
        ) {
            Text(
                "Set your daily target in millilitres (250 – 10000 ml).",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Start
            )
            ZeusTextField(
                value = goalInput,
                onValueChange = { goalInput = it.filter { ch -> ch.isDigit() }.take(5) },
                label = "Goal (ml)"
            )
        }
    }
    editing?.let { entry ->
        var amountInput by remember { mutableStateOf(entry.amountMl.toString()) }
        ZeusDialog(
            title = "Edit water entry",
            onDismiss = { editing = null },
            onConfirm = {
                amountInput.toIntOrNull()?.let { viewModel.updateWater(entry.id, it) }
                editing = null
            },
            confirmEnabled = (amountInput.toIntOrNull() ?: 0) in 1..2000
        ) {
            ZeusTextField(
                value = amountInput,
                onValueChange = { amountInput = it.filter { ch -> ch.isDigit() }.take(4) },
                label = "Amount (ml)"
            )
        }
    }
    deleting?.let { entry ->
        ZeusDialog(
            title = "Delete water entry?",
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteWater(entry.id)
                deleting = null
            },
            confirmLabel = "Delete",
            destructive = true
        ) {
            Text(
                "${entry.amountMl} ml will be removed from today's total.",
                style = MaterialTheme.typography.bodyLarge,
                color = ZeusColors.Ivory
            )
        }
    }
}

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun formatTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(timeFormatter)
