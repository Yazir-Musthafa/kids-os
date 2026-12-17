package com.kidsos.launcher.system

import android.app.Activity
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.util.Log
import com.kidsos.launcher.data.preferences.KidsPrefsStore

/**
 * Coordinates OS-level enforcement when running as a privileged platform-signed system app
 * inside Kids OS, and gracefully degrades on stock Android standalone builds.
 */
class SystemEnforcer(
    private val context: Context,
    private val prefsStore: KidsPrefsStore
) {

    private val dpm: DevicePolicyManager? =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

    private val adminComponent = ComponentName(context, KidsDeviceAdminReceiver::class.java)

    fun hasPrivilegedStatusBar(): Boolean =
        context.checkSelfPermission("android.permission.STATUS_BAR") == PackageManager.PERMISSION_GRANTED

    fun isDeviceOwner(): Boolean =
        dpm?.isDeviceOwnerApp(context.packageName) == true

    fun hasUsageStatsAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED ||
            context.checkSelfPermission("android.permission.PACKAGE_USAGE_STATS") == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Auto-provisions Device Owner, USAGE_STATS app-op, and ROLE_HOME when running inside Kids OS
     * with platform signature and priv-app permissions (no manual adb provisioning required).
     */
    fun ensureSystemProvisioning() {
        grantUsageStatsAppOpIfPermitted()
        autoEnrollDeviceOwnerIfPermitted()
    }

    private fun grantUsageStatsAppOpIfPermitted() {
        if (context.checkSelfPermission("android.permission.MANAGE_APP_OPS_MODES") != PackageManager.PERMISSION_GRANTED) {
            return
        }
        try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return
            val setMode = AppOpsManager::class.java.getMethod(
                "setMode",
                String::class.java,
                Int::class.javaPrimitiveType,
                String::class.java,
                Int::class.javaPrimitiveType
            )
            setMode.invoke(
                appOps,
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
                AppOpsManager.MODE_ALLOWED
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Could not set usage stats appop via platform API: ${t.message}")
        }
    }

    private fun autoEnrollDeviceOwnerIfPermitted() {
        val manager = dpm ?: return
        if (manager.isDeviceOwnerApp(context.packageName)) return
        val canManageAdmins =
            context.checkSelfPermission("android.permission.MANAGE_DEVICE_ADMINS") == PackageManager.PERMISSION_GRANTED
        val canManageOwners =
            context.checkSelfPermission("android.permission.MANAGE_PROFILE_AND_DEVICE_OWNERS") == PackageManager.PERMISSION_GRANTED
        if (!canManageAdmins || !canManageOwners) return

        try {
            if (!manager.isAdminActive(adminComponent)) {
                val setActiveAdmin = DevicePolicyManager::class.java.getMethod(
                    "setActiveAdmin",
                    ComponentName::class.java,
                    Boolean::class.javaPrimitiveType
                )
                setActiveAdmin.invoke(manager, adminComponent, true)
            }
            val setDeviceOwner = DevicePolicyManager::class.java.getMethod(
                "setDeviceOwner",
                ComponentName::class.java,
                String::class.java,
                Int::class.javaPrimitiveType
            )
            setDeviceOwner.invoke(manager, adminComponent, "Kids OS", 0)
        } catch (t: Throwable) {
            Log.w(TAG, "Auto device-owner enrollment skipped: ${t.message}")
        }
    }

    fun applyChildPolicies(activity: Activity, approvedPackages: List<String>) {
        val manager = dpm
        val parentUnlockedSettings = prefsStore.isSettingsUnlockedForParent()

        if (manager != null && manager.isDeviceOwnerApp(context.packageName)) {
            try {
                manager.setUninstallBlocked(adminComponent, context.packageName, true)
                manager.setUninstallBlocked(adminComponent, KIDS_SETTINGS_PACKAGE, true)
                manager.addUserRestriction(adminComponent, UserManager.DISALLOW_UNINSTALL_APPS)
                manager.addUserRestriction(adminComponent, UserManager.DISALLOW_APPS_CONTROL)
                manager.addUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
                manager.addUserRestriction(adminComponent, UserManager.DISALLOW_FACTORY_RESET)
                manager.addUserRestriction(adminComponent, UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES)
                manager.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_CREDENTIALS)
                manager.setStatusBarDisabled(adminComponent, !parentUnlockedSettings)
                // Keep com.android.settings unhidden so FallbackHome unlocks User 0 on reboot;
                // KidsSettings + KioskMonitorService block child access to stock Settings.
                manager.setApplicationHidden(adminComponent, SETTINGS_PACKAGE, false)

                val lockTaskAllow = (listOf(context.packageName, KIDS_SETTINGS_PACKAGE) + approvedPackages)
                    .distinct()
                    .toTypedArray()
                manager.setLockTaskPackages(adminComponent, lockTaskAllow)
            } catch (t: Throwable) {
                Log.w(TAG, "DeviceOwner policy apply error: ${t.message}")
            }
        }

        setPlatformStatusBarDisabled(!parentUnlockedSettings)

        if (manager != null && manager.isLockTaskPermitted(context.packageName) && !parentUnlockedSettings) {
            try {
                activity.startLockTask()
            } catch (_: Throwable) {
                // Ignore if already in lock task or activity not resumed
            }
        }
    }

    fun temporarilyUnlockForParent(activity: Activity) {
        prefsStore.unlockSettingsTemporarily()
        try {
            activity.stopLockTask()
        } catch (_: Throwable) {
        }
        val manager = dpm
        if (manager != null && manager.isDeviceOwnerApp(context.packageName)) {
            try {
                manager.setStatusBarDisabled(adminComponent, false)
                manager.setApplicationHidden(adminComponent, SETTINGS_PACKAGE, false)
            } catch (_: Throwable) {
            }
        }
        setPlatformStatusBarDisabled(false)
    }

    fun enforceSettingsHiddenIfExpired() {
        if (prefsStore.isSettingsUnlockedForParent()) return
        val manager = dpm ?: return
        if (manager.isDeviceOwnerApp(context.packageName)) {
            try {
                manager.setStatusBarDisabled(adminComponent, true)
            } catch (_: Throwable) {
            }
        }
        setPlatformStatusBarDisabled(true)
    }

    private fun setPlatformStatusBarDisabled(disabled: Boolean) {
        if (!hasPrivilegedStatusBar()) return
        try {
            @Suppress("WrongConstant")
            val statusBarService = context.getSystemService("statusbar") ?: return
            val flags = if (disabled) {
                DISABLE_EXPAND or DISABLE_NOTIFICATION_ICONS or DISABLE_NOTIFICATION_ALERTS or DISABLE_SYSTEM_INFO or DISABLE_RECENT
            } else {
                0
            }
            val disableMethod = statusBarService.javaClass.getMethod("disable", Int::class.javaPrimitiveType)
            disableMethod.invoke(statusBarService, flags)
        } catch (t: Throwable) {
            Log.w(TAG, "StatusBarManager.disable failed: ${t.message}")
        }
    }

    fun queryForegroundPackage(): String? {
        if (!hasUsageStatsAccess()) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val begin = end - 10_000L
        val events = usm.queryEvents(begin, end) ?: return null
        val event = UsageEvents.Event()
        var lastPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                lastPkg = event.packageName
            }
        }
        return lastPkg
    }

    fun statusSummary(): String {
        val parts = mutableListOf<String>()
        parts += "Device Owner: ${if (isDeviceOwner()) "Active" else "Off (standalone mode)"}"
        parts += "Status Bar Lock: ${if (hasPrivilegedStatusBar()) "Privileged" else "Standard"}"
        parts += "Usage Stats: ${if (hasUsageStatsAccess()) "Granted" else "Needs Grant"}"
        return parts.joinToString(" • ")
    }

    companion object {
        private const val TAG = "KidsSystemEnforcer"
        const val SETTINGS_PACKAGE = "com.android.settings"
        const val KIDS_SETTINGS_PACKAGE = "com.kidsos.settings"

        // StatusBarManager disable bitmasks from AOSP frameworks/base
        private const val DISABLE_EXPAND = 0x00010000
        private const val DISABLE_NOTIFICATION_ICONS = 0x00020000
        private const val DISABLE_NOTIFICATION_ALERTS = 0x00040000
        private const val DISABLE_SYSTEM_INFO = 0x00100000
        private const val DISABLE_RECENT = 0x01000000
    }
}
