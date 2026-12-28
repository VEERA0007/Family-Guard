package com.familyguard.child.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.familyguard.child.R
import com.familyguard.child.data.DevicePrefs
import com.familyguard.child.service.MonitoringService

/**
 * The one screen this device's own user (the child) can always reach: it
 * states plainly that monitoring is active, what is shared, who set it up,
 * and gives an "Unpair this device" action. Transparency here is what keeps
 * this a disclosed family tool rather than covert tracking software.
 */
class StatusActivity : AppCompatActivity() {

    private lateinit var prefs: DevicePrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = DevicePrefs(this)
        setContentView(R.layout.activity_status)

        // Wire up TextViews to show: prefs.childName, "Paired" state, and a
        // static list of what's shared (installed apps, screen time by app,
        // location every ~10 min, blocked apps/sites set by the parent).
        // Wire the "Unpair" button to unpair().
    }

    private fun unpair() {
        prefs.deviceToken = null
        stopService(Intent(this, MonitoringService::class.java))
        Toast.makeText(this, "This device is no longer monitored", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, SetupActivity::class.java))
        finish()
    }
}
