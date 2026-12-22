package app.lumen.widgets.data.collectors

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import app.lumen.widgets.data.model.CalendarEntry
import app.lumen.widgets.data.model.CustomApiConnector
import app.lumen.widgets.data.model.DiscoveredAppApi
import app.lumen.widgets.data.model.ExternalApiReading
import app.lumen.widgets.data.model.UsageSummary
import app.lumen.widgets.data.security.PrivacyScrubber
import app.lumen.widgets.data.security.SecureKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ExternalAppApiCollector(
    private val context: Context,
    private val keyStore: SecureKeyStore
) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun collectCalendarEvents(maxEvents: Int = 6): List<CalendarEntry> {
        if (!hasCalendarPermission()) return emptyList()

        val now = System.currentTimeMillis()
        val windowEnd = now + 24L * 60L * 60L * 1000L

        val uriBuilder: Uri.Builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, now)
        ContentUris.appendId(uriBuilder, windowEnd)

        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.ALL_DAY
        )

        val results = mutableListOf<CalendarEntry>()
        runCatching {
            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext() && results.size < maxEvents) {
                    val title = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: "Untitled event"
                    val begin = cursor.getLong(1)
                    val end = cursor.getLong(2)
                    val location = cursor.getString(3).orEmpty()
                    val allDay = cursor.getInt(4) == 1
                    val minutesUntil = ((begin - now) / 60_000L).coerceAtLeast(0L)
                    results += CalendarEntry(
                        title = title.take(80),
                        startMillis = begin,
                        endMillis = end,
                        location = location.take(60),
                        isAllDay = allDay,
                        minutesUntilStart = minutesUntil
                    )
                }
            }
        }
        return results
    }

    fun collectUsageSummary(): UsageSummary? {
        if (!hasUsageStatsPermission()) return null

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
        }.getOrNull().orEmpty()

        val aggregated = stats
            .filter { it.totalTimeInForeground > 60_000L && it.packageName != context.packageName }
            .groupBy { it.packageName }
            .mapValues { entry -> entry.value.sumOf { it.totalTimeInForeground } }

        val totalMinutes = (aggregated.values.sum() / 60_000L).toInt()
        val pm = context.packageManager
        val topApps = aggregated.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { (pkg, ms) ->
                val label = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg.substringAfterLast('.'))
                "$label (${ms / 60_000L}m)"
            }

        return UsageSummary(screenTimeMinutesToday = totalMinutes, topApps = topApps)
    }

    /**
     * Discovers third-party apps on the device exposing media, calendar, automation,
     * or shareable intent APIs that Lumen can integrate with.
     */
    fun discoverExposedAppApis(maxItems: Int = 12): List<DiscoveredAppApi> {
        val pm = context.packageManager
        val discovered = linkedMapOf<String, DiscoveredAppApi>()

        val probes = listOf(
            Intent("android.media.browse.MediaBrowserService") to "MediaSession API",
            Intent("net.dinglisch.android.tasker.ACTION_TASK") to "Tasker Automation",
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")) to "Deep Link Handler"
        )

        probes.forEach { (intent, capability) ->
            val matches = runCatching {
                if (intent.action == "android.media.browse.MediaBrowserService") {
                    pm.queryIntentServices(intent, 0).map { it.serviceInfo.packageName }
                } else {
                    pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }
                }
            }.getOrDefault(emptyList())

            matches.forEach { pkg ->
                if (pkg == context.packageName || discovered.containsKey(pkg) || discovered.size >= maxItems) {
                    return@forEach
                }
                val label = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg)
                discovered[pkg] = DiscoveredAppApi(
                    packageName = pkg,
                    label = label,
                    capability = capability
                )
            }
        }
        return discovered.values.toList()
    }

    suspend fun fetchConnectors(
        connectors: List<CustomApiConnector>,
        redact: Boolean
    ): List<ExternalApiReading> = withContext(Dispatchers.IO) {
        connectors.filter { it.enabled && it.url.isNotBlank() }.map { connector ->
            fetchSingleConnector(connector, redact)
        }
    }

    suspend fun fetchSingleConnector(
        connector: CustomApiConnector,
        redact: Boolean = true
    ): ExternalApiReading = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        runCatching {
            val builder = Request.Builder().url(connector.url.trim()).get()
            if (connector.authHeaderName.isNotBlank()) {
                val token = keyStore.getConnectorToken(connector.id)
                if (!token.isNullOrBlank()) {
                    builder.header(connector.authHeaderName.trim(), token)
                }
            }
            httpClient.newCall(builder.build()).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(connector.maxChars.coerceIn(120, 2400))
                val snippet = if (redact) PrivacyScrubber.scrub(rawBody, true) else rawBody
                ExternalApiReading(
                    connectorId = connector.id,
                    name = connector.name,
                    payloadSnippet = if (response.isSuccessful) snippet else "HTTP ${response.code}: ${response.message}",
                    fetchedAtMillis = now,
                    ok = response.isSuccessful
                )
            }
        }.getOrElse { error ->
            ExternalApiReading(
                connectorId = connector.id,
                name = connector.name,
                payloadSnippet = "Error: ${error.localizedMessage ?: "Request failed"}",
                fetchedAtMillis = now,
                ok = false
            )
        }
    }
}
