package com.kidsos.launcher.ui.drawer

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import com.kidsos.launcher.R
import com.kidsos.launcher.ui.home.LauncherShortcut

class DrawerAppsAdapter(
    private val iconProvider: (LauncherShortcut) -> Drawable,
    private val onAppClick: (LauncherShortcut) -> Unit,
    private val onAppLongPress: (View, LauncherShortcut) -> Unit
) : RecyclerView.Adapter<DrawerAppsAdapter.AppVH>() {

    private var items: List<LauncherShortcut> = emptyList()

    fun submitList(newItems: List<LauncherShortcut>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun firstPositionForLetter(letter: String): Int {
        val target = letter.firstOrNull()?.uppercaseChar() ?: return 0
        val exact = items.indexOfFirst { it.title.firstOrNull()?.uppercaseChar() == target }
        if (exact >= 0) return exact
        val next = items.indexOfFirst { (it.title.firstOrNull()?.uppercaseChar() ?: 'Z') >= target }
        return if (next >= 0) next else (items.size - 1).coerceAtLeast(0)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppVH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_home_icon, parent, false)
        v.layoutParams = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (96 * parent.resources.displayMetrics.density).toInt()
        )
        return AppVH(v)
    }

    override fun onBindViewHolder(holder: AppVH, position: Int) {
        holder.bind(items[position], iconProvider, onAppClick, onAppLongPress)
    }

    override fun getItemCount(): Int = items.size

    class AppVH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivIcon)
        private val ivLock: ImageView = itemView.findViewById(R.id.ivLockBadge)
        private val tvLabel: TextView = itemView.findViewById(R.id.tvLabel)

        fun bind(
            item: LauncherShortcut,
            iconProvider: (LauncherShortcut) -> Drawable,
            onClick: (LauncherShortcut) -> Unit,
            onLongPress: (View, LauncherShortcut) -> Unit
        ) {
            ivIcon.setImageDrawable(iconProvider(item))
            ivLock.visibility = if (item.locked) View.VISIBLE else View.GONE
            tvLabel.text = item.title
            tvLabel.setShadowLayer(0f, 0f, 0f, 0)
            tvLabel.setTextColor(
                MaterialColors.getColor(
                    itemView,
                    com.google.android.material.R.attr.colorOnSurface,
                    0xFF1B1B1F.toInt()
                )
            )

            itemView.setOnClickListener { onClick(item) }
            itemView.setOnLongClickListener {
                onLongPress(itemView, item)
                true
            }
        }
    }
}
