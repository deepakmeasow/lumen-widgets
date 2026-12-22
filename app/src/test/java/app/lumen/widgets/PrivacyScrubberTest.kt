package app.lumen.widgets

import app.lumen.widgets.data.security.PrivacyScrubber
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyScrubberTest {

    @Test
    fun detectsLikelyOtpNotifications() {
        assertTrue(PrivacyScrubber.isLikelySensitiveOtp("Bank Alert", "Your OTP verification code is 482913"))
        assertTrue(PrivacyScrubber.isLikelySensitiveOtp("Security", "Use login code 9912. Do not share."))
        assertFalse(PrivacyScrubber.isLikelySensitiveOtp("Calendar", "Standup meeting starts at 10:00"))
    }

    @Test
    fun scrubsCardsTokensAndEmails() {
        val raw = "Card 4532 1234 5678 9010 token: superSecretTokenValue12345 email alice@example.com"
        val cleaned = PrivacyScrubber.scrub(raw, redactSensitive = true)
        assertFalse(cleaned.contains("4532 1234"))
        assertTrue(cleaned.contains("9010"))
        assertTrue(cleaned.contains("[REDACTED_TOKEN]"))
        assertFalse(cleaned.contains("alice@example.com"))
    }
}
