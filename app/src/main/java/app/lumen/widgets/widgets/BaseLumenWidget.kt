package app.lumen.widgets.widgets

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import app.lumen.widgets.LumenApp
import app.lumen.widgets.ai.LocalContextSynthesizer
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.model.WidgetLayoutType
import app.lumen.widgets.data.templates.WidgetTemplates
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetRenderState(
    val config: WidgetConfig,
    val payload: WidgetContentPayload,
    val tokens: GlanceThemeTokens,
    val updatedClock: String
)

suspend fun loadWidgetRenderState(
    context: Context,
    glanceId: GlanceId,
    fallbackLayout: WidgetLayoutType
): WidgetRenderState {
    val app = context.applicationContext as LumenApp
    val appWidgetId = runCatching {
        GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
    }.getOrNull()

    val widgets = app.preferences.getWidgets()
    val config = widgets.firstOrNull { appWidgetId != null && it.appWidgetId == appWidgetId }
        ?: widgets.firstOrNull { it.layout == fallbackLayout }
        ?: WidgetTemplates.defaultWidgets().first().copy(layout = fallbackLayout)

    val cached = app.preferences.getPayload(config.id)
    val payload = if (cached != null) {
        cached
    } else {
        val snap = app.aggregator.collectSnapshot(
            requestedSources = config.sources,
            redactSensitive = config.redactSensitiveData,
            includeConnectorNetworkFetch = false
        )
        LocalContextSynthesizer.synthesize(config, snap)
    }

    val updatedClock = SimpleDateFormat("HH:mm", Locale.getDefault())
        .format(Date(payload.updatedAtMillis))

    return WidgetRenderState(
        config = config,
        payload = payload,
        tokens = LumenWidgetPalette.forPreset(config.theme),
        updatedClock = updatedClock
    )
}
