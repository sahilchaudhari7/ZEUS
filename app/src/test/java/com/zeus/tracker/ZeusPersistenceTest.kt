package com.zeus.tracker

import com.zeus.tracker.data.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZeusPersistenceTest {
    @Test
    fun fullStateIncludingReminderSettingsSurvivesRoundTrip() {
        val original = ZeusData(
            habits = listOf(Habit("h1", "Run", daily = false, weekdays = setOf(1, 3, 5), createdDate = "2026-12-30")),
            completions = mapOf("2026-12-30" to setOf("h1")),
            food = listOf(FoodEntry("f1", "2026-12-30", MealType.LUNCH, "Salad", "1 bowl")),
            water = listOf(WaterEntry("w1", "2026-12-30", 250, 1000L)),
            waterGoalMl = 3000,
            journal = listOf(JournalEntry("j1", "2026-12-30", "Text", Mood.CALM, 2000L)),
            journalReminderEnabled = true,
            journalReminderHour = 7,
            journalReminderMinute = 45,
            noteSections = listOf(NoteSection("general", "General"), NoteSection("ideas", "Ideas")),
            notes = listOf(Note("n1", "ideas", "Title", "Body", true, 3000L, 4000L))
        )
        assertEquals(original, ZeusJson.decode(ZeusJson.encode(original)))
    }

    @Test
    fun emptyStorageUsesSafeDefaults() {
        val decoded = ZeusJson.decode("{}")
        assertFalse(decoded.journalReminderEnabled)
        assertEquals(21, decoded.journalReminderHour)
        assertEquals(0, decoded.journalReminderMinute)
        assertEquals(ZeusData.DEFAULT_WATER_GOAL_ML, decoded.waterGoalMl)
        assertEquals(listOf("General"), decoded.noteSections.map { it.name })
        assertTrue(decoded.habits.isEmpty())
    }

    @Test
    fun decodeClampsReminderTimeAndWaterGoal() {
        val raw = """{"journalReminderEnabled":true,"journalReminderHour":99,"journalReminderMinute":-5,"waterGoalMl":99999,"noteSections":[]}"""
        val decoded = ZeusJson.decode(raw)
        assertTrue(decoded.journalReminderEnabled)
        assertEquals(23, decoded.journalReminderHour)
        assertEquals(0, decoded.journalReminderMinute)
        assertEquals(10000, decoded.waterGoalMl)
        assertEquals(1, decoded.noteSections.size)
    }

    @Test
    fun decodeSkipsMalformedEntriesAndFallsBackOnUnknownEnums() {
        val raw = """{"habits":[123,{"id":"h1","name":"Run","daily":true}],"food":[{"date":"2026-12-30","meal":"UNKNOWN","name":"X"}]}"""
        val decoded = ZeusJson.decode(raw)
        assertEquals(1, decoded.habits.size)
        assertEquals("Run", decoded.habits.first().name)
        assertEquals(1, decoded.food.size)
        assertEquals(MealType.BREAKFAST, decoded.food.first().meal)
    }
}
