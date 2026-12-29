package com.familyguard.parent.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.familyguard.parent.R
import com.familyguard.parent.net.GeofenceDto

class GeofenceAdapter(
    private var geofences: List<GeofenceDto>
) : RecyclerView.Adapter<GeofenceAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.geofenceNameText)
        val radius: TextView = view.findViewById(R.id.geofenceRadiusText)
    }

    fun submitList(newGeofences: List<GeofenceDto>) {
        geofences = newGeofences
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_geofence, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val g = geofences[position]
        holder.name.text = g.name
        holder.radius.text = "${g.radius_meters} m radius"
    }

    override fun getItemCount(): Int = geofences.size
}
