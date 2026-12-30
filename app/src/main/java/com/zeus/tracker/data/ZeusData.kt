package com.zeus.tracker.data

/** Immutable snapshot of all locally stored ZEUS user data. */
data class ZeusData(
    val habits: List<Habit> = emptyList(),
    /** ISO date (yyyy-MM-dd) -> set of completed habit ids. */
    val completions: Map<String, Set<String>> = emptyMap(),
    val food: List<FoodEntry> = emptyList(),
    val water: List<WaterEntry> = emptyList(),
    val waterGoalMl: Int = DEFAULT_WATER_GOAL_ML,
    val journal: List<JournalEntry> = emptyList(),
    val journalReminderEnabled: Boolean = false,
    val journalReminderHour: Int = 21,
    val journalReminderMinute: Int = 0,
    val noteSections: List<NoteSection> = listOf(NoteSection(DEFAULT_SECTION_ID, "General")),
    val notes: List<Note> = emptyList()
) {
    companion object {
        const val DEFAULT_WATER_GOAL_ML = 2500
        const val DEFAULT_SECTION_ID = "general"
    }
}

data class Habit(
    val id: String,
    val name: String,
    val daily: Boolean,
    /** ISO day-of-week values 1 (Monday) .. 7 (Sunday); used only when [daily] is false. */
    val weekdays: Set<Int> = emptySet(),
    val createdDate: String = ""
)

data class FoodEntry(
    val id: String,
    val date: String,
    val meal: MealType,
    val name: String,
    val quantity: String
)

data class WaterEntry(
    val id: String,
    val date: String,
    val amountMl: Int,
    val timeMillis: Long
)

data class JournalEntry(
    val id: String,
    val date: String,
    val body: String,
    val mood: Mood? = null,
    val updatedAt: Long = 0L
)

data class NoteSection(
    val id: String,
    val name: String
)

data class Note(
    val id: String,
    val sectionId: String,
    val title: String,
    val body: String,
    val pinned: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks")
}

enum class Mood(val label: String) {
    CALM("Calm"),
    HAPPY("Happy"),
    FOCUSED("Focused"),
    TIRED("Tired"),
    LOW("Low"),
    ANXIOUS("Anxious")
}

/** UI navigation targets. */
sealed class Screen(val title: String) {
    data object Home : Screen("ZEUS")
    data object Habits : Screen("Habits")
    data object Food : Screen("Food")
    data object Water : Screen("Water")
    data object Journal : Screen("Journal")
    data object Notes : Screen("Notes")
    data object Progress : Screen("Progress")
}
