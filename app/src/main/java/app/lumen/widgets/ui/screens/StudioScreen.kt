package app.lumen.widgets.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.model.WidgetLayoutType
import app.lumen.widgets.ui.components.WidgetPreviewCard
import app.lumen.widgets.widgets.LumenBriefWidgetReceiver
import app.lumen.widgets.widgets.LumenCompactWidgetReceiver
import app.lumen.widgets.widgets.LumenFocusWidgetReceiver
import app.lumen.widgets.widgets.LumenHubWidgetReceiver
import app.lumen.widgets.widgets.LumenSquareWidgetReceiver

@Composable
fun StudioScreen(
    widgets: List<WidgetConfig>,
    payloads: Map<String, WidgetContentPayload>,
    fallbackPayloadFor: (WidgetConfig) -> WidgetContentPayload,
    refreshingIds: Set<String>,
    hasApiKey: Boolean,
    notifGranted: Boolean,
    onRefreshWidget: (WidgetConfig) -> Unit,
    onRefreshAll: () -> Unit,
    onEditWidget: (WidgetConfig) -> Unit,
    onCreateNew: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSources: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNew,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New widget")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Lumen Studio",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "Gemini-powered widgets shaped by your live context",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = onRefreshAll) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync All")
                    }
                }
            }

            item {
                StatusBanner(
                    hasApiKey = hasApiKey,
                    notifGranted = notifGranted,
                    onOpenSettings = onOpenSettings,
                    onOpenSources = onOpenSources
                )
            }

            items(widgets, key = { it.id }) { config ->
                val payload = payloads[config.id] ?: fallbackPayloadFor(config)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${config.title} · ${config.layout.gridLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = { onEditWidget(config) },
                            label = { Text(config.theme.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }

                    WidgetPreviewCard(
                        config = config,
                        payload = payload,
                        isRefreshing = config.id in refreshingIds,
                        onRefreshClick = { onRefreshWidget(config) },
                        onClick = { onEditWidget(config) }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onEditWidget(config) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Customize")
                        }
                        FilledTonalButton(
                            onClick = { requestPinWidget(context, config.layout) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pin to Home")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun StatusBanner(
    hasApiKey: Boolean,
    notifGranted: Boolean,
    onOpenSettings: () -> Unit,
    onOpenSources: () -> Unit
) {
    val gradient = Brush.linearGradient(
        if (hasApiKey) listOf(Color(0xFF1B2B4B), Color(0xFF281F5C))
        else listOf(Color(0xFF2B2246), Color(0xFF19243A))
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradient)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF22D3EE), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (hasApiKey) "Gemini Synthesis Active" else "Running in On-Device Preview Mode",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                if (hasApiKey) {
                    "Zero-retention mode enabled. Notifications, system telemetry, and app APIs are synthesized privately."
                } else {
                    "Widgets show real device telemetry right now. Add a free Gemini API key in Settings to unlock natural-language synthesis."
                },
                color = Color(0xFFD5DDF7),
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!hasApiKey) {
                    Surface(
                        onClick = onOpenSettings,
                        color = Color(0xFF38BDF8),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "Add Gemini Key",
                            color = Color(0xFF062030),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                if (!notifGranted) {
                    Surface(
                        onClick = onOpenSources,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "Enable Sources",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

fun requestPinWidget(context: Context, layout: WidgetLayoutType) {
    val manager = AppWidgetManager.getInstance(context)
    val receiverClass = when (layout) {
        WidgetLayoutType.COMPACT -> LumenCompactWidgetReceiver::class.java
        WidgetLayoutType.SQUARE -> LumenSquareWidgetReceiver::class.java
        WidgetLayoutType.BRIEF -> LumenBriefWidgetReceiver::class.java
        WidgetLayoutType.HUB -> LumenHubWidgetReceiver::class.java
        WidgetLayoutType.FOCUS -> LumenFocusWidgetReceiver::class.java
    }
    if (manager.isRequestPinAppWidgetSupported) {
        val provider = ComponentName(context, receiverClass)
        val ok = manager.requestPinAppWidget(provider, null, null)
        if (!ok) {
            Toast.makeText(context, "Open your home screen widget picker to add ${layout.displayName}.", Toast.LENGTH_SHORT).show()
        }
    } else {
        Toast.makeText(context, "Long-press your home screen → Widgets → Lumen Widgets.", Toast.LENGTH_LONG).show()
    }
}
