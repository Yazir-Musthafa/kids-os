package com.kidsos.launcher.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.kidsos.launcher.KidsLauncherApp
import com.kidsos.launcher.R
import com.kidsos.launcher.domain.policy.OverdueLockPolicy
import com.kidsos.launcher.domain.policy.ScreenTimePolicy
import com.kidsos.launcher.ui.home.HomeActivity
import com.kidsos.launcher.ui.lock.TimeUpLockActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class KioskMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()
        startMonitoringLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundCompat() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Kids OS Safety Guard",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notification = builder
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Kids OS safety & screen-time guard active")
            .setSmallIcon(R.drawable.ic_lock)
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun startMonitoringLoop() {
        val app = application as KidsLauncherApp
        val prefs = app.prefsStore
        val repo = app.assignmentRepository
        val enforcer = app.systemEnforcer
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager

        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive) {
                delay(TICK_SECONDS * 1000L)
                enforcer.enforceSettingsHiddenIfExpired()

                if (!power.isInteractive) continue

                val state = prefs.addForegroundSeconds(TICK_SECONDS)
                if (ScreenTimePolicy.isTimeUp(state) && !prefs.isSettingsUnlockedForParent()) {
                    val lockIntent = Intent(this@KioskMonitorService, TimeUpLockActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    startActivity(lockIntent)
                    continue
                }

                val fgPkg = enforcer.queryForegroundPackage() ?: continue
                if (fgPkg == packageName || fgPkg == SystemEnforcer.KIDS_SETTINGS_PACKAGE || fgPkg == "com.android.systemui") continue

                if (fgPkg == SystemEnforcer.SETTINGS_PACKAGE && !prefs.isSettingsUnlockedForParent()) {
                    bringKidsHomeToFront()
                    continue
                }

                val appConfig = prefs.getApprovedApps().firstOrNull { it.packageName == fgPkg }
                val locked = OverdueLockPolicy.isAppLocked(
                    appConfig = appConfig,
                    assignments = repo.getAllAssignments(),
                    nowMillis = System.currentTimeMillis()
                )
                if (locked && !prefs.isSettingsUnlockedForParent()) {
                    bringKidsHomeToFront()
                }
            }
        }
    }

    private fun bringKidsHomeToFront() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    companion object {
        private const val CHANNEL_ID = "kidsos_guard"
        private const val NOTIFICATION_ID = 1001
        private const val TICK_SECONDS = 2L

        fun start(context: Context) {
            val intent = Intent(context, KioskMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
