package com.mdfoysalkabir.openjarvis.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class NoteItem(
    val id: Long,
    val text: String,
    val isTodo: Boolean,
    val done: Boolean,
    val createdAtMillis: Long
)

/** Saves notes and to-dos on the device. Nothing leaves the phone. */
class NotesStore(context: Context) {
    private val prefs =
        context.getSharedPreferences("open_jarvis_notes", Context.MODE_PRIVATE)

    fun load(): List<NoteItem> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        NoteItem(
                            id = item.optLong("id"),
                            text = item.optString("text"),
                            isTodo = item.optBoolean("isTodo"),
                            done = item.optBoolean("done"),
                            createdAtMillis = item.optLong("createdAtMillis")
                        )
                    )
                }
            }.sortedBy { it.createdAtMillis }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(text: String, isTodo: Boolean): NoteItem {
        val item = NoteItem(
            id = System.currentTimeMillis(),
            text = text,
            isTodo = isTodo,
            done = false,
            createdAtMillis = System.currentTimeMillis()
        )
        save(load() + item)
        return item
    }

    fun setDone(id: Long, done: Boolean) {
        save(load().map { if (it.id == id) it.copy(done = done) else it })
    }

    fun remove(id: Long) {
        save(load().filterNot { it.id == id })
    }

    private fun save(items: List<NoteItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("text", item.text)
                    .put("isTodo", item.isTodo)
                    .put("done", item.done)
                    .put("createdAtMillis", item.createdAtMillis)
            )
        }
        prefs.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    companion object {
        private const val KEY_ITEMS = "items"
    }
}
