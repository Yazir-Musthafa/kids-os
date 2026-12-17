package com.kidsos.launcher

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.kidsos.launcher.data.preferences.KidsPrefsStore
import com.kidsos.launcher.data.repository.LocalAssignmentRepository
import com.kidsos.launcher.domain.policy.OverdueLockPolicy
import com.kidsos.launcher.domain.policy.ScreenTimePolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KidsLauncherInstrumentationTest {

    private lateinit var device: UiDevice
    private lateinit var context: Context

    @Before
    fun setup() {
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        context = ApplicationProvider.getApplicationContext()
        if (!device.isScreenOn) {
            device.wakeUp()
        }
        val homeIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(homeIntent)
        device.pressHome()
        device.wait(Until.hasObject(By.pkg("com.kidsos.launcher").depth(0)), 8_000)
    }

    @Test
    fun homeScreen_displaysFourLearningTiles_andHidesSettings() {
        assertNotNull(device.wait(Until.findObject(By.text("Videos")), 3_000))
        assertNotNull(device.findObject(By.text("Games")))
        assertNotNull(device.findObject(By.text("Library")))
        assertNotNull(device.findObject(By.text("My Tasks")))
        assertNull("Settings must not be visible on child home screen", device.findObject(By.text("Settings")))
    }

    @Test
    fun parentPin_whitelist_timeLimit_andOverdueLock_endToEnd() {
        val prefs = KidsPrefsStore(context)
        val repo = LocalAssignmentRepository(context)

        // 1. Parent PIN setup & verification
        prefs.setParentPin("2468")
        assertTrue(prefs.verifyParentPin("2468"))
        assertFalse(prefs.verifyParentPin("1111"))

        // 2. Time-limit lock triggers when daily usage hits limit
        prefs.resetTodayUsage()
        prefs.setDailyLimitMinutes(1)
        val updated = prefs.addForegroundSeconds(60L)
        assertTrue(ScreenTimePolicy.isTimeUp(updated))

        // Reset usage after check so device remains usable
        prefs.resetTodayUsage()
        prefs.setDailyLimitMinutes(60)

        // 3. Overdue assignment locks lockable approved apps until Teacher accepts
        val created = repo.createAssignment(
            title = "Overdue Instrumentation Task",
            description = "Verify auto-lock",
            subject = "Math",
            deadlineMillis = System.currentTimeMillis() - 60_000L
        )
        val camConfig = prefs.getApprovedApps().first { it.packageName == "com.android.camera2" }
        assertTrue(OverdueLockPolicy.isAppLocked(camConfig, repo.getAllAssignments(), System.currentTimeMillis()))

        repo.markSubmitted(created.id, "Done")
        assertTrue(OverdueLockPolicy.isAppLocked(camConfig, repo.getAllAssignments(), System.currentTimeMillis()))

        repo.acceptAssignment(created.id, "Accepted")
        assertFalse(OverdueLockPolicy.isAppLocked(camConfig, repo.getAllAssignments(), System.currentTimeMillis()))
        repo.deleteAssignment(created.id)
    }

    @Test
    fun homeIntent_resolvesToKidsLauncher() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(intent, 0)
        assertNotNull(resolved)
        assertTrue(resolved?.activityInfo?.packageName == "com.kidsos.launcher")
    }
}
