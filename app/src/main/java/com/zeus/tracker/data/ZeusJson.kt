package com.zeus.tracker.data

import org.json.JSONArray
import org.json.JSONObject

/** Serializes [ZeusData] to a single JSON string using Android's built-in org.json (no extra libraries). */
object ZeusJson {
    private const val VERSION = 1

    fun encode(data: ZeusData): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("waterGoalMl", data.waterGoalMl)
        root.put("journalReminderEnabled", data.journalReminderEnabled)
        root.put("journalReminderHour", data.journalReminderHour)
        root.put("journalReminderMinute", data.journalReminderMinute)

        val habits = JSONArray()
        data.habits.forEach { h ->
            habits.put(
                JSONObject()
                    .put("id", h.id)
                    .put("name", h.name)
                    .put("daily", h.daily)
                    .put("weekdays", JSONArray(h.weekdays.sorted()))
                    .put("createdDate", h.createdDate)
            )
        }
        root.put("habits", habits)

        val completions = JSONObject()
        data.completions.forEach { (date, ids) ->
            if (ids.isNotEmpty()) completions.put(date, JSONArray(ids.sorted()))
        }
        root.put("completions", completions)

        val food = JSONArray()
        data.food.forEach { f ->
            food.put(
                JSONObject()
                    .put("id", f.id)
                    .put("date", f.date)
                    .put("meal", f.meal.name)
                    .put("name", f.name)
                    .put("quantity", f.quantity)
            )
        }
        root.put("food", food)

        val water = JSONArray()
        data.water.forEach { w ->
            water.put(
                JSONObject()
                    .put("id", w.id)
                    .put("date", w.date)
                    .put("amountMl", w.amountMl)
                    .put("timeMillis", w.timeMillis)
            )
        }
        root.put("water", water)

        val journal = JSONArray()
        data.journal.forEach { j ->
            journal.put(
                JSONObject()
                    .put("id", j.id)
                    .put("date", j.date)
                    .put("body", j.body)
                    .put("mood", j.mood?.name ?: JSONObject.NULL)
                    .put("updatedAt", j.updatedAt)
            )
        }
        root.put("journal", journal)

        val sections = JSONArray()
        data.noteSections.forEach { s ->
            sections.put(JSONObject().put("id", s.id).put("name", s.name))
        }
        root.put("noteSections", sections)

        val notes = JSONArray()
        data.notes.forEach { n ->
            notes.put(
                JSONObject()
                    .put("id", n.id)
                    .put("sectionId", n.sectionId)
                    .put("title", n.title)
                    .put("body", n.body)
                    .put("pinned", n.pinned)
                    .put("createdAt", n.createdAt)
                    .put("updatedAt", n.updatedAt)
            )
        }
        root.put("notes", notes)

        return root.toString()
    }

    fun decode(raw: String): ZeusData {
        val root = JSONObject(raw)
        val habits = array(root.optJSONArray("habits")) { obj ->
            Habit(
                id = obj.optString("id", ZeusLogic.newId()),
                name = obj.optString("name", "Untitled habit"),
                daily = obj.optBoolean("daily", true),
                weekdays = intSet(obj.optJSONArray("weekdays")),
                createdDate = obj.optString("createdDate", "")
            )
        }

        val completions = mutableMapOf<String, Set<String>>()
        val completionsObj = root.optJSONObject("completions")
        if (completionsObj != null) {
            val keys = completionsObj.keys()
            while (keys.hasNext()) {
                val date = keys.next()
                val ids = completionsObj.optJSONArray(date)?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it, null) }.toSet()
                } ?: emptySet()
                if (ids.isNotEmpty()) completions[date] = ids
            }
        }

        val food = array(root.optJSONArray("food")) { obj ->
            FoodEntry(
                id = obj.optString("id", ZeusLogic.newId()),
                date = obj.optString("date", ZeusLogic.todayIso()),
                meal = enumValue<MealType>(obj.optString("meal"), MealType.BREAKFAST),
                name = obj.optString("name", ""),
                quantity = obj.optString("quantity", "")
            )
        }

        val water = array(root.optJSONArray("water")) { obj ->
            WaterEntry(
                id = obj.optString("id", ZeusLogic.newId()),
                date = obj.optString("date", ZeusLogic.todayIso()),
                amountMl = obj.optInt("amountMl", 0),
                timeMillis = obj.optLong("timeMillis", 0L)
            )
        }

        val journal = array(root.optJSONArray("journal")) { obj ->
            val moodName = obj.optString("mood", "")
            JournalEntry(
                id = obj.optString("id", ZeusLogic.newId()),
                date = obj.optString("date", ZeusLogic.todayIso()),
                body = obj.optString("body", ""),
                mood = enumValues<Mood>().firstOrNull { it.name == moodName },
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        }

        val sections = array(root.optJSONArray("noteSections")) { obj ->
            NoteSection(
                id = obj.optString("id", ZeusLogic.newId()),
                name = obj.optString("name", "Section")
            )
        }.ifEmpty { listOf(NoteSection(ZeusData.DEFAULT_SECTION_ID, "General")) }

        val notes = array(root.optJSONArray("notes")) { obj ->
            Note(
                id = obj.optString("id", ZeusLogic.newId()),
                sectionId = obj.optString("sectionId", sections.first().id),
                title = obj.optString("title", ""),
                body = obj.optString("body", ""),
                pinned = obj.optBoolean("pinned", false),
                createdAt = obj.optLong("createdAt", 0L),
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        }

        val (reminderHour, reminderMinute) = ZeusLogic.normalizeReminderTime(
            root.optInt("journalReminderHour", 21),
            root.optInt("journalReminderMinute", 0)
        )
        return ZeusData(
            habits = habits,
            completions = completions,
            food = food,
            water = water,
            waterGoalMl = root.optInt("waterGoalMl", ZeusData.DEFAULT_WATER_GOAL_ML).coerceIn(250, 10000),
            journal = journal,
            journalReminderEnabled = root.optBoolean("journalReminderEnabled", false),
            journalReminderHour = reminderHour,
            journalReminderMinute = reminderMinute,
            noteSections = sections,
            notes = notes
        )
    }

    private inline fun <T> array(arr: JSONArray?, transform: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { index ->
            runCatching { transform(arr.getJSONObject(index)) }.getOrNull()
        }
    }

    private fun intSet(arr: JSONArray?): Set<Int> {
        if (arr == null) return emptySet()
        return (0 until arr.length()).mapNotNull { arr.optInt(it, -1).takeIf { n -> n in 1..7 } }.toSet()
    }

    private inline fun <reified T : Enum<T>> enumValue(name: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}
