package com.zeus.tracker.ui

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zeus.tracker.data.JournalEntry
import com.zeus.tracker.data.Mood
import com.zeus.tracker.data.ZeusData
import com.zeus.tracker.data.ZeusLogic
import com.zeus.tracker.data.ZeusViewModel
import com.zeus.tracker.reminders.JournalReminderScheduler
import java.time.LocalDate
import java.util.Locale

@Composable
fun JournalScreen(viewModel: ZeusViewModel, data: ZeusData, onBack: () -> Unit) {
    val context = LocalContext.current
    var permissionGranted by remember { mutableStateOf(JournalReminderScheduler.canPostNotifications(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = JournalReminderScheduler.canPostNotifications(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var selectedDate by remember { mutableStateOf(ZeusLogic.today()) }
    var body by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf<Mood?>(null) }
    var savedNotice by remember { mutableStateOf(false) }
    var deletingDate by remember { mutableStateOf<String?>(null) }

    val dateIso = ZeusLogic.toIso(selectedDate)
    val existing = ZeusLogic.journalEntry(data, selectedDate)
    val previous = data.journal.sortedByDescending { it.date }
    val permissionMessage = if (!permissionGranted) {
        "Notifications are unavailable. Allow notification permission for ZEUS in Android settings to receive the daily reminder."
    } else {
        null
    }

    LaunchedEffect(dateIso, existing?.updatedAt) {
        body = existing?.body.orEmpty()
        mood = existing?.mood
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted && JournalReminderScheduler.canPostNotifications(context)
        viewModel.setJournalReminder(permissionGranted, data.journalReminderHour, data.journalReminderMinute)
    }

    fun enableReminder() {
        if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setJournalReminder(true, data.journalReminderHour, data.journalReminderMinute)
        }
    }

    fun showTimePicker() {
        TimePickerDialog(
            context,
            { _, hour, minute ->
                if (permissionGranted) {
                    viewModel.setJournalReminder(enabled = true, hour = hour, minute = minute)
                }
            },
            data.journalReminderHour,
            data.journalReminderMinute,
            false
        ).show()
    }

    ZeusScreen(title = "Journal", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            DateStrip(selectedDate, onSelect = { selectedDate = it })

            ZeusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionLabel(
                        "Daily entry",
                        trailing = {
                            Text(
                                if (existing != null) "Written" else "Not yet",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (existing != null) ZeusColors.Gold else ZeusColors.Muted
                            )
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("Mood (optional)", style = MaterialTheme.typography.bodyMedium, color = ZeusColors.Muted)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Mood.entries.forEach { option ->
                            FilterChip(
                                selected = mood == option,
                                onClick = { mood = if (mood == option) null else option },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ZeusColors.CharcoalLight,
                                    labelColor = ZeusColors.Muted,
                                    selectedContainerColor = ZeusColors.Gold,
                                    selectedLabelColor = ZeusColors.Obsidian
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ZeusTextField(
                        value = body,
                        onValueChange = { body = it; savedNotice = false },
                        label = "Your thoughts",
                        placeholder = "Write about your day...",
                        singleLine = false,
                        maxLines = 8
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ZeusPrimaryButton(
                            text = "Save entry",
                            onClick = {
                                viewModel.upsertJournal(dateIso, body, mood)
                                savedNotice = true
                            },
                            enabled = body.isNotBlank() || mood != null || existing != null
                        )
                        if (savedNotice) {
                            Text("Saved", style = MaterialTheme.typography.labelMedium, color = ZeusColors.IceBlue)
                        }
                        Spacer(Modifier.weight(1f))
                        if (existing != null) {
                            TextButton(onClick = { deletingDate = dateIso }) {
                                Text("Delete", color = ZeusColors.Danger)
                            }
                        }
                    }
                }
            }

            ZeusCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = ZeusColors.Gold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily reminder", style = MaterialTheme.typography.titleMedium, color = ZeusColors.Ivory)
                            val status = when {
                                !permissionGranted -> "Unavailable · notifications blocked"
                                data.journalReminderEnabled -> "Local notification at ${reminderTime(data)}"
                                else -> "Off · ${reminderTime(data)}"
                            }
                            Text(
                                status,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (permissionGranted) ZeusColors.Muted else ZeusColors.Danger
                            )
                        }
                        Switch(
                            checked = data.journalReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) enableReminder()
                                else viewModel.setJournalReminder(false, data.journalReminderHour, data.journalReminderMinute)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ZeusColors.Obsidian,
                                checkedTrackColor = ZeusColors.Gold,
                                uncheckedThumbColor = ZeusColors.Muted,
                                uncheckedTrackColor = ZeusColors.CharcoalLight
                            )
                        )
                    }
                    if (data.journalReminderEnabled && permissionGranted) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { showTimePicker() }) {
                            Text("Change time", color = ZeusColors.IceBlue, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (data.journalReminderEnabled && !permissionGranted) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { enableReminder() }) {
                            Text("Enable notifications", color = ZeusColors.Gold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (permissionMessage != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(permissionMessage, style = MaterialTheme.typography.bodyMedium, color = ZeusColors.Danger)
                    }
                }
            }

            SectionLabel(
                "Previous entries",
                trailing = { Text("${previous.size}", style = MaterialTheme.typography.labelMedium, color = ZeusColors.IceBlue) }
            )
            if (previous.isEmpty()) {
                EmptyState(
                    Icons.Rounded.EditNote,
                    "No entries yet",
                    "Your dated journal entries will appear here."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    previous.forEach { entry ->
                        JournalEntryCard(
                            entry = entry,
                            onOpen = { selectedDate = ZeusLogic.fromIso(entry.date) },
                            onDelete = { deletingDate = entry.date }
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    deletingDate?.let { iso ->
        ZeusDialog(
            title = "Delete journal entry?",
            onDismiss = { deletingDate = null },
            onConfirm = {
                viewModel.deleteJournal(iso)
                deletingDate = null
            },
            confirmLabel = "Delete",
            destructive = true
        ) {
            Text(
                "The entry for ${ZeusLogic.shortDate(iso)} will be permanently removed.",
                style = MaterialTheme.typography.bodyLarge,
                color = ZeusColors.Ivory
            )
        }
    }
}

@Composable
private fun JournalEntryCard(entry: JournalEntry, onOpen: () -> Unit, onDelete: () -> Unit) {
    ZeusCard(onClick = onOpen) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ZeusLogic.shortDate(entry.date),
                    style = MaterialTheme.typography.titleMedium,
                    color = ZeusColors.Ivory,
                    modifier = Modifier.weight(1f)
                )
                if (entry.mood != null) {
                    Text(
                        entry.mood.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = ZeusColors.Gold
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = ZeusColors.Muted, modifier = Modifier.size(18.dp))
                }
            }
            if (entry.body.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    entry.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZeusColors.Muted,
                    maxLines = 3
                )
            }
        }
    }
}

private fun reminderTime(data: ZeusData): String =
    String.format(Locale.getDefault(), "%02d:%02d", data.journalReminderHour, data.journalReminderMinute)
