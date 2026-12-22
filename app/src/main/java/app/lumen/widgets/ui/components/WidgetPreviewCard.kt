package app.lumen.widgets.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lumen.widgets.data.model.ItemPriority
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.model.WidgetItem
import app.lumen.widgets.data.model.WidgetLayoutType
import app.lumen.widgets.data.model.WidgetThemePreset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun hex(value: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrDefault(Color(0xFF5B5CE6))

@Composable
fun WidgetPreviewCard(
    config: WidgetConfig,
    payload: WidgetContentPayload,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    onRefreshClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val preset = config.theme
    val shape = RoundedCornerShape(config.cornerRadiusDp.dp)
    val bgBrush = when (preset) {
        WidgetThemePreset.FROSTED_GLASS -> Brush.linearGradient(
            listOf(Color(0xFF28375E).copy(alpha = config.backgroundOpacity), Color(0xFF12192E).copy(alpha = config.backgroundOpacity))
        )
        WidgetThemePreset.AURORA_GRADIENT -> Brush.linearGradient(
            listOf(Color(0xFF1E1352), Color(0xFF2B1C66), Color(0xFF123254))
        )
        else -> Brush.linearGradient(
            listOf(hex(preset.bgHex).copy(alpha = config.backgroundOpacity), hex(preset.bgHex).copy(alpha = config.backgroundOpacity))
        )
    }

    val surfaceColor = hex(preset.surfaceHex).copy(alpha = if (preset.isDark) 0.72f else 0.92f)
    val primaryText = hex(preset.primaryTextHex)
    val secondaryText = hex(preset.secondaryTextHex)
    val accent = hex(preset.accentHex)
    val onAccent = hex(preset.onAccentHex)
    val borderColor = hex(preset.borderHex).copy(alpha = 0.72f)
    val highColor = Color(0xFFF43F5E)
    val updatedClock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(payload.updatedAtMillis))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp)
    ) {
        when (config.layout) {
            WidgetLayoutType.COMPACT -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = onAccent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(payload.headline, color = primaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(payload.summary.ifBlank { payload.updatedReason }, color = secondaryText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(surfaceColor)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(payload.primaryMetric, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    if (onRefreshClick != null) {
                        Spacer(Modifier.width(6.dp))
                        RefreshControl(isRefreshing, secondaryText, onRefreshClick)
                    }
                }
            }

            WidgetLayoutType.SQUARE -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            payload.primaryMetricLabel,
                            color = secondaryText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (onRefreshClick != null) RefreshControl(isRefreshing, secondaryText, onRefreshClick)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(payload.primaryMetric, color = primaryText, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
                    Spacer(Modifier.height(6.dp))
                    Text(payload.headline, color = primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Text(payload.summary, color = secondaryText, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (config.showSourceBadges) {
                            payload.contextSourcesUsed.take(3).forEachIndexed { i, src ->
                                if (i > 0) Spacer(Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(surfaceColor)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(src, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (config.showTimestamp) Text(updatedClock, color = secondaryText, fontSize = 10.sp)
                    }
                }
            }

            WidgetLayoutType.BRIEF -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HeaderRow(
                        label = if (payload.generatedByGemini) "GEMINI BRIEF" else "LIVE CONTEXT BRIEF",
                        accent = accent,
                        secondaryText = secondaryText,
                        updatedClock = if (config.showTimestamp) updatedClock else null,
                        isRefreshing = isRefreshing,
                        onRefreshClick = onRefreshClick
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(payload.headline, color = primaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(payload.summary, color = secondaryText, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(surfaceColor)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(payload.primaryMetric, color = primaryText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            Text(payload.primaryMetricLabel, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (payload.items.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            payload.items.take(2).forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(surfaceColor)
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(item.title, color = primaryText, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            WidgetLayoutType.HUB -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HeaderRow(
                        label = config.title.uppercase(),
                        accent = accent,
                        secondaryText = secondaryText,
                        updatedClock = if (config.showTimestamp) updatedClock else null,
                        isRefreshing = isRefreshing,
                        onRefreshClick = onRefreshClick
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(payload.headline, color = primaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(payload.summary, color = secondaryText, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile(payload.primaryMetricLabel, payload.primaryMetric, accent, secondaryText, surfaceColor, Modifier.weight(1f))
                        KpiTile(
                            payload.secondaryMetricLabel.ifBlank { "SOURCES" },
                            payload.secondaryMetric.ifBlank { "${payload.contextSourcesUsed.size}" },
                            primaryText,
                            secondaryText,
                            surfaceColor,
                            Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        payload.items.take(3).forEach { item ->
                            PriorityItemRow(item, surfaceColor, primaryText, secondaryText, accent, highColor)
                        }
                    }
                }
            }

            WidgetLayoutType.FOCUS -> {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HeaderRow(
                        label = payload.headline.uppercase(),
                        accent = accent,
                        secondaryText = secondaryText,
                        updatedClock = if (config.showTimestamp) updatedClock else null,
                        isRefreshing = isRefreshing,
                        onRefreshClick = onRefreshClick
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        payload.items.take(3).forEachIndexed { idx, item ->
                            val dotColor = when (item.priority) {
                                ItemPriority.HIGH -> highColor
                                ItemPriority.MEDIUM -> accent
                                ItemPriority.LOW -> secondaryText
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(surfaceColor)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("0${idx + 1}", color = dotColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.width(10.dp))
                                Text(item.title, color = primaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(item.sourceTag, color = secondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderRow(
    label: String,
    accent: Color,
    secondaryText: Color,
    updatedClock: String?,
    isRefreshing: Boolean,
    onRefreshClick: (() -> Unit)?
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (updatedClock != null) {
            Text(updatedClock, color = secondaryText, fontSize = 10.sp)
            Spacer(Modifier.width(6.dp))
        }
        if (onRefreshClick != null) {
            RefreshControl(isRefreshing, secondaryText, onRefreshClick)
        }
    }
}

@Composable
private fun RefreshControl(isRefreshing: Boolean, tint: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .clickable(enabled = !isRefreshing, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(strokeWidth = 2.dp, color = tint, modifier = Modifier.size(14.dp))
        } else {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = tint, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, color = labelColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, color = valueColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
private fun PriorityItemRow(
    item: WidgetItem,
    bgColor: Color,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    highColor: Color
) {
    val dot = when (item.priority) {
        ItemPriority.HIGH -> highColor
        ItemPriority.MEDIUM -> accent
        ItemPriority.LOW -> secondaryText
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(8.dp))
        Text(item.title, color = primaryText, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (item.meta.isNotBlank()) {
            Spacer(Modifier.width(6.dp))
            Text(item.meta, color = secondaryText, fontSize = 10.sp)
        }
    }
}
