package app.lumen.widgets.ai

import app.lumen.widgets.data.model.DeviceContextSnapshot
import app.lumen.widgets.data.model.ItemPriority
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.model.WidgetItem

/**
 * Deterministic on-device synthesizer used before the user adds a Gemini API key
 * or when the device is offline, reading REAL device telemetry, notifications,
 * calendar, media, usage, APIs, and intent bridge payloads.
 */
object LocalContextSynthesizer {

    fun synthesize(config: WidgetConfig, snapshot: DeviceContextSnapshot): WidgetContentPayload {
        val sys = snapshot.system
        val nextEvent = snapshot.calendarEvents.firstOrNull()
        val topNotifications = snapshot.notifications.take(3)
        val media = snapshot.media
        val latestApi = snapshot.externalApis.firstOrNull { it.ok }
        val latestIntent = snapshot.intentBridgePayloads.firstOrNull()

        val items = mutableListOf<WidgetItem>()
        if (nextEvent != null) {
            val eta = if (nextEvent.isAllDay) "Today" else "${nextEvent.minutesUntilStart}m"
            items += WidgetItem(
                title = nextEvent.title.take(38),
                meta = eta,
                priority = if (nextEvent.minutesUntilStart <= 45) ItemPriority.HIGH else ItemPriority.MEDIUM,
                sourceTag = "Calendar"
            )
        }
        topNotifications.forEach { n ->
            if (items.size < 4) {
                items += WidgetItem(
                    title = "${n.appLabel}: ${n.title.ifBlank { n.text }}".take(40),
                    meta = n.category.replaceFirstChar(Char::uppercase).take(10),
                    priority = if (n.category in listOf("msg", "call", "alarm", "email")) {
                        ItemPriority.HIGH
                    } else {
                        ItemPriority.LOW
                    },
                    sourceTag = "Notif"
                )
            }
        }
        if (media != null && items.size < 4) {
            items += WidgetItem(
                title = "${media.title}${if (media.artist.isNotBlank()) " — ${media.artist}" else ""}".take(40),
                meta = if (media.isPlaying) "Playing" else "Paused",
                priority = ItemPriority.LOW,
                sourceTag = "Media"
            )
        }
        if (latestIntent != null && items.size < 4) {
            items += WidgetItem(
                title = "${latestIntent.sourceApp}: ${latestIntent.body}".take(40),
                meta = latestIntent.tag.take(10),
                priority = ItemPriority.MEDIUM,
                sourceTag = "Intent"
            )
        }
        if (latestApi != null && items.size < 4) {
            items += WidgetItem(
                title = "${latestApi.name} live".take(40),
                meta = "Synced",
                priority = ItemPriority.LOW,
                sourceTag = "API"
            )
        }
        if (items.isEmpty()) {
            items += WidgetItem(
                title = "System ${sys.networkType} • ${sys.batteryPercent}% ${if (sys.isCharging) "charging" else "on battery"}",
                meta = sys.ringerMode,
                priority = ItemPriority.LOW,
                sourceTag = "System"
            )
            if (sys.nextAlarmFormatted != null) {
                items += WidgetItem(
                    title = "Next alarm scheduled",
                    meta = sys.nextAlarmFormatted,
                    priority = ItemPriority.MEDIUM,
                    sourceTag = "System"
                )
            }
            items += WidgetItem(
                title = "${sys.freeStorageGb} GB storage free",
                meta = "${sys.freeRamMb} MB RAM",
                priority = ItemPriority.LOW,
                sourceTag = "System"
            )
        }

        val sourcesUsed = buildList {
            add("System")
            if (snapshot.notifications.isNotEmpty()) add("Notif")
            if (snapshot.calendarEvents.isNotEmpty()) add("Calendar")
            if (media != null) add("Media")
            if (snapshot.usage != null) add("Usage")
            if (latestApi != null) add("API")
            if (latestIntent != null) add("Intent")
        }

        val (primaryMetric, primaryLabel) = when {
            config.templateId == "nightstand" && sys.nextAlarmFormatted != null ->
                sys.nextAlarmFormatted.substringAfter(" ") to "ALARM"
            nextEvent != null && nextEvent.minutesUntilStart in 1..180 ->
                "${nextEvent.minutesUntilStart}m" to "NEXT MTG"
            snapshot.notifications.isNotEmpty() ->
                "${snapshot.notifications.size}" to "ALERTS"
            snapshot.usage != null && snapshot.usage.screenTimeMinutesToday > 0 ->
                "${snapshot.usage.screenTimeMinutesToday}m" to "SCREEN"
            else ->
                "${sys.batteryPercent}%" to if (sys.isCharging) "CHARGING" else "BATTERY"
        }

        val (secondaryMetric, secondaryLabel) = when {
            primaryLabel != "BATTERY" && primaryLabel != "CHARGING" ->
                "${sys.batteryPercent}%" to if (sys.isCharging) "CHARGING" else "BATTERY"
            snapshot.usage != null && snapshot.usage.screenTimeMinutesToday > 0 ->
                "${snapshot.usage.screenTimeMinutesToday}m" to "SCREEN"
            else ->
                "${sys.freeStorageGb.toInt()}G" to "FREE"
        }

        val headline = when {
            config.templateId == "nightstand" ->
                if (sys.nextAlarmFormatted != null) "Alarm ${sys.nextAlarmFormatted}" else "Rest Mode Ready"
            config.templateId == "system_diag" ->
                "${sys.networkType} • ${sys.batteryTempC}°C • ${sys.freeRamMb}MB"
            nextEvent != null && nextEvent.minutesUntilStart <= 60 ->
                "Up next: ${nextEvent.title}".take(38)
            snapshot.notifications.isNotEmpty() ->
                "${snapshot.notifications.size} active ${if (snapshot.notifications.size == 1) "alert" else "alerts"} distilled"
            media != null && media.isPlaying ->
                "Playing ${media.title}".take(38)
            else ->
                "Good ${sys.dayPart} • All Clear"
        }

        val summary = buildString {
            append("${sys.batteryPercent}% ${if (sys.isCharging) "charging" else "battery"}, ${sys.networkType}")
            if (sys.dndMode != "Off") append(", DND ${sys.dndMode}")
            else append(", ${sys.ringerMode}")
            if (nextEvent != null) append(". Next: ${nextEvent.title} in ${nextEvent.minutesUntilStart}m")
            else if (topNotifications.isNotEmpty()) append(". Top: ${topNotifications.first().appLabel}")
            else if (sys.nextAlarmFormatted != null) append(". Alarm ${sys.nextAlarmFormatted}")
            append(".")
        }.take(140)

        val mood = when {
            sys.batteryPercent <= 18 && !sys.isCharging -> "alert"
            sys.dndMode != "Off" -> "focus"
            sys.dayPart == "Night" -> "night"
            nextEvent != null && nextEvent.minutesUntilStart <= 30 -> "focus"
            else -> "calm"
        }

        return WidgetContentPayload(
            headline = headline,
            summary = summary,
            primaryMetric = primaryMetric,
            primaryMetricLabel = primaryLabel,
            secondaryMetric = secondaryMetric,
            secondaryMetricLabel = secondaryLabel,
            mood = mood,
            items = items.take(4),
            actionChip = when {
                nextEvent != null -> "Open Calendar"
                snapshot.notifications.isNotEmpty() -> "Review Alerts"
                else -> "Add Gemini Key"
            },
            contextSourcesUsed = sourcesUsed.take(5),
            updatedReason = "On-device live context • connect Gemini key for AI synthesis",
            generatedByGemini = false,
            modelName = "on-device-local",
            updatedAtMillis = System.currentTimeMillis()
        )
    }
}
