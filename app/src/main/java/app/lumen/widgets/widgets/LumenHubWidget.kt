package app.lumen.widgets.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.lumen.widgets.MainActivity
import app.lumen.widgets.R
import app.lumen.widgets.data.model.WidgetLayoutType

class LumenHubWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadWidgetRenderState(context, id, WidgetLayoutType.HUB)
        provideContent { HubWidgetBody(state) }
    }
}

@Composable
private fun HubWidgetBody(state: WidgetRenderState) {
    val t = state.tokens
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(t.backgroundDrawable))
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_spark),
                contentDescription = "AI",
                modifier = GlanceModifier.size(14.dp),
                colorFilter = ColorFilter.tint(t.accent)
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = state.config.title.uppercase(),
                style = TextStyle(color = t.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = state.updatedClock,
                style = TextStyle(color = t.secondaryText, fontSize = 10.sp)
            )
            Spacer(GlanceModifier.width(6.dp))
            Image(
                provider = ImageProvider(R.drawable.ic_widget_refresh),
                contentDescription = "Refresh",
                modifier = GlanceModifier
                    .size(18.dp)
                    .clickable(
                        actionRunCallback<RefreshWidgetAction>(
                            actionParametersOf(RefreshWidgetAction.WIDGET_ID_KEY to state.config.id)
                        )
                    ),
                colorFilter = ColorFilter.tint(t.secondaryText)
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = state.payload.headline,
            style = TextStyle(color = t.primaryText, fontSize = 17.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Text(
            text = state.payload.summary,
            style = TextStyle(color = t.secondaryText, fontSize = 11.sp),
            maxLines = 2
        )
        Spacer(GlanceModifier.height(8.dp))
        // Two KWGT/Bento KPI tiles
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(14.dp)
                    .background(t.surfaceColor)
                    .padding(10.dp)
            ) {
                Text(
                    text = state.payload.primaryMetricLabel,
                    style = TextStyle(color = t.secondaryText, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = state.payload.primaryMetric,
                    style = TextStyle(color = t.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(14.dp)
                    .background(t.surfaceColor)
                    .padding(10.dp)
            ) {
                Text(
                    text = state.payload.secondaryMetricLabel.ifBlank { "SOURCES" },
                    style = TextStyle(color = t.secondaryText, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = state.payload.secondaryMetric.ifBlank { "${state.payload.contextSourcesUsed.size}" },
                    style = TextStyle(color = t.primaryText, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        // Prioritized items bento list
        state.payload.items.take(3).forEachIndexed { idx, item ->
            if (idx > 0) Spacer(GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(10.dp)
                    .background(t.surfaceColor)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(7.dp)
                        .cornerRadius(4.dp)
                        .background(LumenWidgetPalette.priorityColor(item.priority, t))
                ) {}
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = item.title,
                    style = TextStyle(color = t.primaryText, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (item.meta.isNotBlank()) {
                    Spacer(GlanceModifier.width(6.dp))
                    Text(
                        text = item.meta,
                        style = TextStyle(color = t.secondaryText, fontSize = 10.sp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class LumenHubWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LumenHubWidget()
}
