package com.mdfoysalkabir.openjarvis.skills

import java.util.Calendar

data class ParsedReminder(val text: String, val triggerAtMillis: Long)

/**
 * Understands simple reminder commands in Roman Bangla and English, e.g.
 *  - "10 minute por mone koriye dio pani khete"
 *  - "2 ghonta por remind koro class ache"
 *  - "kal sokal 9 tay mone koriye dio bazar korte"
 *  - "remind me at 21:30 to review my trades"
 *
 * Returns null when the message is not a reminder command, so normal
 * chat still goes to the AI.
 */
object ReminderParser {

    private val keywords = listOf(
        "mone kor", "mone koriye", "reminder", "remind"
    )

    fun parse(raw: String): ParsedReminder? {
        val lower = raw.lowercase()
        if (keywords.none { lower.contains(it) }) return null

        val now = System.currentTimeMillis()

        // Relative: "10 minute por", "in 2 hours"
        val relative = Regex("""(\d+)\s*(minute|minit|min|ghonta|hour|hr)\b""")
            .find(lower)
        if (relative != null) {
            val amount = relative.groupValues[1].toLongOrNull() ?: return null
            val unit = relative.groupValues[2]
            val millis = if (unit.startsWith("ghonta") || unit.startsWith("hour") || unit == "hr") {
                amount * 60 * 60 * 1000
            } else {
                amount * 60 * 1000
            }
            if (millis <= 0) return null
            return ParsedReminder(cleanText(raw), now + millis)
        }

        // Clock time: "9 tay", "21:30", "kal sokal 9 tay"
        val clock = Regex("""\b(\d{1,2})[:.](\d{2})\b""").find(lower)
        val hourOnly = Regex("""\b(\d{1,2})\s*(tay|ta|te)\b""").find(lower)

        var hour: Int? = null
        var minute = 0
        if (clock != null) {
            hour = clock.groupValues[1].toIntOrNull()
            minute = clock.groupValues[2].toIntOrNull() ?: 0
        } else if (hourOnly != null) {
            hour = hourOnly.groupValues[1].toIntOrNull()
        }
        if (hour == null || hour !in 0..23 || minute !in 0..59) return null

        // "bikal/rat/sandhya 7 tay" means 19:00
        val eveningWords = listOf("bikal", "rat", "sandhya", "evening", "night", "pm")
        if (hour in 1..11 && eveningWords.any { lower.contains(it) }) {
            hour += 12
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (lower.contains("kal") || lower.contains("tomorrow")) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        } else if (calendar.timeInMillis <= now) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return ParsedReminder(cleanText(raw), calendar.timeInMillis)
    }

    private fun cleanText(raw: String): String {
        var text = raw
        val removals = listOf(
            Regex("""(?i)\d+\s*(minute|minit|min|ghonta|hour|hr)\s*(por|pore|later)?"""),
            Regex("""(?i)\b(kal|tomorrow|sokal|bikal|rat|sandhya|morning|evening|night)\b"""),
            Regex("""(?i)\b\d{1,2}[:.]\d{2}\s*(tay|ta|te|am|pm)?\b"""),
            Regex("""(?i)\b\d{1,2}\s*(tay|ta|te)\b"""),
            Regex("""(?i)(mone koriye dio|mone koriye dao|mone koro|mone kor|remind me to|remind me|reminder dao|reminder|remind koro|remind)"""),
            Regex("""(?i)\b(in|at|por|pore|please|plz)\b""")
        )
        removals.forEach { text = text.replace(it, " ") }
        text = text.replace(Regex("""\s+"""), " ").trim(' ', ',', '.', '-')
        return text.ifEmpty { "Reminder" }
    }
}
