package com.kidsos.launcher.ui.parent

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.kidsos.launcher.KidsLauncherApp
import com.kidsos.launcher.R
import com.kidsos.launcher.domain.model.ApprovedAppConfig
import com.kidsos.launcher.domain.model.AssignmentStatus
import com.kidsos.launcher.domain.model.ContentCategory
import com.kidsos.launcher.domain.policy.OverdueLockPolicy
import com.kidsos.launcher.system.SystemEnforcer
import com.kidsos.launcher.ui.common.AdaptiveIconHelper
import com.kidsos.launcher.ui.common.PinPromptDialog

class ParentPanelActivity : AppCompatActivity() {

    private lateinit var app: KidsLauncherApp

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        app = application as KidsLauncherApp

        PinPromptDialog.verifyOrSetup(
            context = this,
            roleLabel = "Parent",
            hasExistingPin = { app.prefsStore.hasParentPin() },
            onSaveNewPin = { pin -> app.prefsStore.setParentPin(pin) },
            onVerifyPin = { pin -> app.prefsStore.verifyParentPin(pin) },
            onSuccess = { initParentUi() },
            onCancelled = { finish() }
        )
    }

    private fun initParentUi() {
        setContentView(R.layout.activity_parent_panel)
        val root = findViewById<android.view.View>(R.id.parentRoot)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        findViewById<MaterialToolbar>(R.id.toolbarParent).setNavigationOnClickListener { finish() }

        val prefs = app.prefsStore
        val tvUsageSummary = findViewById<TextView>(R.id.tvUsageSummary)
        val etLimitMinutes = findViewById<TextInputEditText>(R.id.etLimitMinutes)
        val btnSaveLimit = findViewById<MaterialButton>(R.id.btnSaveLimit)
        val btnResetUsage = findViewById<MaterialButton>(R.id.btnResetTodayUsage)

        fun refreshUsageUi() {
            val st = prefs.getScreenTimeState()
            val usedMin = st.usedSecondsToday / 60
            tvUsageSummary.text =
                "Used today: ${usedMin}m (${st.usedSecondsToday}s) • Limit: ${st.dailyLimitMinutes}m (+${st.parentBonusMinutesToday}m bonus)"
            etLimitMinutes.setText(st.dailyLimitMinutes.toString())
        }
        refreshUsageUi()

        btnSaveLimit.setOnClickListener {
            val mins = etLimitMinutes.text?.toString()?.toIntOrNull()
            if (mins == null || mins < 1) {
                Toast.makeText(this, "Enter a valid number of minutes (>= 1)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.setDailyLimitMinutes(mins)
            refreshUsageUi()
            Toast.makeText(this, "Daily limit updated to ${mins}m", Toast.LENGTH_SHORT).show()
        }

        btnResetUsage.setOnClickListener {
            prefs.resetTodayUsage()
            refreshUsageUi()
            Toast.makeText(this, "Today's screen-time usage reset", Toast.LENGTH_SHORT).show()
        }

        val swVideos = findViewById<MaterialSwitch>(R.id.swVideos)
        val swGames = findViewById<MaterialSwitch>(R.id.swGames)
        val swLibrary = findViewById<MaterialSwitch>(R.id.swLibrary)

        swVideos.isChecked = prefs.isCategoryEnabled(ContentCategory.VIDEOS)
        swGames.isChecked = prefs.isCategoryEnabled(ContentCategory.GAMES)
        swLibrary.isChecked = prefs.isCategoryEnabled(ContentCategory.LIBRARY)

        swVideos.setOnCheckedChangeListener { _, checked ->
            prefs.setCategoryEnabled(ContentCategory.VIDEOS, checked)
        }
        swGames.setOnCheckedChangeListener { _, checked ->
            prefs.setCategoryEnabled(ContentCategory.GAMES, checked)
        }
        swLibrary.setOnCheckedChangeListener { _, checked ->
            prefs.setCategoryEnabled(ContentCategory.LIBRARY, checked)
        }

        val assignments = app.assignmentRepository.getAllAssignments()
        val overdueCount = OverdueLockPolicy.overdueUnacceptedAssignments(assignments, System.currentTimeMillis()).size
        val acceptedCount = assignments.count { it.status == AssignmentStatus.ACCEPTED }
        val submittedCount = assignments.count { it.status == AssignmentStatus.SUBMITTED }
        findViewById<TextView>(R.id.tvAssignmentOverview).text =
            "Tasks: ${assignments.size} • Accepted: $acceptedCount • Submitted: $submittedCount • Overdue lock: $overdueCount"

        findViewById<TextView>(R.id.tvPrivilegeOverview).text = app.systemEnforcer.statusSummary()

        findViewById<MaterialButton>(R.id.btnOpenSettings).setOnClickListener {
            app.systemEnforcer.temporarilyUnlockForParent(this)
            Toast.makeText(this, "Settings unlocked for 5 minutes", Toast.LENGTH_SHORT).show()
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, "Unable to launch Settings", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<MaterialButton>(R.id.btnChangePin).setOnClickListener {
            PinPromptDialog.showSetupDialog(
                context = this,
                roleLabel = "Parent",
                onSaveNewPin = { pin -> prefs.setParentPin(pin) },
                onSuccess = {
                    Toast.makeText(this, "Parent PIN updated", Toast.LENGTH_SHORT).show()
                }
            )
        }

        populateApprovedAppsList()
    }

    private fun populateApprovedAppsList() {
        val container = findViewById<LinearLayout>(R.id.containerApprovedApps)
        container.removeAllViews()

        val pm = packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == packageName || pkg == SystemEnforcer.SETTINGS_PACKAGE) return@mapNotNull null
                pkg to (ri.loadLabel(pm)?.toString() ?: pkg)
            }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }

        val existingMap = app.prefsStore.getApprovedApps().associateBy { it.packageName }
        val inflater = LayoutInflater.from(this)

        for ((pkg, label) in installed) {
            val row = inflater.inflate(R.layout.item_parent_app, container, false)
            val ivIcon = row.findViewById<ImageView>(R.id.ivAppIcon)
            val tvName = row.findViewById<TextView>(R.id.tvAppName)
            val tvPkg = row.findViewById<TextView>(R.id.tvPackageName)
            val cbApproved = row.findViewById<MaterialCheckBox>(R.id.cbApproved)
            val cbLockable = row.findViewById<MaterialCheckBox>(R.id.cbLockable)

            val rawIcon = try { pm.getApplicationIcon(pkg) } catch (_: Exception) { null }
            ivIcon.setImageDrawable(AdaptiveIconHelper.createUniformAppIcon(this, rawIcon, useThemedIcon = false, sizeDp = 40, packageName = pkg))

            val cfg = existingMap[pkg] ?: ApprovedAppConfig(pkg, label, approved = false, lockableOnOverdue = true)
            tvName.text = label
            tvPkg.text = pkg
            cbApproved.isChecked = cfg.approved
            cbLockable.isChecked = cfg.lockableOnOverdue

            val saveHandler = {
                app.prefsStore.upsertApprovedApp(
                    ApprovedAppConfig(
                        packageName = pkg,
                        displayName = label,
                        approved = cbApproved.isChecked,
                        lockableOnOverdue = cbLockable.isChecked
                    )
                )
            }
            cbApproved.setOnCheckedChangeListener { _, _ -> saveHandler() }
            cbLockable.setOnCheckedChangeListener { _, _ -> saveHandler() }

            container.addView(row)
        }
    }
}
