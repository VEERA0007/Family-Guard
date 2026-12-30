package com.familyguard.child.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import com.familyguard.child.R
import com.familyguard.child.data.DevicePrefs
import com.familyguard.child.service.MonitoringService
import com.familyguard.child.update.UpdateChecker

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
        UpdateChecker.checkAndPrompt(this)

        findViewById<TextView>(R.id.sharedWithText).text =
            "Shared with: ${prefs.childName ?: "a parent account"}'s Family Guard parent app"

        findViewById<Button>(R.id.unpairButton).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Unpair this device?")
                .setMessage("Family Guard will stop sharing location, app usage and installed apps with the parent account.")
                .setPositiveButton("Unpair") { _, _ -> unpair() }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun unpair() {
        prefs.deviceToken = null
        stopService(Intent(this, MonitoringService::class.java))
        Toast.makeText(this, "This device is no longer monitored", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, SetupActivity::class.java))
        finish()
    }
}
