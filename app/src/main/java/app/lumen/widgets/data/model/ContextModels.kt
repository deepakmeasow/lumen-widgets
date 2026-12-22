package app.lumen.widgets.data.model

import kotlinx.serialization.Serializable

@Serializable
data class NotificationRecord(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val category: String,
    val isOngoing: Boolean,
    val postedAtMillis: Long
)

@Serializable
data class SystemTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val chargeSource: String,
    val batteryTempC: Float,
    val batterySaverOn: Boolean,
    val networkType: String,
    val isMetered: Boolean,
    val bluetoothEnabled: Boolean,
    val airplaneModeOn: Boolean,
    val dndMode: String,
    val ringerMode: String,
    val mediaVolumePercent: Int,
    val brightnessPercent: Int,
    val isDarkTheme: Boolean,
    val nextAlarmFormatted: String?,
    val freeStorageGb: Float,
    val totalStorageGb: Float,
    val freeRamMb: Long,
    val totalRamMb: Long,
    val uptimeHours: Float,
    val localTimeFormatted: String,
    val dateFormatted: String,
    val dayPart: String
)

@Serializable
data class CalendarEntry(
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val location: String,
    val isAllDay: Boolean,
    val minutesUntilStart: Long
)

@Serializable
data class MediaInfo(
    val appName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean
)

@Serializable
data class UsageSummary(
    val screenTimeMinutesToday: Int,
    val topApps: List<String>
)

@Serializable
data class ExternalApiReading(
    val connectorId: String,
    val name: String,
    val payloadSnippet: String,
    val fetchedAtMillis: Long,
    val ok: Boolean
)

@Serializable
data class IntentPayload(
    val sourceApp: String,
    val tag: String,
    val body: String,
    val receivedAtMillis: Long
)

@Serializable
data class DiscoveredAppApi(
    val packageName: String,
    val label: String,
    val capability: String
)

@Serializable
data class DeviceContextSnapshot(
    val capturedAtMillis: Long,
    val system: SystemTelemetry,
    val notifications: List<NotificationRecord> = emptyList(),
    val calendarEvents: List<CalendarEntry> = emptyList(),
    val media: MediaInfo? = null,
    val usage: UsageSummary? = null,
    val externalApis: List<ExternalApiReading> = emptyList(),
    val intentBridgePayloads: List<IntentPayload> = emptyList(),
    val discoveredApis: List<DiscoveredAppApi> = emptyList()
)
