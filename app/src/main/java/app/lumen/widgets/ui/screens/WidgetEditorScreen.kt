package app.lumen.widgets.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.lumen.widgets.data.model.ContextSourceType
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.model.WidgetLayoutType
import app.lumen.widgets.data.model.WidgetThemePreset
import app.lumen.widgets.ui.components.WidgetPreviewCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WidgetEditorScreen(
    initialConfig: WidgetConfig,
    payload: WidgetContentPayload,
    isExisting: Boolean,
    isSynthesizing: Boolean,
    onBack: () -> Unit,
    onSave: (WidgetConfig) -> Unit,
    onDelete: (() -> Unit)?,
    onTestSynthesize: (WidgetConfig) -> Unit
) {
    val context = LocalContext.current
    var draft by remember(initialConfig.id) { mutableStateOf(initialConfig) }

    val quickPrompts = listOf(
        "Morning brief: next meeting, urgent DMs & battery",
        "Quiet focus mode: hide chatter, keep high-priority alerts",
        "Developer pulse: CI/GitHub alerts, webhook API & Wi-Fi",
        "Nightstand card: alarm, charging temp & first event"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isExisting) "Edit Widget" else "Create Widget") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isExisting && onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete widget")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                WidgetPreviewCard(
                    config = draft,
                    payload = payload,
                    isRefreshing = isSynthesizing,
                    onRefreshClick = { onTestSynthesize(draft) }
                )
            }

            item {
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { draft = draft.copy(title = it.take(40)) },
                    label = { Text("Widget title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gemini Instruction", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = draft.userPrompt,
                        onValueChange = { draft = draft.copy(userPrompt = it) },
                        placeholder = { Text("Describe exactly what Gemini should extract and highlight…") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickPrompts) { suggestion ->
                            FilterChip(
                                selected = false,
                                onClick = { draft = draft.copy(userPrompt = suggestion) },
                                label = { Text(suggestion.substringBefore(":"), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Layout Size", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetLayoutType.entries.forEach { layout ->
                            FilterChip(
                                selected = draft.layout == layout,
                                onClick = { draft = draft.copy(layout = layout) },
                                label = { Text("${layout.displayName} (${layout.gridLabel})") }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Style Preset", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(WidgetThemePreset.entries) { preset ->
                            val selected = draft.theme == preset
                            val bg = Color(android.graphics.Color.parseColor(preset.bgHex))
                            val accent = Color(android.graphics.Color.parseColor(preset.accentHex))
                            val textCol = Color(android.graphics.Color.parseColor(preset.primaryTextHex))
                            Column(
                                modifier = Modifier
                                    .width(126.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bg)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color(android.graphics.Color.parseColor(preset.borderHex)),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        draft = draft.copy(theme = preset, backgroundOpacity = preset.bgAlpha)
                                    }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(accent))
                                    Spacer(Modifier.weight(1f))
                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                }
                                Text(preset.displayName, color = textCol, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(preset.tagline, color = textCol.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Context Data Sources", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ContextSourceType.entries.forEach { source ->
                            val enabled = source in draft.sources
                            FilterChip(
                                selected = enabled,
                                onClick = {
                                    val updated = if (enabled && draft.sources.size > 1) {
                                        draft.sources - source
                                    } else {
                                        draft.sources + source
                                    }
                                    draft = draft.copy(sources = updated)
                                },
                                label = { Text(source.label) }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Corner Radius: ${draft.cornerRadiusDp} dp", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = draft.cornerRadiusDp.toFloat(),
                        onValueChange = { draft = draft.copy(cornerRadiusDp = it.toInt()) },
                        valueRange = 8f..32f
                    )
                    Text("Surface Opacity: ${(draft.backgroundOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = draft.backgroundOpacity,
                        onValueChange = { draft = draft.copy(backgroundOpacity = it) },
                        valueRange = 0.45f..1.0f
                    )
                    ToggleRow("Show source badges", draft.showSourceBadges) {
                        draft = draft.copy(showSourceBadges = it)
                    }
                    ToggleRow("Show updated timestamp", draft.showTimestamp) {
                        draft = draft.copy(showTimestamp = it)
                    }
                    ToggleRow("Redact OTPs, cards & emails locally", draft.redactSensitiveData) {
                        draft = draft.copy(redactSensitiveData = it)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Refresh Cadence", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 180, 360).forEach { mins ->
                            val label = if (mins < 60) "${mins}m" else "${mins / 60}h"
                            FilterChip(
                                selected = draft.refreshIntervalMinutes == mins,
                                onClick = { draft = draft.copy(refreshIntervalMinutes = mins) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onTestSynthesize(draft) },
                        enabled = !isSynthesizing,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isSynthesizing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Test Live")
                    }
                    Button(
                        onClick = { onSave(draft) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Widget")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onSave(draft)
                        requestPinWidget(context, draft.layout)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save & Pin to Home Screen")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
