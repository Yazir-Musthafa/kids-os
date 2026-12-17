package com.kidsos.launcher.ui.home

import android.content.ClipData
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.view.DragEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.kidsos.launcher.R
import kotlin.math.hypot

data class DragCellPayload(val page: Int, val slot: Int)

class WorkspacePagerAdapter(
    private val shortcutIconProvider: (LauncherShortcut) -> Drawable,
    private val folderIconProvider: (WorkspaceCell.FolderCell) -> Drawable,
    private val onShortcutTap: (LauncherShortcut) -> Unit,
    private val onFolderTap: (WorkspaceCell.FolderCell, page: Int, slot: Int) -> Unit,
    private val onShortcutLongPressMenu: (anchor: View, item: LauncherShortcut, page: Int, slot: Int) -> Unit,
    private val onEmptyLongPressMenu: (anchor: View) -> Unit,
    private val onMoveOrMerge: (srcPage: Int, srcSlot: Int, dstPage: Int, dstSlot: Int) -> Unit,
    private val onSwipeUpOpenDrawer: () -> Unit
) : RecyclerView.Adapter<WorkspacePagerAdapter.PageVH>() {

    private var pages: List<List<WorkspaceCell>> = emptyList()

    fun submitPages(newPages: List<List<WorkspaceCell>>) {
        pages = newPages
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageVH {
        val grid = LayoutInflater.from(parent.context)
            .inflate(R.layout.page_workspace_grid, parent, false) as GridLayout
        return PageVH(grid)
    }

    override fun onBindViewHolder(holder: PageVH, position: Int) {
        holder.bind(
            pageIndex = position,
            cells = pages[position],
            shortcutIconProvider = shortcutIconProvider,
            folderIconProvider = folderIconProvider,
            onShortcutTap = onShortcutTap,
            onFolderTap = onFolderTap,
            onShortcutLongPressMenu = onShortcutLongPressMenu,
            onEmptyLongPressMenu = onEmptyLongPressMenu,
            onMoveOrMerge = onMoveOrMerge,
            onSwipeUpOpenDrawer = onSwipeUpOpenDrawer
        )
    }

    override fun getItemCount(): Int = pages.size

    class PageVH(private val grid: GridLayout) : RecyclerView.ViewHolder(grid) {
        private val mainHandler = Handler(Looper.getMainLooper())

        fun bind(
            pageIndex: Int,
            cells: List<WorkspaceCell>,
            shortcutIconProvider: (LauncherShortcut) -> Drawable,
            folderIconProvider: (WorkspaceCell.FolderCell) -> Drawable,
            onShortcutTap: (LauncherShortcut) -> Unit,
            onFolderTap: (WorkspaceCell.FolderCell, Int, Int) -> Unit,
            onShortcutLongPressMenu: (View, LauncherShortcut, Int, Int) -> Unit,
            onEmptyLongPressMenu: (View) -> Unit,
            onMoveOrMerge: (Int, Int, Int, Int) -> Unit,
            onSwipeUpOpenDrawer: () -> Unit
        ) {
            grid.removeAllViews()
            val inflater = LayoutInflater.from(grid.context)
            val touchSlop = ViewConfiguration.get(grid.context).scaledTouchSlop

            for (slotIdx in 0 until HomeLayoutStore.PAGE_SIZE) {
                val cell = cells.getOrElse(slotIdx) { WorkspaceCell.Empty }
                val cellView = inflater.inflate(R.layout.item_home_icon, grid, false)
                val lp = GridLayout.LayoutParams(
                    GridLayout.spec(slotIdx / HomeLayoutStore.COLUMNS, 1f),
                    GridLayout.spec(slotIdx % HomeLayoutStore.COLUMNS, 1f)
                ).apply {
                    width = 0
                    height = 0
                }
                cellView.layoutParams = lp

                val ivIcon = cellView.findViewById<ImageView>(R.id.ivIcon)
                val ivLock = cellView.findViewById<ImageView>(R.id.ivLockBadge)
                val tvLabel = cellView.findViewById<TextView>(R.id.tvLabel)

                when (cell) {
                    WorkspaceCell.Empty -> {
                        ivIcon.setImageDrawable(null)
                        ivLock.visibility = View.GONE
                        tvLabel.text = ""
                    }
                    is WorkspaceCell.ShortcutCell -> {
                        ivIcon.setImageDrawable(shortcutIconProvider(cell.item))
                        ivLock.visibility = if (cell.item.locked) View.VISIBLE else View.GONE
                        tvLabel.text = cell.item.title
                    }
                    is WorkspaceCell.FolderCell -> {
                        ivIcon.setImageDrawable(folderIconProvider(cell))
                        ivLock.visibility = View.GONE
                        tvLabel.text = cell.title
                    }
                }

                // Drag target on every 5x5 cell
                cellView.setOnDragListener { v, event ->
                    when (event.action) {
                        DragEvent.ACTION_DRAG_ENTERED -> {
                            v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(120).start()
                            true
                        }
                        DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> {
                            v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                            true
                        }
                        DragEvent.ACTION_DROP -> {
                            v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                            val payload = event.localState as? DragCellPayload ?: return@setOnDragListener false
                            onMoveOrMerge(payload.page, payload.slot, pageIndex, slotIdx)
                            true
                        }
                        else -> true
                    }
                }

                // Unified touch handling: tap, swipe-up drawer, long-press popup, and drag-on-move
                var downX = 0f
                var downY = 0f
                var longPressed = false
                var dragStarted = false
                var drawerTriggered = false
                val longPressRunnable = Runnable {
                    longPressed = true
                    when (cell) {
                        WorkspaceCell.Empty -> onEmptyLongPressMenu(cellView)
                        is WorkspaceCell.ShortcutCell -> onShortcutLongPressMenu(cellView, cell.item, pageIndex, slotIdx)
                        is WorkspaceCell.FolderCell -> {
                            onShortcutLongPressMenu(
                                cellView,
                                LauncherShortcut(cell.id, cell.title, LauncherItemKind.TILE),
                                pageIndex,
                                slotIdx
                            )
                        }
                    }
                }

                cellView.setOnTouchListener { v, ev ->
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = ev.x
                            downY = ev.y
                            longPressed = false
                            dragStarted = false
                            drawerTriggered = false
                            mainHandler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = ev.x - downX
                            val dy = ev.y - downY
                            if (!longPressed && hypot(dx, dy) > touchSlop) {
                                mainHandler.removeCallbacks(longPressRunnable)
                                if (!drawerTriggered && dy < -touchSlop * 2.5f && kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.4f) {
                                    drawerTriggered = true
                                    onSwipeUpOpenDrawer()
                                    return@setOnTouchListener true
                                }
                            } else if (longPressed && !dragStarted && cell !is WorkspaceCell.Empty && hypot(dx, dy) > touchSlop) {
                                dragStarted = true
                                val clip = ClipData.newPlainText("kids_cell", "$pageIndex:$slotIdx")
                                v.startDragAndDrop(
                                    clip,
                                    View.DragShadowBuilder(ivIcon),
                                    DragCellPayload(pageIndex, slotIdx),
                                    0
                                )
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            mainHandler.removeCallbacks(longPressRunnable)
                            if (!longPressed && !dragStarted && !drawerTriggered) {
                                when (cell) {
                                    WorkspaceCell.Empty -> Unit
                                    is WorkspaceCell.ShortcutCell -> onShortcutTap(cell.item)
                                    is WorkspaceCell.FolderCell -> onFolderTap(cell, pageIndex, slotIdx)
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            mainHandler.removeCallbacks(longPressRunnable)
                            true
                        }
                        else -> false
                    }
                }

                grid.addView(cellView)
            }
        }
    }
}
