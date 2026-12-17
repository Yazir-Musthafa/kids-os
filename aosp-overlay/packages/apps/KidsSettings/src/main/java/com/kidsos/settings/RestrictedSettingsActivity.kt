package com.kidsos.settings

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Blocks restricted android.settings.* intents (launcher chooser, developer options,
 * app uninstall, accounts, factory reset) from child access and routes to PIN-protected Parent Zone.
 */
class RestrictedSettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "Restricted in child mode — Parent PIN required", Toast.LENGTH_SHORT).show()
        try {
            startActivity(
                Intent().setComponent(
                    ComponentName("com.kidsos.launcher", "com.kidsos.launcher.ui.parent.ParentPanelActivity")
                )
            )
        } catch (_: Exception) {
            startActivity(Intent(this, KidsSettingsActivity::class.java))
        }
        finish()
    }
}
