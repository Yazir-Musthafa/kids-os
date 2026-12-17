package com.kidsos.launcher.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.kidsos.launcher.data.security.PinHasher
import com.kidsos.launcher.domain.model.ApprovedAppConfig
import com.kidsos.launcher.domain.model.ContentCategory
import com.kidsos.launcher.domain.model.ScreenTimeState
import com.kidsos.launcher.domain.policy.ScreenTimePolicy
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class KidsPrefsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("kidsos_prefs", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(KEY_APPROVED_APPS)) {
            val defaults = listOf(
                ApprovedAppConfig("com.kidsos.settings", "Kids Settings", approved = true, lockableOnOverdue = false),
                ApprovedAppConfig("com.kidsos.kidveo", "KidVeo", approved = true, lockableOnOverdue = false),
                ApprovedAppConfig("com.android.camera2", "Camera", approved = true, lockableOnOverdue = true),
                ApprovedAppConfig("com.android.camera", "Camera", approved = true, lockableOnOverdue = true),
                ApprovedAppConfig("com.android.calculator2", "Calculator", approved = true, lockableOnOverdue = true),
                ApprovedAppConfig("com.google.android.calculator", "Calculator", approved = true, lockableOnOverdue = true)
            )
            saveApprovedApps(defaults)
        } else {
            val list = getApprovedApps()
            if (list.none { it.packageName == "com.kidsos.settings" }) {
                upsertApprovedApp(
                    ApprovedAppConfig("com.kidsos.settings", "Kids Settings", approved = true, lockableOnOverdue = false)
                )
            }
            if (list.none { it.packageName == "com.kidsos.kidveo" }) {
                upsertApprovedApp(
                    ApprovedAppConfig("com.kidsos.kidveo", "KidVeo", approved = true, lockableOnOverdue = false)
                )
            }
        }
    }

    // --- Parent PIN ---
    fun hasParentPin(): Boolean = !prefs.getString(KEY_PARENT_PIN_HASH, null).isNullOrBlank()

    fun setParentPin(pin: String) {
        require(PinHasher.isValidPinFormat(pin)) { "PIN must be 4-12 digits" }
        prefs.edit().putString(KEY_PARENT_PIN_HASH, PinHasher.hashPin(pin)).apply()
    }

    fun verifyParentPin(pin: String): Boolean {
        return PinHasher.verifyPin(pin, prefs.getString(KEY_PARENT_PIN_HASH, null))
    }

    // --- Teacher PIN ---
    fun hasTeacherPin(): Boolean = !prefs.getString(KEY_TEACHER_PIN_HASH, null).isNullOrBlank()

    fun setTeacherPin(pin: String) {
        require(PinHasher.isValidPinFormat(pin)) { "PIN must be 4-12 digits" }
        prefs.edit().putString(KEY_TEACHER_PIN_HASH, PinHasher.hashPin(pin)).apply()
    }

    fun verifyTeacherPin(pin: String): Boolean {
        return PinHasher.verifyPin(pin, prefs.getString(KEY_TEACHER_PIN_HASH, null))
    }

    // --- Curated Category Toggles ---
    fun isCategoryEnabled(category: ContentCategory): Boolean {
        return when (category) {
            ContentCategory.TASKS -> true // My Tasks is always available
            ContentCategory.VIDEOS -> prefs.getBoolean(KEY_CAT_VIDEOS, true)
            ContentCategory.GAMES -> prefs.getBoolean(KEY_CAT_GAMES, true)
            ContentCategory.LIBRARY -> prefs.getBoolean(KEY_CAT_LIBRARY, true)
        }
    }

    fun setCategoryEnabled(category: ContentCategory, enabled: Boolean) {
        val key = when (category) {
            ContentCategory.VIDEOS -> KEY_CAT_VIDEOS
            ContentCategory.GAMES -> KEY_CAT_GAMES
            ContentCategory.LIBRARY -> KEY_CAT_LIBRARY
            ContentCategory.TASKS -> return
        }
        prefs.edit().putBoolean(key, enabled).apply()
    }

    // --- Screen Time ---
    fun currentDayKey(nowMillis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
    }

    fun getScreenTimeState(nowMillis: Long = System.currentTimeMillis()): ScreenTimeState {
        val today = currentDayKey(nowMillis)
        val raw = ScreenTimeState(
            dayKey = prefs.getString(KEY_USAGE_DAY, today) ?: today,
            dailyLimitMinutes = prefs.getInt(KEY_DAILY_LIMIT_MIN, ScreenTimePolicy.DEFAULT_DAILY_LIMIT_MINUTES),
            usedSecondsToday = prefs.getLong(KEY_USED_SECONDS, 0L),
            parentBonusMinutesToday = prefs.getInt(KEY_BONUS_MINUTES, 0)
        )
        val rolled = ScreenTimePolicy.rolloverIfNewDay(raw, today)
        if (rolled != raw) {
            saveScreenTimeState(rolled)
        }
        return rolled
    }

    fun setDailyLimitMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(ScreenTimePolicy.MIN_LIMIT_MINUTES, ScreenTimePolicy.MAX_LIMIT_MINUTES)
        prefs.edit().putInt(KEY_DAILY_LIMIT_MIN, clamped).apply()
    }

    fun addForegroundSeconds(deltaSeconds: Long, nowMillis: Long = System.currentTimeMillis()): ScreenTimeState {
        val current = getScreenTimeState(nowMillis)
        val updated = ScreenTimePolicy.addForegroundSeconds(current, deltaSeconds, currentDayKey(nowMillis))
        saveScreenTimeState(updated)
        return updated
    }

    fun grantBonusMinutes(extraMinutes: Int) {
        val current = getScreenTimeState()
        val updated = current.copy(parentBonusMinutesToday = current.parentBonusMinutesToday + extraMinutes.coerceAtLeast(1))
        saveScreenTimeState(updated)
    }

    fun resetTodayUsage() {
        val current = getScreenTimeState()
        saveScreenTimeState(current.copy(usedSecondsToday = 0L, parentBonusMinutesToday = 0))
    }

    private fun saveScreenTimeState(state: ScreenTimeState) {
        prefs.edit()
            .putString(KEY_USAGE_DAY, state.dayKey)
            .putInt(KEY_DAILY_LIMIT_MIN, state.dailyLimitMinutes)
            .putLong(KEY_USED_SECONDS, state.usedSecondsToday)
            .putInt(KEY_BONUS_MINUTES, state.parentBonusMinutesToday)
            .apply()
    }

    // --- Approved Apps ---
    fun getApprovedApps(): List<ApprovedAppConfig> {
        val json = prefs.getString(KEY_APPROVED_APPS, "[]") ?: "[]"
        val arr = JSONArray(json)
        val result = mutableListOf<ApprovedAppConfig>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                ApprovedAppConfig(
                    packageName = obj.getString("packageName"),
                    displayName = obj.optString("displayName", obj.getString("packageName")),
                    approved = obj.optBoolean("approved", true),
                    lockableOnOverdue = obj.optBoolean("lockableOnOverdue", true)
                )
            )
        }
        return result
    }

    fun upsertApprovedApp(config: ApprovedAppConfig) {
        val list = getApprovedApps().toMutableList()
        val idx = list.indexOfFirst { it.packageName == config.packageName }
        if (idx >= 0) {
            list[idx] = config
        } else {
            list.add(config)
        }
        saveApprovedApps(list)
    }

    private fun saveApprovedApps(list: List<ApprovedAppConfig>) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(
                JSONObject().apply {
                    put("packageName", item.packageName)
                    put("displayName", item.displayName)
                    put("approved", item.approved)
                    put("lockableOnOverdue", item.lockableOnOverdue)
                }
            )
        }
        prefs.edit().putString(KEY_APPROVED_APPS, arr.toString()).apply()
    }

    // --- Temporary Parent Maintenance Unlock (for Settings) ---
    fun unlockSettingsTemporarily(durationMillis: Long = 5 * 60_000L) {
        prefs.edit().putLong(KEY_PARENT_SETTINGS_UNLOCK_UNTIL, System.currentTimeMillis() + durationMillis).apply()
    }

    fun lockSettingsImmediately() {
        prefs.edit().remove(KEY_PARENT_SETTINGS_UNLOCK_UNTIL).apply()
    }

    fun isSettingsUnlockedForParent(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return prefs.getLong(KEY_PARENT_SETTINGS_UNLOCK_UNTIL, 0L) > nowMillis
    }

    companion object {
        private const val KEY_PARENT_PIN_HASH = "parent_pin_hash"
        private const val KEY_TEACHER_PIN_HASH = "teacher_pin_hash"
        private const val KEY_CAT_VIDEOS = "cat_videos_enabled"
        private const val KEY_CAT_GAMES = "cat_games_enabled"
        private const val KEY_CAT_LIBRARY = "cat_library_enabled"
        private const val KEY_USAGE_DAY = "usage_day"
        private const val KEY_DAILY_LIMIT_MIN = "daily_limit_minutes"
        private const val KEY_USED_SECONDS = "used_seconds_today"
        private const val KEY_BONUS_MINUTES = "bonus_minutes_today"
        private const val KEY_APPROVED_APPS = "approved_apps_json"
        private const val KEY_PARENT_SETTINGS_UNLOCK_UNTIL = "parent_settings_unlock_until"
    }
}
