package com.kidsos.launcher.ui.content

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.kidsos.launcher.KidsLauncherApp
import com.kidsos.launcher.R
import com.kidsos.launcher.data.repository.VideoLesson
import com.kidsos.launcher.ui.common.AdaptiveIconHelper

class VideosActivity : AppCompatActivity() {

    private var selectedSubject: String = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_content_list)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.contentRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarContent)
        toolbar.title = "KidVeo • ${getString(R.string.tile_videos)}"
        toolbar.setNavigationOnClickListener { finish() }

        val app = application as KidsLauncherApp
        val lessons = app.curatedContentRepository.loadVideos()
        val container = findViewById<LinearLayout>(R.id.containerContent)
        renderFeed(container, lessons)
    }

    private fun renderFeed(container: LinearLayout, lessons: List<VideoLesson>) {
        container.removeAllViews()
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val onVariant = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)
        val surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainer, Color.LTGRAY)

        val subjects = listOf("All") + lessons.map { it.subject }.distinct()
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, 0, 0, dp(12))
        }
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (subject in subjects) {
            val active = subject == selectedSubject
            val chip = TextView(this).apply {
                text = subject
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (active) Color.WHITE else onSurface)
                setPadding(dp(14), dp(8), dp(14), dp(8))
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    setColor(if (active) Color.parseColor("#1B2432") else surface)
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = dp(8) }
                setOnClickListener {
                    selectedSubject = subject
                    renderFeed(container, lessons)
                }
            }
            chipRow.addView(chip)
        }
        chipScroll.addView(chipRow)
        container.addView(chipScroll)

        val filtered = if (selectedSubject == "All") lessons else lessons.filter { it.subject == selectedSubject }
        for (lesson in filtered) {
            container.addView(buildYouTubeStyleCard(lesson, onSurface, onVariant))
        }
    }

    private fun buildYouTubeStyleCard(
        lesson: VideoLesson,
        onSurface: Int,
        onVariant: Int
    ): LinearLayout {
        val cardRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(20) }
            setOnClickListener { openLessonSheet(lesson) }
        }

        val (c1, c2, badge) = paletteForSubject(lesson.subject)
        val thumbCard = MaterialCardView(this).apply {
            radius = dp(16).toFloat()
            cardElevation = 0f
            strokeWidth = 0
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(196)
            )
        }
        val thumbFrame = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(c1, c2)
            )
        }

        val playBadge = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xB8000000.toInt())
            }
            layoutParams = FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER)
            addView(ImageView(this@VideosActivity).apply {
                setImageResource(android.R.drawable.ic_media_play)
                setColorFilter(Color.WHITE)
                layoutParams = FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER)
            })
        }
        thumbFrame.addView(playBadge)

        val subjectPill = TextView(this).apply {
            text = lesson.subject
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = GradientDrawable().apply {
                cornerRadius = dp(999).toFloat()
                setColor(0x66000000)
            }
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply { setMargins(dp(12), dp(12), 0, 0) }
        }
        thumbFrame.addView(subjectPill)

        val durationPill = TextView(this).apply {
            text = "${lesson.durationMinutes}:00"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(8), dp(3), dp(8), dp(3))
            background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(0xCC0D131F.toInt())
            }
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.END
            ).apply { setMargins(0, 0, dp(10), dp(10)) }
        }
        thumbFrame.addView(durationPill)
        thumbCard.addView(thumbFrame)
        cardRoot.addView(thumbCard)

        val metaRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setPadding(dp(2), dp(10), dp(2), 0)
        }
        val avatar = TextView(this).apply {
            text = badge
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(c1)
            }
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                rightMargin = dp(12)
            }
        }
        metaRow.addView(avatar)

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(TextView(this).apply {
            text = lesson.title
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(onSurface)
            maxLines = 2
        })
        textCol.addView(TextView(this).apply {
            text = "${lesson.subject} Kids • ${lesson.durationMinutes} min • Ages ${lesson.ageGroup}"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodySmall)
            setTextColor(onVariant)
            setPadding(0, dp(2), 0, 0)
        })
        metaRow.addView(textCol)
        cardRoot.addView(metaRow)
        return cardRoot
    }

    private fun paletteForSubject(subject: String): Triple<Int, Int, String> = when (subject.lowercase()) {
        "science" -> Triple(Color.parseColor("#2B9AF3"), Color.parseColor("#1D4E89"), "SS")
        "mathematics" -> Triple(Color.parseColor("#FF6B6B"), Color.parseColor("#FFA96B"), "NB")
        "geography" -> Triple(Color.parseColor("#2EB88A"), Color.parseColor("#1B7A5D"), "EE")
        else -> Triple(Color.parseColor("#9B7BFF"), Color.parseColor("#5B42B5"), "KV")
    }

    private fun dp(value: Int): Int = AdaptiveIconHelper.dpToPx(this, value)

    private fun openLessonSheet(lesson: VideoLesson) {
        val sheet = BottomSheetDialog(this)
        val p = dp(24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, dp(16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = lesson.title
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        layout.addView(TextView(this).apply {
            text = buildString {
                appendLine(lesson.summary)
                appendLine()
                appendLine("Key takeaways:")
                lesson.keyFacts.forEachIndexed { idx, fact -> appendLine("${idx + 1}. $fact") }
            }
            setPadding(0, 16, 0, 24)
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
        })
        layout.addView(MaterialButton(this).apply {
            text = "Take quick quiz"
            setOnClickListener {
                sheet.dismiss()
                openQuizSheet(lesson)
            }
        })
        sheet.setContentView(layout)
        sheet.show()
    }

    private fun openQuizSheet(lesson: VideoLesson) {
        val sheet = BottomSheetDialog(this)
        val p = dp(24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, dp(16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = lesson.quizQuestion
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium)
        })
        val rg = RadioGroup(this).apply { setPadding(0, 16, 0, 24) }
        lesson.quizOptions.forEachIndexed { idx, opt ->
            rg.addView(RadioButton(this).apply {
                id = idx
                text = opt
                isChecked = idx == 0
            })
        }
        layout.addView(rg)
        layout.addView(MaterialButton(this).apply {
            text = "Check answer"
            setOnClickListener {
                val chosen = rg.checkedRadioButtonId
                sheet.dismiss()
                if (chosen == lesson.quizAnswerIndex) {
                    Toast.makeText(this@VideosActivity, "Awesome! Correct answer!", Toast.LENGTH_SHORT).show()
                } else {
                    val right = lesson.quizOptions[lesson.quizAnswerIndex]
                    Toast.makeText(this@VideosActivity, "Good try! Correct answer: $right", Toast.LENGTH_LONG).show()
                }
            }
        })
        sheet.setContentView(layout)
        sheet.show()
    }
}
