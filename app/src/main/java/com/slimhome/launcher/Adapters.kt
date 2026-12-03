package com.slimhome.launcher

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class GridItem(
    val key: String,
    val label: String,
    val icon: Drawable,
    val isFolder: Boolean = false
)

class GridAdapter(
    val items: MutableList<GridItem>,
    private val showLabels: Boolean,
    private val onClick: (GridItem, View) -> Unit,
    private val onLongClick: (GridItem, View) -> Unit
) : RecyclerView.Adapter<GridAdapter.VH>() {

    private var itemWidthPx = -1

    /** Ancho fijo para el dock (fila horizontal). -1 = ancho normal de la cuadrícula. */
    fun setItemWidth(px: Int) {
        if (itemWidthPx != px) {
            itemWidthPx = px
            notifyDataSetChanged()
        }
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.itemIcon)
        val label: TextView = view.findViewById(R.id.itemLabel)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        if (itemWidthPx > 0) {
            view.layoutParams.width = itemWidthPx
        }
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        if (itemWidthPx > 0) {
            holder.itemView.layoutParams.width = itemWidthPx
        }
        val item = items[position]
        holder.icon.setImageDrawable(item.icon)
        holder.label.text = item.label
        holder.label.visibility = if (showLabels) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener { onClick(item, it) }
        holder.itemView.setOnLongClickListener {
            onLongClick(item, it)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    fun move(from: Int, to: Int) {
        if (from == to || from !in items.indices || to !in items.indices) return
        val item = items.removeAt(from)
        items.add(to, item)
        notifyItemMoved(from, to)
    }
}

class DrawerAdapter(
    private val items: List<AppInfo>,
    private val onClick: (AppInfo, View) -> Unit,
    private val onLongClick: (AppInfo, View) -> Unit
) : RecyclerView.Adapter<DrawerAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.itemIcon)
        val label: TextView = view.findViewById(R.id.itemLabel)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_drawer_row, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = items[position]
        holder.icon.setImageDrawable(app.icon)
        holder.label.text = app.label
        holder.itemView.setOnClickListener { onClick(app, it) }
        holder.itemView.setOnLongClickListener {
            onLongClick(app, it)
            true
        }
    }

    override fun getItemCount(): Int = items.size
}
