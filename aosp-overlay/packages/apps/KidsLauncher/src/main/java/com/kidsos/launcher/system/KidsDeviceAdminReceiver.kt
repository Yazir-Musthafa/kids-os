package com.kidsos.launcher.system

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class KidsDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
    }
}
