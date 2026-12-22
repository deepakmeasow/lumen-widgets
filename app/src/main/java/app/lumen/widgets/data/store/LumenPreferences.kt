package app.lumen.widgets.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.lumen.widgets.data.model.AppSettings
import app.lumen.widgets.data.model.CustomApiConnector
import app.lumen.widgets.data.model.IntentPayload
import app.lumen.widgets.data.model.MediaInfo
import app.lumen.widgets.data.model.NotificationRecord
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.model.WidgetExportBundle
import app.lumen.widgets.data.templates.WidgetTemplates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.lumenDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumen_prefs")

class LumenPreferences(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    val widgetsFlow: Flow<List<WidgetConfig>> = context.lumenDataStore.data.map { prefs ->
        val raw = prefs[KEY_WIDGETS]
        if (raw.isNullOrBlank()) {
            WidgetTemplates.defaultWidgets()
        } else {
            runCatching { json.decodeFromString<List<WidgetConfig>>(raw) }
                .getOrElse { WidgetTemplates.defaultWidgets() }
        }
    }

    val payloadsFlow: Flow<Map<String, WidgetContentPayload>> = context.lumenDataStore.data.map { prefs ->
        decodeMap(prefs[KEY_PAYLOADS])
    }

    val notificationsFlow: Flow<List<NotificationRecord>> = context.lumenDataStore.data.map { prefs ->
        decodeList(prefs[KEY_NOTIFICATIONS])
    }

    val mediaFlow: Flow<MediaInfo?> = context.lumenDataStore.data.map { prefs ->
        val raw = prefs[KEY_MEDIA] ?: return@map null
        runCatching { json.decodeFromString<MediaInfo>(raw) }.getOrNull()
    }

    val connectorsFlow: Flow<List<CustomApiConnector>> = context.lumenDataStore.data.map { prefs ->
        val raw = prefs[KEY_CONNECTORS]
        if (raw.isNullOrBlank()) {
            defaultConnectors()
        } else {
            decodeList(raw)
        }
    }

    val intentPayloadsFlow: Flow<List<IntentPayload>> = context.lumenDataStore.data.map { prefs ->
        decodeList(prefs[KEY_INTENTS])
    }

    val settingsFlow: Flow<AppSettings> = context.lumenDataStore.data.map { prefs ->
        val raw = prefs[KEY_SETTINGS] ?: return@map AppSettings()
        runCatching { json.decodeFromString<AppSettings>(raw) }.getOrElse { AppSettings() }
    }

    suspend fun getWidgets(): List<WidgetConfig> = widgetsFlow.first()

    suspend fun getWidgetById(id: String): WidgetConfig? =
        getWidgets().firstOrNull { it.id == id }

    suspend fun getWidgetByAppWidgetId(appWidgetId: Int): WidgetConfig? =
        getWidgets().firstOrNull { it.appWidgetId == appWidgetId }

    suspend fun saveWidget(config: WidgetConfig) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeListOrDefault(prefs[KEY_WIDGETS], WidgetTemplates.defaultWidgets())
            val idx = current.indexOfFirst { it.id == config.id }
            val updated = if (idx >= 0) {
                current.toMutableList().apply { set(idx, config) }
            } else {
                listOf(config) + current
            }
            prefs[KEY_WIDGETS] = json.encodeToString(updated)
        }
    }

    suspend fun deleteWidget(widgetId: String) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeListOrDefault(prefs[KEY_WIDGETS], WidgetTemplates.defaultWidgets())
            prefs[KEY_WIDGETS] = json.encodeToString(current.filterNot { it.id == widgetId })
            val payloads = decodeMap<WidgetContentPayload>(prefs[KEY_PAYLOADS]).toMutableMap()
            payloads.remove(widgetId)
            prefs[KEY_PAYLOADS] = json.encodeToString(payloads)
        }
    }

    suspend fun bindAppWidgetId(widgetId: String, appWidgetId: Int) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeListOrDefault(prefs[KEY_WIDGETS], WidgetTemplates.defaultWidgets())
            val updated = current.map {
                when {
                    it.id == widgetId -> it.copy(appWidgetId = appWidgetId)
                    it.appWidgetId == appWidgetId -> it.copy(appWidgetId = null)
                    else -> it
                }
            }
            prefs[KEY_WIDGETS] = json.encodeToString(updated)
        }
    }

    suspend fun savePayload(widgetId: String, payload: WidgetContentPayload, contextHash: String?) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeMap<WidgetContentPayload>(prefs[KEY_PAYLOADS]).toMutableMap()
            current[widgetId] = payload
            prefs[KEY_PAYLOADS] = json.encodeToString(current)
            if (!contextHash.isNullOrBlank()) {
                val hashes = decodeMap<String>(prefs[KEY_CONTEXT_HASHES]).toMutableMap()
                hashes[widgetId] = contextHash
                prefs[KEY_CONTEXT_HASHES] = json.encodeToString(hashes)
            }
        }
    }

    suspend fun getContextHash(widgetId: String): String? {
        val prefs = context.lumenDataStore.data.first()
        return decodeMap<String>(prefs[KEY_CONTEXT_HASHES])[widgetId]
    }

    suspend fun getPayload(widgetId: String): WidgetContentPayload? = payloadsFlow.first()[widgetId]

    suspend fun pushNotification(record: NotificationRecord) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeList<NotificationRecord>(prefs[KEY_NOTIFICATIONS])
                .filterNot { it.key == record.key }
            val updated = (listOf(record) + current)
                .sortedByDescending { it.postedAtMillis }
                .take(MAX_NOTIFICATIONS)
            prefs[KEY_NOTIFICATIONS] = json.encodeToString(updated)
        }
    }

    suspend fun removeNotification(key: String) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeList<NotificationRecord>(prefs[KEY_NOTIFICATIONS])
            prefs[KEY_NOTIFICATIONS] = json.encodeToString(current.filterNot { it.key == key })
        }
    }

    suspend fun replaceNotifications(records: List<NotificationRecord>) {
        context.lumenDataStore.edit { prefs ->
            prefs[KEY_NOTIFICATIONS] = json.encodeToString(
                records.sortedByDescending { it.postedAtMillis }.take(MAX_NOTIFICATIONS)
            )
        }
    }

    suspend fun clearNotifications() {
        context.lumenDataStore.edit { prefs ->
            prefs.remove(KEY_NOTIFICATIONS)
        }
    }

    suspend fun saveMedia(media: MediaInfo?) {
        context.lumenDataStore.edit { prefs ->
            if (media == null) prefs.remove(KEY_MEDIA)
            else prefs[KEY_MEDIA] = json.encodeToString(media)
        }
    }

    suspend fun getConnectors(): List<CustomApiConnector> = connectorsFlow.first()

    suspend fun saveConnector(connector: CustomApiConnector) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeListOrDefault(prefs[KEY_CONNECTORS], defaultConnectors())
            val idx = current.indexOfFirst { it.id == connector.id }
            val updated = if (idx >= 0) {
                current.toMutableList().apply { set(idx, connector) }
            } else {
                current + connector
            }
            prefs[KEY_CONNECTORS] = json.encodeToString(updated)
        }
    }

    suspend fun deleteConnector(connectorId: String) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeListOrDefault(prefs[KEY_CONNECTORS], defaultConnectors())
            prefs[KEY_CONNECTORS] = json.encodeToString(current.filterNot { it.id == connectorId })
        }
    }

    suspend fun pushIntentPayload(payload: IntentPayload) {
        context.lumenDataStore.edit { prefs ->
            val current = decodeList<IntentPayload>(prefs[KEY_INTENTS])
            val updated = (listOf(payload) + current).take(MAX_INTENTS)
            prefs[KEY_INTENTS] = json.encodeToString(updated)
        }
    }

    suspend fun clearIntentPayloads() {
        context.lumenDataStore.edit { prefs -> prefs.remove(KEY_INTENTS) }
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.lumenDataStore.edit { prefs ->
            val current = prefs[KEY_SETTINGS]?.let {
                runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull()
            } ?: AppSettings()
            prefs[KEY_SETTINGS] = json.encodeToString(transform(current))
        }
    }

    suspend fun exportBundleJson(): String {
        val bundle = WidgetExportBundle(
            widgets = getWidgets(),
            connectors = getConnectors().map { it.copy(lastPayloadPreview = "") }
        )
        return Json { prettyPrint = true; encodeDefaults = true }.encodeToString(bundle)
    }

    suspend fun importBundleJson(rawJson: String): Result<Int> = runCatching {
        val bundle = json.decodeFromString<WidgetExportBundle>(rawJson)
        require(bundle.widgets.isNotEmpty()) { "Bundle contains no widgets." }
        context.lumenDataStore.edit { prefs ->
            prefs[KEY_WIDGETS] = json.encodeToString(bundle.widgets)
            if (bundle.connectors.isNotEmpty()) {
                prefs[KEY_CONNECTORS] = json.encodeToString(bundle.connectors)
            }
        }
        bundle.widgets.size
    }

    private inline fun <reified T> decodeList(raw: String?): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrElse { emptyList() }
    }

    private inline fun <reified T> decodeListOrDefault(raw: String?, default: List<T>): List<T> {
        if (raw.isNullOrBlank()) return default
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrElse { default }
    }

    private inline fun <reified T> decodeMap(raw: String?): Map<String, T> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching { json.decodeFromString<Map<String, T>>(raw) }.getOrElse { emptyMap() }
    }

    private fun defaultConnectors(): List<CustomApiConnector> = listOf(
        CustomApiConnector(
            id = "open_meteo_sample",
            name = "Open-Meteo Weather (Live Free API)",
            url = "https://api.open-meteo.com/v1/forecast?latitude=12.97&longitude=77.59&current=temperature_2m,relative_humidity_2m,weather_code",
            enabled = true,
            maxChars = 600,
            lastStatus = "Ready (tap Test)"
        )
    )

    companion object {
        private const val MAX_NOTIFICATIONS = 50
        private const val MAX_INTENTS = 20

        private val KEY_WIDGETS = stringPreferencesKey("widgets_json")
        private val KEY_PAYLOADS = stringPreferencesKey("payloads_json")
        private val KEY_CONTEXT_HASHES = stringPreferencesKey("context_hashes_json")
        private val KEY_NOTIFICATIONS = stringPreferencesKey("notifications_json")
        private val KEY_MEDIA = stringPreferencesKey("media_json")
        private val KEY_CONNECTORS = stringPreferencesKey("connectors_json")
        private val KEY_INTENTS = stringPreferencesKey("intents_json")
        private val KEY_SETTINGS = stringPreferencesKey("settings_json")
    }
}
