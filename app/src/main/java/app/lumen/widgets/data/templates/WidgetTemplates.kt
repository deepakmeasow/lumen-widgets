package app.lumen.widgets.data.templates

import app.lumen.widgets.data.model.ContextSourceType
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetLayoutType
import app.lumen.widgets.data.model.WidgetThemePreset

data class WidgetTemplate(
    val id: String,
    val name: String,
    val category: String,
    val subtitle: String,
    val layout: WidgetLayoutType,
    val theme: WidgetThemePreset,
    val prompt: String,
    val sources: Set<ContextSourceType>,
    val refreshMinutes: Int = 30
)

object WidgetTemplates {
    val all: List<WidgetTemplate> = listOf(
        WidgetTemplate(
            id = "morning_brief",
            name = "Morning Executive Brief",
            category = "Productivity",
            subtitle = "Calendar, urgent alerts, battery & weather API",
            layout = WidgetLayoutType.BRIEF,
            theme = WidgetThemePreset.FROSTED_GLASS,
            prompt = "Summarize my day in one crisp headline and two lines. Highlight my next meeting, top urgent notification, and battery/network readiness.",
            sources = setOf(
                ContextSourceType.CALENDAR,
                ContextSourceType.NOTIFICATIONS,
                ContextSourceType.SYSTEM_SETTINGS,
                ContextSourceType.CUSTOM_APIS
            ),
            refreshMinutes = 30
        ),
        WidgetTemplate(
            id = "command_hub",
            name = "Bento Command Hub",
            category = "Dashboard",
            subtitle = "KWGT-style bento grid with KPIs & priority items",
            layout = WidgetLayoutType.HUB,
            theme = WidgetThemePreset.AURORA_GRADIENT,
            prompt = "Act as my personal command center. Show the most critical KPIs (battery/focus or next event) and up to 4 prioritized actions from notifications, calendar, APIs, and intents.",
            sources = ContextSourceType.entries.toSet(),
            refreshMinutes = 30
        ),
        WidgetTemplate(
            id = "focus_radar",
            name = "Deep Focus Radar",
            category = "Focus",
            subtitle = "DND status, screen time & urgent DMs only",
            layout = WidgetLayoutType.FOCUS,
            theme = WidgetThemePreset.OBSIDIAN_MONO,
            prompt = "Filter out noise. Only surface truly urgent messages or upcoming commitments, note my DND/ringer state and screen time balance, and keep the tone calm and decisive.",
            sources = setOf(
                ContextSourceType.NOTIFICATIONS,
                ContextSourceType.SYSTEM_SETTINGS,
                ContextSourceType.USAGE_STATS,
                ContextSourceType.CALENDAR
            ),
            refreshMinutes = 15
        ),
        WidgetTemplate(
            id = "smart_pill",
            name = "At a Glance Pill",
            category = "Minimal",
            subtitle = "Single-line dynamic status ticker inspired by Overdrop",
            layout = WidgetLayoutType.COMPACT,
            theme = WidgetThemePreset.MATERIAL_YOU,
            prompt = "Produce one ultra-short status headline (max 34 chars) and one crisp metric badge representing what matters most right now.",
            sources = setOf(
                ContextSourceType.CALENDAR,
                ContextSourceType.NOTIFICATIONS,
                ContextSourceType.MEDIA,
                ContextSourceType.SYSTEM_SETTINGS
            ),
            refreshMinutes = 15
        ),
        WidgetTemplate(
            id = "nightstand",
            name = "Nightstand Companion",
            category = "Lifestyle",
            subtitle = "Next alarm, charging health, DND & first morning event",
            layout = WidgetLayoutType.SQUARE,
            theme = WidgetThemePreset.AMOLED_STEALTH,
            prompt = "Create a calm bedtime card showing next alarm, charging & temperature status, whether silent/DND is active, and tomorrow's first calendar event.",
            sources = setOf(
                ContextSourceType.SYSTEM_SETTINGS,
                ContextSourceType.CALENDAR
            ),
            refreshMinutes = 60
        ),
        WidgetTemplate(
            id = "editorial_digest",
            name = "Editorial Paper Digest",
            category = "Minimal",
            subtitle = "Warm alabaster card with calm magazine typography",
            layout = WidgetLayoutType.BRIEF,
            theme = WidgetThemePreset.EDITORIAL_PAPER,
            prompt = "Write a refined, minimal editorial digest of what needs my attention today—no hype, just calm clarity from calendar, unread messages, and device state.",
            sources = setOf(
                ContextSourceType.CALENDAR,
                ContextSourceType.NOTIFICATIONS,
                ContextSourceType.SYSTEM_SETTINGS
            ),
            refreshMinutes = 60
        ),
        WidgetTemplate(
            id = "devops_monitor",
            name = "DevOps & Build Monitor",
            category = "Developer",
            subtitle = "CI/GitHub alerts, webhook API & device health",
            layout = WidgetLayoutType.FOCUS,
            theme = WidgetThemePreset.AMOLED_STEALTH,
            prompt = "Highlight failed builds, PR review pings, production alerts, and any webhook API payloads. Group by urgency and keep output terse like a status dashboard.",
            sources = setOf(
                ContextSourceType.NOTIFICATIONS,
                ContextSourceType.CUSTOM_APIS,
                ContextSourceType.INTENT_BRIDGE,
                ContextSourceType.SYSTEM_SETTINGS
            ),
            refreshMinutes = 15
        ),
        WidgetTemplate(
            id = "media_creator",
            name = "Creator Media Studio",
            category = "Media",
            subtitle = "Now Playing, mentions, free storage & battery",
            layout = WidgetLayoutType.SQUARE,
            theme = WidgetThemePreset.AURORA_GRADIENT,
            prompt = "Spotlight whatever audio/media is playing alongside unread mentions, free storage space, and battery readiness for shooting or listening.",
            sources = setOf(
                ContextSourceType.MEDIA,
                ContextSourceType.NOTIFICATIONS,
                ContextSourceType.SYSTEM_SETTINGS
            ),
            refreshMinutes = 15
        ),
        WidgetTemplate(
            id = "smart_home",
            name = "Smart Home & Automation",
            category = "Developer",
            subtitle = "Home Assistant REST API + Tasker/MacroDroid bridge",
            layout = WidgetLayoutType.HUB,
            theme = WidgetThemePreset.FROSTED_GLASS,
            prompt = "Combine incoming Home Assistant REST API readings and Tasker/MacroDroid intent payloads with phone battery, Wi-Fi, and security alerts.",
            sources = setOf(
                ContextSourceType.CUSTOM_APIS,
                ContextSourceType.INTENT_BRIDGE,
                ContextSourceType.SYSTEM_SETTINGS,
                ContextSourceType.NOTIFICATIONS
            ),
            refreshMinutes = 15
        ),
        WidgetTemplate(
            id = "system_diag",
            name = "Tactile Device Diagnostics",
            category = "System",
            subtitle = "Battery temp, RAM, storage, network & uptime",
            layout = WidgetLayoutType.HUB,
            theme = WidgetThemePreset.OBSIDIAN_MONO,
            prompt = "Build a crisp technical telemetry card evaluating battery %, temperature, charging source, RAM, storage, network type, brightness, and next alarm. Flag any anomalies.",
            sources = setOf(
                ContextSourceType.SYSTEM_SETTINGS,
                ContextSourceType.USAGE_STATS
            ),
            refreshMinutes = 30
        )
    )

    val categories: List<String> = listOf("All") + all.map { it.category }.distinct()

    fun defaultWidgets(): List<WidgetConfig> = listOf(
        all[0].toWidgetConfig(id = "default_brief"),
        all[1].toWidgetConfig(id = "default_hub"),
        all[3].toWidgetConfig(id = "default_pill"),
        all[4].toWidgetConfig(id = "default_square")
    )

    fun WidgetTemplate.toWidgetConfig(
        id: String,
        appWidgetId: Int? = null
    ): WidgetConfig = WidgetConfig(
        id = id,
        title = name,
        userPrompt = prompt,
        layout = layout,
        theme = theme,
        sources = sources,
        refreshIntervalMinutes = refreshMinutes,
        cornerRadiusDp = when (theme) {
            WidgetThemePreset.OBSIDIAN_MONO -> 20
            WidgetThemePreset.MATERIAL_YOU -> 28
            WidgetThemePreset.EDITORIAL_PAPER -> 24
            else -> 26
        },
        backgroundOpacity = theme.bgAlpha,
        appWidgetId = appWidgetId,
        templateId = this.id
    )
}
