package app.lumen.widgets.data.collectors

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.lumen.widgets.LumenApp
import app.lumen.widgets.data.model.MediaInfo
import app.lumen.widgets.data.model.NotificationRecord
import app.lumen.widgets.data.security.PrivacyScrubber
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LumenNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        scope.launch {
            syncActiveNotifications()
            syncMediaSessions()
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        scope.launch {
            val prefs = (application as LumenApp).preferences
            val settings = prefs.getSettings()
            if (shouldIgnorePackage(sbn.packageName, settings.allowedNotificationPackages, settings.blockedNotificationPackages)) {
                return@launch
            }
            val record = toRecord(sbn, settings.globalRedactOtp) ?: return@launch
            prefs.pushNotification(record)
            syncMediaSessions()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        scope.launch {
            (application as LumenApp).preferences.removeNotification(sbn.key)
            syncMediaSessions()
        }
    }

    private suspend fun syncActiveNotifications() {
        val prefs = (application as LumenApp).preferences
        val settings = prefs.getSettings()
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        val records = active.mapNotNull { sbn ->
            if (shouldIgnorePackage(sbn.packageName, settings.allowedNotificationPackages, settings.blockedNotificationPackages)) {
                null
            } else {
                toRecord(sbn, settings.globalRedactOtp)
            }
        }
        prefs.replaceNotifications(records)
    }

    private suspend fun syncMediaSessions() {
        val media = runCatching {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val component = ComponentName(this, LumenNotificationListener::class.java)
            val controllers = msm.getActiveSessions(component)
            val activeController = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()

            activeController?.let { controller ->
                val meta = controller.metadata
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
                if (title.isBlank()) null
                else {
                    val label = runCatching {
                        packageManager.getApplicationLabel(
                            packageManager.getApplicationInfo(controller.packageName, 0)
                        ).toString()
                    }.getOrDefault(controller.packageName)
                    MediaInfo(
                        appName = label,
                        title = title.take(80),
                        artist = artist.take(60),
                        isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                    )
                }
            }
        }.getOrNull()
        (application as LumenApp).preferences.saveMedia(media)
    }

    private fun toRecord(sbn: StatusBarNotification, redactOtp: Boolean): NotificationRecord? {
        if (sbn.packageName == packageName) return null
        val extras = sbn.notification.extras ?: return null
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val rawText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        if (rawTitle.isBlank() && rawText.isBlank()) return null

        // Hard safety gate: skip obvious OTP/2FA codes when privacy scrubber is active
        if (redactOtp && PrivacyScrubber.isLikelySensitiveOtp(rawTitle, rawText)) {
            return null
        }

        val appLabel = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName.substringAfterLast('.'))

        return NotificationRecord(
            key = sbn.key,
            packageName = sbn.packageName,
            appLabel = appLabel,
            title = PrivacyScrubber.scrub(rawTitle, redactOtp),
            text = PrivacyScrubber.scrub(rawText, redactOtp),
            category = sbn.notification.category ?: "general",
            isOngoing = sbn.isOngoing,
            postedAtMillis = sbn.postTime
        )
    }

    private fun shouldIgnorePackage(
        pkg: String,
        allowlist: Set<String>,
        blocklist: Set<String>
    ): Boolean {
        if (pkg == packageName) return true
        if (allowlist.isNotEmpty()) return pkg !in allowlist
        return pkg in blocklist
    }

    companion object {
        fun isPermissionGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            return flat.contains(context.packageName)
        }
    }
}
