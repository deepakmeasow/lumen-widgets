package app.lumen.widgets.data.security

/**
 * Local-only privacy scrubber invoked BEFORE notifications or intent payloads enter
 * the ring buffer or leave the device toward Gemini.
 */
object PrivacyScrubber {

    private val OTP_KEYWORD_REGEX = Regex(
        pattern = """\b(otp|one[- ]time|verification code|security code|passcode|2fa|mfa|cvv|pin is|auth code|login code|do not share)\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val CODE_DIGITS_REGEX = Regex("""\b\d{4,8}\b""")
    private val CARD_NUMBER_REGEX = Regex("""\b(?:\d[ -]*?){13,16}\b""")
    private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val BEARER_TOKEN_REGEX = Regex("""(?i)(bearer|token|api[_-]?key|secret)\s*[:=]\s*[A-Za-z0-9._\-]{12,}""")

    fun isLikelySensitiveOtp(title: String, text: String): Boolean {
        val combined = "$title $text"
        return OTP_KEYWORD_REGEX.containsMatchIn(combined) && CODE_DIGITS_REGEX.containsMatchIn(combined)
    }

    fun scrub(input: String, redactSensitive: Boolean = true): String {
        if (!redactSensitive || input.isBlank()) return input.take(MAX_FIELD_CHARS)

        var result = input
        result = BEARER_TOKEN_REGEX.replace(result, "[REDACTED_TOKEN]")
        result = CARD_NUMBER_REGEX.replace(result) { match ->
            val digits = match.value.filter(Char::isDigit)
            if (digits.length >= 13) "•••• ${digits.takeLast(4)}" else match.value
        }
        if (OTP_KEYWORD_REGEX.containsMatchIn(result)) {
            result = CODE_DIGITS_REGEX.replace(result, "••••••")
        }
        result = EMAIL_REGEX.replace(result) { match ->
            val parts = match.value.split("@", limit = 2)
            val prefix = parts[0].take(2)
            "$prefix•••@${parts.getOrElse(1) { "•••" }}"
        }
        return result.trim().take(MAX_FIELD_CHARS)
    }

    private const val MAX_FIELD_CHARS = 280
}
