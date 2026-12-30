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
import androidx.compose.material.icons.rounded.Restaurant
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
import androidx.compose.ui.unit.dp
import com.zeus.tracker.data.FoodEntry
import com.zeus.tracker.data.MealType
import com.zeus.tracker.data.ZeusData
import com.zeus.tracker.data.ZeusLogic
import com.zeus.tracker.data.ZeusViewModel

@Composable
fun FoodScreen(viewModel: ZeusViewModel, data: ZeusData, onBack: () -> Unit) {
    var selectedDate by remember { mutableStateOf(ZeusLogic.today()) }
    var editorMeal by remember { mutableStateOf<MealType?>(null) }
    var editing by remember { mutableStateOf<FoodEntry?>(null) }
    var deleting by remember { mutableStateOf<FoodEntry?>(null) }

    val dateIso = ZeusLogic.toIso(selectedDate)
    val entries = ZeusLogic.foodEntries(data, selectedDate)
    val grouped = entries.groupBy { it.meal }

    ZeusScreen(title = "Food", onBack = onBack) { padding ->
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
                "Daily food history",
                trailing = {
                    Text(
                        "${entries.size} ${if (entries.size == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZeusColors.IceBlue
                    )
                }
            )

            if (entries.isEmpty()) {
                EmptyState(
                    Icons.Rounded.Restaurant,
                    "Nothing logged",
                    "Add breakfast, lunch, dinner or snacks for this day."
                )
            }

            MealType.entries.forEach { meal ->
                val mealEntries = grouped[meal].orEmpty()
                ZeusCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                meal.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = ZeusColors.Gold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { editorMeal = meal }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add ${meal.label}", tint = ZeusColors.Gold)
                            }
                        }
                        if (mealEntries.isEmpty()) {
                            Text(
                                "No entries",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZeusColors.Muted.copy(alpha = 0.7f)
                            )
                        } else {
                            mealEntries.forEach { entry ->
                                ZeusListRow(
                                    title = entry.name,
                                    subtitle = entry.quantity.ifBlank { null },
                                    trailing = {
                                        IconButton(onClick = { editing = entry }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit entry", tint = ZeusColors.Muted, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deleting = entry }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = ZeusColors.Muted, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    editorMeal?.let { meal ->
        FoodEditorDialog(
            entry = null,
            initialMeal = meal,
            onDismiss = { editorMeal = null },
            onSave = { chosenMeal, name, quantity ->
                viewModel.addFood(dateIso, chosenMeal, name, quantity)
                editorMeal = null
            }
        )
    }
    editing?.let { entry ->
        FoodEditorDialog(
            entry = entry,
            initialMeal = entry.meal,
            onDismiss = { editing = null },
            onSave = { chosenMeal, name, quantity ->
                viewModel.updateFood(entry.id, chosenMeal, name, quantity)
                editing = null
            }
        )
    }
    deleting?.let { entry ->
        ZeusDialog(
            title = "Delete food entry?",
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteFood(entry.id)
                deleting = null
            },
            confirmLabel = "Delete",
            destructive = true
        ) {
            Text("\"${entry.name}\" will be removed from this day.", style = MaterialTheme.typography.bodyLarge, color = ZeusColors.Ivory)
        }
    }
}

@Composable
private fun FoodEditorDialog(
    entry: FoodEntry?,
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onSave: (MealType, String, String) -> Unit
) {
    var meal by remember { mutableStateOf(initialMeal) }
    var name by remember { mutableStateOf(entry?.name.orEmpty()) }
    var quantity by remember { mutableStateOf(entry?.quantity.orEmpty()) }

    ZeusDialog(
        title = if (entry == null) "Log food" else "Edit entry",
        onDismiss = onDismiss,
        onConfirm = { onSave(meal, name, quantity) },
        confirmEnabled = name.isNotBlank()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            MealType.entries.forEach { option ->
                FilterChip(
                    selected = meal == option,
                    onClick = { meal = option },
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
        ZeusTextField(value = name, onValueChange = { name = it }, label = "Food name", placeholder = "e.g. Grilled chicken")
        ZeusTextField(value = quantity, onValueChange = { quantity = it }, label = "Quantity", placeholder = "e.g. 1 plate, 200 g")
    }
}
