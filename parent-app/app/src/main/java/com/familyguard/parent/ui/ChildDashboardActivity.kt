package com.familyguard.parent.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.UpdateLimitsRequest
import kotlinx.coroutines.launch

/**
 * Per-child home screen: today's total screen time + top apps, a shortcut
 * into AppRulesActivity (block/allow + per-app limits), LocationActivity
 * (map + geofences), browsing history, and the daily limit / bedtime /
 * instant-block controls.
 */
class ChildDashboardActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private lateinit var childId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        childId = intent.getStringExtra("childId")!!
        setContentView(R.layout.activity_child_dashboard)
        loadUsage()
        loadAlerts()

        // Wire "App rules" row -> open AppRulesActivity(childId)
        // Wire "Location" row -> open LocationActivity(childId)
        // Wire instant-block switch -> toggleInstantBlock(checked)
    }

    private fun loadUsage() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getUsage(childId) }
            .onSuccess { /* bind it.totalMinutes + it.apps to the UI */ }
    }

    private fun loadAlerts() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getAlerts(childId) }
            .onSuccess { /* bind alert list, e.g. "New app installed: X" */ }
    }

    private fun toggleInstantBlock(enabled: Boolean) = lifecycleScope.launch {
        ApiClient.create(prefs).updateLimits(
            childId, UpdateLimitsRequest(null, null, null, enabled)
        )
    }

    private fun openAppRules() {
        startActivity(Intent(this, AppRulesActivity::class.java).putExtra("childId", childId))
    }

    private fun openLocation() {
        startActivity(Intent(this, LocationActivity::class.java).putExtra("childId", childId))
    }
}
