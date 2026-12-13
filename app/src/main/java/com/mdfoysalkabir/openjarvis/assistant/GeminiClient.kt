package com.mdfoysalkabir.openjarvis.assistant

import com.mdfoysalkabir.openjarvis.ChatMessage
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal Gemini REST client.
 *
 * The API key is supplied by the user in Settings and stored only on the
 * device. It is sent in the x-goog-api-key header, never in the URL and
 * never committed to git.
 */
object GeminiClient {

    fun generateReply(apiKey: String, model: String, history: List<ChatMessage>): String {
        val cleanModel = model.trim().removePrefix("models/").ifEmpty { "gemini-flash-latest" }
        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
        )

        val contents = JSONArray()
        history.forEach { message ->
            contents.put(
                JSONObject()
                    .put("role", if (message.fromUser) "user" else "model")
                    .put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", message.text))
                    )
            )
        }

        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            "You are Open-Jarvis, a friendly personal assistant. " +
                                "Reply in the same language and script the user writes in, " +
                                "including Roman Bangla. Keep replies clear and helpful. " +
                                "Never promise trading profit or give sure signals."
                        )
                    )
                )
            )
            .put("contents", contents)

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 30_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", apiKey.trim())
        }

        connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.let {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
        }.orEmpty()

        if (status !in 200..299) {
            val message = try {
                JSONObject(responseText).optJSONObject("error")?.optString("message")
            } catch (e: Exception) {
                null
            }
            throw IllegalStateException(
                message?.takeIf { it.isNotBlank() } ?: "Gemini API error (HTTP $status)"
            )
        }

        val candidates = JSONObject(responseText).optJSONArray("candidates")
        val parts = candidates
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")

        val reply = buildString {
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    append(parts.optJSONObject(i)?.optString("text").orEmpty())
                }
            }
        }.trim()

        return reply.ifEmpty { "Dukkho pelam, AI theke khali reply esheche. Abar try koro." }
    }
}
