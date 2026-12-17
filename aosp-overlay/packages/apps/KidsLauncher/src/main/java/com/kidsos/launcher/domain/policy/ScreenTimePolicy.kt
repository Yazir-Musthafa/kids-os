package com.kidsos.launcher.domain.policy

import com.kidsos.launcher.domain.model.ScreenTimeState

/**
 * Pure domain rules for daily screen-time calculation and rollover.
 */
object ScreenTimePolicy {

    const val DEFAULT_DAILY_LIMIT_MINUTES = 60
    const val MIN_LIMIT_MINUTES = 1
    const val MAX_LIMIT_MINUTES = 720

    fun effectiveLimitSeconds(state: ScreenTimeState): Long {
        val totalMinutes = (state.dailyLimitMinutes + state.parentBonusMinutesToday)
            .coerceAtLeast(0)
        return totalMinutes * 60L
    }

    fun isTimeUp(state: ScreenTimeState): Boolean {
        val limitSeconds = effectiveLimitSeconds(state)
        if (limitSeconds <= 0L) return true
        return state.usedSecondsToday >= limitSeconds
    }

    fun remainingSeconds(state: ScreenTimeState): Long {
        return (effectiveLimitSeconds(state) - state.usedSecondsToday).coerceAtLeast(0L)
    }

    fun rolloverIfNewDay(state: ScreenTimeState, currentDayKey: String): ScreenTimeState {
        if (state.dayKey == currentDayKey) return state
        return state.copy(
            dayKey = currentDayKey,
            usedSecondsToday = 0L,
            parentBonusMinutesToday = 0
        )
    }

    fun addForegroundSeconds(state: ScreenTimeState, deltaSeconds: Long, currentDayKey: String): ScreenTimeState {
        val rolled = rolloverIfNewDay(state, currentDayKey)
        val safeDelta = deltaSeconds.coerceAtLeast(0L)
        return rolled.copy(usedSecondsToday = rolled.usedSecondsToday + safeDelta)
    }
}
