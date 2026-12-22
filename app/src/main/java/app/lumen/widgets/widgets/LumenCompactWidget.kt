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
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.lumen.widgets.MainActivity
import app.lumen.widgets.R
import app.lumen.widgets.data.model.WidgetLayoutType

class LumenCompactWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadWidgetRenderState(context, id, WidgetLayoutType.COMPACT)
        provideContent { CompactWidgetBody(state) }
    }
}

@Composable
private fun CompactWidgetBody(state: WidgetRenderState) {
    val t = state.tokens
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(t.backgroundDrawable))
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .size(30.dp)
                .cornerRadius(12.dp)
                .background(t.accent),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_spark),
                contentDescription = "AI",
                modifier = GlanceModifier.size(16.dp),
                colorFilter = ColorFilter.tint(t.onAccent)
            )
        }
        Spacer(GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = state.payload.headline,
                style = TextStyle(color = t.primaryText, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(
                text = state.payload.summary.ifBlank { state.payload.updatedReason },
                style = TextStyle(color = t.secondaryText, fontSize = 11.sp),
                maxLines = 1
            )
        }
        Spacer(GlanceModifier.width(8.dp))
        Box(
            modifier = GlanceModifier
                .cornerRadius(10.dp)
                .background(t.surfaceColor)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = state.payload.primaryMetric,
                style = TextStyle(color = t.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
        Spacer(GlanceModifier.width(6.dp))
        Image(
            provider = ImageProvider(R.drawable.ic_widget_refresh),
            contentDescription = "Refresh",
            modifier = GlanceModifier
                .size(22.dp)
                .padding(2.dp)
                .clickable(
                    actionRunCallback<RefreshWidgetAction>(
                        actionParametersOf(RefreshWidgetAction.WIDGET_ID_KEY to state.config.id)
                    )
                ),
            colorFilter = ColorFilter.tint(t.secondaryText)
        )
    }
}

class LumenCompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LumenCompactWidget()
}
