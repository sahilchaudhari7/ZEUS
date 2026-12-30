package com.zeus.tracker.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zeus.tracker.data.Note
import com.zeus.tracker.data.NoteSection
import com.zeus.tracker.data.ZeusData
import com.zeus.tracker.data.ZeusViewModel

@Composable
fun NotesScreen(viewModel: ZeusViewModel, data: ZeusData, onBack: () -> Unit) {
    var selectedSection by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var showAddNote by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Note?>(null) }
    var deletingNote by remember { mutableStateOf<Note?>(null) }
    var showSectionsDialog by remember { mutableStateOf(false) }
    var deletingSection by remember { mutableStateOf<NoteSection?>(null) }

    val sectionName = { id: String -> data.noteSections.firstOrNull { it.id == id }?.name ?: "General" }
    val visibleNotes = data.notes
        .filter { selectedSection == null || it.sectionId == selectedSection }
        .filter {
            search.isBlank() ||
                it.title.contains(search, ignoreCase = true) ||
                it.body.contains(search, ignoreCase = true)
        }
        .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt })

    ZeusScreen(
        title = "Notes",
        onBack = onBack,
        actions = {
            IconButton(onClick = { showSectionsDialog = true }) {
                Icon(Icons.Rounded.Settings, contentDescription = "Manage sections", tint = ZeusColors.Gold)
            }
            IconButton(onClick = { showAddNote = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "New note", tint = ZeusColors.Gold)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                SectionChip("All", selectedSection == null) { selectedSection = null }
                data.noteSections.forEach { section ->
                    SectionChip(section.name, selectedSection == section.id) { selectedSection = section.id }
                }
            }

            ZeusTextField(
                value = search,
                onValueChange = { search = it },
                label = "Search notes",
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = ZeusColors.Muted, modifier = Modifier.size(18.dp))
                }
            )

            SectionLabel(
                "Notes",
                trailing = {
                    Text("${visibleNotes.size}", style = MaterialTheme.typography.labelMedium, color = ZeusColors.IceBlue)
                }
            )

            if (visibleNotes.isEmpty()) {
                EmptyState(
                    Icons.Rounded.StickyNote2,
                    if (search.isNotBlank()) "No matching notes" else "No notes here",
                    if (search.isNotBlank()) "Try a different search term." else "Create a note or choose another section."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visibleNotes.forEach { note ->
                        NoteCard(
                            note = note,
                            sectionLabel = sectionName(note.sectionId),
                            onOpen = { editing = note },
                            onPin = { viewModel.toggleNotePin(note.id) },
                            onDelete = { deletingNote = note }
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showAddNote) {
        NoteEditorDialog(
            note = null,
            sections = data.noteSections,
            initialSectionId = selectedSection ?: data.noteSections.first().id,
            onDismiss = { showAddNote = false },
            onSave = { sectionId, title, body ->
                viewModel.addNote(sectionId, title, body)
                showAddNote = false
            }
        )
    }
    editing?.let { note ->
        NoteEditorDialog(
            note = note,
            sections = data.noteSections,
            initialSectionId = note.sectionId,
            onDismiss = { editing = null },
            onSave = { sectionId, title, body ->
                viewModel.updateNote(note.id, sectionId, title, body, note.pinned)
                editing = null
            }
        )
    }
    deletingNote?.let { note ->
        ZeusDialog(
            title = "Delete note?",
            onDismiss = { deletingNote = null },
            onConfirm = {
                viewModel.deleteNote(note.id)
                deletingNote = null
            },
            confirmLabel = "Delete",
            destructive = true
        ) {
            Text(
                "\"${note.title.ifBlank { "Untitled note" }}\" will be permanently deleted.",
                style = MaterialTheme.typography.bodyLarge,
                color = ZeusColors.Ivory
            )
        }
    }
    if (showSectionsDialog) {
        SectionsDialog(
            sections = data.noteSections,
            onDismiss = { showSectionsDialog = false },
            onAdd = { viewModel.addNoteSection(it) },
            onDelete = {
                showSectionsDialog = false
                deletingSection = it
            }
        )
    }
    deletingSection?.let { section ->
        val fallback = data.noteSections.firstOrNull { it.id != section.id }?.name ?: "another section"
        ZeusDialog(
            title = "Delete section?",
            onDismiss = { deletingSection = null },
            onConfirm = {
                viewModel.deleteNoteSection(section.id)
                if (selectedSection == section.id) selectedSection = null
                deletingSection = null
            },
            confirmLabel = "Delete",
            destructive = true
        ) {
            Text(
                "Notes in \"${section.name}\" will move to \"$fallback\".",
                style = MaterialTheme.typography.bodyLarge,
                color = ZeusColors.Ivory
            )
        }
    }
}

@Composable
private fun SectionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ZeusColors.Charcoal,
            labelColor = ZeusColors.Muted,
            selectedContainerColor = ZeusColors.Gold,
            selectedLabelColor = ZeusColors.Obsidian
        )
    )
}

@Composable
private fun NoteCard(
    note: Note,
    sectionLabel: String,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit
) {
    ZeusCard(onClick = onOpen) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        note.title.ifBlank { "Untitled note" },
                        style = MaterialTheme.typography.titleMedium,
                        color = ZeusColors.Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        sectionLabel.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = ZeusColors.Gold
                    )
                }
                IconButton(onClick = onPin) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                        tint = if (note.pinned) ZeusColors.Gold else ZeusColors.Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onOpen) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit note", tint = ZeusColors.Muted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = ZeusColors.Muted, modifier = Modifier.size(18.dp))
                }
            }
            if (note.body.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    note.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZeusColors.Muted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NoteEditorDialog(
    note: Note?,
    sections: List<NoteSection>,
    initialSectionId: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var sectionId by remember { mutableStateOf(initialSectionId) }
    var title by remember { mutableStateOf(note?.title.orEmpty()) }
    var body by remember { mutableStateOf(note?.body.orEmpty()) }

    ZeusDialog(
        title = if (note == null) "New note" else "Edit note",
        onDismiss = onDismiss,
        onConfirm = { onSave(sectionId, title, body) },
        confirmEnabled = title.isNotBlank() || body.isNotBlank()
    ) {
        ZeusTextField(value = title, onValueChange = { title = it }, label = "Title", placeholder = "Optional")
        ZeusTextField(
            value = body,
            onValueChange = { body = it },
            label = "Note",
            placeholder = "Write anything...",
            singleLine = false,
            maxLines = 6
        )
        Text("Section", style = MaterialTheme.typography.bodyMedium, color = ZeusColors.Muted)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            sections.forEach { section ->
                SectionChip(section.name, sectionId == section.id) { sectionId = section.id }
            }
        }
    }
}

@Composable
private fun SectionsDialog(
    sections: List<NoteSection>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (NoteSection) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    ZeusDialog(
        title = "Note sections",
        onDismiss = onDismiss,
        onConfirm = {
            if (newName.isNotBlank()) onAdd(newName)
            onDismiss()
        },
        confirmLabel = "Add",
        confirmEnabled = newName.isNotBlank()
    ) {
        ZeusTextField(value = newName, onValueChange = { newName = it }, label = "New section name")
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            sections.forEach { section ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        section.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ZeusColors.Ivory,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onDelete(section) },
                        enabled = sections.size > 1
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete section ${section.name}",
                            tint = if (sections.size > 1) ZeusColors.Danger else ZeusColors.Muted.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
