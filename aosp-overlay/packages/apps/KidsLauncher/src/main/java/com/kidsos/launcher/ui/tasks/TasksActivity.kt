package com.kidsos.launcher.ui.tasks

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.kidsos.launcher.R
import com.kidsos.launcher.ui.common.AdaptiveIconHelper

class TasksActivity : AppCompatActivity() {

    private val viewModel: TasksViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_tasks)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.tasksRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        findViewById<MaterialToolbar>(R.id.toolbarTasks).setNavigationOnClickListener { finish() }

        val adapter = AssignmentAdapter(
            teacherMode = false,
            onPrimaryAction = { assignment ->
                showSubmitSheet(assignment.id, assignment.title)
            }
        )

        val rv = findViewById<RecyclerView>(R.id.rvAssignments)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        viewModel.assignments.observe(this) { list ->
            adapter.submitList(list)
        }
        viewModel.load()
    }

    private fun showSubmitSheet(assignmentId: String, title: String) {
        val sheet = BottomSheetDialog(this)
        val p = AdaptiveIconHelper.dpToPx(this, 24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, AdaptiveIconHelper.dpToPx(this@TasksActivity, 16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = "Submit: $title"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        val til = TextInputLayout(this).apply {
            hint = "Note about your work (optional)"
            setPadding(0, AdaptiveIconHelper.dpToPx(this@TasksActivity, 12), 0, AdaptiveIconHelper.dpToPx(this@TasksActivity, 16))
        }
        val et = TextInputEditText(til.context)
        til.addView(et)
        layout.addView(til)
        layout.addView(MaterialButton(this).apply {
            text = "Mark submitted"
            setOnClickListener {
                viewModel.submit(assignmentId, et.text?.toString().orEmpty())
                sheet.dismiss()
                Toast.makeText(this@TasksActivity, "Submitted! Waiting for teacher review.", Toast.LENGTH_SHORT).show()
            }
        })
        sheet.setContentView(layout)
        sheet.show()
    }
}
