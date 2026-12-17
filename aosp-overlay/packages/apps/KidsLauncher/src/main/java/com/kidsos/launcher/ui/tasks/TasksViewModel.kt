package com.kidsos.launcher.ui.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.kidsos.launcher.KidsLauncherApp
import com.kidsos.launcher.domain.model.Assignment

class TasksViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as KidsLauncherApp).assignmentRepository

    private val _assignments = MutableLiveData<List<Assignment>>()
    val assignments: LiveData<List<Assignment>> = _assignments

    fun load() {
        _assignments.value = repo.getAllAssignments()
    }

    fun submit(assignmentId: String, note: String) {
        repo.markSubmitted(assignmentId, note)
        load()
    }

    fun create(title: String, description: String, subject: String, deadlineMillis: Long) {
        repo.createAssignment(title, description, subject, deadlineMillis)
        load()
    }

    fun accept(assignmentId: String) {
        repo.acceptAssignment(assignmentId)
        load()
    }

    fun requestCorrection(assignmentId: String, feedback: String) {
        repo.requestCorrection(assignmentId, feedback)
        load()
    }
}
