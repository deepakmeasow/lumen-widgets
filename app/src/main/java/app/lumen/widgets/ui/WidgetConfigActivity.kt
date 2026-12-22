package app.lumen.widgets.ui

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.lumen.widgets.LumenApp
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.ui.components.WidgetPreviewCard
import app.lumen.widgets.ui.theme.LumenTheme
import kotlinx.coroutines.launch

/**
 * Launched by Android launchers when placing or reconfiguring a Lumen widget.
 * Binds the selected widget preset configuration directly to the launcher's `appWidgetId`.
 */
class WidgetConfigActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val app = application as LumenApp

        setContent {
            LumenTheme {
                val widgets by app.preferences.widgetsFlow.collectAsState(initial = emptyList())
                val payloads by app.preferences.payloadsFlow.collectAsState(initial = emptyMap())
                val scope = rememberCoroutineScope()

                Scaffold(
                    topBar = {
                        TopAppBar(title = { Text("Choose Lumen Widget Profile") })
                    }
                ) { padding ->
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(widgets, key = { it.id }) { config ->
                            val previewPayload = payloads[config.id] ?: WidgetContentPayload(
                                headline = config.title,
                                summary = config.userPrompt,
                                primaryMetric = "AI",
                                primaryMetricLabel = config.layout.gridLabel,
                                generatedByGemini = false
                            )
                            Column(
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        app.preferences.bindAppWidgetId(config.id, appWidgetId)
                                        app.refreshEngine.refreshWidget(config.copy(appWidgetId = appWidgetId), force = false)
                                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                        setResult(RESULT_OK, resultValue)
                                        finish()
                                    }
                                },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "${config.title} · ${config.theme.displayName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                WidgetPreviewCard(config = config, payload = previewPayload)
                            }
                        }
                    }
                }
            }
        }
    }
}
