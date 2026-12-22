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

class LumenSquareWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadWidgetRenderState(context, id, WidgetLayoutType.SQUARE)
        provideContent { SquareWidgetBody(state) }
    }
}

@Composable
private fun SquareWidgetBody(state: WidgetRenderState) {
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
            Spacer(GlanceModifier.width(4.dp))
            Text(
                text = state.payload.primaryMetricLabel,
                style = TextStyle(color = t.secondaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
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
            text = state.payload.primaryMetric,
            style = TextStyle(color = t.primaryText, fontSize = 30.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = state.payload.headline,
            style = TextStyle(color = t.primaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = state.payload.summary,
            style = TextStyle(color = t.secondaryText, fontSize = 11.sp),
            maxLines = 2
        )
        Spacer(GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.config.showSourceBadges && state.payload.contextSourcesUsed.isNotEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(8.dp)
                        .background(t.surfaceColor)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = state.payload.contextSourcesUsed.first(),
                        style = TextStyle(color = t.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
            Spacer(GlanceModifier.defaultWeight())
            if (state.config.showTimestamp) {
                Text(
                    text = state.updatedClock,
                    style = TextStyle(color = t.secondaryText, fontSize = 9.sp)
                )
            }
        }
    }
}

class LumenSquareWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LumenSquareWidget()
}
