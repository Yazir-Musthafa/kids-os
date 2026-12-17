package com.kidsos.launcher.domain.policy

import com.kidsos.launcher.domain.model.ApprovedAppConfig
import com.kidsos.launcher.domain.model.Assignment
import com.kidsos.launcher.domain.model.AssignmentStatus

/**
 * Enforces academic accountability:
 * - Overdue & unaccepted assignments lock apps marked lockableOnOverdue.
 * - The four built-in learning tiles (Videos, Games, Library, My Tasks) always stay available.
 * - Access returns automatically once all overdue assignments are ACCEPTED by the teacher.
 */
object OverdueLockPolicy {

    fun overdueUnacceptedAssignments(
        assignments: List<Assignment>,
        nowMillis: Long
    ): List<Assignment> {
        return assignments.filter { it.deadlineMillis < nowMillis && it.status != AssignmentStatus.ACCEPTED }
    }

    fun hasActiveOverdueLock(assignments: List<Assignment>, nowMillis: Long): Boolean {
        return overdueUnacceptedAssignments(assignments, nowMillis).isNotEmpty()
    }

    fun isAppLocked(
        appConfig: ApprovedAppConfig?,
        assignments: List<Assignment>,
        nowMillis: Long
    ): Boolean {
        if (appConfig == null || !appConfig.approved) return true
        if (!appConfig.lockableOnOverdue) return false
        return hasActiveOverdueLock(assignments, nowMillis)
    }

    fun areBuiltInLearningTilesAvailable(): Boolean = true
}
