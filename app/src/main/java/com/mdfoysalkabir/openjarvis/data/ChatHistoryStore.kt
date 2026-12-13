package com.mdfoysalkabir.openjarvis.data

import android.content.Context
import com.mdfoysalkabir.openjarvis.ChatMessage
import org.json.JSONArray
import org.json.JSONObject

/**
 * Saves the conversation on the device so it survives app restarts.
 *
 * Stored as a small JSON array in SharedPreferences. Only the most recent
 * [MAX_MESSAGES] messages are kept, so storage stays tiny. Nothing leaves
 * the phone.
 */
class ChatHistoryStore(context: Context) {
    private val prefs =
        context.getSharedPreferences("open_jarvis_history", Context.MODE_PRIVATE)

    fun load(): List<ChatMessage> {
        val raw = prefs.getString(KEY_MESSAGES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val text = item.optString("text")
                    if (text.isNotBlank()) {
                        add(ChatMessage(fromUser = item.optBoolean("fromUser"), text = text))
                    }
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(messages: List<ChatMessage>) {
        val recent = messages.takeLast(MAX_MESSAGES)
        val array = JSONArray()
        recent.forEach { message ->
            array.put(
                JSONObject()
                    .put("fromUser", message.fromUser)
                    .put("text", message.text)
            )
        }
        prefs.edit().putString(KEY_MESSAGES, array.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_MESSAGES).apply()
    }

    companion object {
        private const val KEY_MESSAGES = "messages"
        private const val MAX_MESSAGES = 200
    }
}
