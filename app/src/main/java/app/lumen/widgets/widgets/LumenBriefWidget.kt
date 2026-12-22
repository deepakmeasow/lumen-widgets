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

class LumenBriefWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadWidgetRenderState(context, id, WidgetLayoutType.BRIEF)
        provideContent { BriefWidgetBody(state) }
    }
}

@Composable
private fun BriefWidgetBody(state: WidgetRenderState) {
    val t = state.tokens
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(t.backgroundDrawable))
            .padding(16.dp)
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
                text = if (state.payload.generatedByGemini) "GEMINI BRIEF" else "LUMEN LIVE BRIEF",
                style = TextStyle(color = t.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight()
            )
            if (state.config.showTimestamp) {
                Text(
                    text = state.updatedClock,
                    style = TextStyle(color = t.secondaryText, fontSize = 10.sp)
                )
                Spacer(GlanceModifier.width(6.dp))
            }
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
        Spacer(GlanceModifier.height(8.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = state.payload.headline,
                    style = TextStyle(color = t.primaryText, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(3.dp))
                Text(
                    text = state.payload.summary,
                    style = TextStyle(color = t.secondaryText, fontSize = 12.sp),
                    maxLines = 2
                )
            }
            Spacer(GlanceModifier.width(10.dp))
            Column(
                modifier = GlanceModifier
                    .cornerRadius(14.dp)
                    .background(t.surfaceColor)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.payload.primaryMetric,
                    style = TextStyle(color = t.primaryText, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Text(
                    text = state.payload.primaryMetricLabel,
                    style = TextStyle(color = t.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.payload.items.take(2).forEachIndexed { idx, item ->
                if (idx > 0) Spacer(GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .cornerRadius(10.dp)
                        .background(t.surfaceColor)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = item.title,
                        style = TextStyle(color = t.primaryText, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class LumenBriefWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LumenBriefWidget()
}
