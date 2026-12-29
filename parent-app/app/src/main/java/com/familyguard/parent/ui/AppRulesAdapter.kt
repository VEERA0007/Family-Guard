package com.familyguard.parent.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Switch
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.familyguard.parent.R
import com.familyguard.parent.net.AppWithRuleDto

/** Binds the installed-apps list in AppRulesActivity; each row's switch toggles blocked state. */
class AppRulesAdapter(
    private var apps: List<AppWithRuleDto>,
    private val onToggle: (AppWithRuleDto, Boolean) -> Unit
) : RecyclerView.Adapter<AppRulesAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val label: TextView = view.findViewById(R.id.appLabelText)
        val packageName: TextView = view.findViewById(R.id.appPackageText)
        val blockSwitch: Switch = view.findViewById(R.id.blockSwitch)
    }

    fun submitList(newApps: List<AppWithRuleDto>) {
        apps = newApps
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app_rule, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val app = apps[position]
        holder.label.text = app.app_label.ifBlank { app.package_name }
        holder.packageName.text = app.package_name
        holder.blockSwitch.setOnCheckedChangeListener(null)
        holder.blockSwitch.isChecked = app.blocked == 1
        holder.blockSwitch.setOnCheckedChangeListener { _, checked -> onToggle(app, checked) }
    }

    override fun getItemCount(): Int = apps.size
}
