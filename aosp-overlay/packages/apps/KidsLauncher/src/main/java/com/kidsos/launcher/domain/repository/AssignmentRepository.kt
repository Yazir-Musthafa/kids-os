package com.kidsos.launcher.domain.repository

import com.kidsos.launcher.domain.model.Assignment

/**
 * Abstraction for teacher/student assignment workflow.
 * Currently backed by a local mock store; swappable for a school backend.
 */
interface AssignmentRepository {
    fun getAllAssignments(): List<Assignment>
    fun createAssignment(title: String, description: String, subject: String, deadlineMillis: Long): Assignment
    fun markSubmitted(assignmentId: String, studentNote: String): Boolean
    fun acceptAssignment(assignmentId: String, teacherNote: String = "Great work!"): Boolean
    fun requestCorrection(assignmentId: String, feedback: String): Boolean
    fun deleteAssignment(assignmentId: String): Boolean
}
