package com.zeus.tracker.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zeus.tracker.reminders.JournalReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Single ViewModel holding the local state and all CRUD operations for ZEUS v0.1. */
class ZeusViewModel(application: Application) : AndroidViewModel(application) {
    private val store = ZeusStore(application)

    private val _data = MutableStateFlow(ZeusData())
    val data: StateFlow<ZeusData> = _data.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val error: SharedFlow<String> = _error.asSharedFlow()

    init {
        runCatching { store.load() }
            .onSuccess { _data.value = it }
            .onFailure { _error.tryEmit("Could not read saved data: ${it.message ?: "unknown error"}") }
        viewModelScope.launch {
            delay(180)
            _loading.value = false
        }
    }

    /** Persist synchronously before updating UI so state and disk never diverge. Returns true only if saved. */
    private fun update(transform: (ZeusData) -> ZeusData): Boolean {
        val next = transform(_data.value)
        return runCatching { store.save(next) }
            .onSuccess { _data.value = next }
            .onFailure { _error.tryEmit("Could not save changes: ${it.message ?: "unknown error"}") }
            .isSuccess
    }

    // ---------------------------------------------------------------- Habits

    fun addHabit(name: String, daily: Boolean, weekdays: Set<Int>) {
        val title = name.trim()
        if (title.isBlank()) return
        update { d ->
            d.copy(
                habits = d.habits + Habit(
                    id = ZeusLogic.newId(),
                    name = title,
                    daily = daily,
                    weekdays = if (daily) emptySet() else weekdays,
                    createdDate = ZeusLogic.todayIso()
                )
            )
        }
    }

    fun updateHabit(id: String, name: String, daily: Boolean, weekdays: Set<Int>) {
        val title = name.trim()
        if (title.isBlank()) return
        update { d ->
            d.copy(
                habits = d.habits.map { h ->
                    if (h.id == id) h.copy(name = title, daily = daily, weekdays = if (daily) emptySet() else weekdays)
                    else h
                }
            )
        }
    }

    fun deleteHabit(id: String) {
        update { d ->
            d.copy(
                habits = d.habits.filterNot { it.id == id },
                completions = d.completions.mapValues { (_, ids) -> ids - id }
                    .filterValues { it.isNotEmpty() }
            )
        }
    }

    fun toggleHabitCompletion(habitId: String, dateIso: String) {
        update { d ->
            val current = d.completions[dateIso].orEmpty()
            val nextIds = if (habitId in current) current - habitId else current + habitId
            val map = d.completions.toMutableMap()
            if (nextIds.isEmpty()) map.remove(dateIso) else map[dateIso] = nextIds
            d.copy(completions = map)
        }
    }

    // ------------------------------------------------------------------ Food

    fun addFood(dateIso: String, meal: MealType, name: String, quantity: String) {
        val title = name.trim()
        if (title.isBlank()) return
        update { d ->
            d.copy(
                food = d.food + FoodEntry(
                    id = ZeusLogic.newId(),
                    date = dateIso,
                    meal = meal,
                    name = title,
                    quantity = quantity.trim()
                )
            )
        }
    }

    fun updateFood(id: String, meal: MealType, name: String, quantity: String) {
        val title = name.trim()
        if (title.isBlank()) return
        update { d ->
            d.copy(
                food = d.food.map { f ->
                    if (f.id == id) f.copy(meal = meal, name = title, quantity = quantity.trim()) else f
                }
            )
        }
    }

    fun deleteFood(id: String) {
        update { d -> d.copy(food = d.food.filterNot { it.id == id }) }
    }

    // ----------------------------------------------------------------- Water

    fun addWater(dateIso: String, amountMl: Int) {
        if (amountMl <= 0) return
        update { d ->
            d.copy(
                water = d.water + WaterEntry(
                    id = ZeusLogic.newId(),
                    date = dateIso,
                    amountMl = amountMl,
                    timeMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateWater(id: String, amountMl: Int) {
        if (amountMl <= 0) return
        update { d ->
            d.copy(water = d.water.map { w -> if (w.id == id) w.copy(amountMl = amountMl) else w })
        }
    }

    fun deleteWater(id: String) {
        update { d -> d.copy(water = d.water.filterNot { it.id == id }) }
    }

    fun setWaterGoal(amountMl: Int) {
        update { d -> d.copy(waterGoalMl = amountMl.coerceIn(250, 10000)) }
    }

    // --------------------------------------------------------------- Journal

    fun upsertJournal(dateIso: String, body: String, mood: Mood?) {
        val text = body.trim()
        val existing = _data.value.journal.firstOrNull { it.date == dateIso }
        if (text.isEmpty() && mood == null && existing == null) return
        val now = System.currentTimeMillis()
        val entry = JournalEntry(
            id = existing?.id ?: ZeusLogic.newId(),
            date = dateIso,
            body = text,
            mood = mood,
            updatedAt = now
        )
        update { d ->
            d.copy(
                journal = if (existing != null) {
                    d.journal.map { if (it.id == existing.id) entry else it }
                } else {
                    d.journal + entry
                }
            )
        }
    }

    fun deleteJournal(dateIso: String) {
        update { d -> d.copy(journal = d.journal.filterNot { it.date == dateIso }) }
    }

    fun setJournalReminder(enabled: Boolean, hour: Int, minute: Int) {
        val (h, m) = ZeusLogic.normalizeReminderTime(hour, minute)
        val persisted = update { d ->
            d.copy(journalReminderEnabled = enabled, journalReminderHour = h, journalReminderMinute = m)
        }
        // Never touch the alarm unless the enabled state and time were saved successfully.
        if (!persisted) return
        val app = getApplication<Application>()
        val action = if (enabled) "schedule" else "cancel"
        runCatching {
            if (enabled) JournalReminderScheduler.schedule(app, h, m)
            else JournalReminderScheduler.cancel(app)
        }.onFailure { error ->
            _error.tryEmit("Could not $action the daily journal reminder: ${error.message ?: "unknown error"}")
        }
    }

    // ----------------------------------------------------------------- Notes

    fun addNoteSection(name: String) {
        val title = name.trim()
        if (title.isBlank()) return
        update { d ->
            d.copy(noteSections = d.noteSections + NoteSection(ZeusLogic.newId(), title))
        }
    }

    fun deleteNoteSection(id: String) {
        update { d ->
            if (d.noteSections.size <= 1 || d.noteSections.none { it.id == id }) return@update d
            val fallback = d.noteSections.first { it.id != id }.id
            d.copy(
                noteSections = d.noteSections.filterNot { it.id == id },
                notes = d.notes.map { if (it.sectionId == id) it.copy(sectionId = fallback) else it }
            )
        }
    }

    fun addNote(sectionId: String, title: String, body: String) {
        val now = System.currentTimeMillis()
        update { d ->
            d.copy(
                notes = d.notes + Note(
                    id = ZeusLogic.newId(),
                    sectionId = sectionId,
                    title = title.trim(),
                    body = body.trim(),
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    fun updateNote(id: String, sectionId: String, title: String, body: String, pinned: Boolean) {
        update { d ->
            d.copy(
                notes = d.notes.map { n ->
                    if (n.id == id) {
                        n.copy(
                            sectionId = sectionId,
                            title = title.trim(),
                            body = body.trim(),
                            pinned = pinned,
                            updatedAt = System.currentTimeMillis()
                        )
                    } else n
                }
            )
        }
    }

    fun toggleNotePin(id: String) {
        update { d ->
            d.copy(
                notes = d.notes.map { n ->
                    if (n.id == id) n.copy(pinned = !n.pinned, updatedAt = System.currentTimeMillis()) else n
                }
            )
        }
    }

    fun deleteNote(id: String) {
        update { d -> d.copy(notes = d.notes.filterNot { it.id == id }) }
    }
}
