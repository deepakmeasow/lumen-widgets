package app.lumen.widgets.data.collectors

import android.content.Context
import app.lumen.widgets.data.model.ContextSourceType
import app.lumen.widgets.data.model.DeviceContextSnapshot
import app.lumen.widgets.data.store.LumenPreferences
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

class ContextAggregator(
    private val context: Context,
    private val preferences: LumenPreferences,
    private val systemCollector: SystemContextCollector,
    private val externalApiCollector: ExternalAppApiCollector
) {
    private val json = Json { prettyPrint = true; encodeDefaults = true }

    suspend fun collectSnapshot(
        requestedSources: Set<ContextSourceType> = ContextSourceType.entries.toSet(),
        redactSensitive: Boolean = true,
        includeConnectorNetworkFetch: Boolean = true
    ): DeviceContextSnapshot {
        val system = systemCollector.collect()

        val notifications = if (ContextSourceType.NOTIFICATIONS in requestedSources) {
            preferences.notificationsFlow.first().take(15)
        } else {
            emptyList()
        }

        val calendarEvents = if (ContextSourceType.CALENDAR in requestedSources) {
            externalApiCollector.collectCalendarEvents(maxEvents = 6)
        } else {
            emptyList()
        }

        val media = if (ContextSourceType.MEDIA in requestedSources) {
            preferences.mediaFlow.first()
        } else {
            null
        }

        val usage = if (ContextSourceType.USAGE_STATS in requestedSources) {
            externalApiCollector.collectUsageSummary()
        } else {
            null
        }

        val externalApis = if (
            ContextSourceType.CUSTOM_APIS in requestedSources && includeConnectorNetworkFetch
        ) {
            val connectors = preferences.getConnectors()
            externalApiCollector.fetchConnectors(connectors, redactSensitive)
        } else {
            emptyList()
        }

        val intents = if (ContextSourceType.INTENT_BRIDGE in requestedSources) {
            preferences.intentPayloadsFlow.first().take(8)
        } else {
            emptyList()
        }

        val discovered = externalApiCollector.discoverExposedAppApis(maxItems = 10)

        return DeviceContextSnapshot(
            capturedAtMillis = System.currentTimeMillis(),
            system = system,
            notifications = notifications,
            calendarEvents = calendarEvents,
            media = media,
            usage = usage,
            externalApis = externalApis,
            intentBridgePayloads = intents,
            discoveredApis = discovered
        )
    }

    fun toPrettyJson(snapshot: DeviceContextSnapshot): String = json.encodeToString(snapshot)

    /**
     * Produces a stable hash of high-signal fields so WorkManager avoids redundant
     * Gemini API calls when device state & notifications have not materially changed.
     */
    fun computeDiffHash(snapshot: DeviceContextSnapshot, userPrompt: String): String {
        val signature = buildString {
            append(userPrompt.trim())
            append("|b=").append(snapshot.system.batteryPercent / 5) // bucket by 5%
            append("|c=").append(snapshot.system.isCharging)
            append("|n=").append(snapshot.system.networkType)
            append("|d=").append(snapshot.system.dndMode)
            append("|r=").append(snapshot.system.ringerMode)
            append("|a=").append(snapshot.system.nextAlarmFormatted.orEmpty())
            append("|dp=").append(snapshot.system.dayPart)
            append("|notif=").append(snapshot.notifications.joinToString(",") { "${it.key}:${it.title}" })
            append("|cal=").append(snapshot.calendarEvents.joinToString(",") { "${it.title}:${it.minutesUntilStart / 15}" })
            append("|m=").append(snapshot.media?.title.orEmpty()).append(":").append(snapshot.media?.isPlaying)
            append("|api=").append(snapshot.externalApis.joinToString(",") { "${it.connectorId}:${it.payloadSnippet.hashCode()}" })
            append("|int=").append(snapshot.intentBridgePayloads.joinToString(",") { "${it.sourceApp}:${it.body.hashCode()}" })
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
