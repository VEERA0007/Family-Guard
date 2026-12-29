package com.familyguard.parent.ui

import android.content.Intent
import android.os.Bundle
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.AlertDto
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.UpdateLimitsRequest
import com.familyguard.parent.net.UsageAppDto
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Per-child home screen: today's total screen time + top apps, a shortcut
 * into AppRulesActivity (block/allow + per-app limits), LocationActivity
 * (map + geofences), browsing history, and the daily limit / bedtime /
 * instant-block controls.
 */
class ChildDashboardActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private lateinit var childId: String
    private var suppressSwitchCallback = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        childId = intent.getStringExtra("childId")!!
        val childName = intent.getStringExtra("childName")
        setContentView(R.layout.activity_child_dashboard)

        findViewById<TextView>(R.id.childNameHeader).text = childName ?: "Child"

        findViewById<android.widget.Button>(R.id.appRulesButton).setOnClickListener { openAppRules() }
        findViewById<android.widget.Button>(R.id.locationButton).setOnClickListener { openLocation() }

        findViewById<Switch>(R.id.instantBlockSwitch).setOnCheckedChangeListener { _: CompoundButton, checked: Boolean ->
            if (!suppressSwitchCallback) toggleInstantBlock(checked)
        }

        loadLimits()
        loadUsage()
        loadAlerts()
    }

    override fun onResume() {
        super.onResume()
        loadUsage()
        loadAlerts()
    }

    private fun loadLimits() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getLimits(childId) }
            .onSuccess { limits ->
                suppressSwitchCallback = true
                findViewById<Switch>(R.id.instantBlockSwitch).isChecked = limits.instant_block == 1
                suppressSwitchCallback = false
            }
    }

    private fun loadUsage() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getUsage(childId) }
            .onSuccess { usage ->
                findViewById<TextView>(R.id.totalMinutesText).text = "Today: ${usage.totalMinutes} min"
                val container = findViewById<LinearLayout>(R.id.topAppsContainer)
                container.removeAllViews()
                usage.apps.sortedByDescending { it.minutes }.take(5).forEach { app: UsageAppDto ->
                    val row = TextView(this@ChildDashboardActivity)
                    row.text = "${app.package_name} — ${app.minutes} min"
                    row.setPadding(0, 4, 0, 4)
                    container.addView(row)
                }
                if (usage.apps.isEmpty()) {
                    val row = TextView(this@ChildDashboardActivity)
                    row.text = "No app usage reported yet"
                    row.setTextColor(0xFF888888.toInt())
                    container.addView(row)
                }
            }
    }

    private fun loadAlerts() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getAlerts(childId) }
            .onSuccess { alerts ->
                val container = findViewById<LinearLayout>(R.id.alertsContainer)
                container.removeAllViews()
                if (alerts.isEmpty()) {
                    val row = TextView(this@ChildDashboardActivity)
                    row.text = "No alerts"
                    row.setTextColor(0xFF888888.toInt())
                    container.addView(row)
                } else {
                    alerts.take(10).forEach { alert: AlertDto ->
                        val row = TextView(this@ChildDashboardActivity)
                        val time = SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(alert.created_at))
                        row.text = "${alert.message} ($time)"
                        row.setPadding(0, 4, 0, 4)
                        container.addView(row)
                    }
                }
            }
    }

    private fun toggleInstantBlock(enabled: Boolean) = lifecycleScope.launch {
        runCatching {
            ApiClient.create(prefs).updateLimits(
                childId, UpdateLimitsRequest(null, null, null, enabled)
            )
        }
    }

    private fun openAppRules() {
        startActivity(Intent(this, AppRulesActivity::class.java).putExtra("childId", childId))
    }

    private fun openLocation() {
        startActivity(Intent(this, LocationActivity::class.java).putExtra("childId", childId))
    }
}
