package com.familyguard.parent.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.familyguard.parent.R
import com.familyguard.parent.net.ChildDto

class ChildAdapter(
    private var children: List<ChildDto>,
    private val onClick: (ChildDto) -> Unit
) : RecyclerView.Adapter<ChildAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameText: TextView = view.findViewById(R.id.childNameText)
        val statusText: TextView = view.findViewById(R.id.childStatusText)
    }

    fun submitList(newChildren: List<ChildDto>) {
        children = newChildren
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_child, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val child = children[position]
        holder.nameText.text = child.name
        holder.statusText.text = if (child.paired == 1) "Device paired" else "Not paired yet — tap to get a pairing code"
        holder.itemView.setOnClickListener { onClick(child) }
    }

    override fun getItemCount(): Int = children.size
}
