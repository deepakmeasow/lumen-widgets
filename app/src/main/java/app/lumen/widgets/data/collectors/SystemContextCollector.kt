package app.lumen.widgets.data.collectors

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import app.lumen.widgets.data.model.SystemTelemetry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SystemContextCollector(private val context: Context) {

    fun collect(): SystemTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.takeIf { it > 0 } ?: 100
        val batteryPercent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargeSource = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> if (isCharging) "Charging" else "Battery"
        }
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val batteryTempC = tempTenths / 10f

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batterySaverOn = powerManager.isPowerSaveMode

        val connManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = connManager.activeNetwork
        val caps = activeNetwork?.let { connManager.getNetworkCapabilities(it) }
        val networkType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Connected"
        }
        val isMetered = connManager.isActiveNetworkMetered

        val btEnabled = runCatching {
            val bt = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            bt.adapter?.isEnabled == true
        }.getOrDefault(false)

        val airplaneModeOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)

        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val dndMode = when (notifManager.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_ALL -> "Off"
            NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "Priority"
            NotificationManager.INTERRUPTION_FILTER_ALARMS -> "Alarms Only"
            NotificationManager.INTERRUPTION_FILTER_NONE -> "Total Silence"
            else -> "Unknown"
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val ringerMode = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> "Normal"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            else -> "Normal"
        }
        val maxMedia = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curMedia = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val mediaVolumePercent = ((curMedia * 100f) / maxMedia).toInt().coerceIn(0, 100)

        val brightnessPercent = runCatching {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            ((raw * 100f) / 255f).toInt().coerceIn(0, 100)
        }.getOrDefault(50)

        val isDarkTheme = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextAlarmMillis = alarmManager.nextAlarmClock?.triggerTime
        val nextAlarmFormatted = nextAlarmMillis?.let {
            SimpleDateFormat("EEE HH:mm", Locale.getDefault()).format(Date(it))
        }

        val statFs = StatFs(Environment.getDataDirectory().path)
        val freeStorageGb = statFs.availableBytes / (1024f * 1024f * 1024f)
        val totalStorageGb = statFs.totalBytes / (1024f * 1024f * 1024f)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val freeRamMb = memInfo.availMem / (1024L * 1024L)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)

        val uptimeHours = SystemClock.elapsedRealtime() / (1000f * 60f * 60f)

        val now = Date()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val dayPart = when (hour) {
            in 5..11 -> "Morning"
            in 12..16 -> "Afternoon"
            in 17..20 -> "Evening"
            else -> "Night"
        }

        return SystemTelemetry(
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            chargeSource = chargeSource,
            batteryTempC = (batteryTempC * 10).toInt() / 10f,
            batterySaverOn = batterySaverOn,
            networkType = networkType,
            isMetered = isMetered,
            bluetoothEnabled = btEnabled,
            airplaneModeOn = airplaneModeOn,
            dndMode = dndMode,
            ringerMode = ringerMode,
            mediaVolumePercent = mediaVolumePercent,
            brightnessPercent = brightnessPercent,
            isDarkTheme = isDarkTheme,
            nextAlarmFormatted = nextAlarmFormatted,
            freeStorageGb = (freeStorageGb * 10).toInt() / 10f,
            totalStorageGb = (totalStorageGb * 10).toInt() / 10f,
            freeRamMb = freeRamMb,
            totalRamMb = totalRamMb,
            uptimeHours = (uptimeHours * 10).toInt() / 10f,
            localTimeFormatted = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now),
            dateFormatted = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now),
            dayPart = dayPart
        )
    }
}
