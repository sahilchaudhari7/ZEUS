package com.zeus.tracker.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

/** Pure date, schedule and statistics helpers. No Android dependencies so they can be unit tested on the JVM. */
object ZeusLogic {
    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val weekdayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun today(): LocalDate = LocalDate.now()

    fun todayIso(): String = today().toString()

    fun toIso(date: LocalDate): String = date.toString()

    fun fromIso(iso: String): LocalDate = runCatching { LocalDate.parse(iso) }.getOrDefault(today())

    fun displayDate(iso: String): String = fromIso(iso).format(fullDateFormatter)

    fun shortDate(iso: String): String = fromIso(iso).format(shortDateFormatter)

    fun displayMonth(month: YearMonth): String = month.format(monthFormatter)

    fun dayLetter(date: LocalDate): String =
        date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()).toString().uppercase(Locale.getDefault())

    fun weekdayLabel(weekdays: Set<Int>): String =
        weekdays.sorted().joinToString(" · ") { weekdayNames.getOrNull(it - 1) ?: "" }

    fun isScheduled(habit: Habit, date: LocalDate): Boolean =
        habit.daily || habit.weekdays.contains(date.dayOfWeek.value)

    fun isCompleted(data: ZeusData, habitId: String, date: LocalDate): Boolean =
        data.completions[toIso(date)]?.contains(habitId) == true

    fun scheduledHabits(data: ZeusData, date: LocalDate): List<Habit> =
        data.habits.filter { isScheduled(it, date) }

    /** Pair of (completed, scheduled) for the given date. */
    fun habitProgress(data: ZeusData, date: LocalDate): Pair<Int, Int> {
        val scheduled = scheduledHabits(data, date)
        val done = scheduled.count { isCompleted(data, it.id, date) }
        return done to scheduled.size
    }

    fun waterTotal(data: ZeusData, date: LocalDate): Int =
        data.water.filter { fromIso(it.date) == date }.sumOf { it.amountMl }

    fun foodEntries(data: ZeusData, date: LocalDate): List<FoodEntry> =
        data.food.filter { fromIso(it.date) == date }

    fun journalEntry(data: ZeusData, date: LocalDate): JournalEntry? =
        data.journal.filter { fromIso(it.date) == date }.maxByOrNull { it.updatedAt }

    /** Consecutive scheduled days completed up to today (yesterday if today is not yet done). */
    fun habitStreak(data: ZeusData, habitId: String, end: LocalDate = today()): Int {
        val habit = data.habits.firstOrNull { it.id == habitId } ?: return 0
        var cursor = end
        if (!(isScheduled(habit, cursor) && isCompleted(data, habitId, cursor))) {
            cursor = cursor.minusDays(1)
        }
        var streak = 0
        repeat(3650) {
            if (!isScheduled(habit, cursor)) {
                cursor = cursor.minusDays(1)
            } else if (isCompleted(data, habitId, cursor)) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                return@repeat
            }
        }
        return streak
    }

    fun longestStreak(data: ZeusData, habitId: String, end: LocalDate = today(), days: Int = 365): Int {
        val habit = data.habits.firstOrNull { it.id == habitId } ?: return 0
        var best = 0
        var current = 0
        for (i in days - 1 downTo 0) {
            val date = end.minusDays(i.toLong())
            if (!isScheduled(habit, date)) continue
            if (isCompleted(data, habitId, date)) {
                current++
                best = maxOf(best, current)
            } else {
                current = 0
            }
        }
        return best
    }

    fun habitHistory(
        data: ZeusData,
        habitId: String,
        days: Int = 14,
        end: LocalDate = today()
    ): List<DayStatus> {
        val habit = data.habits.firstOrNull { it.id == habitId } ?: return emptyList()
        return (days - 1 downTo 0).map { offset ->
            val date = end.minusDays(offset.toLong())
            val scheduled = isScheduled(habit, date)
            DayStatus(date, scheduled, scheduled && isCompleted(data, habitId, date))
        }
    }

    /** Percentage 0..100 of scheduled habit completions over the last [days] days. */
    fun habitCompletionRate(data: ZeusData, days: Int = 30, end: LocalDate = today()): Int {
        var scheduled = 0
        var completed = 0
        for (i in days - 1 downTo 0) {
            val date = end.minusDays(i.toLong())
            for (habit in data.habits) {
                if (!isScheduled(habit, date)) continue
                scheduled++
                if (isCompleted(data, habit.id, date)) completed++
            }
        }
        return if (scheduled == 0) 0 else (completed * 100) / scheduled
    }

    fun totalCompletions(data: ZeusData, days: Int = 30, end: LocalDate = today()): Int {
        val start = toIso(end.minusDays((days - 1).toLong()))
        val last = toIso(end)
        return data.completions.entries
            .filter { it.key in start..last }
            .sumOf { entry -> entry.value.count { id -> data.habits.any { it.id == id } } }
    }

    fun weeklyWater(data: ZeusData, end: LocalDate = today()): List<DailyAmount> =
        (6 downTo 0).map { offset ->
            val date = end.minusDays(offset.toLong())
            DailyAmount(date, waterTotal(data, date))
        }

    fun weeklyFood(data: ZeusData, end: LocalDate = today()): List<DailyAmount> =
        (6 downTo 0).map { offset ->
            val date = end.minusDays(offset.toLong())
            DailyAmount(date, foodEntries(data, date).size)
        }

    /** Pair of (days with an entry, total days checked) over the last [days] days. */
    fun journalConsistency(data: ZeusData, days: Int = 30, end: LocalDate = today()): Pair<Int, Int> {
        val entryDates = data.journal.map { fromIso(it.date) }.toSet()
        var count = 0
        for (i in days - 1 downTo 0) {
            if (entryDates.contains(end.minusDays(i.toLong()))) count++
        }
        return count to days
    }

    /** Month grid cells, Monday first, padded with adjacent-month days to complete weeks. */
    fun calendarMonth(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - 1
        val length = month.lengthOfMonth()
        val cells = ((offset + length + 6) / 7) * 7
        return (0 until cells).map { index ->
            val day = index - offset + 1
            if (day in 1..length) {
                month.atDay(day)
            } else {
                // Fill leading/trailing cells with adjacent-month days for a complete grid.
                first.minusDays((offset - index).toLong())
            }
        }
    }

    /** Clamps reminder time to valid 24-hour values (used by both persistence and scheduling). */
    fun normalizeReminderTime(hour: Int, minute: Int): Pair<Int, Int> =
        hour.coerceIn(0, 23) to minute.coerceIn(0, 59)

    /** Epoch millis of the next local [hour]:[minute] strictly after [nowMillis]. */
    fun nextReminderTime(
        hour: Int,
        minute: Int,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val (h, m) = normalizeReminderTime(hour, minute)
        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
        var next = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return next.toInstant().toEpochMilli()
    }

    fun newId(): String = UUID.randomUUID().toString()
}

data class DayStatus(val date: LocalDate, val scheduled: Boolean, val completed: Boolean)

data class DailyAmount(val date: LocalDate, val amount: Int)
