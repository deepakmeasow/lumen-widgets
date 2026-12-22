package app.lumen.widgets.data.collectors

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.lumen.widgets.LumenApp
import app.lumen.widgets.data.model.IntentPayload
import app.lumen.widgets.data.security.PrivacyScrubber
import app.lumen.widgets.worker.WidgetRefreshWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Public Broadcast API allowing Tasker, MacroDroid, Automate, ADB, and third-party
 * Android apps to push structured context payloads into Lumen Widgets.
 *
 * Example:
 * adb shell am broadcast -a app.lumen.widgets.ACTION_PUSH_CONTEXT \
 *   --es source "HomeAssistant" --es tag "living_room" --es payload "Temp 23C, Lights On"
 */
class LumenIntentBridgeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as LumenApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_PUSH_CONTEXT -> {
                        val source = intent.getStringExtra(EXTRA_SOURCE)?.take(40) ?: "ExternalApp"
                        val tag = intent.getStringExtra(EXTRA_TAG)?.take(32) ?: "context"
                        val body = intent.getStringExtra(EXTRA_PAYLOAD).orEmpty()
                        if (body.isNotBlank()) {
                            val settings = app.preferences.getSettings()
                            val clean = PrivacyScrubber.scrub(body, settings.globalRedactOtp)
                            app.preferences.pushIntentPayload(
                                IntentPayload(
                                    sourceApp = source,
                                    tag = tag,
                                    body = clean,
                                    receivedAtMillis = System.currentTimeMillis()
                                )
                            )
                            val triggerRefresh = intent.getBooleanExtra(EXTRA_REFRESH, true)
                            if (triggerRefresh) {
                                WidgetRefreshWorker.enqueueOneShot(context, force = true)
                            }
                        }
                    }

                    ACTION_REFRESH_ALL -> {
                        WidgetRefreshWorker.enqueueOneShot(context, force = true)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PUSH_CONTEXT = "app.lumen.widgets.ACTION_PUSH_CONTEXT"
        const val ACTION_REFRESH_ALL = "app.lumen.widgets.ACTION_REFRESH_ALL"
        const val EXTRA_SOURCE = "source"
        const val EXTRA_TAG = "tag"
        const val EXTRA_PAYLOAD = "payload"
        const val EXTRA_REFRESH = "refresh"
    }
}
