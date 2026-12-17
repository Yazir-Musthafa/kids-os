package com.kidsos.launcher.ui.home

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.kidsos.launcher.KidsLauncherApp
import com.kidsos.launcher.R
import com.kidsos.launcher.domain.model.ContentCategory
import com.kidsos.launcher.system.KioskMonitorService
import com.kidsos.launcher.system.SystemEnforcer
import com.kidsos.launcher.ui.common.AdaptiveIconHelper
import com.kidsos.launcher.ui.common.KidsIconThemer
import com.kidsos.launcher.ui.content.GamesActivity
import com.kidsos.launcher.ui.content.LibraryActivity
import com.kidsos.launcher.ui.content.VideosActivity
import com.kidsos.launcher.ui.drawer.AlphabetFastScrollerView
import com.kidsos.launcher.ui.drawer.DrawerAppsAdapter
import com.kidsos.launcher.ui.lock.TimeUpLockActivity
import com.kidsos.launcher.ui.parent.ParentPanelActivity
import com.kidsos.launcher.ui.tasks.TasksActivity
import com.kidsos.launcher.ui.teacher.TeacherPortalActivity

class HomeActivity : AppCompatActivity() {

    private val viewModel: HomeViewModel by viewModels()

    private lateinit var workspaceAdapter: WorkspacePagerAdapter
    private lateinit var drawerAdapter: DrawerAppsAdapter

    private lateinit var workspaceContainer: LinearLayout
    private lateinit var tvGreeting: TextView
    private lateinit var ivMascot: ImageView
    private lateinit var timeRingView: TimeRingView
    private lateinit var tvRingMinutes: TextView
    private lateinit var tvScreenTimeStatus: TextView
    private lateinit var tvWidgetTasksValue: TextView
    private lateinit var tvWidgetStarValue: TextView
    private lateinit var cardOverdueBanner: MaterialCardView
    private lateinit var tvOverdueBannerDetail: TextView
    private lateinit var vpWorkspace: ViewPager2
    private lateinit var layoutPageDots: LinearLayout
    private lateinit var layoutDock: LinearLayout
    private lateinit var cardSearchPill: MaterialCardView

    // Drawer views
    private lateinit var drawerSheet: MaterialCardView
    private lateinit var drawerContent: LinearLayout
    private lateinit var etDrawerSearch: EditText
    private lateinit var btnDrawerClearSearch: ImageButton
    private lateinit var layoutRecentSection: LinearLayout
    private lateinit var layoutRecentRow: LinearLayout
    private lateinit var rvDrawerApps: RecyclerView
    private lateinit var alphabetScroller: AlphabetFastScrollerView
    private lateinit var cardFastScrollBubble: MaterialCardView
    private lateinit var tvFastScrollLetter: TextView

    // Folder popup views
    private lateinit var folderOverlayRoot: FrameLayout
    private lateinit var cardFolderPopup: MaterialCardView
    private lateinit var tvFolderTitle: TextView
    private lateinit var gridFolderItems: GridLayout

    private var activePopup: PopupWindow? = null
    private var drawerOpen = false
    private var folderOpen = false
    private var currentAllApps: List<LauncherShortcut> = emptyList()
    private var activeDrawerCategory: DrawerCategory = DrawerCategory.ALL

    private val packageUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == KidsIconThemer.ACTION_RETHEME_ICONS) {
                KidsIconThemer.clearCache(context)
            } else {
                val pkg = intent.data?.schemeSpecificPart
                if (!pkg.isNullOrBlank()) KidsIconThemer.invalidatePackage(context, pkg)
            }
            viewModel.refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_home)

        bindViews()
        setupEdgeToEdgeInsets()
        setupBackBehavior()
        setupWidgetsAndMascot()
        setupWorkspacePager()
        setupDrawer()
        setupFolderOverlay()
        seedDefaultKidsWallpaperIfNeeded()

        findViewById<MaterialButton>(R.id.btnParent).setOnClickListener {
            bounceView(it)
            startActivity(Intent(this, ParentPanelActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnTeacher).setOnClickListener {
            bounceView(it)
            startActivity(Intent(this, TeacherPortalActivity::class.java))
        }

        viewModel.uiState.observe(this) { state ->
            if (state.timeUp) {
                startActivity(Intent(this, TimeUpLockActivity::class.java))
                return@observe
            }
            tvGreeting.text = state.greeting
            timeRingView.progress = state.timeProgress
            tvRingMinutes.text = "${state.timeLeftMinutes}m"
            tvScreenTimeStatus.text = "${state.timeLeftMinutes} / ${state.totalMinutes}m"
            tvWidgetTasksValue.text = if (state.overdueAssignments.isNotEmpty()) {
                "${state.overdueAssignments.size} overdue!"
            } else {
                "${state.pendingTasksCount} due"
            }
            tvWidgetStarValue.text = "★ ${state.starsEarned}"

            if (state.overdueAssignments.isNotEmpty()) {
                cardOverdueBanner.visibility = View.VISIBLE
                val names = state.overdueAssignments.joinToString(", ") { it.title }
                tvOverdueBannerDetail.text =
                    "Overdue: $names. Approved apps are paused until accepted; learning tiles stay open."
            } else {
                cardOverdueBanner.visibility = View.GONE
            }

            workspaceAdapter.submitPages(state.pages)
            renderPageDots(state.pages.size, vpWorkspace.currentItem)
            renderDock(state.dockItems)
            renderRecentRow(state.recentItems)

            currentAllApps = state.allDrawerItems
            filterDrawer(etDrawerSearch.text?.toString().orEmpty())

            val app = application as KidsLauncherApp
            app.systemEnforcer.applyChildPolicies(this, state.approvedPackages)
        }

        registerPackageRefreshReceiver()
        KioskMonitorService.start(this)
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(packageUpdateReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (folderOpen) closeFolder()
        if (drawerOpen) closeDrawer()
    }

    private fun registerPackageRefreshReceiver() {
        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        val rethemeFilter = IntentFilter(KidsIconThemer.ACTION_RETHEME_ICONS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageUpdateReceiver, pkgFilter, Context.RECEIVER_EXPORTED)
            registerReceiver(packageUpdateReceiver, rethemeFilter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(packageUpdateReceiver, pkgFilter)
            registerReceiver(packageUpdateReceiver, rethemeFilter)
        }
    }

    private fun seedDefaultKidsWallpaperIfNeeded() {
        val prefs = getSharedPreferences("kidsos_wallpaper_init", Context.MODE_PRIVATE)
        if (prefs.getBoolean("seeded_v1", false)) return
        prefs.edit().putBoolean("seeded_v1", true).apply()
        Thread {
            try {
                WallpaperManager.getInstance(applicationContext).setResource(R.drawable.wallpaper_sunny_meadow)
            } catch (_: Throwable) {
            }
        }.start()
    }

    private fun bindViews() {
        workspaceContainer = findViewById(R.id.workspaceContainer)
        tvGreeting = findViewById(R.id.tvGreeting)
        ivMascot = findViewById(R.id.ivMascot)
        timeRingView = findViewById(R.id.timeRingView)
        tvRingMinutes = findViewById(R.id.tvRingMinutes)
        tvScreenTimeStatus = findViewById(R.id.tvScreenTimeStatus)
        tvWidgetTasksValue = findViewById(R.id.tvWidgetTasksValue)
        tvWidgetStarValue = findViewById(R.id.tvWidgetStarValue)
        cardOverdueBanner = findViewById(R.id.cardOverdueBanner)
        tvOverdueBannerDetail = findViewById(R.id.tvOverdueBannerDetail)
        vpWorkspace = findViewById(R.id.vpWorkspace)
        layoutPageDots = findViewById(R.id.layoutPageDots)
        layoutDock = findViewById(R.id.layoutDock)
        cardSearchPill = findViewById(R.id.cardSearchPill)

        drawerSheet = findViewById(R.id.drawerSheet)
        drawerContent = findViewById(R.id.drawerContent)
        etDrawerSearch = findViewById(R.id.etDrawerSearch)
        btnDrawerClearSearch = findViewById(R.id.btnDrawerClearSearch)
        layoutRecentSection = findViewById(R.id.layoutRecentSection)
        layoutRecentRow = findViewById(R.id.layoutRecentRow)
        rvDrawerApps = findViewById(R.id.rvDrawerApps)
        alphabetScroller = findViewById(R.id.alphabetScroller)
        cardFastScrollBubble = findViewById(R.id.cardFastScrollBubble)
        tvFastScrollLetter = findViewById(R.id.tvFastScrollLetter)

        folderOverlayRoot = findViewById(R.id.folderOverlayRoot)
        cardFolderPopup = findViewById(R.id.cardFolderPopup)
        tvFolderTitle = findViewById(R.id.tvFolderTitle)
        gridFolderItems = findViewById(R.id.gridFolderItems)
    }

    private fun setupWidgetsAndMascot() {
        ivMascot.setOnClickListener { bounceView(it) }
        findViewById<View>(R.id.widgetTimeLeft).setOnClickListener {
            bounceView(it)
            startActivity(Intent(this, ParentPanelActivity::class.java))
        }
        findViewById<View>(R.id.widgetMyTasks).setOnClickListener {
            bounceView(it)
            startActivity(Intent(this, TasksActivity::class.java))
        }
        findViewById<View>(R.id.widgetTodaysStar).setOnClickListener {
            bounceView(it)
            Toast.makeText(this, "Keep learning! Finish tasks to earn more stars!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun bounceView(view: View) {
        view.scaleX = 0.90f
        view.scaleY = 0.90f
        SpringAnimation(view, DynamicAnimation.SCALE_X, 1f).apply {
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            spring.stiffness = 460f
            start()
        }
        SpringAnimation(view, DynamicAnimation.SCALE_Y, 1f).apply {
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            spring.stiffness = 460f
            start()
        }
    }

    private fun setupEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.homeRoot)) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            workspaceContainer.setPadding(0, sysBars.top, 0, sysBars.bottom)
            drawerContent.setPadding(
                AdaptiveIconHelper.dpToPx(this, 16),
                sysBars.top + AdaptiveIconHelper.dpToPx(this, 8),
                AdaptiveIconHelper.dpToPx(this, 16),
                sysBars.bottom
            )
            insets
        }
    }

    private fun setupBackBehavior() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    activePopup?.isShowing == true -> activePopup?.dismiss()
                    folderOpen -> closeFolder()
                    drawerOpen -> closeDrawer()
                    else -> {
                        if (vpWorkspace.currentItem != 0) {
                            vpWorkspace.setCurrentItem(0, true)
                        }
                    }
                }
            }
        })
    }

    private fun setupWorkspacePager() {
        workspaceAdapter = WorkspacePagerAdapter(
            shortcutIconProvider = { item -> viewModel.resolveShortcutDrawable(this, item) },
            folderIconProvider = { folder -> viewModel.resolveFolderDrawable(this, folder) },
            onShortcutTap = { item -> handleShortcutTap(item) },
            onFolderTap = { folder, _, _ -> openFolder(folder) },
            onShortcutLongPressMenu = { anchor, item, page, slot ->
                showIconContextPopup(anchor, item, page, slot)
            },
            onEmptyLongPressMenu = { anchor ->
                showWorkspaceContextPopup(anchor)
            },
            onMoveOrMerge = { srcPage, srcSlot, dstPage, dstSlot ->
                activePopup?.dismiss()
                viewModel.moveOrMerge(srcPage, srcSlot, dstPage, dstSlot)
            },
            onSwipeUpOpenDrawer = { openDrawer(focusSearch = false) }
        )

        vpWorkspace.adapter = workspaceAdapter
        vpWorkspace.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                activePopup?.dismiss()
                renderPageDots(workspaceAdapter.itemCount, position)
            }
        })
    }

    private fun setupDrawer() {
        val surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface, Color.WHITE)
        drawerSheet.setCardBackgroundColor(surface)

        drawerSheet.post {
            if (!drawerOpen) {
                drawerSheet.translationY = resources.displayMetrics.heightPixels.toFloat()
            }
        }

        cardSearchPill.setOnClickListener { openDrawer(focusSearch = true) }
        layoutDock.setOnTouchListener(createSwipeUpListener())

        drawerAdapter = DrawerAppsAdapter(
            iconProvider = { item -> viewModel.resolveShortcutDrawable(this, item) },
            onAppClick = { item ->
                closeDrawer()
                handleShortcutTap(item)
            },
            onAppLongPress = { anchor, item ->
                showIconContextPopup(anchor, item, page = -1, slot = -1)
            }
        )

        val gridLayoutManager = GridLayoutManager(this, 5)
        rvDrawerApps.layoutManager = gridLayoutManager
        rvDrawerApps.adapter = drawerAdapter

        setupDrawerCategoryChips()

        etDrawerSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString().orEmpty()
                btnDrawerClearSearch.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                filterDrawer(q)
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        btnDrawerClearSearch.setOnClickListener { etDrawerSearch.setText("") }

        alphabetScroller.onLetterSelected = { letter, yFrac, active ->
            if (active) {
                cardFastScrollBubble.visibility = View.VISIBLE
                tvFastScrollLetter.text = letter
                val maxTravel = (rvDrawerApps.height - cardFastScrollBubble.height).coerceAtLeast(1)
                cardFastScrollBubble.translationY = (yFrac * maxTravel).coerceIn(0f, maxTravel.toFloat())
                val pos = drawerAdapter.firstPositionForLetter(letter)
                gridLayoutManager.scrollToPositionWithOffset(pos, 0)
            } else {
                cardFastScrollBubble.visibility = View.GONE
            }
        }

        var downY = 0f
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        findViewById<View>(R.id.drawerDragHandle).setOnClickListener { closeDrawer() }
        drawerSheet.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = ev.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = ev.rawY - downY
                    if (dy > touchSlop * 2 && !rvDrawerApps.canScrollVertically(-1)) {
                        drawerSheet.translationY = dy.coerceAtLeast(0f)
                        true
                    } else {
                        false
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (drawerSheet.translationY > AdaptiveIconHelper.dpToPx(this, 100)) {
                        closeDrawer()
                    } else if (drawerOpen) {
                        animateDrawerTo(0f)
                    }
                    false
                }
                else -> false
            }
        }
    }

    private fun setupDrawerCategoryChips() {
        val chipMap = listOf(
            R.id.chipCatAll to DrawerCategory.ALL,
            R.id.chipCatLearn to DrawerCategory.LEARN,
            R.id.chipCatPlay to DrawerCategory.PLAY,
            R.id.chipCatCreate to DrawerCategory.CREATE,
            R.id.chipCatRead to DrawerCategory.READ
        )
        fun refreshChipStyles() {
            val primary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary, Color.BLUE)
            val onPrimary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnPrimary, Color.WHITE)
            val surfHigh = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainerHigh, Color.LTGRAY)
            val onSurf = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)

            for ((id, cat) in chipMap) {
                val btn = findViewById<MaterialButton>(id)
                val selected = cat == activeDrawerCategory
                btn.setBackgroundColor(if (selected) primary else surfHigh)
                btn.setTextColor(if (selected) onPrimary else onSurf)
            }
        }
        refreshChipStyles()
        for ((id, cat) in chipMap) {
            findViewById<MaterialButton>(id).setOnClickListener {
                bounceView(it)
                activeDrawerCategory = cat
                refreshChipStyles()
                filterDrawer(etDrawerSearch.text?.toString().orEmpty())
            }
        }
    }

    private fun createSwipeUpListener(): View.OnTouchListener {
        var downY = 0f
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        return View.OnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = ev.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (downY - ev.rawY > slop * 2.5f) {
                        openDrawer(focusSearch = false)
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    private fun openDrawer(focusSearch: Boolean) {
        activePopup?.dismiss()
        if (folderOpen) closeFolder()
        drawerOpen = true
        drawerSheet.visibility = View.VISIBLE
        workspaceContainer.animate().alpha(0f).setDuration(180).start()
        if (drawerSheet.translationY <= 0f) {
            drawerSheet.translationY = resources.displayMetrics.heightPixels.toFloat()
        }
        animateDrawerTo(0f) {
            if (focusSearch) {
                etDrawerSearch.requestFocus()
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showSoftInput(etDrawerSearch, InputMethodManager.SHOW_IMPLICIT)
            }
        }
    }

    private fun closeDrawer() {
        drawerOpen = false
        etDrawerSearch.setText("")
        etDrawerSearch.clearFocus()
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etDrawerSearch.windowToken, 0)
        workspaceContainer.animate().alpha(1f).setDuration(200).start()
        val offscreen = resources.displayMetrics.heightPixels.toFloat()
        animateDrawerTo(offscreen) {
            if (!drawerOpen) {
                drawerSheet.visibility = View.GONE
            }
        }
    }

    private fun animateDrawerTo(targetY: Float, onEnd: (() -> Unit)? = null) {
        SpringAnimation(drawerSheet, DynamicAnimation.TRANSLATION_Y, targetY).apply {
            spring.dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
            spring.stiffness = 420f
            addEndListener { _, _, _, _ -> onEnd?.invoke() }
            start()
        }
    }

    private fun filterDrawer(query: String) {
        val trimmed = query.trim().lowercase()
        val byCategory = if (activeDrawerCategory == DrawerCategory.ALL) {
            currentAllApps
        } else {
            currentAllApps.filter { it.drawerCategory == activeDrawerCategory }
        }
        if (trimmed.isEmpty() && activeDrawerCategory == DrawerCategory.ALL) {
            layoutRecentSection.visibility = View.VISIBLE
            alphabetScroller.visibility = View.VISIBLE
            drawerAdapter.submitList(byCategory)
        } else {
            layoutRecentSection.visibility = View.GONE
            alphabetScroller.visibility = if (trimmed.isEmpty()) View.VISIBLE else View.GONE
            drawerAdapter.submitList(
                if (trimmed.isEmpty()) byCategory else byCategory.filter { it.title.lowercase().contains(trimmed) }
            )
        }
    }

    private fun renderRecentRow(recents: List<LauncherShortcut>) {
        layoutRecentRow.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
        for (idx in 0 until 4) {
            val container = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            }
            val item = recents.getOrNull(idx)
            if (item != null) {
                val v = inflater.inflate(R.layout.item_home_icon, container, false)
                v.findViewById<ImageView>(R.id.ivIcon).setImageDrawable(viewModel.resolveShortcutDrawable(this, item))
                v.findViewById<ImageView>(R.id.ivLockBadge).visibility = if (item.locked) View.VISIBLE else View.GONE
                v.findViewById<TextView>(R.id.tvLabel).apply {
                    text = item.title
                    setShadowLayer(0f, 0f, 0f, 0)
                    setTextColor(onSurface)
                }
                v.setOnClickListener {
                    closeDrawer()
                    handleShortcutTap(item)
                }
                container.addView(v)
            }
            layoutRecentRow.addView(container)
        }
    }

    private fun renderDock(dockItems: List<LauncherShortcut>) {
        layoutDock.removeAllViews()
        val inflater = LayoutInflater.from(this)
        for (idx in 0 until 4) {
            val slot = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            }
            val item = dockItems.getOrNull(idx)
            if (item != null) {
                val v = inflater.inflate(R.layout.item_home_icon, slot, false)
                v.findViewById<ImageView>(R.id.ivIcon).setImageDrawable(viewModel.resolveShortcutDrawable(this, item))
                v.findViewById<ImageView>(R.id.ivLockBadge).visibility = if (item.locked) View.VISIBLE else View.GONE
                v.findViewById<TextView>(R.id.tvLabel).visibility = View.GONE
                v.setOnClickListener {
                    bounceView(v)
                    handleShortcutTap(item)
                }
                v.setOnLongClickListener {
                    showIconContextPopup(v, item, page = -1, slot = -1)
                    true
                }
                slot.addView(v)
            }
            layoutDock.addView(slot)
        }
    }

    private fun renderPageDots(count: Int, selected: Int) {
        layoutPageDots.removeAllViews()
        if (count <= 1) return
        val dotSize = AdaptiveIconHelper.dpToPx(this, 8)
        val activeW = AdaptiveIconHelper.dpToPx(this, 20)
        val margin = AdaptiveIconHelper.dpToPx(this, 4)

        for (i in 0 until count) {
            val dot = View(this).apply {
                val isSel = i == selected
                layoutParams = LinearLayout.LayoutParams(if (isSel) activeW else dotSize, dotSize).apply {
                    setMargins(margin, 0, margin, 0)
                }
                background = ContextCompat.getDrawable(this@HomeActivity, R.drawable.bg_page_dot)
                alpha = if (isSel) 1f else 0.45f
            }
            layoutPageDots.addView(dot)
        }
    }

    private fun setupFolderOverlay() {
        folderOverlayRoot.setOnClickListener { closeFolder() }
    }

    private fun openFolder(folder: WorkspaceCell.FolderCell) {
        activePopup?.dismiss()
        folderOpen = true
        tvFolderTitle.text = folder.title
        gridFolderItems.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)

        for ((index, item) in folder.items.withIndex()) {
            val cell = inflater.inflate(R.layout.item_home_icon, gridFolderItems, false)
            cell.layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(index / 3, 1f),
                GridLayout.spec(index % 3, 1f)
            ).apply {
                width = 0
                height = AdaptiveIconHelper.dpToPx(this@HomeActivity, 92)
            }
            cell.findViewById<ImageView>(R.id.ivIcon).setImageDrawable(viewModel.resolveShortcutDrawable(this, item))
            cell.findViewById<ImageView>(R.id.ivLockBadge).visibility = if (item.locked) View.VISIBLE else View.GONE
            cell.findViewById<TextView>(R.id.tvLabel).apply {
                text = item.title
                setShadowLayer(0f, 0f, 0f, 0)
                setTextColor(onSurface)
            }
            cell.setOnClickListener {
                closeFolder()
                handleShortcutTap(item)
            }
            gridFolderItems.addView(cell)
        }

        folderOverlayRoot.visibility = View.VISIBLE
        folderOverlayRoot.alpha = 0f
        folderOverlayRoot.animate().alpha(1f).setDuration(180).start()
        cardFolderPopup.scaleX = 0.72f
        cardFolderPopup.scaleY = 0.72f
        SpringAnimation(cardFolderPopup, DynamicAnimation.SCALE_X, 1f).apply {
            spring.dampingRatio = 0.56f
            spring.stiffness = 380f
            start()
        }
        SpringAnimation(cardFolderPopup, DynamicAnimation.SCALE_Y, 1f).apply {
            spring.dampingRatio = 0.56f
            spring.stiffness = 380f
            start()
        }
    }

    private fun closeFolder() {
        folderOpen = false
        folderOverlayRoot.animate().alpha(0f).setDuration(140).withEndAction {
            if (!folderOpen) folderOverlayRoot.visibility = View.GONE
        }.start()
    }

    private fun showIconContextPopup(anchor: View, item: LauncherShortcut, page: Int, slot: Int) {
        activePopup?.dismiss()
        val view = LayoutInflater.from(this).inflate(R.layout.popup_icon_actions, null)
        val popup = PopupWindow(
            view,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            isOutsideTouchable = true
            elevation = 12f
        }

        view.findViewById<MaterialButton>(R.id.actionAppInfo).setOnClickListener {
            popup.dismiss()
            openItemInfo(item)
        }

        val btnRemove = view.findViewById<MaterialButton>(R.id.actionRemove)
        if (page >= 0 && slot >= 0) {
            btnRemove.visibility = View.VISIBLE
            btnRemove.setOnClickListener {
                popup.dismiss()
                viewModel.removeSlot(page, slot)
            }
        } else {
            btnRemove.visibility = View.GONE
        }

        activePopup = popup
        popup.showAsDropDown(anchor, 0, -anchor.height)
    }

    private fun showWorkspaceContextPopup(anchor: View) {
        activePopup?.dismiss()
        val view = LayoutInflater.from(this).inflate(R.layout.popup_workspace_actions, null)
        val popup = PopupWindow(
            view,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            isOutsideTouchable = true
            elevation = 12f
        }

        view.findViewById<MaterialButton>(R.id.actionWallpaper).setOnClickListener {
            popup.dismiss()
            val intent = Intent("com.kidsos.settings.WALLPAPER_PICKER").setPackage(SystemEnforcer.KIDS_SETTINGS_PACKAGE)
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                showBuiltInWallpaperPickerSheet()
            }
        }

        view.findViewById<MaterialButton>(R.id.actionHomeSettings).setOnClickListener {
            popup.dismiss()
            val ksIntent = packageManager.getLaunchIntentForPackage(SystemEnforcer.KIDS_SETTINGS_PACKAGE)
            if (ksIntent != null) {
                startActivity(ksIntent)
            } else {
                startActivity(Intent(this, ParentPanelActivity::class.java))
            }
        }

        activePopup = popup
        popup.showAsDropDown(anchor, 0, -anchor.height / 2)
    }

    private fun showBuiltInWallpaperPickerSheet() {
        val sheet = BottomSheetDialog(this)
        val p = AdaptiveIconHelper.dpToPx(this, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(p, AdaptiveIconHelper.dpToPx(this@HomeActivity, 16), p, p)
        }
        root.addView(TextView(this).apply {
            text = "Kids Wallpapers"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        val options = listOf(
            "Sunny Meadow (Default)" to R.drawable.wallpaper_sunny_meadow,
            "Fluffy Clouds" to R.drawable.wallpaper_clouds,
            "Starry Night" to R.drawable.wallpaper_stars,
            "Space Planets" to R.drawable.wallpaper_planets,
            "Sunrise Hills" to R.drawable.wallpaper_hills,
            "Pastel Rainbow" to R.drawable.wallpaper_rainbow,
            "Ocean Friends" to R.drawable.wallpaper_underwater
        )
        for ((title, resId) in options) {
            root.addView(MaterialButton(
                this,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = title
                setOnClickListener {
                    Thread {
                        try {
                            WallpaperManager.getInstance(applicationContext).setResource(resId)
                        } catch (_: Throwable) {
                        }
                    }.start()
                    sheet.dismiss()
                }
            })
        }
        sheet.setContentView(root)
        sheet.show()
    }

    private fun openItemInfo(item: LauncherShortcut) {
        val pkg = item.packageName
        if (pkg != null) {
            val app = application as KidsLauncherApp
            if (app.prefsStore.isSettingsUnlockedForParent()) {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", pkg, null)
                }
                startActivity(intent)
            } else {
                showInfoBottomSheet(item.title, "Package: $pkg\nStatus: ${if (item.locked) "Locked (overdue task)" else "Approved for child"}")
            }
        } else {
            showInfoBottomSheet(item.title, "Built-in Kids OS module (${item.id}). Always accessible for safe learning.")
        }
    }

    private fun showInfoBottomSheet(title: String, detail: String) {
        val sheet = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = AdaptiveIconHelper.dpToPx(this@HomeActivity, 24)
            setPadding(p, AdaptiveIconHelper.dpToPx(this@HomeActivity, 16), p, p)
        }
        root.addView(TextView(this).apply {
            text = title
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        root.addView(TextView(this).apply {
            text = detail
            setPadding(0, AdaptiveIconHelper.dpToPx(this@HomeActivity, 8), 0, AdaptiveIconHelper.dpToPx(this@HomeActivity, 16))
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
        })
        root.addView(MaterialButton(this).apply {
            text = "Done"
            setOnClickListener { sheet.dismiss() }
        })
        sheet.setContentView(root)
        sheet.show()
    }

    private fun handleShortcutTap(item: LauncherShortcut) {
        viewModel.recordLaunch(item.id)
        when (item.kind) {
            LauncherItemKind.SHORTCUT_PARENT -> startActivity(Intent(this, ParentPanelActivity::class.java))
            LauncherItemKind.SHORTCUT_TEACHER -> startActivity(Intent(this, TeacherPortalActivity::class.java))
            LauncherItemKind.TILE -> when (item.category) {
                ContentCategory.VIDEOS -> {
                    val kidVeoIntent = packageManager.getLaunchIntentForPackage("com.kidsos.kidveo")
                    startActivity(kidVeoIntent ?: Intent(this, VideosActivity::class.java))
                }
                ContentCategory.GAMES -> startActivity(Intent(this, GamesActivity::class.java))
                ContentCategory.LIBRARY -> startActivity(Intent(this, LibraryActivity::class.java))
                ContentCategory.TASKS, null -> startActivity(Intent(this, TasksActivity::class.java))
            }
            LauncherItemKind.APP -> {
                val pkg = item.packageName ?: return
                if (item.locked) {
                    showLockedAppBottomSheet(item.title)
                } else {
                    val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
                    if (launchIntent != null) {
                        startActivity(launchIntent)
                    } else {
                        Toast.makeText(this, "App not available: $pkg", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun showLockedAppBottomSheet(appTitle: String) {
        val sheet = BottomSheetDialog(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = AdaptiveIconHelper.dpToPx(this@HomeActivity, 24)
            setPadding(p, AdaptiveIconHelper.dpToPx(this@HomeActivity, 16), p, p)
        }
        root.addView(TextView(this).apply {
            text = "$appTitle is paused"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
        })
        root.addView(TextView(this).apply {
            text = getString(R.string.app_locked_message)
            setPadding(0, AdaptiveIconHelper.dpToPx(this@HomeActivity, 8), 0, AdaptiveIconHelper.dpToPx(this@HomeActivity, 20))
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
        })
        root.addView(MaterialButton(this).apply {
            text = "Open My Tasks"
            setOnClickListener {
                sheet.dismiss()
                startActivity(Intent(this@HomeActivity, TasksActivity::class.java))
            }
        })
        sheet.setContentView(root)
        sheet.show()
    }
}
