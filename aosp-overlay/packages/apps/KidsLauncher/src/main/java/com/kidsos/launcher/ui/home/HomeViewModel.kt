package com.kidsos.launcher.ui.home

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.kidsos.launcher.KidsLauncherApp
import com.kidsos.launcher.R
import com.kidsos.launcher.domain.model.Assignment
import com.kidsos.launcher.domain.model.AssignmentStatus
import com.kidsos.launcher.domain.model.ContentCategory
import com.kidsos.launcher.domain.policy.OverdueLockPolicy
import com.kidsos.launcher.domain.policy.ScreenTimePolicy
import com.kidsos.launcher.system.SystemEnforcer
import com.kidsos.launcher.ui.common.AdaptiveIconHelper
import com.kidsos.launcher.ui.common.KidsIconThemer
import java.util.Calendar

data class HomeUiState(
    val pages: List<List<WorkspaceCell>> = emptyList(),
    val dockItems: List<LauncherShortcut> = emptyList(),
    val recentItems: List<LauncherShortcut> = emptyList(),
    val allDrawerItems: List<LauncherShortcut> = emptyList(),
    val greeting: String = "Good morning!",
    val timeLeftMinutes: Int = 60,
    val totalMinutes: Int = 60,
    val timeProgress: Float = 1f,
    val pendingTasksCount: Int = 0,
    val starsEarned: Int = 1,
    val timeUp: Boolean = false,
    val overdueAssignments: List<Assignment> = emptyList(),
    val approvedPackages: List<String> = emptyList()
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as KidsLauncherApp
    private val prefs = app.prefsStore
    private val assignmentRepo = app.assignmentRepository
    private val layoutStore = HomeLayoutStore(application)

    private val _uiState = MutableLiveData<HomeUiState>()
    val uiState: LiveData<HomeUiState> = _uiState

    fun refresh() {
        val now = System.currentTimeMillis()
        val assignments = assignmentRepo.getAllAssignments()
        val overdue = OverdueLockPolicy.overdueUnacceptedAssignments(assignments, now)

        val timeState = prefs.getScreenTimeState(now)
        val remainingSec = ScreenTimePolicy.remainingSeconds(timeState)
        val totalMin = (timeState.dailyLimitMinutes + timeState.parentBonusMinutesToday).coerceAtLeast(1)
        val minsLeft = ((remainingSec + 59) / 60).toInt()
        val progress = (remainingSec.toFloat() / (totalMin * 60f)).coerceIn(0f, 1f)
        val isTimeUp = ScreenTimePolicy.isTimeUp(timeState) && !prefs.isSettingsUnlockedForParent(now)

        val pendingCount = assignments.count { it.status != AssignmentStatus.ACCEPTED }
        val acceptedCount = assignments.count { it.status == AssignmentStatus.ACCEPTED }
        val stars = 1 + acceptedCount

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> "Good morning!"
            hour < 17 -> "Good afternoon!"
            else -> "Good evening!"
        }

        val installedLaunchable = queryInstalledLaunchablePackages()
        val approvedConfigs = prefs.getApprovedApps()
            .filter { it.approved }
            .filter { it.packageName != app.packageName && it.packageName != SystemEnforcer.SETTINGS_PACKAGE }
            .filter { installedLaunchable.containsKey(it.packageName) }

        val allowedMap = LinkedHashMap<String, LauncherShortcut>()

        if (prefs.isCategoryEnabled(ContentCategory.VIDEOS)) {
            allowedMap["tile_videos"] = LauncherShortcut(
                "tile_videos", app.getString(R.string.tile_videos), LauncherItemKind.TILE,
                ContentCategory.VIDEOS, drawerCategory = DrawerCategory.LEARN
            )
        }
        if (prefs.isCategoryEnabled(ContentCategory.GAMES)) {
            allowedMap["tile_games"] = LauncherShortcut(
                "tile_games", app.getString(R.string.tile_games), LauncherItemKind.TILE,
                ContentCategory.GAMES, drawerCategory = DrawerCategory.PLAY
            )
        }
        if (prefs.isCategoryEnabled(ContentCategory.LIBRARY)) {
            allowedMap["tile_library"] = LauncherShortcut(
                "tile_library", app.getString(R.string.tile_library), LauncherItemKind.TILE,
                ContentCategory.LIBRARY, drawerCategory = DrawerCategory.READ
            )
        }
        allowedMap["tile_tasks"] = LauncherShortcut(
            "tile_tasks", app.getString(R.string.tile_tasks), LauncherItemKind.TILE,
            ContentCategory.TASKS, drawerCategory = DrawerCategory.LEARN
        )
        allowedMap["tool_parent"] = LauncherShortcut(
            "tool_parent", app.getString(R.string.parent_button), LauncherItemKind.SHORTCUT_PARENT,
            drawerCategory = DrawerCategory.LEARN
        )
        allowedMap["tool_teacher"] = LauncherShortcut(
            "tool_teacher", app.getString(R.string.teacher_button), LauncherItemKind.SHORTCUT_TEACHER,
            drawerCategory = DrawerCategory.LEARN
        )

        val approvedPkgNames = mutableListOf<String>()
        for (cfg in approvedConfigs) {
            if (!approvedPkgNames.contains(cfg.packageName)) {
                approvedPkgNames += cfg.packageName
            }
            val label = installedLaunchable[cfg.packageName] ?: cfg.displayName
            val locked = OverdueLockPolicy.isAppLocked(cfg, assignments, now)
            val id = "app_${cfg.packageName}"
            allowedMap[id] = LauncherShortcut(
                id = id,
                title = label,
                kind = LauncherItemKind.APP,
                packageName = cfg.packageName,
                locked = locked,
                drawerCategory = classifyAppCategory(cfg.packageName)
            )
        }

        val pageCount = layoutStore.getPageCount()
        val resolvedPages = List(pageCount) { pIdx ->
            layoutStore.getPageSlots(pIdx).map { cell ->
                when (cell) {
                    WorkspaceCell.Empty -> WorkspaceCell.Empty
                    is WorkspaceCell.ShortcutCell -> {
                        val valid = allowedMap[cell.item.id]
                        if (valid != null) WorkspaceCell.ShortcutCell(valid) else WorkspaceCell.Empty
                    }
                    is WorkspaceCell.FolderCell -> {
                        val validChildren = cell.items.mapNotNull { allowedMap[it.id] }
                        if (validChildren.isEmpty()) WorkspaceCell.Empty else cell.copy(items = validChildren)
                    }
                }
            }
        }

        // Keep newly approved third-party apps visible on Page 2 automatically if not already placed
        val placedIds = resolvedPages.flatten().flatMap { cell ->
            when (cell) {
                WorkspaceCell.Empty -> emptyList()
                is WorkspaceCell.ShortcutCell -> listOf(cell.item.id)
                is WorkspaceCell.FolderCell -> cell.items.map { it.id }
            }
        }.toMutableSet()

        val finalPages = resolvedPages.map { it.toMutableList() }.toMutableList()
        for (shortcut in allowedMap.values) {
            if (shortcut.kind == LauncherItemKind.APP && !placedIds.contains(shortcut.id)) {
                val emptyIdx = finalPages.last().indexOfFirst { it is WorkspaceCell.Empty }
                if (emptyIdx >= 0) {
                    finalPages.last()[emptyIdx] = WorkspaceCell.ShortcutCell(shortcut)
                    placedIds.add(shortcut.id)
                }
            }
        }

        val dockFallback = listOf("tile_videos", "tile_games", "tile_library", "tile_tasks")
        val dockItems = layoutStore.getDockIds()
            .mapNotNull { allowedMap[it] ?: if (it == "app_com.kidsos.settings") allowedMap["tile_tasks"] else null }
            .ifEmpty { dockFallback.mapNotNull { allowedMap[it] } }
            .distinctBy { it.id }
            .take(4)

        val recentItems = layoutStore.getRecentIds()
            .mapNotNull { allowedMap[it] }
            .take(4)

        val allDrawer = allowedMap.values.sortedBy { it.title.lowercase() }

        _uiState.value = HomeUiState(
            pages = finalPages,
            dockItems = dockItems,
            recentItems = recentItems,
            allDrawerItems = allDrawer,
            greeting = greeting,
            timeLeftMinutes = minsLeft,
            totalMinutes = totalMin,
            timeProgress = progress,
            pendingTasksCount = pendingCount,
            starsEarned = stars,
            timeUp = isTimeUp,
            overdueAssignments = overdue,
            approvedPackages = approvedPkgNames
        )
    }

    fun moveOrMerge(srcPage: Int, srcSlot: Int, dstPage: Int, dstSlot: Int) {
        layoutStore.moveOrMerge(srcPage, srcSlot, dstPage, dstSlot)
        refresh()
    }

    fun removeSlot(page: Int, slot: Int) {
        layoutStore.removeSlot(page, slot)
        refresh()
    }

    fun recordLaunch(itemId: String) {
        layoutStore.recordLaunch(itemId)
    }

    fun resolveShortcutDrawable(themedContext: Context, item: LauncherShortcut): Drawable {
        return when (item.kind) {
            LauncherItemKind.TILE, LauncherItemKind.SHORTCUT_PARENT, LauncherItemKind.SHORTCUT_TEACHER ->
                KidsIconThemer.getBuiltInTileIcon(themedContext, item.id, sizeDp = 56)
            LauncherItemKind.APP ->
                KidsIconThemer.getThemedAppIcon(themedContext, item.packageName ?: item.id, sizeDp = 56)
        }
    }

    fun resolveFolderDrawable(themedContext: Context, folder: WorkspaceCell.FolderCell): Drawable {
        val childIcons = folder.items.take(4).map { resolveShortcutDrawable(themedContext, it) }
        return AdaptiveIconHelper.createFolderPreviewIcon(themedContext, childIcons, sizeDp = 56)
    }

    private fun classifyAppCategory(pkg: String): DrawerCategory = when {
        pkg.contains("camera", ignoreCase = true) || pkg.contains("draw", ignoreCase = true) -> DrawerCategory.CREATE
        pkg.contains("calc", ignoreCase = true) || pkg.contains("settings", ignoreCase = true) -> DrawerCategory.LEARN
        pkg.contains("book", ignoreCase = true) || pkg.contains("read", ignoreCase = true) -> DrawerCategory.READ
        else -> DrawerCategory.PLAY
    }

    private fun queryInstalledLaunchablePackages(): Map<String, String> {
        val pm = app.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        val map = LinkedHashMap<String, String>()
        for (ri in resolved) {
            val pkg = ri.activityInfo?.packageName ?: continue
            val label = ri.loadLabel(pm)?.toString() ?: pkg
            if (!map.containsKey(pkg)) {
                map[pkg] = label
            }
        }
        return map
    }
}
