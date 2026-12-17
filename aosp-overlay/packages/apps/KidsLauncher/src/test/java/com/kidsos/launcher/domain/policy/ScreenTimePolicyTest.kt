package com.kidsos.launcher.domain.policy

import com.kidsos.launcher.domain.model.ScreenTimeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTimePolicyTest {

    @Test
    fun underLimit_isNotTimeUp_andComputesRemainingSeconds() {
        val state = ScreenTimeState(
            dayKey = "2026-12-03",
            dailyLimitMinutes = 30,
            usedSecondsToday = 600L
        )
        assertFalse(ScreenTimePolicy.isTimeUp(state))
        assertEquals(1200L, ScreenTimePolicy.remainingSeconds(state))
    }

    @Test
    fun exactOrExceededLimit_triggersTimeUp() {
        val exact = ScreenTimeState("2026-12-03", dailyLimitMinutes = 10, usedSecondsToday = 600L)
        val over = ScreenTimeState("2026-12-03", dailyLimitMinutes = 10, usedSecondsToday = 720L)

        assertTrue(ScreenTimePolicy.isTimeUp(exact))
        assertTrue(ScreenTimePolicy.isTimeUp(over))
        assertEquals(0L, ScreenTimePolicy.remainingSeconds(over))
    }

    @Test
    fun parentBonusMinutes_unlocksAfterLimitReached() {
        val locked = ScreenTimeState("2026-12-03", dailyLimitMinutes = 10, usedSecondsToday = 600L)
        assertTrue(ScreenTimePolicy.isTimeUp(locked))

        val extended = locked.copy(parentBonusMinutesToday = 15)
        assertFalse(ScreenTimePolicy.isTimeUp(extended))
        assertEquals(900L, ScreenTimePolicy.remainingSeconds(extended))
    }

    @Test
    fun rolloverIfNewDay_resetsUsageAndBonus() {
        val yesterday = ScreenTimeState(
            dayKey = "2026-12-02",
            dailyLimitMinutes = 45,
            usedSecondsToday = 2700L,
            parentBonusMinutesToday = 15
        )
        val today = ScreenTimePolicy.addForegroundSeconds(yesterday, 5L, "2026-12-03")

        assertEquals("2026-12-03", today.dayKey)
        assertEquals(5L, today.usedSecondsToday)
        assertEquals(0, today.parentBonusMinutesToday)
        assertEquals(45, today.dailyLimitMinutes)
        assertFalse(ScreenTimePolicy.isTimeUp(today))
    }
}
