package com.kidsos.launcher.ui.home

import android.content.Context
import android.content.SharedPreferences
import com.kidsos.launcher.domain.model.ContentCategory
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Presentation-layer persistence for 5x5 kids home pages, folders, dock slots, and recent apps.
 */
class HomeLayoutStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("kidsos_home_layout_v3", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(KEY_PAGES)) {
            seedDefaultWorkspace()
        }
    }

    fun getPageCount(): Int = loadRawPages().size.coerceAtLeast(2)

    fun getPageSlots(pageIndex: Int): List<WorkspaceCell> {
        val pages = loadRawPages()
        if (pageIndex !in pages.indices) return List(PAGE_SIZE) { WorkspaceCell.Empty }
        return pages[pageIndex]
    }

    fun getDockIds(): List<String> {
        val arr = JSONArray(prefs.getString(KEY_DOCK, "[]") ?: "[]")
        return List(arr.length()) { idx -> arr.getString(idx) }
    }

    fun getRecentIds(): List<String> {
        val raw = prefs.getString(KEY_RECENTS, null)
        if (raw.isNullOrBlank()) {
            return listOf("tile_videos", "tile_games", "tile_library", "tile_tasks")
        }
        val arr = JSONArray(raw)
        return List(arr.length()) { idx -> arr.getString(idx) }
    }

    fun recordLaunch(itemId: String) {
        val next = (listOf(itemId) + getRecentIds().filterNot { it == itemId }).take(4)
        val arr = JSONArray()
        next.forEach { arr.put(it) }
        prefs.edit().putString(KEY_RECENTS, arr.toString()).apply()
    }

    fun moveOrMerge(
        sourcePage: Int,
        sourceIndex: Int,
        targetPage: Int,
        targetIndex: Int
    ) {
        if (sourcePage == targetPage && sourceIndex == targetIndex) return
        val pages = loadMutablePages()
        if (sourcePage !in pages.indices || targetPage !in pages.indices) return
        if (sourceIndex !in 0 until PAGE_SIZE || targetIndex !in 0 until PAGE_SIZE) return

        val src = pages[sourcePage][sourceIndex]
        val dst = pages[targetPage][targetIndex]
        if (src is WorkspaceCell.Empty) return

        when {
            dst is WorkspaceCell.Empty -> {
                pages[targetPage][targetIndex] = src
                pages[sourcePage][sourceIndex] = WorkspaceCell.Empty
            }
            src is WorkspaceCell.ShortcutCell && dst is WorkspaceCell.ShortcutCell -> {
                val folder = WorkspaceCell.FolderCell(
                    id = "folder_${UUID.randomUUID().toString().take(6)}",
                    title = "My Folder",
                    items = listOf(dst.item, src.item)
                )
                pages[targetPage][targetIndex] = folder
                pages[sourcePage][sourceIndex] = WorkspaceCell.Empty
            }
            src is WorkspaceCell.ShortcutCell && dst is WorkspaceCell.FolderCell -> {
                val merged = (dst.items.filterNot { it.id == src.item.id } + src.item)
                pages[targetPage][targetIndex] = dst.copy(items = merged)
                pages[sourcePage][sourceIndex] = WorkspaceCell.Empty
            }
            else -> {
                pages[targetPage][targetIndex] = src
                pages[sourcePage][sourceIndex] = dst
            }
        }
        savePages(pages)
    }

    fun removeSlot(pageIndex: Int, slotIndex: Int) {
        val pages = loadMutablePages()
        if (pageIndex !in pages.indices || slotIndex !in 0 until PAGE_SIZE) return
        pages[pageIndex][slotIndex] = WorkspaceCell.Empty
        savePages(pages)
    }

    private fun seedDefaultWorkspace() {
        val page1 = MutableList<WorkspaceCell>(PAGE_SIZE) { WorkspaceCell.Empty }
        page1[0] = WorkspaceCell.ShortcutCell(shortcutStub("tile_videos"))
        page1[1] = WorkspaceCell.ShortcutCell(shortcutStub("tile_games"))
        page1[2] = WorkspaceCell.ShortcutCell(shortcutStub("tile_library"))
        page1[3] = WorkspaceCell.ShortcutCell(shortcutStub("tile_tasks"))
        page1[4] = WorkspaceCell.ShortcutCell(shortcutStub("app_com.android.camera2"))
        page1[5] = WorkspaceCell.ShortcutCell(shortcutStub("app_com.kidsos.settings"))
        page1[6] = WorkspaceCell.FolderCell(
            id = "folder_school_hub",
            title = "School Hub",
            items = listOf(
                shortcutStub("tile_library"),
                shortcutStub("tile_tasks"),
                shortcutStub("tool_parent"),
                shortcutStub("tool_teacher")
            )
        )
        page1[7] = WorkspaceCell.ShortcutCell(shortcutStub("tool_parent"))
        page1[8] = WorkspaceCell.ShortcutCell(shortcutStub("tool_teacher"))

        val page2 = MutableList<WorkspaceCell>(PAGE_SIZE) { WorkspaceCell.Empty }
        page2[0] = WorkspaceCell.ShortcutCell(shortcutStub("tile_videos"))
        page2[1] = WorkspaceCell.ShortcutCell(shortcutStub("tile_library"))
        page2[2] = WorkspaceCell.ShortcutCell(shortcutStub("tile_games"))
        page2[3] = WorkspaceCell.ShortcutCell(shortcutStub("tile_tasks"))
        page2[4] = WorkspaceCell.ShortcutCell(shortcutStub("app_com.android.calculator2"))

        savePages(listOf(page1, page2))

        val dockArr = JSONArray().apply {
            put("tile_videos")
            put("tile_games")
            put("tile_library")
            put("app_com.kidsos.settings")
        }
        prefs.edit().putString(KEY_DOCK, dockArr.toString()).apply()
    }

    private fun shortcutStub(id: String): LauncherShortcut = when (id) {
        "tile_videos" -> LauncherShortcut(id, "Videos", LauncherItemKind.TILE, ContentCategory.VIDEOS, drawerCategory = DrawerCategory.LEARN)
        "tile_games" -> LauncherShortcut(id, "Games", LauncherItemKind.TILE, ContentCategory.GAMES, drawerCategory = DrawerCategory.PLAY)
        "tile_library" -> LauncherShortcut(id, "Library", LauncherItemKind.TILE, ContentCategory.LIBRARY, drawerCategory = DrawerCategory.READ)
        "tile_tasks" -> LauncherShortcut(id, "My Tasks", LauncherItemKind.TILE, ContentCategory.TASKS, drawerCategory = DrawerCategory.LEARN)
        "tool_parent" -> LauncherShortcut(id, "Parent", LauncherItemKind.SHORTCUT_PARENT, drawerCategory = DrawerCategory.LEARN)
        "tool_teacher" -> LauncherShortcut(id, "Teacher", LauncherItemKind.SHORTCUT_TEACHER, drawerCategory = DrawerCategory.LEARN)
        else -> LauncherShortcut(
            id = id,
            title = id.removePrefix("app_"),
            kind = LauncherItemKind.APP,
            packageName = id.removePrefix("app_")
        )
    }

    private fun loadRawPages(): List<List<WorkspaceCell>> = loadMutablePages()

    private fun loadMutablePages(): MutableList<MutableList<WorkspaceCell>> {
        val raw = prefs.getString(KEY_PAGES, "[]") ?: "[]"
        val pagesArr = JSONArray(raw)
        val pages = mutableListOf<MutableList<WorkspaceCell>>()
        for (p in 0 until pagesArr.length()) {
            val slotArr = pagesArr.getJSONArray(p)
            val slots = MutableList<WorkspaceCell>(PAGE_SIZE) { WorkspaceCell.Empty }
            for (s in 0 until minOf(PAGE_SIZE, slotArr.length())) {
                val obj = slotArr.optJSONObject(s) ?: continue
                slots[s] = when (obj.optString("type")) {
                    "shortcut" -> WorkspaceCell.ShortcutCell(shortcutStub(obj.getString("id")))
                    "folder" -> {
                        val ids = obj.getJSONArray("items")
                        val list = List(ids.length()) { idx -> shortcutStub(ids.getString(idx)) }
                        WorkspaceCell.FolderCell(
                            id = obj.getString("id"),
                            title = obj.optString("title", "My Folder"),
                            items = list
                        )
                    }
                    else -> WorkspaceCell.Empty
                }
            }
            pages.add(slots)
        }
        return pages
    }

    private fun savePages(pages: List<List<WorkspaceCell>>) {
        val pagesArr = JSONArray()
        for (page in pages) {
            val slotArr = JSONArray()
            for (cell in page) {
                when (cell) {
                    WorkspaceCell.Empty -> slotArr.put(JSONObject.NULL)
                    is WorkspaceCell.ShortcutCell -> slotArr.put(
                        JSONObject().apply {
                            put("type", "shortcut")
                            put("id", cell.item.id)
                        }
                    )
                    is WorkspaceCell.FolderCell -> slotArr.put(
                        JSONObject().apply {
                            put("type", "folder")
                            put("id", cell.id)
                            put("title", cell.title)
                            put("items", JSONArray().apply { cell.items.forEach { put(it.id) } })
                        }
                    )
                }
            }
            pagesArr.put(slotArr)
        }
        prefs.edit().putString(KEY_PAGES, pagesArr.toString()).apply()
    }

    companion object {
        const val COLUMNS = 5
        const val ROWS = 5
        const val PAGE_SIZE = COLUMNS * ROWS
        private const val KEY_PAGES = "workspace_pages"
        private const val KEY_DOCK = "workspace_dock"
        private const val KEY_RECENTS = "recent_launches"
    }
}
