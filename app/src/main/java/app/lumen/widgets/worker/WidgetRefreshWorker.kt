package app.lumen.widgets.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.lumen.widgets.LumenApp
import java.util.concurrent.TimeUnit

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as LumenApp
        val force = inputData.getBoolean(KEY_FORCE, false)
        val widgetId = inputData.getString(KEY_WIDGET_ID)

        return runCatching {
            if (!widgetId.isNullOrBlank()) {
                val config = app.preferences.getWidgetById(widgetId)
                if (config != null) {
                    app.refreshEngine.refreshWidget(config, force = force)
                }
            } else {
                app.refreshEngine.refreshAll(force = force)
            }
            Result.success()
        }.getOrElse {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val PERIODIC_NAME = "lumen_periodic_refresh"
        private const val ONE_SHOT_NAME = "lumen_manual_refresh"
        private const val KEY_FORCE = "force"
        private const val KEY_WIDGET_ID = "widget_id"

        fun schedulePeriodic(context: Context, intervalMinutes: Long = 30L) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()

            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(
                intervalMinutes.coerceAtLeast(15L),
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun enqueueOneShot(context: Context, widgetId: String? = null, force: Boolean = true) {
            val data = workDataOf(
                KEY_FORCE to force,
                KEY_WIDGET_ID to widgetId
            )
            val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                .setInputData(data)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                if (widgetId != null) "${ONE_SHOT_NAME}_$widgetId" else ONE_SHOT_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
