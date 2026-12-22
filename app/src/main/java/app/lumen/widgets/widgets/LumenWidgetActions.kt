package app.lumen.widgets.widgets

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import app.lumen.widgets.worker.WidgetRefreshWorker

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val widgetId = parameters[WIDGET_ID_KEY]
        WidgetRefreshWorker.enqueueOneShot(context, widgetId = widgetId, force = true)
    }

    companion object {
        val WIDGET_ID_KEY = ActionParameters.Key<String>("lumen_widget_id")
    }
}
