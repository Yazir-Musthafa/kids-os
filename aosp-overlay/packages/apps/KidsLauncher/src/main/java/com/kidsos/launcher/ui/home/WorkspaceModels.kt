package com.kidsos.launcher.ui.home

import com.kidsos.launcher.domain.model.ContentCategory

enum class LauncherItemKind {
    TILE,
    APP,
    SHORTCUT_PARENT,
    SHORTCUT_TEACHER
}

enum class DrawerCategory(val label: String) {
    ALL("All"),
    LEARN("Learn"),
    PLAY("Play"),
    CREATE("Create"),
    READ("Read")
}

data class LauncherShortcut(
    val id: String,
    val title: String,
    val kind: LauncherItemKind,
    val category: ContentCategory? = null,
    val packageName: String? = null,
    val locked: Boolean = false,
    val drawerCategory: DrawerCategory = DrawerCategory.PLAY
)

sealed class WorkspaceCell {
    data object Empty : WorkspaceCell()
    data class ShortcutCell(val item: LauncherShortcut) : WorkspaceCell()
    data class FolderCell(
        val id: String,
        val title: String,
        val items: List<LauncherShortcut>
    ) : WorkspaceCell()
}
