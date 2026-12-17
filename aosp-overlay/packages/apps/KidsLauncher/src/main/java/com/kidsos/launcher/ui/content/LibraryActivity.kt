package com.kidsos.launcher.ui.content

import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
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
import com.kidsos.launcher.data.repository.LibraryBook
import com.kidsos.launcher.ui.common.AdaptiveIconHelper

class LibraryActivity : AppCompatActivity() {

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
        toolbar.title = getString(R.string.tile_library)
        toolbar.setNavigationOnClickListener { finish() }

        val app = application as KidsLauncherApp
        val container = findViewById<LinearLayout>(R.id.containerContent)
        val surfaceLow = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerLow, Color.WHITE)
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        val onVariant = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)

        for (book in app.curatedContentRepository.loadLibraryBooks()) {
            val card = MaterialCardView(this).apply {
                radius = AdaptiveIconHelper.dpToPx(this@LibraryActivity, 28).toFloat()
                cardElevation = 0f
                strokeWidth = 0
                setCardBackgroundColor(surfaceLow)
                setContentPadding(40, 32, 40, 32)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = AdaptiveIconHelper.dpToPx(this@LibraryActivity, 12) }
            }
            val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            inner.addView(TextView(this).apply {
                text = book.title
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium)
                setTextColor(onSurface)
            })
            inner.addView(TextView(this).apply {
                text = "${book.category} • ${book.author} • ${book.readingMinutes} min read"
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelMedium)
                setTextColor(onVariant)
                setPadding(0, 8, 0, 16)
            })
            inner.addView(MaterialButton(this).apply {
                text = "Read story"
                setOnClickListener { openBookSheet(book, 0) }
            })
            card.addView(inner)
            container.addView(card)
        }
    }

    private fun openBookSheet(book: LibraryBook, pageIndex: Int) {
        val sheet = BottomSheetDialog(this)
        val p = AdaptiveIconHelper.dpToPx(this, 24)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, AdaptiveIconHelper.dpToPx(this@LibraryActivity, 16), p, p)
        }
        layout.addView(TextView(this).apply {
            text = "${book.title} (${pageIndex + 1}/${book.pages.size})"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        layout.addView(TextView(this).apply {
            text = book.pages[pageIndex]
            setPadding(0, 16, 0, 24)
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyLarge)
        })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        if (pageIndex > 0) {
            actions.addView(MaterialButton(
                this,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "Previous"
                setOnClickListener {
                    sheet.dismiss()
                    openBookSheet(book, pageIndex - 1)
                }
            })
        }
        actions.addView(MaterialButton(this).apply {
            text = if (pageIndex + 1 < book.pages.size) "Next page" else "Finish"
            setOnClickListener {
                sheet.dismiss()
                if (pageIndex + 1 < book.pages.size) {
                    openBookSheet(book, pageIndex + 1)
                }
            }
        })
        layout.addView(actions)
        sheet.setContentView(layout)
        sheet.show()
    }
}
