package com.familyguard.parent.ui

import android.os.Bundle
import android.preference.PreferenceManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.CreateGeofenceRequest
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shows the latest reported location on an osmdroid map (OpenStreetMap tiles
 * -- no Google Maps API key needed), plus the list of geofences and a form
 * to add a new one (tap the map, name it, set a radius).
 */
class LocationActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private lateinit var childId: String
    private lateinit var mapView: MapView
    private lateinit var geofenceAdapter: GeofenceAdapter
    private var pickedPoint: GeoPoint? = null
    private var locationMarker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this))
        Configuration.getInstance().userAgentValue = packageName
        super.onCreate(savedInstanceState)

        prefs = ParentPrefs(this)
        childId = intent.getStringExtra("childId")!!
        setContentView(R.layout.activity_location)

        mapView = findViewById(R.id.mapView)
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.controller.setZoom(15.0)
        mapView.controller.setCenter(GeoPoint(0.0, 0.0))

        val mapEventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                pickedPoint = p
                Toast.makeText(this@LocationActivity, "Point selected — tap \"Add here\" to create a geofence", Toast.LENGTH_SHORT).show()
                return true
            }

            override fun longPressHelper(p: GeoPoint): Boolean = false
        })
        mapView.overlays.add(mapEventsOverlay)

        val geofenceList = findViewById<RecyclerView>(R.id.geofenceList)
        geofenceAdapter = GeofenceAdapter(emptyList())
        geofenceList.layoutManager = LinearLayoutManager(this)
        geofenceList.adapter = geofenceAdapter

        findViewById<android.widget.Button>(R.id.addGeofenceButton).setOnClickListener { promptAddGeofence() }

        loadLatest()
        loadGeofences()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    private fun loadLatest() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getLatestLocation(childId) }
            .onSuccess { location ->
                val lastUpdatedText = findViewById<TextView>(R.id.lastUpdatedText)
                if (location == null) {
                    lastUpdatedText.text = "No location reported yet"
                    return@onSuccess
                }
                val point = GeoPoint(location.latitude, location.longitude)
                mapView.controller.setCenter(point)
                locationMarker?.let { mapView.overlays.remove(it) }
                locationMarker = Marker(mapView).apply {
                    position = point
                    title = "Last known location"
                }
                mapView.overlays.add(locationMarker)
                mapView.invalidate()
                val time = SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(location.recorded_at))
                lastUpdatedText.text = "Last updated $time"
            }
    }

    private fun loadGeofences() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).listGeofences(childId) }
            .onSuccess { geofences ->
                geofenceAdapter.submitList(geofences)
                mapView.overlays.removeAll { it is Polygon }
                geofences.forEach { g ->
                    val circle = Polygon(mapView).apply {
                        points = Polygon.pointsAsCircle(GeoPoint(g.latitude, g.longitude), g.radius_meters.toDouble())
                        title = g.name
                    }
                    mapView.overlays.add(circle)
                }
                mapView.invalidate()
            }
    }

    private fun promptAddGeofence() {
        val point = pickedPoint
        if (point == null) {
            Toast.makeText(this, "Tap a spot on the map first", Toast.LENGTH_SHORT).show()
            return
        }
        val nameInput = EditText(this).apply { hint = "Geofence name (e.g. Home, School)" }
        val radiusInput = EditText(this).apply {
            hint = "Radius in meters (e.g. 150)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 16, 48, 16)
            addView(nameInput)
            addView(radiusInput)
        }
        AlertDialog.Builder(this)
            .setTitle("Add geofence")
            .setView(container)
            .setPositiveButton("Create") { _, _ ->
                val name = nameInput.text.toString().trim()
                val radius = radiusInput.text.toString().toIntOrNull()
                if (name.isNotEmpty() && radius != null && radius > 0) {
                    addGeofence(name, point.latitude, point.longitude, radius)
                } else {
                    Toast.makeText(this, "Enter a name and a valid radius", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addGeofence(name: String, lat: Double, lng: Double, radius: Int) = lifecycleScope.launch {
        runCatching {
            ApiClient.create(prefs).createGeofence(
                childId, CreateGeofenceRequest(name, lat, lng, radius, alertOnArrive = true, alertOnLeave = true)
            )
        }.onSuccess {
            pickedPoint = null
            loadGeofences()
        }.onFailure {
            Toast.makeText(this@LocationActivity, "Couldn't create geofence", Toast.LENGTH_SHORT).show()
        }
    }
}
