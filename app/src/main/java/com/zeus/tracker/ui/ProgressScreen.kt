package com.zeus.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Monitoring
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zeus.tracker.data.ZeusData
import com.zeus.tracker.data.ZeusLogic
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ProgressScreen(data: ZeusData, onBack: () -> Unit) {
    val currentMonth = YearMonth.from(ZeusLogic.today())
    var month by remember { mutableStateOf(currentMonth) }
    var selectedDate by remember { mutableStateOf(ZeusLogic.today()) }

    val cells = ZeusLogic.calendarMonth(month)
    val weeklyWater = ZeusLogic.weeklyWater(data)
    val weeklyFood = ZeusLogic.weeklyFood(data)
    val completions = ZeusLogic.totalCompletions(data, 30)
    val rate = ZeusLogic.habitCompletionRate(data, 30)
    val bestStreak = data.habits.maxOfOrNull { ZeusLogic.habitStreak(data, it.id) } ?: 0
    val (journalDays, window) = ZeusLogic.journalConsistency(data, 30)
    val journalPercent = (journalDays * 100) / window

    ZeusScreen(title = "Progress", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            ZeusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            ZeusLogic.displayMonth(month),
                            style = MaterialTheme.typography.titleLarge,
                            color = ZeusColors.Ivory,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { month = month.minusMonths(1) },
                            enabled = month > YearMonth.of(2000, 1)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = ZeusColors.Gold)
                        }
                        IconButton(
                            onClick = { month = month.plusMonths(1) },
                            enabled = month < currentMonth
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Next month",
                                tint = if (month < currentMonth) ZeusColors.Gold else ZeusColors.Muted.copy(alpha = 0.4f)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { label ->
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = ZeusColors.Gold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    for (week in cells.chunked(7)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            week.forEach { date ->
                                CalendarDayCell(
                                    date = date,
                                    month = month,
                                    selected = date == selectedDate,
                                    data = data,
                                    onClick = { if (date != null) selectedDate = date },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    LegendRow()
                }
            }

            SelectedDaySummary(data, selectedDate)

            SectionLabel("Habits · last 30 days")
            ZeusCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatMetric("Completions", "$completions", modifier = Modifier.weight(1f))
                        StatMetric("Completion rate", "$rate%", modifier = Modifier.weight(1f))
                        StatMetric("Best streak", "${bestStreak}d", modifier = Modifier.weight(1f))
                    }
                    if (data.habits.isNotEmpty()) {
                        data.habits.forEach { habit ->
                            val habitRate = ZeusLogic.habitCompletionRate(
                                ZeusData(habits = listOf(habit), completions = data.completions),
                                30
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    habit.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ZeusColors.Ivory,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "$habitRate%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ZeusColors.Gold
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { habitRate / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = ZeusColors.Gold,
                                trackColor = ZeusColors.CharcoalLight,
                                drawStopIndicator = {}
                            )
                        }
                    } else {
                        Text("Create habits to see completion statistics.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            SectionLabel("Water & food · last 7 days")
            ZeusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    val goal = data.waterGoalMl.coerceAtLeast(1)
                    weeklyWater.forEachIndexed { index, water ->
                        val food = weeklyFood[index]
                        val ratio = (water.amount.toFloat() / goal).coerceIn(0f, 1f)
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    ZeusLogic.shortDate(ZeusLogic.toIso(water.date)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ZeusColors.Ivory,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${water.amount} ml · ${food.amount} food",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ZeusColors.IceBlue
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = ZeusColors.IceBlue,
                                trackColor = ZeusColors.CharcoalLight,
                                drawStopIndicator = {}
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Weekly total: ${weeklyWater.sumOf { it.amount }} ml · ${weeklyFood.sumOf { it.amount }} food entries",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZeusColors.Gold
                    )
                }
            }

            SectionLabel("Journal consistency")
            ZeusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "$journalDays of $window days written ($journalPercent%)",
                        style = MaterialTheme.typography.titleMedium,
                        color = ZeusColors.Ivory
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { journalPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = ZeusColors.GoldSoft,
                        trackColor = ZeusColors.CharcoalLight,
                        drawStopIndicator = {}
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate?,
    month: YearMonth,
    selected: Boolean,
    data: ZeusData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inMonth = date?.year == month.year && date.month == month.month
    val isToday = date == ZeusLogic.today()
    val dayColor = when {
        selected -> ZeusColors.Gold
        inMonth -> ZeusColors.Ivory
        else -> ZeusColors.Muted.copy(alpha = 0.35f)
    }
    Box(
        modifier = modifier
            .height(50.dp)
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ZeusColors.CharcoalLight else Color.Transparent)
            .border(
                1.dp,
                if (selected) ZeusColors.Gold else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .zeusPressable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (date != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = dayColor
                )
                Spacer(Modifier.height(3.dp))
                ActivityDots(date, data)
                if (isToday) {
                    Box(
                        Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(ZeusColors.IceBlue)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityDots(date: LocalDate, data: ZeusData) {
    val iso = ZeusLogic.toIso(date)
    val flags = listOf(
        (ZeusLogic.habitProgress(data, date).first > 0) to ZeusColors.Gold,
        (ZeusLogic.waterTotal(data, date) > 0) to ZeusColors.IceBlue,
        ZeusLogic.foodEntries(data, date).isNotEmpty() to ZeusColors.GoldSoft,
        (ZeusLogic.journalEntry(data, date) != null) to ZeusColors.Ivory
    )
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        flags.forEach { (active, color) ->
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (active) color else ZeusColors.CharcoalLight)
            )
        }
    }
}

@Composable
private fun LegendRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LegendItem("Habits", ZeusColors.Gold)
        LegendItem("Water", ZeusColors.IceBlue)
        LegendItem("Food", ZeusColors.GoldSoft)
        LegendItem("Journal", ZeusColors.Ivory)
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = ZeusColors.Muted)
    }
}

@Composable
private fun StatMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = ZeusColors.Muted)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = ZeusColors.Gold)
    }
}

@Composable
private fun SelectedDaySummary(data: ZeusData, date: LocalDate) {
    val (done, scheduled) = ZeusLogic.habitProgress(data, date)
    val water = ZeusLogic.waterTotal(data, date)
    val food = ZeusLogic.foodEntries(data, date).size
    val entry = ZeusLogic.journalEntry(data, date)

    ZeusCard(brush = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(ZeusColors.CharcoalLight, ZeusColors.Charcoal)
    )) {
        Column(modifier = Modifier.padding(16.dp)) {
            SectionLabel("Selected day · ${ZeusLogic.shortDate(ZeusLogic.toIso(date))}")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetric("Habits", "$done / $scheduled", modifier = Modifier.weight(1f))
                StatMetric("Water", "$water ml", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetric("Food", "$food", modifier = Modifier.weight(1f))
                StatMetric(
                    "Journal",
                    if (entry == null) "—" else entry.mood?.label ?: "Written",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
