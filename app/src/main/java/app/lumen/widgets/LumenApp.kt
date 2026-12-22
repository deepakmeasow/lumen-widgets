package app.lumen.widgets

import android.app.Application
import app.lumen.widgets.ai.GeminiClient
import app.lumen.widgets.ai.WidgetRefreshEngine
import app.lumen.widgets.data.collectors.ContextAggregator
import app.lumen.widgets.data.collectors.ExternalAppApiCollector
import app.lumen.widgets.data.collectors.SystemContextCollector
import app.lumen.widgets.data.security.SecureKeyStore
import app.lumen.widgets.data.store.LumenPreferences
import app.lumen.widgets.worker.WidgetRefreshWorker

class LumenApp : Application() {

    lateinit var preferences: LumenPreferences
        private set
    lateinit var keyStore: SecureKeyStore
        private set
    lateinit var systemCollector: SystemContextCollector
        private set
    lateinit var externalApiCollector: ExternalAppApiCollector
        private set
    lateinit var aggregator: ContextAggregator
        private set
    lateinit var geminiClient: GeminiClient
        private set
    lateinit var refreshEngine: WidgetRefreshEngine
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = LumenPreferences(this)
        keyStore = SecureKeyStore(this)
        systemCollector = SystemContextCollector(this)
        externalApiCollector = ExternalAppApiCollector(this, keyStore)
        aggregator = ContextAggregator(this, preferences, systemCollector, externalApiCollector)
        geminiClient = GeminiClient()
        refreshEngine = WidgetRefreshEngine(
            context = this,
            preferences = preferences,
            keyStore = keyStore,
            aggregator = aggregator,
            geminiClient = geminiClient
        )
        WidgetRefreshWorker.schedulePeriodic(this)
    }
}
