package com.kidsos.launcher.ui.teacher

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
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
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.kidsos.launcher.KidsLauncherApp
import com.kidsos.launcher.R
import com.kidsos.launcher.ui.common.AdaptiveIconHelper
import com.kidsos.launcher.ui.common.PinPromptDialog
import com.kidsos.launcher.ui.tasks.AssignmentAdapter
import com.kidsos.launcher.ui.tasks.TasksViewModel

class TeacherPortalActivity : AppCompatActivity() {

    private val viewModel: TasksViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val app = application as KidsLauncherApp

        PinPromptDialog.verifyOrSetup(
            context = this,
            roleLabel = "Teacher",
            hasExistingPin = { app.prefsStore.hasTeacherPin() },
            onSaveNewPin = { pin -> app.prefsStore.setTeacherPin(pin) },
            onVerifyPin = { pin -> app.prefsStore.verifyTeacherPin(pin) },
            onSuccess = { initTeacherUi() },
            onCancelled = { finish() }
        )
    }

    private fun initTeacherUi() {
        setContentView(R.layout.activity_teacher_portal)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.teacherRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        findViewById<MaterialToolbar>(R.id.toolbarTeacher).setNavigationOnClickListener { finish() }
        findViewById<ExtendedFloatingActionButton>(R.id.btnNewAssignment).setOnClickListener {
            showCreateBottomSheet()
        }

        val adapter = AssignmentAdapter(
            teacherMode = true,
            onPrimaryAction = { assignment ->
                viewModel.accept(assignment.id)
                Toast.makeText(this, "Accepted '${assignment.title}'. Locked apps restored!", Toast.LENGTH_SHORT).show()
            },
            onSecondaryAction = { assignment ->
                showCorrectionSheet(assignment.id, assignment.title)
            }
        )

        val rv = findViewById<RecyclerView>(R.id.rvTeacherAssignments)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        viewModel.assignments.observe(this) { list ->
            adapter.submitList(list)
        }
        viewModel.load()
    }

    private fun showCorrectionSheet(assignmentId: String, title: String) {
        val sheet = BottomSheetDialog(this)
        val p = AdaptiveIconHelper.dpToPx(this, 24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, AdaptiveIconHelper.dpToPx(this@TeacherPortalActivity, 16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = "Request correction: $title"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        val til = TextInputLayout(this).apply {
            hint = "What should the student fix?"
            setPadding(0, AdaptiveIconHelper.dpToPx(this@TeacherPortalActivity, 12), 0, AdaptiveIconHelper.dpToPx(this@TeacherPortalActivity, 16))
        }
        val et = TextInputEditText(til.context)
        til.addView(et)
        layout.addView(til)
        layout.addView(MaterialButton(this).apply {
            text = "Send feedback"
            setOnClickListener {
                viewModel.requestCorrection(assignmentId, et.text?.toString().orEmpty())
                sheet.dismiss()
                Toast.makeText(this@TeacherPortalActivity, "Correction requested", Toast.LENGTH_SHORT).show()
            }
        })
        sheet.setContentView(layout)
        sheet.show()
    }

    private fun showCreateBottomSheet() {
        val sheet = BottomSheetDialog(this)
        val p = AdaptiveIconHelper.dpToPx(this, 24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, AdaptiveIconHelper.dpToPx(this@TeacherPortalActivity, 16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = "New school assignment"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })

        fun makeField(hintText: String): Pair<TextInputLayout, TextInputEditText> {
            val til = TextInputLayout(this).apply {
                hint = hintText
                setPadding(0, AdaptiveIconHelper.dpToPx(this@TeacherPortalActivity, 8), 0, 0)
            }
            val et = TextInputEditText(til.context)
            til.addView(et)
            return til to et
        }

        val (tilTitle, etTitle) = makeField("Assignment title")
        val (tilSubj, etSubject) = makeField("Subject (e.g. Math, Science)")
        val (tilDesc, etDesc) = makeField("Description")

        val deadlineOptions = listOf(
            "In 24 hours" to 24 * 3_600_000L,
            "In 48 hours" to 48 * 3_600_000L,
            "In 1 hour" to 3_600_000L,
            "Already overdue (-5 min, demo/test)" to -5 * 60_000L
        )
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@TeacherPortalActivity,
                android.R.layout.simple_spinner_dropdown_item,
                deadlineOptions.map { it.first }
            )
            setPadding(0, AdaptiveIconHelper.dpToPx(this@TeacherPortalActivity, 12), 0, AdaptiveIconHelper.dpToPx(this@TeacherPortalActivity, 16))
        }

        layout.addView(tilTitle)
        layout.addView(tilSubj)
        layout.addView(tilDesc)
        layout.addView(spinner)
        layout.addView(MaterialButton(this).apply {
            text = "Publish assignment"
            setOnClickListener {
                val title = etTitle.text?.toString()?.trim().orEmpty()
                if (title.isEmpty()) {
                    tilTitle.error = "Title is required"
                    return@setOnClickListener
                }
                val offsetMillis = deadlineOptions[spinner.selectedItemPosition].second
                viewModel.create(
                    title = title,
                    description = etDesc.text?.toString().orEmpty(),
                    subject = etSubject.text?.toString().orEmpty(),
                    deadlineMillis = System.currentTimeMillis() + offsetMillis
                )
                sheet.dismiss()
                Toast.makeText(this@TeacherPortalActivity, "Assignment published", Toast.LENGTH_SHORT).show()
            }
        })

        sheet.setContentView(layout)
        sheet.show()
    }
}
