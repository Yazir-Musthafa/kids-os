package com.kidsos.launcher.ui.lock

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.kidsos.launcher.KidsLauncherApp
import com.kidsos.launcher.R
import com.kidsos.launcher.ui.common.PinPromptDialog
import com.kidsos.launcher.ui.home.HomeActivity

class TimeUpLockActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_time_up_lock)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.timeUpRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, bars.top + v.paddingTop, v.paddingRight, bars.bottom + v.paddingBottom)
            insets
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Non-dismissible by child
            }
        })

        val app = application as KidsLauncherApp
        val st = app.prefsStore.getScreenTimeState()
        findViewById<TextView>(R.id.tvTimeUpDetail).text =
            "Daily limit of ${st.dailyLimitMinutes + st.parentBonusMinutesToday} minutes reached. Only a parent PIN can unlock."

        findViewById<MaterialButton>(R.id.btnParentUnlock).setOnClickListener {
            PinPromptDialog.verifyOrSetup(
                context = this,
                roleLabel = "Parent",
                hasExistingPin = { app.prefsStore.hasParentPin() },
                onSaveNewPin = { pin -> app.prefsStore.setParentPin(pin) },
                onVerifyPin = { pin -> app.prefsStore.verifyParentPin(pin) },
                onSuccess = {
                    app.prefsStore.grantBonusMinutes(15)
                    Toast.makeText(this, "Unlocked (+15 minutes granted)", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, HomeActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    })
                    finish()
                }
            )
        }
    }
}
