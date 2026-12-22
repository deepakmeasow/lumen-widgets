package app.lumen.widgets

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.lumen.widgets.ai.LocalContextSynthesizer
import app.lumen.widgets.data.collectors.LumenNotificationListener
import app.lumen.widgets.data.model.AppSettings
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.templates.WidgetTemplates
import app.lumen.widgets.data.templates.WidgetTemplates.toWidgetConfig
import app.lumen.widgets.ui.screens.SettingsScreen
import app.lumen.widgets.ui.screens.SourcesScreen
import app.lumen.widgets.ui.screens.StudioScreen
import app.lumen.widgets.ui.screens.TemplatesScreen
import app.lumen.widgets.ui.screens.WidgetEditorScreen
import app.lumen.widgets.ui.theme.LumenTheme
import kotlinx.coroutines.launch
import java.util.UUID

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {

    private var permissionTick = mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        permissionTick.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as LumenApp
        val tabs = listOf(
            NavTab("Studio", Icons.Rounded.DashboardCustomize),
            NavTab("Presets", Icons.Rounded.AutoAwesomeMosaic),
            NavTab("Sources", Icons.Rounded.Hub),
            NavTab("Settings", Icons.Rounded.Tune)
        )

        setContent {
            LumenTheme {
                val scope = rememberCoroutineScope()
                val widgets by app.preferences.widgetsFlow.collectAsState(initial = WidgetTemplates.defaultWidgets())
                val payloads by app.preferences.payloadsFlow.collectAsState(initial = emptyMap())
                val notifications by app.preferences.notificationsFlow.collectAsState(initial = emptyList())
                val connectors by app.preferences.connectorsFlow.collectAsState(initial = emptyList())
                val intents by app.preferences.intentPayloadsFlow.collectAsState(initial = emptyList())
                val settings by app.preferences.settingsFlow.collectAsState(initial = AppSettings())

                var selectedTab by remember { mutableIntStateOf(0) }
                var editingConfig by remember { mutableStateOf<WidgetConfig?>(null) }
                var editingIsExisting by remember { mutableStateOf(false) }
                var refreshingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
                var hasApiKey by remember { mutableStateOf(app.keyStore.hasGeminiApiKey()) }
                var discoveredApis by remember { mutableStateOf(emptyList<app.lumen.widgets.data.model.DiscoveredAppApi>()) }

                val tick = permissionTick.intValue
                val notifGranted = remember(tick) { LumenNotificationListener.isPermissionGranted(this) }
                val calendarGranted = remember(tick) { app.externalApiCollector.hasCalendarPermission() }
                val usageGranted = remember(tick) { app.externalApiCollector.hasUsageStatsPermission() }

                val fallbackSnapshot = remember(tick, notifications) {
                    app.systemCollector.collect()
                }
                val fallbackPayloadFor = remember(fallbackSnapshot, notifications, intents) {
                    { cfg: WidgetConfig ->
                        LocalContextSynthesizer.synthesize(
                            cfg,
                            app.data.modelSnapshot(fallbackSnapshot, notifications, intents)
                        )
                    }
                }

                LaunchedEffect(Unit) {
                    discoveredApis = app.externalApiCollector.discoverExposedAppApis(maxItems = 10)
                }

                if (editingConfig != null) {
                    val active = editingConfig!!
                    val previewPayload = payloads[active.id] ?: fallbackPayloadFor(active)
                    WidgetEditorScreen(
                        initialConfig = active,
                        payload = previewPayload,
                        isExisting = editingIsExisting,
                        isSynthesizing = active.id in refreshingIds,
                        onBack = { editingConfig = null },
                        onSave = { updated ->
                            scope.launch {
                                app.preferences.saveWidget(updated)
                                app.refreshEngine.updateAllGlanceWidgets()
                                editingConfig = null
                                Toast.makeText(this@MainActivity, "Widget saved", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDelete = if (editingIsExisting) {
                            {
                                scope.launch {
                                    app.preferences.deleteWidget(active.id)
                                    app.refreshEngine.updateAllGlanceWidgets()
                                    editingConfig = null
                                }
                            }
                        } else null,
                        onTestSynthesize = { draft ->
                            refreshingIds = refreshingIds + draft.id
                            scope.launch {
                                val res = app.refreshEngine.refreshWidget(draft, force = true)
                                refreshingIds = refreshingIds - draft.id
                                Toast.makeText(
                                    this@MainActivity,
                                    if (res.generatedByGemini) "Synthesized with Gemini" else "Updated with live device context",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                } else {
                    Scaffold(
                        bottomBar = {
                            NavigationBar {
                                tabs.forEachIndexed { idx, tab ->
                                    NavigationBarItem(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            when (selectedTab) {
                                0 -> StudioScreen(
                                    widgets = widgets,
                                    payloads = payloads,
                                    fallbackPayloadFor = fallbackPayloadFor,
                                    refreshingIds = refreshingIds,
                                    hasApiKey = hasApiKey,
                                    notifGranted = notifGranted,
                                    onRefreshWidget = { cfg ->
                                        refreshingIds = refreshingIds + cfg.id
                                        scope.launch {
                                            app.refreshEngine.refreshWidget(cfg, force = true)
                                            refreshingIds = refreshingIds - cfg.id
                                        }
                                    },
                                    onRefreshAll = {
                                        refreshingIds = widgets.map { it.id }.toSet()
                                        scope.launch {
                                            app.refreshEngine.refreshAll(force = true)
                                            refreshingIds = emptySet()
                                            Toast.makeText(this@MainActivity, "All widgets synced", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onEditWidget = { cfg ->
                                        editingConfig = cfg
                                        editingIsExisting = true
                                    },
                                    onCreateNew = {
                                        val newCfg = WidgetConfig(
                                            id = "w_${UUID.randomUUID().toString().take(8)}",
                                            title = "Custom AI Widget",
                                            userPrompt = "Highlight my next meeting, urgent notifications, and battery readiness concisely."
                                        )
                                        editingConfig = newCfg
                                        editingIsExisting = false
                                    },
                                    onOpenSettings = { selectedTab = 3 },
                                    onOpenSources = { selectedTab = 2 }
                                )

                                1 -> TemplatesScreen(
                                    onUseTemplate = { template ->
                                        editingConfig = template.toWidgetConfig(
                                            id = "w_${UUID.randomUUID().toString().take(8)}"
                                        )
                                        editingIsExisting = false
                                    }
                                )

                                2 -> SourcesScreen(
                                    notifGranted = notifGranted,
                                    calendarGranted = calendarGranted,
                                    usageGranted = usageGranted,
                                    notifications = notifications,
                                    connectors = connectors,
                                    discoveredApis = discoveredApis,
                                    intentPayloads = intents,
                                    onPermissionsChanged = { permissionTick.intValue++ },
                                    onClearNotifications = {
                                        scope.launch { app.preferences.clearNotifications() }
                                    },
                                    onClearIntents = {
                                        scope.launch { app.preferences.clearIntentPayloads() }
                                    },
                                    onSaveConnector = { connector, secret ->
                                        scope.launch {
                                            if (!secret.isNullOrBlank()) {
                                                app.keyStore.saveConnectorToken(connector.id, secret)
                                            }
                                            app.preferences.saveConnector(connector)
                                        }
                                    },
                                    onDeleteConnector = { id ->
                                        scope.launch {
                                            app.keyStore.removeConnectorToken(id)
                                            app.preferences.deleteConnector(id)
                                        }
                                    },
                                    onTestConnector = { connector ->
                                        scope.launch {
                                            val reading = app.externalApiCollector.fetchSingleConnector(connector, true)
                                            app.preferences.saveConnector(
                                                connector.copy(
                                                    lastStatus = if (reading.ok) "HTTP OK" else "Failed",
                                                    lastPayloadPreview = reading.payloadSnippet.take(160),
                                                    lastFetchedAtMillis = reading.fetchedAtMillis
                                                )
                                            )
                                            Toast.makeText(
                                                this@MainActivity,
                                                if (reading.ok) "Connector responded OK" else "Connector failed",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    onInspectContextJson = {
                                        val snap = app.aggregator.collectSnapshot(includeConnectorNetworkFetch = true)
                                        app.aggregator.toPrettyJson(snap)
                                    }
                                )

                                3 -> SettingsScreen(
                                    settings = settings,
                                    hasApiKey = hasApiKey,
                                    onSaveApiKey = { key ->
                                        app.keyStore.saveGeminiApiKey(key)
                                        hasApiKey = app.keyStore.hasGeminiApiKey()
                                    },
                                    onClearApiKey = {
                                        app.keyStore.removeSecret("gemini_api_key")
                                        hasApiKey = false
                                    },
                                    onUpdateSettings = { transform ->
                                        scope.launch { app.preferences.updateSettings(transform) }
                                    },
                                    onExportJson = { app.preferences.exportBundleJson() },
                                    onImportJson = { raw -> app.preferences.importBundleJson(raw) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private object SnapshotHelper {
    fun build(
        system: app.lumen.widgets.data.model.SystemTelemetry,
        notifications: List<app.lumen.widgets.data.model.NotificationRecord>,
        intents: List<app.lumen.widgets.data.model.IntentPayload>
    ) = app.lumen.widgets.data.model.DeviceContextSnapshot(
        capturedAtMillis = System.currentTimeMillis(),
        system = system,
        notifications = notifications,
        intentBridgePayloads = intents
    )
}

private val LumenApp.data: SnapshotHelper
    get() = SnapshotHelper

private fun SnapshotHelper.modelSnapshot(
    system: app.lumen.widgets.data.model.SystemTelemetry,
    notifications: List<app.lumen.widgets.data.model.NotificationRecord>,
    intents: List<app.lumen.widgets.data.model.IntentPayload>
) = build(system, notifications, intents)
