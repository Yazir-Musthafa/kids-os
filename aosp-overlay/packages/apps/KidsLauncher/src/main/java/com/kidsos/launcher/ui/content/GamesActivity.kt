package com.kidsos.launcher.ui.content

import android.graphics.Color
import android.os.Bundle
import android.widget.GridLayout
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
import com.kidsos.launcher.data.repository.MiniGameItem
import com.kidsos.launcher.ui.common.AdaptiveIconHelper
import kotlin.random.Random

class GamesActivity : AppCompatActivity() {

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
        toolbar.title = getString(R.string.tile_games)
        toolbar.setNavigationOnClickListener { finish() }

        val app = application as KidsLauncherApp
        val container = findViewById<LinearLayout>(R.id.containerContent)
        val surfaceLow = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerLow, Color.WHITE)
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val onVariant = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)

        for (game in app.curatedContentRepository.loadGames()) {
            val card = MaterialCardView(this).apply {
                radius = AdaptiveIconHelper.dpToPx(this@GamesActivity, 28).toFloat()
                cardElevation = 0f
                strokeWidth = 0
                setCardBackgroundColor(surfaceLow)
                setContentPadding(40, 32, 40, 32)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = AdaptiveIconHelper.dpToPx(this@GamesActivity, 12) }
            }
            val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            inner.addView(TextView(this).apply {
                text = game.title
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium)
                setTextColor(onSurface)
            })
            inner.addView(TextView(this).apply {
                text = "${game.category} • ${game.difficulty}"
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelMedium)
                setTextColor(onVariant)
                setPadding(0, 8, 0, 12)
            })
            inner.addView(TextView(this).apply {
                text = game.description
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
                setTextColor(onVariant)
                setPadding(0, 0, 0, 16)
            })
            inner.addView(MaterialButton(this).apply {
                text = "Play now"
                setOnClickListener { launchGame(game) }
            })
            card.addView(inner)
            container.addView(card)
        }
    }

    private fun launchGame(game: MiniGameItem) {
        when (game.mode) {
            "MATH_QUIZ" -> playMathSprint()
            "MEMORY_MATCH" -> playMemoryMatch()
            else -> playPatternLogic()
        }
    }

    private fun playMathSprint() {
        val a = Random.nextInt(2, 15)
        val b = Random.nextInt(2, 12)
        val correct = a + b
        val choices = listOf(correct, correct + 2, correct - 1).shuffled()

        val sheet = BottomSheetDialog(this)
        val p = AdaptiveIconHelper.dpToPx(this, 24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, AdaptiveIconHelper.dpToPx(this@GamesActivity, 16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = "Math Rocket Sprint"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        val rg = RadioGroup(this).apply { setPadding(0, 16, 0, 24) }
        choices.forEachIndexed { idx, value ->
            rg.addView(RadioButton(this).apply {
                id = idx
                text = "$a + $b = $value"
                isChecked = idx == 0
            })
        }
        layout.addView(rg)
        layout.addView(MaterialButton(this).apply {
            text = "Launch rocket"
            setOnClickListener {
                val chosen = rg.checkedRadioButtonId
                sheet.dismiss()
                if (choices[chosen] == correct) {
                    Toast.makeText(this@GamesActivity, "Blast off! $a + $b = $correct", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@GamesActivity, "Almost! $a + $b = $correct", Toast.LENGTH_SHORT).show()
                }
            }
        })
        sheet.setContentView(layout)
        sheet.show()
    }

    private fun playPatternLogic() {
        val start = Random.nextInt(1, 6)
        val step = Random.nextInt(2, 6)
        val seq = listOf(start, start + step, start + 2 * step, start + 3 * step)
        val answer = start + 4 * step
        val options = listOf(answer, answer + 1, answer + step).shuffled()

        val sheet = BottomSheetDialog(this)
        val p = AdaptiveIconHelper.dpToPx(this, 24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, AdaptiveIconHelper.dpToPx(this@GamesActivity, 16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = "Next in pattern: ${seq.joinToString(", ")}, ?"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        val rg = RadioGroup(this).apply { setPadding(0, 16, 0, 24) }
        options.forEachIndexed { idx, value ->
            rg.addView(RadioButton(this).apply {
                id = idx
                text = value.toString()
                isChecked = idx == 0
            })
        }
        layout.addView(rg)
        layout.addView(MaterialButton(this).apply {
            text = "Check"
            setOnClickListener {
                val chosen = rg.checkedRadioButtonId
                sheet.dismiss()
                if (options[chosen] == answer) {
                    Toast.makeText(this@GamesActivity, "Great detective work! (+$step)", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@GamesActivity, "Answer was $answer (+$step each step)", Toast.LENGTH_SHORT).show()
                }
            }
        })
        sheet.setContentView(layout)
        sheet.show()
    }

    private fun playMemoryMatch() {
        val symbols = listOf("Owl", "Star", "Tree", "Sun", "Owl", "Star", "Tree", "Sun").shuffled()
        val matched = BooleanArray(symbols.size)
        var firstIdx: Int? = null
        val buttons = mutableListOf<MaterialButton>()

        val sheet = BottomSheetDialog(this)
        val p = AdaptiveIconHelper.dpToPx(this, 24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, AdaptiveIconHelper.dpToPx(this@GamesActivity, 16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = "Animal Memory Flip"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        val grid = GridLayout(this).apply {
            columnCount = 4
            rowCount = 2
            setPadding(0, 16, 0, 16)
        }
        for (i in symbols.indices) {
            val btn = MaterialButton(
                this,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "?"
                setOnClickListener {
                    if (matched[i] || firstIdx == i) return@setOnClickListener
                    text = symbols[i]
                    val prev = firstIdx
                    if (prev == null) {
                        firstIdx = i
                    } else {
                        if (symbols[prev] == symbols[i]) {
                            matched[prev] = true
                            matched[i] = true
                            firstIdx = null
                            if (matched.all { it }) {
                                Toast.makeText(this@GamesActivity, "You matched all pairs!", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            postDelayed({
                                buttons[prev].text = "?"
                                buttons[i].text = "?"
                                firstIdx = null
                            }, 550L)
                        }
                    }
                }
            }
            buttons += btn
            grid.addView(btn)
        }
        layout.addView(grid)
        layout.addView(MaterialButton(this).apply {
            text = "Done"
            setOnClickListener { sheet.dismiss() }
        })
        sheet.setContentView(layout)
        sheet.show()
    }
}
