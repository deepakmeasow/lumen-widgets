package app.lumen.widgets.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class WidgetLayoutType(
    val displayName: String,
    val gridLabel: String,
    val description: String
) {
    COMPACT(
        displayName = "Smart Pill",
        gridLabel = "4×1",
        description = "Single-row AI status ticker with metric pill and quick refresh."
    ),
    SQUARE(
        displayName = "Hero Square",
        gridLabel = "2×2",
        description = "Bold metric showcase and concise two-line Gemini summary."
    ),
    BRIEF(
        displayName = "Daily Brief",
        gridLabel = "4×2",
        description = "Editorial brief card with headline, synthesis, and up to 3 chips."
    ),
    HUB(
        displayName = "Bento Hub",
        gridLabel = "4×3",
        description = "Command-center bento grid with KPI tiles and prioritized actions."
    ),
    FOCUS(
        displayName = "Focus Stack",
        gridLabel = "4×2",
        description = "Scannable timeline of urgent notifications, events, and media."
    )
}

@Serializable
enum class WidgetThemePreset(
    val displayName: String,
    val tagline: String,
    val isDark: Boolean,
    val bgHex: String,
    val surfaceHex: String,
    val borderHex: String,
    val primaryTextHex: String,
    val secondaryTextHex: String,
    val accentHex: String,
    val onAccentHex: String,
    val bgAlpha: Float = 1f
) {
    MATERIAL_YOU(
        displayName = "Material You",
        tagline = "Dynamic wallpaper palette",
        isDark = false,
        bgHex = "#EEF1FA",
        surfaceHex = "#FFFFFF",
        borderHex = "#D6DCF2",
        primaryTextHex = "#14182B",
        secondaryTextHex = "#515A78",
        accentHex = "#4B55D6",
        onAccentHex = "#FFFFFF",
        bgAlpha = 0.96f
    ),
    FROSTED_GLASS(
        displayName = "Frosted Glass",
        tagline = "Translucent specular depth",
        isDark = true,
        bgHex = "#182138",
        surfaceHex = "#283554",
        borderHex = "#5D75A8",
        primaryTextHex = "#F5F8FF",
        secondaryTextHex = "#B4C2DE",
        accentHex = "#38BDF8",
        onAccentHex = "#082032",
        bgAlpha = 0.78f
    ),
    OBSIDIAN_MONO(
        displayName = "Obsidian Mono",
        tagline = "Matte dot-matrix precision",
        isDark = true,
        bgHex = "#141416",
        surfaceHex = "#1F1F23",
        borderHex = "#323238",
        primaryTextHex = "#F7F7F9",
        secondaryTextHex = "#9B9BA6",
        accentHex = "#FF4D4F",
        onAccentHex = "#FFFFFF",
        bgAlpha = 0.98f
    ),
    EDITORIAL_PAPER(
        displayName = "Editorial Paper",
        tagline = "Warm alabaster minimalism",
        isDark = false,
        bgHex = "#F6F2E9",
        surfaceHex = "#FFFCF6",
        borderHex = "#DFD7C8",
        primaryTextHex = "#1E1C18",
        secondaryTextHex = "#6E675A",
        accentHex = "#C2410C",
        onAccentHex = "#FFFFFF",
        bgAlpha = 1f
    ),
    AURORA_GRADIENT(
        displayName = "Aurora Glow",
        tagline = "Luminous twilight indigo",
        isDark = true,
        bgHex = "#18123B",
        surfaceHex = "#2A1F61",
        borderHex = "#6D56C7",
        primaryTextHex = "#F6F4FF",
        secondaryTextHex = "#C5B9F5",
        accentHex = "#22D3EE",
        onAccentHex = "#0B192C",
        bgAlpha = 0.95f
    ),
    AMOLED_STEALTH(
        displayName = "AMOLED Stealth",
        tagline = "True black battery saver",
        isDark = true,
        bgHex = "#000000",
        surfaceHex = "#0D0E10",
        borderHex = "#24262B",
        primaryTextHex = "#FFFFFF",
        secondaryTextHex = "#8C919C",
        accentHex = "#10B981",
        onAccentHex = "#032318",
        bgAlpha = 1f
    )
}

@Serializable
enum class ContextSourceType(val label: String, val shortTag: String) {
    NOTIFICATIONS("Notifications", "Notif"),
    SYSTEM_SETTINGS("System Settings", "System"),
    CALENDAR("Calendar API", "Calendar"),
    MEDIA("Now Playing API", "Media"),
    USAGE_STATS("Usage Stats API", "Usage"),
    CUSTOM_APIS("REST / App APIs", "API"),
    INTENT_BRIDGE("Tasker / Intent Bridge", "Intent")
}

@Serializable
enum class ItemPriority { HIGH, MEDIUM, LOW }

@Serializable
data class WidgetItem(
    val title: String,
    val meta: String = "",
    val priority: ItemPriority = ItemPriority.MEDIUM,
    val sourceTag: String = "Context",
    val deepLinkHint: String = ""
)

@Serializable
data class WidgetContentPayload(
    val headline: String,
    val summary: String,
    val primaryMetric: String,
    val primaryMetricLabel: String,
    val secondaryMetric: String = "",
    val secondaryMetricLabel: String = "",
    val mood: String = "neutral",
    val items: List<WidgetItem> = emptyList(),
    val actionChip: String = "",
    val contextSourcesUsed: List<String> = emptyList(),
    val accentHex: String? = null,
    val updatedReason: String = "",
    val generatedByGemini: Boolean = false,
    val modelName: String = "local-fallback",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class WidgetConfig(
    val id: String,
    val title: String,
    val userPrompt: String,
    val layout: WidgetLayoutType = WidgetLayoutType.BRIEF,
    val theme: WidgetThemePreset = WidgetThemePreset.FROSTED_GLASS,
    val sources: Set<ContextSourceType> = setOf(
        ContextSourceType.NOTIFICATIONS,
        ContextSourceType.SYSTEM_SETTINGS,
        ContextSourceType.CALENDAR,
        ContextSourceType.MEDIA
    ),
    val refreshIntervalMinutes: Int = 30,
    val cornerRadiusDp: Int = 26,
    val backgroundOpacity: Float = 0.92f,
    val showSourceBadges: Boolean = true,
    val showTimestamp: Boolean = true,
    val redactSensitiveData: Boolean = true,
    val appWidgetId: Int? = null,
    val templateId: String? = null
)

@Serializable
data class CustomApiConnector(
    val id: String,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val authHeaderName: String = "",
    val hasSecret: Boolean = false,
    val maxChars: Int = 1200,
    val lastStatus: String = "Not tested",
    val lastPayloadPreview: String = "",
    val lastFetchedAtMillis: Long = 0L
)

@Serializable
data class AppSettings(
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val globalRedactOtp: Boolean = true,
    val allowBatteryDrainRefresh: Boolean = false,
    val zeroServerRetention: Boolean = true,
    val allowedNotificationPackages: Set<String> = emptySet(),
    val blockedNotificationPackages: Set<String> = setOf(
        "android",
        "com.android.systemui"
    ),
    val totalGeminiCalls: Int = 0,
    val lastError: String? = null
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-4-hydrogen"
        val AVAILABLE_MODELS = listOf(
            "gemini-4-hydrogen" to "Gemini 4 Hydrogen (Recommended)",
            "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite (Fastest)",
            "gemini-3.1-flash-lite" to "Gemini 3.1 Flash-Lite (Ultra-Light)",
            "gemini-4-neon" to "Gemini 4 Neon (Deep Synthesis)"
        )
    }
}

@Serializable
data class WidgetExportBundle(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val widgets: List<WidgetConfig>,
    val connectors: List<CustomApiConnector> = emptyList()
)
