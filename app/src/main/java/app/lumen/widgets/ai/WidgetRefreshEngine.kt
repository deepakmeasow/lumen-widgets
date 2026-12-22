package app.lumen.widgets.ai

import android.content.Context
import androidx.glance.appwidget.updateAll
import app.lumen.widgets.data.collectors.ContextAggregator
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.security.SecureKeyStore
import app.lumen.widgets.data.store.LumenPreferences
import app.lumen.widgets.widgets.LumenBriefWidget
import app.lumen.widgets.widgets.LumenCompactWidget
import app.lumen.widgets.widgets.LumenFocusWidget
import app.lumen.widgets.widgets.LumenHubWidget
import app.lumen.widgets.widgets.LumenSquareWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WidgetRefreshEngine(
    private val context: Context,
    private val preferences: LumenPreferences,
    private val keyStore: SecureKeyStore,
    private val aggregator: ContextAggregator,
    private val geminiClient: GeminiClient
) {

    suspend fun refreshWidget(
        config: WidgetConfig,
        force: Boolean = false
    ): WidgetContentPayload = withContext(Dispatchers.IO) {
        val settings = preferences.getSettings()
        val snapshot = aggregator.collectSnapshot(
            requestedSources = config.sources,
            redactSensitive = config.redactSensitiveData || settings.globalRedactOtp,
            includeConnectorNetworkFetch = true
        )
        val contextHash = aggregator.computeDiffHash(snapshot, config.userPrompt)
        val previousHash = preferences.getContextHash(config.id)
        val existingPayload = preferences.getPayload(config.id)

        // Skip redundant network/token usage when nothing materially changed
        if (!force && existingPayload != null && previousHash == contextHash) {
            updateAllGlanceWidgets()
            return@withContext existingPayload
        }

        val apiKey = keyStore.getGeminiApiKey()
        val payload = if (!apiKey.isNullOrBlank()) {
            val result = geminiClient.synthesizeWidget(
                apiKey = apiKey,
                model = settings.geminiModel,
                widgetConfig = config,
                snapshot = snapshot,
                zeroRetention = settings.zeroServerRetention
            )
            result.fold(
                onSuccess = { aiPayload ->
                    preferences.updateSettings {
                        it.copy(totalGeminiCalls = it.totalGeminiCalls + 1, lastError = null)
                    }
                    aiPayload
                },
                onFailure = { error ->
                    preferences.updateSettings {
                        it.copy(lastError = error.localizedMessage ?: "Gemini request failed")
                    }
                    LocalContextSynthesizer.synthesize(config, snapshot).copy(
                        updatedReason = "Fallback used: ${(error.localizedMessage ?: "API error").take(48)}"
                    )
                }
            )
        } else {
            LocalContextSynthesizer.synthesize(config, snapshot)
        }

        preferences.savePayload(config.id, payload, contextHash)
        updateAllGlanceWidgets()
        payload
    }

    suspend fun refreshAll(force: Boolean = false) {
        val widgets = preferences.getWidgets()
        widgets.forEach { config ->
            runCatching { refreshWidget(config, force = force) }
        }
        updateAllGlanceWidgets()
    }

    suspend fun updateAllGlanceWidgets() {
        runCatching { LumenCompactWidget().updateAll(context) }
        runCatching { LumenSquareWidget().updateAll(context) }
        runCatching { LumenBriefWidget().updateAll(context) }
        runCatching { LumenHubWidget().updateAll(context) }
        runCatching { LumenFocusWidget().updateAll(context) }
    }
}
