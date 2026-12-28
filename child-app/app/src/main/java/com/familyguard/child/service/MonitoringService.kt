package com.familyguard.child.service

import android.app.*
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.familyguard.child.FamilyGuardApp
import com.familyguard.child.R
import com.familyguard.child.data.DevicePrefs
import com.familyguard.child.net.*
import com.google.android.gms.location.*
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

/**
 * Foreground service that runs for as long as monitoring is enabled.
 *
 * It intentionally only collects: which apps are installed, how many minutes
 * each app has run today (from Android's own UsageStatsManager, no new
 * capability), and periodic coarse/fine location. It never reads on-screen
 * content, never accesses the camera/microphone, and never mirrors the
 * screen. A persistent notification stays visible the whole time this
 * service is running, by design -- see the class doc on StatusActivity for
 * why that isn't optional.
 */
class MonitoringService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var prefs: DevicePrefs
    private lateinit var api: DeviceApi
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate() {
        super.onCreate()
        prefs = DevicePrefs(this)
        api = ApiClient.create(prefs)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        startForeground(NOTIFICATION_ID, buildNotification())
        startPeriodicWork()
        startLocationUpdates()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun buildNotification(): Notification {
        val builder = NotificationCompat.Builder(this, FamilyGuardApp.MONITORING_CHANNEL_ID)
            .setContentTitle(getString(R.string.monitoring_notification_title))
            .setContentText(getString(R.string.monitoring_notification_text))
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock) // replace with app icon asset
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        return builder.build()
    }

    private fun startPeriodicWork() {
        scope.launch {
            while (isActive) {
                runCatching { syncConfigAndReport() }
                delay(SYNC_INTERVAL_MS)
            }
        }
    }

    private suspend fun syncConfigAndReport() {
        reportInstalledApps()
        reportUsageStats()
        // Pulling config here lets AppBlockAccessibilityService read the
        // latest rules from a shared on-device cache (left to the reader --
        // e.g. DataStore) rather than hitting the network on every window
        // change.
        api.getConfig()
    }

    private suspend fun reportInstalledApps() {
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null } // user-facing apps only
            .map { InstalledAppDto(it.packageName, pm.getApplicationLabel(it).toString()) }
        api.reportInstalledApps(ReportInstalledAppsRequest(apps))
    }

    private suspend fun reportUsageStats() {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
        val startOfDay = cal.timeInMillis
        val now = System.currentTimeMillis()

        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
        val usage = stats
            .filter { it.totalTimeInForeground > 0 }
            .map { UsageDto(it.packageName, (it.totalTimeInForeground / 60000).toInt()) }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        api.reportUsage(ReportUsageRequest(today, usage))
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location: Location = result.lastLocation ?: return
            scope.launch {
                runCatching {
                    api.reportLocation(
                        ReportLocationRequest(location.latitude, location.longitude, location.accuracy)
                    )
                }
            }
        }
    }

    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, LOCATION_INTERVAL_MS)
            .setMinUpdateIntervalMillis(LOCATION_INTERVAL_MS / 2)
            .build()
        runCatching {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, mainLooper)
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val SYNC_INTERVAL_MS = 5 * 60 * 1000L   // 5 minutes
        private const val LOCATION_INTERVAL_MS = 10 * 60 * 1000L // 10 minutes

        fun start(context: Context) {
            val intent = Intent(context, MonitoringService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
