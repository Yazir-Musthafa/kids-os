package com.kidsos.launcher.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.kidsos.launcher.domain.model.Assignment
import com.kidsos.launcher.domain.model.AssignmentStatus
import com.kidsos.launcher.domain.repository.AssignmentRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LocalAssignmentRepository(private val context: Context) : AssignmentRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("kidsos_assignments", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(KEY_ASSIGNMENTS_JSON)) {
            seedFromAssets()
        }
    }

    override fun getAllAssignments(): List<Assignment> {
        val raw = prefs.getString(KEY_ASSIGNMENTS_JSON, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val result = mutableListOf<Assignment>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            result.add(
                Assignment(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    description = o.optString("description", ""),
                    subject = o.optString("subject", "General"),
                    deadlineMillis = o.getLong("deadlineMillis"),
                    status = AssignmentStatus.valueOf(o.optString("status", AssignmentStatus.PENDING.name)),
                    studentNote = o.optString("studentNote", ""),
                    teacherFeedback = o.optString("teacherFeedback", "")
                )
            )
        }
        return result.sortedBy { it.deadlineMillis }
    }

    override fun createAssignment(
        title: String,
        description: String,
        subject: String,
        deadlineMillis: Long
    ): Assignment {
        val item = Assignment(
            id = "task_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            description = description.trim(),
            subject = subject.trim().ifEmpty { "General" },
            deadlineMillis = deadlineMillis,
            status = AssignmentStatus.PENDING
        )
        val list = getAllAssignments().toMutableList()
        list.add(item)
        saveAll(list)
        return item
    }

    override fun markSubmitted(assignmentId: String, studentNote: String): Boolean {
        return updateItem(assignmentId) {
            it.copy(status = AssignmentStatus.SUBMITTED, studentNote = studentNote.trim())
        }
    }

    override fun acceptAssignment(assignmentId: String, teacherNote: String): Boolean {
        return updateItem(assignmentId) {
            it.copy(status = AssignmentStatus.ACCEPTED, teacherFeedback = teacherNote.trim())
        }
    }

    override fun requestCorrection(assignmentId: String, feedback: String): Boolean {
        return updateItem(assignmentId) {
            it.copy(
                status = AssignmentStatus.CORRECTION_REQUESTED,
                teacherFeedback = feedback.trim().ifEmpty { "Please review and resubmit." }
            )
        }
    }

    override fun deleteAssignment(assignmentId: String): Boolean {
        val current = getAllAssignments()
        val next = current.filterNot { it.id == assignmentId }
        if (next.size == current.size) return false
        saveAll(next)
        return true
    }

    private fun updateItem(id: String, transform: (Assignment) -> Assignment): Boolean {
        val list = getAllAssignments().toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return false
        list[idx] = transform(list[idx])
        saveAll(list)
        return true
    }

    private fun saveAll(items: List<Assignment>) {
        val arr = JSONArray()
        for (a in items) {
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("description", a.description)
                    put("subject", a.subject)
                    put("deadlineMillis", a.deadlineMillis)
                    put("status", a.status.name)
                    put("studentNote", a.studentNote)
                    put("teacherFeedback", a.teacherFeedback)
                }
            )
        }
        prefs.edit().putString(KEY_ASSIGNMENTS_JSON, arr.toString()).apply()
    }

    private fun seedFromAssets() {
        val now = System.currentTimeMillis()
        val seeded = mutableListOf<Assignment>()
        try {
            val jsonText = context.assets.open("content/assignments.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(jsonText)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val offsetHours = o.optLong("offsetHoursFromNow", 24L)
                seeded.add(
                    Assignment(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        subject = o.optString("subject", "General"),
                        deadlineMillis = now + offsetHours * 3_600_000L,
                        status = AssignmentStatus.valueOf(o.optString("status", AssignmentStatus.PENDING.name)),
                        studentNote = o.optString("studentNote", ""),
                        teacherFeedback = o.optString("teacherFeedback", "")
                    )
                )
            }
        } catch (_: Exception) {
            // Fallback safe empty seed if asset missing
        }
        saveAll(seeded)
    }

    companion object {
        private const val KEY_ASSIGNMENTS_JSON = "assignments_json"
    }
}
