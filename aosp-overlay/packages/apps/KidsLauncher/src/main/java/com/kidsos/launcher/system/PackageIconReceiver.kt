package com.kidsos.launcher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kidsos.launcher.ui.common.KidsIconThemer

/**
 * Automatically invalidates & re-themes app icons whenever apps are installed, updated,
 * removed, or when scripts/retheme_icons.sh broadcasts RETHEME_ICONS.
 */
class PackageIconReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            KidsIconThemer.ACTION_RETHEME_ICONS -> {
                KidsIconThemer.clearCache(context)
            }
            Intent.ACTION_PACKAGE_ADDED,
            Intent.ACTION_PACKAGE_REPLACED,
            Intent.ACTION_PACKAGE_REMOVED -> {
                val pkg = intent.data?.schemeSpecificPart
                if (!pkg.isNullOrBlank()) {
                    KidsIconThemer.invalidatePackage(context, pkg)
                    if (intent.action != Intent.ACTION_PACKAGE_REMOVED) {
                        KidsIconThemer.getThemedAppIcon(context, pkg)
                    }
                }
            }
        }
    }
}
