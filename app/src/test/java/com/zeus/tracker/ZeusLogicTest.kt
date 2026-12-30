package com.zeus.tracker

import com.zeus.tracker.data.*
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZeusLogicTest {
    private val wednesday = LocalDate.of(2026, 12, 30)
    private val thursday = LocalDate.of(2026, 12, 31)

    private val dailyHabit = Habit("h1", "Meditate", daily = true)
    private val mwfHabit = Habit("h2", "Deep work", daily = false, weekdays = setOf(1, 3, 5))

    @Test
    fun schedulesDailyAndSelectedWeekdays() {
        assertTrue(ZeusLogic.isScheduled(dailyHabit, wednesday))
        assertTrue(ZeusLogic.isScheduled(mwfHabit, wednesday)) // Wednesday = 3
        assertFalse(ZeusLogic.isScheduled(mwfHabit, thursday)) // Thursday = 4
        assertEquals("Mon · Wed · Fri", ZeusLogic.weekdayLabel(mwfHabit.weekdays))
    }

    @Test
    fun tracksCompletionsAndDailyProgress() {
        val data = ZeusData(
            habits = listOf(dailyHabit, mwfHabit),
            completions = mapOf(ZeusLogic.toIso(wednesday) to setOf("h1"))
        )
        assertTrue(ZeusLogic.isCompleted(data, "h1", wednesday))
        assertFalse(ZeusLogic.isCompleted(data, "h2", wednesday))
        assertEquals(1 to 2, ZeusLogic.habitProgress(data, wednesday))
        assertEquals(0 to 1, ZeusLogic.habitProgress(data, thursday))
    }

    @Test
    fun streakCountsCompletedScheduledDaysAndSkipsRestDays() {
        val completions = mapOf(
            "2026-12-23" to setOf("h2"), // Wed
            "2026-12-25" to setOf("h2"), // Fri
            "2026-12-28" to setOf("h2"), // Mon
            "2026-12-30" to setOf("h2")  // Wed (today)
        )
        val data = ZeusData(habits = listOf(mwfHabit), completions = completions)
        // 23, 25, 28, 30 are consecutive scheduled completions (rest days skipped).
        assertEquals(4, ZeusLogic.habitStreak(data, "h2", wednesday))
        assertEquals(4, ZeusLogic.longestStreak(data, "h2", wednesday))
    }

    @Test
    fun streakGraceForUnfinishedTodayStartsFromYesterday() {
        val data = ZeusData(
            habits = listOf(dailyHabit),
            completions = mapOf("2026-12-29" to setOf("h1"), "2026-12-28" to setOf("h1"))
        )
        assertEquals(2, ZeusLogic.habitStreak(data, "h1", wednesday))
    }

    @Test
    fun streakStopsAtFirstMissedScheduledDay() {
        val data = ZeusData(
            habits = listOf(dailyHabit),
            completions = mapOf("2026-12-30" to setOf("h1"), "2026-12-28" to setOf("h1"))
        )
        assertEquals(1, ZeusLogic.habitStreak(data, "h1", wednesday))
    }

    @Test
    fun habitHistoryReturnsExpectedDayStatuses() {
        val data = ZeusData(
            habits = listOf(mwfHabit),
            completions = mapOf("2026-12-30" to setOf("h2"))
        )
        val history = ZeusLogic.habitHistory(data, "h2", days = 5, end = wednesday)
        assertEquals(5, history.size)
        assertEquals(LocalDate.of(2026, 12, 26), history.first().date)
        assertFalse(history.first().scheduled)
        assertTrue(history.last().completed)
    }

    @Test
    fun computesDailyAndWeeklyTotals() {
        val data = ZeusData(
            water = listOf(
                WaterEntry("w1", "2026-12-30", 250, 1L),
                WaterEntry("w2", "2026-12-30", 350, 2L),
                WaterEntry("w3", "2026-12-29", 500, 3L)
            ),
            food = listOf(
                FoodEntry("f1", "2026-12-30", MealType.BREAKFAST, "Oats", "1 bowl"),
                FoodEntry("f2", "2026-12-30", MealType.LUNCH, "Salad", "1 plate"),
                FoodEntry("f3", "2026-12-28", MealType.DINNER, "Soup", "1 bowl")
            ),
            journal = listOf(
                JournalEntry("j1", "2026-12-30", "First", Mood.CALM, 10L),
                JournalEntry("j2", "2026-12-30", "Updated", Mood.FOCUSED, 20L)
            )
        )
        assertEquals(600, ZeusLogic.waterTotal(data, wednesday))
        assertEquals(500, ZeusLogic.waterTotal(data, wednesday.minusDays(1)))
        assertEquals(2, ZeusLogic.foodEntries(data, wednesday).size)
        assertEquals("Updated", ZeusLogic.journalEntry(data, wednesday)?.body)
        assertEquals(Mood.FOCUSED, ZeusLogic.journalEntry(data, wednesday)?.mood)
        assertNull(ZeusLogic.journalEntry(data, thursday))

        val weekWater = ZeusLogic.weeklyWater(data, wednesday)
        assertEquals(7, weekWater.size)
        assertEquals(600, weekWater.last().amount)
        assertEquals(2, ZeusLogic.weeklyFood(data, wednesday).last().amount)
        assertEquals(1 to 30, ZeusLogic.journalConsistency(data, 30, wednesday))
        assertNotNull(ZeusLogic.displayDate("2026-12-30"))
    }

    @Test
    fun calendarMonthStartsOnMondayAndPadsFullWeeks() {
        val cells = ZeusLogic.calendarMonth(YearMonth.of(2026, 12))
        assertTrue(cells.size % 7 == 0)
        assertEquals(LocalDate.of(2026, 11, 30), cells.first()) // Dec 1 2026 is Tuesday
        assertEquals(LocalDate.of(2026, 12, 1), cells[1])
        assertEquals(
            LocalDate.of(2026, 12, 31),
            cells.filter { it?.year == 2026 && it?.monthValue == 12 }.last()
        )
        assertEquals(LocalDate.of(2027, 1, 3), cells.last())
    }

    @Test
    fun completionRateCountsOnlyScheduledDays() {
        val data = ZeusData(
            habits = listOf(mwfHabit),
            completions = mapOf("2026-12-28" to setOf("h2"), "2026-12-30" to setOf("h2"))
        )
        // Last 7 days (Dec 24..30): 25, 28, 30 are scheduled (3); 2 completed = 66%.
        assertEquals(66, ZeusLogic.habitCompletionRate(data, 7, wednesday))
        assertEquals(2, ZeusLogic.totalCompletions(data, 7, wednesday))
    }

    @Test
    fun normalizeReminderTimeClampsOutOfRangeValues() {
        assertEquals(23 to 0, ZeusLogic.normalizeReminderTime(99, -5))
        assertEquals(0 to 0, ZeusLogic.normalizeReminderTime(-3, -10))
        assertEquals(12 to 30, ZeusLogic.normalizeReminderTime(12, 30))
    }

    @Test
    fun nextReminderTimeSchedulesLaterToday() {
        val now = Instant.parse("2026-12-30T10:15:30Z").toEpochMilli()
        val next = ZeusLogic.nextReminderTime(21, 0, now, ZoneOffset.UTC)
        assertEquals(Instant.parse("2026-12-30T21:00:00Z").toEpochMilli(), next)
    }

    @Test
    fun nextReminderTimeRollsToTomorrowWhenAlreadyPassed() {
        val now = Instant.parse("2026-12-30T22:00:00Z").toEpochMilli()
        val next = ZeusLogic.nextReminderTime(9, 30, now, ZoneOffset.UTC)
        assertEquals(Instant.parse("2026-12-31T09:30:00Z").toEpochMilli(), next)
    }

    @Test
    fun nextReminderTimeIsStrictlyAfterNowAtExactBoundary() {
        val now = Instant.parse("2026-12-30T21:00:00Z").toEpochMilli()
        val next = ZeusLogic.nextReminderTime(21, 0, now, ZoneOffset.UTC)
        assertEquals(Instant.parse("2026-12-31T21:00:00Z").toEpochMilli(), next)
        assertTrue(next > now)
    }

    @Test
    fun nextReminderTimeUsesNormalizedTime() {
        val now = Instant.parse("2026-12-30T10:00:00Z").toEpochMilli()
        val next = ZeusLogic.nextReminderTime(99, 99, now, ZoneOffset.UTC)
        assertEquals(Instant.parse("2026-12-30T23:59:00Z").toEpochMilli(), next)
    }
}
