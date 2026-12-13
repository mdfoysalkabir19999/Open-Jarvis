package com.mdfoysalkabir.openjarvis.skills

sealed class PhoneAction {
    data class Call(val number: String) : PhoneAction()
    data class Message(val number: String, val text: String) : PhoneAction()
}

/**
 * Understands call / message commands with a phone number, e.g.
 *  - "call koro 01712345678"
 *  - "01712345678 number e call dao"
 *  - "message pathao 01712345678: ami ashtesi"
 *  - "sms koro 01712345678 kalke dekha hobe"
 *
 * The app only opens the dialer / messaging app with everything filled
 * in. The user always presses the final Call / Send button, so no
 * CALL_PHONE or SEND_SMS permission is needed and nothing is sent
 * silently.
 */
object PhoneActionParser {

    private val phoneRegex = Regex("""(\+?\d[\d\s-]{5,}\d)""")

    fun parse(raw: String): PhoneAction? {
        val lower = raw.lowercase()
        val match = phoneRegex.find(raw) ?: return null
        val number = match.groupValues[1].replace(Regex("""[\s-]"""), "")
        if (number.count { it.isDigit() } < 7) return null

        val isMessage = listOf("message", "sms", "msg").any { lower.contains(it) }
        val isCall = listOf("call", "phone koro", "dial").any { lower.contains(it) }

        if (isMessage) {
            var body = raw.substring(match.range.last + 1)
                .trim(' ', ':', '-', ',')
            if (body.isEmpty()) {
                // Body may come before the number: "message pathao ami ashtesi 017..."
                body = raw.substring(0, match.range.first)
                    .replace(Regex("""(?i)(message|sms|msg)\s*(pathao|patha|koro|dao|send)?"""), " ")
                    .replace(Regex("""\s+"""), " ")
                    .trim(' ', ':', '-', ',')
            }
            return PhoneAction.Message(number, body)
        }
        if (isCall) return PhoneAction.Call(number)
        return null
    }
}
