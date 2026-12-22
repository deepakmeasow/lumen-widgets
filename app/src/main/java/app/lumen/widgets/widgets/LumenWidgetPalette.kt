package app.lumen.widgets.widgets

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider
import app.lumen.widgets.R
import app.lumen.widgets.data.model.ItemPriority
import app.lumen.widgets.data.model.WidgetThemePreset

data class GlanceThemeTokens(
    @DrawableRes val backgroundDrawable: Int,
    val surfaceColor: ColorProvider,
    val chipColor: ColorProvider,
    val primaryText: ColorProvider,
    val secondaryText: ColorProvider,
    val accent: ColorProvider,
    val onAccent: ColorProvider,
    val highPriority: ColorProvider,
    val divider: ColorProvider
)

object LumenWidgetPalette {
    fun forPreset(preset: WidgetThemePreset): GlanceThemeTokens {
        val primary = parseColor(preset.primaryTextHex)
        val secondary = parseColor(preset.secondaryTextHex)
        val accent = parseColor(preset.accentHex)
        val onAccent = parseColor(preset.onAccentHex)
        val surface = parseColor(preset.surfaceHex)
        val border = parseColor(preset.borderHex)
        val high = if (preset == WidgetThemePreset.OBSIDIAN_MONO) Color(0xFFFF4D4F) else Color(0xFFF43F5E)

        val bgDrawable = when (preset) {
            WidgetThemePreset.MATERIAL_YOU -> R.drawable.widget_bg_material_you
            WidgetThemePreset.FROSTED_GLASS -> R.drawable.widget_bg_frosted_glass
            WidgetThemePreset.OBSIDIAN_MONO -> R.drawable.widget_bg_obsidian_mono
            WidgetThemePreset.EDITORIAL_PAPER -> R.drawable.widget_bg_editorial_paper
            WidgetThemePreset.AURORA_GRADIENT -> R.drawable.widget_bg_aurora
            WidgetThemePreset.AMOLED_STEALTH -> R.drawable.widget_bg_amoled
        }

        return GlanceThemeTokens(
            backgroundDrawable = bgDrawable,
            surfaceColor = ColorProvider(surface),
            chipColor = ColorProvider(if (preset.isDark) surface.copy(alpha = 0.85f) else surface),
            primaryText = ColorProvider(primary),
            secondaryText = ColorProvider(secondary),
            accent = ColorProvider(accent),
            onAccent = ColorProvider(onAccent),
            highPriority = ColorProvider(high),
            divider = ColorProvider(border.copy(alpha = 0.65f))
        )
    }

    fun priorityColor(priority: ItemPriority, tokens: GlanceThemeTokens): ColorProvider =
        when (priority) {
            ItemPriority.HIGH -> tokens.highPriority
            ItemPriority.MEDIUM -> tokens.accent
            ItemPriority.LOW -> tokens.secondaryText
        }

    fun parseColor(hex: String): Color =
        runCatching { Color(android.graphics.Color.parseColor(hex)) }
            .getOrDefault(Color(0xFF5B5CE6))
}
