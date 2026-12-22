package app.lumen.widgets.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.lumen.widgets.data.model.ItemPriority
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.model.WidgetItem
import app.lumen.widgets.data.templates.WidgetTemplate
import app.lumen.widgets.data.templates.WidgetTemplates
import app.lumen.widgets.data.templates.WidgetTemplates.toWidgetConfig
import app.lumen.widgets.ui.components.WidgetPreviewCard

@Composable
fun TemplatesScreen(
    onUseTemplate: (WidgetTemplate) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") WidgetTemplates.all
        else WidgetTemplates.all.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Preset Gallery", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "10 curated designs inspired by top Material You, glass, bento & mono widget packs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WidgetTemplates.categories) { cat ->
                    FilterChip(
                        selected = cat == selectedCategory,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { template ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(template.name, style = MaterialTheme.typography.titleMedium)
                        Text("${template.category} · ${template.layout.gridLabel} · ${template.theme.displayName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton(onClick = { onUseTemplate(template) }) {
                        Text("Use Preset")
                    }
                }
                WidgetPreviewCard(
                    config = template.toWidgetConfig(id = "preview_${template.id}"),
                    payload = samplePayloadFor(template),
                    onClick = { onUseTemplate(template) }
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun samplePayloadFor(template: WidgetTemplate): WidgetContentPayload = when (template.id) {
    "morning_brief" -> WidgetContentPayload(
        headline = "Calm morning, 2 key blocks",
        summary = "Standup in 25m, 1 urgent PR review from Maya, and 84% battery on Wi-Fi.",
        primaryMetric = "25m",
        primaryMetricLabel = "NEXT MTG",
        secondaryMetric = "24°C",
        secondaryMetricLabel = "WEATHER",
        items = listOf(
            WidgetItem("Design Sync • Room B", "10:00", ItemPriority.HIGH, "Calendar"),
            WidgetItem("GitHub: PR #48 approved", "3m ago", ItemPriority.MEDIUM, "Notif")
        ),
        contextSourcesUsed = listOf("Calendar", "Notif", "API", "System"),
        generatedByGemini = true
    )
    "command_hub" -> WidgetContentPayload(
        headline = "Focus Window Open Until 2 PM",
        summary = "DND Priority active. Home AC 22°C via API. 3 unread messages grouped.",
        primaryMetric = "84%",
        primaryMetricLabel = "BATTERY",
        secondaryMetric = "2h 14m",
        secondaryMetricLabel = "SCREEN",
        items = listOf(
            WidgetItem("Product review deck final edits", "11:30", ItemPriority.HIGH, "Calendar"),
            WidgetItem("Slack: Deploy green in prod-eu", "8m ago", ItemPriority.MEDIUM, "Notif"),
            WidgetItem("Home Assistant: Desk Lamp On", "Live", ItemPriority.LOW, "API")
        ),
        contextSourcesUsed = listOf("System", "Calendar", "Notif", "API"),
        generatedByGemini = true
    )
    "nightstand" -> WidgetContentPayload(
        headline = "Ready for Deep Rest",
        summary = "Silent mode on, charging at 29°C. Tomorrow starts with Sync at 09:30.",
        primaryMetric = "07:00",
        primaryMetricLabel = "ALARM",
        items = listOf(WidgetItem("Morning Sync", "09:30", ItemPriority.LOW, "Calendar")),
        contextSourcesUsed = listOf("System", "Calendar"),
        generatedByGemini = true
    )
    "smart_pill" -> WidgetContentPayload(
        headline = "Design Sync in 25m · 84% Wi-Fi",
        summary = "1 priority message · Lo-Fi Beats playing",
        primaryMetric = "25m",
        primaryMetricLabel = "NEXT",
        contextSourcesUsed = listOf("Calendar", "Media"),
        generatedByGemini = true
    )
    "devops_monitor" -> WidgetContentPayload(
        headline = "1 Pipeline Failed, 2 PRs Ready",
        summary = "android-ci timed out on staging; prod uptime nominal at 99.98%.",
        primaryMetric = "99.9%",
        primaryMetricLabel = "UPTIME",
        items = listOf(
            WidgetItem("staging-api deploy retry queued", "2m ago", ItemPriority.HIGH, "API"),
            WidgetItem("PR #128 Ready for merge", "14m ago", ItemPriority.MEDIUM, "Notif"),
            WidgetItem("Battery 79% • Wi-Fi 6", "Healthy", ItemPriority.LOW, "System")
        ),
        contextSourcesUsed = listOf("API", "Notif", "System"),
        generatedByGemini = true
    )
    else -> WidgetContentPayload(
        headline = template.name,
        summary = template.subtitle,
        primaryMetric = "84%",
        primaryMetricLabel = "READY",
        secondaryMetric = "3",
        secondaryMetricLabel = "SOURCES",
        items = listOf(
            WidgetItem("Calendar synced next 24h", "Live", ItemPriority.MEDIUM, "Calendar"),
            WidgetItem("OTP scrubber protecting alerts", "Active", ItemPriority.LOW, "System")
        ),
        contextSourcesUsed = template.sources.map { it.shortTag }.take(4),
        generatedByGemini = true
    )
}
