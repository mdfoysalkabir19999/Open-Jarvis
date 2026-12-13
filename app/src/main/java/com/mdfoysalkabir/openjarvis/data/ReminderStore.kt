package com.mdfoysalkabir.openjarvis.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Reminder(val id: Int, val text: String, val triggerAtMillis: Long)

/** Saves reminders on the device so they survive restarts and reboots. */
class ReminderStore(context: Context) {
    private val prefs =
        context.getSharedPreferences("open_jarvis_reminders", Context.MODE_PRIVATE)

    fun load(): List<Reminder> {
        val raw = prefs.getString(KEY_REMINDERS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        Reminder(
                            id = item.optInt("id"),
                            text = item.optString("text"),
                            triggerAtMillis = item.optLong("triggerAtMillis")
                        )
                    )
                }
            }.sortedBy { it.triggerAtMillis }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(reminder: Reminder) {
        save(load() + reminder)
    }

    fun remove(id: Int) {
        save(load().filterNot { it.id == id })
    }

    fun save(reminders: List<Reminder>) {
        val array = JSONArray()
        reminders.forEach { reminder ->
            array.put(
                JSONObject()
                    .put("id", reminder.id)
                    .put("text", reminder.text)
                    .put("triggerAtMillis", reminder.triggerAtMillis)
            )
        }
        prefs.edit().putString(KEY_REMINDERS, array.toString()).apply()
    }

    companion object {
        private const val KEY_REMINDERS = "reminders"
    }
}
