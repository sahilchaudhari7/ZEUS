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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zeus.tracker.data.Habit
import com.zeus.tracker.data.ZeusData
import com.zeus.tracker.data.ZeusLogic
import com.zeus.tracker.data.ZeusViewModel
import java.time.LocalDate

@Composable
fun HabitsScreen(viewModel: ZeusViewModel, data: ZeusData, onBack: () -> Unit) {
    var selectedDate by remember { mutableStateOf(ZeusLogic.today()) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Habit?>(null) }
    var deleting by remember { mutableStateOf<Habit?>(null) }

    val scheduled = ZeusLogic.scheduledHabits(data, selectedDate)
    val completed = scheduled.count { ZeusLogic.isCompleted(data, it.id, selectedDate) }
    val unscheduled = data.habits.filterNot { scheduled.contains(it) }

    ZeusScreen(
        title = "Habits",
        onBack = onBack,
        actions = {
            IconButton(onClick = { showAdd = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "New habit", tint = ZeusColors.Gold)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DateStrip(selectedDate, onSelect = { selectedDate = it })

            SectionLabel(
                "Scheduled",
                trailing = {
                    Text(
                        "$completed / ${scheduled.size} done",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZeusColors.IceBlue
                    )
                }
            )

            if (scheduled.isEmpty()) {
                EmptyState(
                    Icons.Rounded.CheckCircle,
                    "Nothing scheduled",
                    "Create a habit with a daily or weekday schedule to begin."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    scheduled.forEach { habit ->
                        HabitCard(
                            habit = habit,
                            data = data,
                            selectedDate = selectedDate,
                            onToggle = { viewModel.toggleHabitCompletion(habit.id, ZeusLogic.toIso(selectedDate)) },
                            onEdit = { editing = habit },
                            onDelete = { deleting = habit }
                        )
                    }
                }
            }

            if (unscheduled.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                SectionLabel("Other days")
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    unscheduled.forEach { habit ->
                        HabitCard(
                            habit = habit,
                            data = data,
                            selectedDate = selectedDate,
                            onToggle = null,
                            onEdit = { editing = habit },
                            onDelete = { deleting = habit }
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showAdd) {
        HabitEditorDialog(
            habit = null,
            onDismiss = { showAdd = false },
            onSave = { name, daily, weekdays ->
                viewModel.addHabit(name, daily, weekdays)
                showAdd = false
            }
        )
    }
    editing?.let { habit ->
        HabitEditorDialog(
            habit = habit,
            onDismiss = { editing = null },
            onSave = { name, daily, weekdays ->
                viewModel.updateHabit(habit.id, name, daily, weekdays)
                editing = null
            }
        )
    }
    deleting?.let { habit ->
        ZeusDialog(
            title = "Delete habit?",
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteHabit(habit.id)
                deleting = null
            },
            confirmLabel = "Delete",
            destructive = true
        ) {
            Text(
                "\"${habit.name}\" and its completion history will be removed.",
                style = MaterialTheme.typography.bodyLarge,
                color = ZeusColors.Ivory
            )
        }
    }
}

@Composable
private fun HabitCard(
    habit: Habit,
    data: ZeusData,
    selectedDate: LocalDate,
    onToggle: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val done = onToggle != null && ZeusLogic.isCompleted(data, habit.id, selectedDate)
    val streak = ZeusLogic.habitStreak(data, habit.id)
    val scheduleText = if (habit.daily) "Every day" else ZeusLogic.weekdayLabel(habit.weekdays)

    ZeusCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onToggle != null) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (done) ZeusColors.Gold else Color.Transparent)
                            .border(1.5.dp, if (done) ZeusColors.Gold else ZeusColors.Muted, CircleShape)
                            .zeusPressable(onClick = onToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        if (done) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Completed",
                                tint = ZeusColors.Obsidian,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(habit.name, style = MaterialTheme.typography.titleMedium, color = ZeusColors.Ivory)
                    Text(scheduleText, style = MaterialTheme.typography.bodyMedium, color = ZeusColors.Muted)
                    Text(
                        if (streak > 0) "$streak day streak" else "Start a streak today",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (streak > 0) ZeusColors.Gold else ZeusColors.Muted
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit habit", tint = ZeusColors.Muted)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete habit", tint = ZeusColors.Muted)
                }
            }
            Spacer(Modifier.height(10.dp))
            HabitHistoryStrip(ZeusLogic.habitHistory(data, habit.id, days = 14))
        }
    }
}

@Composable
private fun HabitHistoryStrip(history: List<com.zeus.tracker.data.DayStatus>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        history.forEach { day ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(
                    ZeusLogic.dayLetter(day.date),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (day.scheduled) ZeusColors.Muted else ZeusColors.Muted.copy(alpha = 0.35f)
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                day.completed -> ZeusColors.Gold
                                day.scheduled -> ZeusColors.CharcoalLight
                                else -> Color.Transparent
                            }
                        )
                        .border(
                            1.dp,
                            if (day.scheduled && !day.completed) ZeusColors.Hairline else Color.Transparent,
                            CircleShape
                        )
                )
            }
        }
    }
}

@Composable
private fun HabitEditorDialog(
    habit: Habit?,
    onDismiss: () -> Unit,
    onSave: (String, Boolean, Set<Int>) -> Unit
) {
    var name by remember { mutableStateOf(habit?.name.orEmpty()) }
    var daily by remember { mutableStateOf(habit?.daily ?: true) }
    var weekdays by remember { mutableStateOf(habit?.weekdays ?: setOf(1, 3, 5)) }
    val valid = name.isNotBlank() && (daily || weekdays.isNotEmpty())

    ZeusDialog(
        title = if (habit == null) "New habit" else "Edit habit",
        onDismiss = onDismiss,
        onConfirm = { onSave(name, daily, weekdays) },
        confirmEnabled = valid
    ) {
        ZeusTextField(value = name, onValueChange = { name = it }, label = "Habit name", placeholder = "e.g. Read 20 pages")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = daily,
                onClick = { daily = true },
                label = { Text("Every day") },
                colors = chipColors()
            )
            FilterChip(
                selected = !daily,
                onClick = { daily = false },
                label = { Text("Selected days") },
                colors = chipColors()
            )
        }
        if (!daily) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val letters = listOf("M", "T", "W", "T", "F", "S", "S")
                letters.forEachIndexed { index, letter ->
                    val day = index + 1
                    val selected = day in weekdays
                    FilterChip(
                        selected = selected,
                        onClick = {
                            weekdays = if (selected) weekdays - day else weekdays + day
                        },
                        label = { Text(letter) },
                        colors = chipColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ZeusColors.CharcoalLight,
    labelColor = ZeusColors.Muted,
    selectedContainerColor = ZeusColors.Gold,
    selectedLabelColor = ZeusColors.Obsidian,
    selectedLeadingIconColor = ZeusColors.Obsidian
)
