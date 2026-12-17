package com.kidsos.launcher.ui.tasks

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.kidsos.launcher.R
import com.kidsos.launcher.domain.model.Assignment
import com.kidsos.launcher.domain.model.AssignmentStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AssignmentAdapter(
    private val teacherMode: Boolean,
    private val onPrimaryAction: (Assignment) -> Unit,
    private val onSecondaryAction: (Assignment) -> Unit = {}
) : RecyclerView.Adapter<AssignmentAdapter.VH>() {

    private var items: List<Assignment> = emptyList()
    private val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.US)

    fun submitList(list: List<Assignment>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_assignment, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position], teacherMode, dateFormat, onPrimaryAction, onSecondaryAction)
    }

    override fun getItemCount(): Int = items.size

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTaskTitle)
        private val cardStatus: MaterialCardView = itemView.findViewById(R.id.cardTaskStatus)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvTaskStatus)
        private val tvDesc: TextView = itemView.findViewById(R.id.tvTaskDescription)
        private val tvDeadline: TextView = itemView.findViewById(R.id.tvTaskDeadline)
        private val tvFeedback: TextView = itemView.findViewById(R.id.tvTaskFeedback)
        private val btnPrimary: MaterialButton = itemView.findViewById(R.id.btnPrimaryAction)
        private val btnSecondary: MaterialButton = itemView.findViewById(R.id.btnSecondaryAction)

        fun bind(
            item: Assignment,
            teacherMode: Boolean,
            df: SimpleDateFormat,
            onPrimary: (Assignment) -> Unit,
            onSecondary: (Assignment) -> Unit
        ) {
            val now = System.currentTimeMillis()
            val overdue = item.isOverdue(now)
            tvTitle.text = "${item.title} (${item.subject})"
            tvDesc.text = item.description
            val deadlineLabel = df.format(Date(item.deadlineMillis))
            tvDeadline.text = if (overdue) "Due $deadlineLabel • Overdue" else "Due $deadlineLabel"

            val (statusLabel, bgAttr, fgAttr) = when {
                item.status == AssignmentStatus.ACCEPTED -> Triple(
                    "Accepted",
                    com.google.android.material.R.attr.colorSecondaryContainer,
                    com.google.android.material.R.attr.colorOnSecondaryContainer
                )
                overdue -> Triple(
                    "Overdue",
                    com.google.android.material.R.attr.colorErrorContainer,
                    com.google.android.material.R.attr.colorOnErrorContainer
                )
                item.status == AssignmentStatus.SUBMITTED -> Triple(
                    "Submitted",
                    com.google.android.material.R.attr.colorPrimaryContainer,
                    com.google.android.material.R.attr.colorOnPrimaryContainer
                )
                item.status == AssignmentStatus.CORRECTION_REQUESTED -> Triple(
                    "Needs revision",
                    com.google.android.material.R.attr.colorTertiaryContainer,
                    com.google.android.material.R.attr.colorOnTertiaryContainer
                )
                else -> Triple(
                    "Pending",
                    com.google.android.material.R.attr.colorSurfaceVariant,
                    com.google.android.material.R.attr.colorOnSurfaceVariant
                )
            }
            tvStatus.text = statusLabel
            cardStatus.setCardBackgroundColor(MaterialColors.getColor(itemView, bgAttr, Color.LTGRAY))
            tvStatus.setTextColor(MaterialColors.getColor(itemView, fgAttr, Color.BLACK))

            val noteText = buildString {
                if (item.studentNote.isNotBlank()) append("Student: ${item.studentNote}\n")
                if (item.teacherFeedback.isNotBlank()) append("Teacher: ${item.teacherFeedback}")
            }.trim()
            if (noteText.isNotEmpty()) {
                tvFeedback.visibility = View.VISIBLE
                tvFeedback.text = noteText
            } else {
                tvFeedback.visibility = View.GONE
            }

            if (teacherMode) {
                if (item.status == AssignmentStatus.ACCEPTED) {
                    btnPrimary.visibility = View.GONE
                    btnSecondary.visibility = View.GONE
                } else {
                    btnPrimary.visibility = View.VISIBLE
                    btnPrimary.isEnabled = true
                    btnPrimary.text = "Accept"
                    btnPrimary.setOnClickListener { onPrimary(item) }

                    btnSecondary.visibility = View.VISIBLE
                    btnSecondary.text = "Request correction"
                    btnSecondary.setOnClickListener { onSecondary(item) }
                }
            } else {
                btnSecondary.visibility = View.GONE
                when (item.status) {
                    AssignmentStatus.PENDING, AssignmentStatus.CORRECTION_REQUESTED -> {
                        btnPrimary.visibility = View.VISIBLE
                        btnPrimary.isEnabled = true
                        btnPrimary.text = "Mark submitted"
                        btnPrimary.setOnClickListener { onPrimary(item) }
                    }
                    AssignmentStatus.SUBMITTED -> {
                        btnPrimary.visibility = View.VISIBLE
                        btnPrimary.text = "Waiting for teacher"
                        btnPrimary.isEnabled = false
                    }
                    AssignmentStatus.ACCEPTED -> {
                        btnPrimary.visibility = View.GONE
                    }
                }
            }
        }
    }
}
