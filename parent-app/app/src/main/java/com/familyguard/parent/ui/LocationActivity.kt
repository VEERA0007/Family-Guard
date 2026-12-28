package com.familyguard.parent.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.CreateGeofenceRequest
import kotlinx.coroutines.launch

/**
 * Shows the latest reported location on an osmdroid map (OpenStreetMap tiles
 * -- no Google Maps API key needed), plus the list of geofences and a form
 * to add a new one (tap the map, name it, set a radius).
 */
class LocationActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private lateinit var childId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        childId = intent.getStringExtra("childId")!!
        setContentView(R.layout.activity_location)
        loadLatest()
        loadGeofences()
    }

    private fun loadLatest() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getLatestLocation(childId) }
            .onSuccess { /* drop a marker at it.latitude/it.longitude on the osmdroid MapView */ }
    }

    private fun loadGeofences() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).listGeofences(childId) }
            .onSuccess { /* draw a circle overlay per geofence */ }
    }

    private fun addGeofence(name: String, lat: Double, lng: Double, radius: Int) = lifecycleScope.launch {
        ApiClient.create(prefs).createGeofence(
            childId, CreateGeofenceRequest(name, lat, lng, radius, alertOnArrive = true, alertOnLeave = true)
        )
        loadGeofences()
    }
}
