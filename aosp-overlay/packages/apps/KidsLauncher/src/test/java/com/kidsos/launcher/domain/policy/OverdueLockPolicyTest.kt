package com.kidsos.launcher.domain.policy

import com.kidsos.launcher.domain.model.ApprovedAppConfig
import com.kidsos.launcher.domain.model.Assignment
import com.kidsos.launcher.domain.model.AssignmentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverdueLockPolicyTest {

    private val now = 1_700_000_000_000L
    private val lockableApp = ApprovedAppConfig("com.android.camera2", "Camera", approved = true, lockableOnOverdue = true)
    private val nonLockableApp = ApprovedAppConfig("com.android.calculator2", "Calculator", approved = true, lockableOnOverdue = false)

    @Test
    fun upcomingAssignment_doesNotLockApprovedApps() {
        val tasks = listOf(
            Assignment("1", "Math", "Practice", "Math", deadlineMillis = now + 3_600_000L, status = AssignmentStatus.PENDING)
        )
        assertFalse(OverdueLockPolicy.hasActiveOverdueLock(tasks, now))
        assertFalse(OverdueLockPolicy.isAppLocked(lockableApp, tasks, now))
        assertFalse(OverdueLockPolicy.isAppLocked(nonLockableApp, tasks, now))
    }

    @Test
    fun overduePendingSubmittedOrCorrection_locksOnlyLockableApps() {
        val statusesThatLock = listOf(
            AssignmentStatus.PENDING,
            AssignmentStatus.SUBMITTED,
            AssignmentStatus.CORRECTION_REQUESTED
        )
        for (status in statusesThatLock) {
            val tasks = listOf(
                Assignment("1", "Science", "Report", "Science", deadlineMillis = now - 60_000L, status = status)
            )
            assertTrue("Expected overdue lock for $status", OverdueLockPolicy.hasActiveOverdueLock(tasks, now))
            assertTrue(OverdueLockPolicy.isAppLocked(lockableApp, tasks, now))
            assertFalse(OverdueLockPolicy.isAppLocked(nonLockableApp, tasks, now))
            assertTrue(OverdueLockPolicy.areBuiltInLearningTilesAvailable())
        }
    }

    @Test
    fun acceptedOverdueAssignment_restoresAccessImmediately() {
        val tasks = listOf(
            Assignment("1", "History", "Essay", "History", deadlineMillis = now - 60_000L, status = AssignmentStatus.ACCEPTED)
        )
        assertEquals(0, OverdueLockPolicy.overdueUnacceptedAssignments(tasks, now).size)
        assertFalse(OverdueLockPolicy.hasActiveOverdueLock(tasks, now))
        assertFalse(OverdueLockPolicy.isAppLocked(lockableApp, tasks, now))
    }

    @Test
    fun unapprovedApp_isAlwaysBlocked() {
        val hidden = ApprovedAppConfig("com.example.blocked", "Blocked", approved = false, lockableOnOverdue = false)
        assertTrue(OverdueLockPolicy.isAppLocked(hidden, emptyList(), now))
        assertTrue(OverdueLockPolicy.isAppLocked(null, emptyList(), now))
    }
}
