package app.lumen.widgets

import app.lumen.widgets.ai.LocalContextSynthesizer
import app.lumen.widgets.data.model.CalendarEntry
import app.lumen.widgets.data.model.DeviceContextSnapshot
import app.lumen.widgets.data.model.NotificationRecord
import app.lumen.widgets.data.model.SystemTelemetry
import app.lumen.widgets.data.templates.WidgetTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalContextSynthesizerTest {

    private fun sampleTelemetry() = SystemTelemetry(
        batteryPercent = 76,
        isCharging = false,
        chargeSource = "Battery",
        batteryTempC = 31.2f,
        batterySaverOn = false,
        networkType = "Wi-Fi",
        isMetered = false,
        bluetoothEnabled = true,
        airplaneModeOn = false,
        dndMode = "Off",
        ringerMode = "Normal",
        mediaVolumePercent = 50,
        brightnessPercent = 60,
        isDarkTheme = true,
        nextAlarmFormatted = "Wed 07:00",
        freeStorageGb = 64.5f,
        totalStorageGb = 128f,
        freeRamMb = 3200L,
        totalRamMb = 8192L,
        uptimeHours = 12.4f,
        localTimeFormatted = "09:15",
        dateFormatted = "Tue, Dec 22",
        dayPart = "Morning"
    )

    @Test
    fun prioritizesUpcomingMeetingAndNotifications() {
        val snapshot = DeviceContextSnapshot(
            capturedAtMillis = 1000L,
            system = sampleTelemetry(),
            notifications = listOf(
                NotificationRecord("k1", "com.slack", "Slack", "Deploy OK", "prod green", "msg", false, 1000L)
            ),
            calendarEvents = listOf(
                CalendarEntry("Design Sync", 2000L, 3000L, "Room B", false, 20L)
            )
        )
        val payload = LocalContextSynthesizer.synthesize(WidgetTemplates.defaultWidgets().first(), snapshot)
        assertEquals("20m", payload.primaryMetric)
        assertTrue(payload.headline.contains("Design Sync"))
        assertFalse(payload.generatedByGemini)
        assertTrue(payload.contextSourcesUsed.contains("Calendar"))
        assertTrue(payload.contextSourcesUsed.contains("Notif"))
    }
}
