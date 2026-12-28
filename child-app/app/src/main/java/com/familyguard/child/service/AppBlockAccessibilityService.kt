package com.familyguard.child.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.familyguard.child.data.DevicePrefs

/**
 * Watches which app comes to the foreground (via window-state-change events
 * only -- it does not request content-reading capability) and, if that
 * package is on the parent-set block list, sends the user back to the home
 * screen. The block list itself is cached locally from the last /config
 * sync so this works even with a flaky connection.
 */
class AppBlockAccessibilityService : AccessibilityService() {

    private lateinit var blockedPackagesCache: BlockedPackagesCache

    override fun onServiceConnected() {
        super.onServiceConnected()
        blockedPackagesCache = BlockedPackagesCache(DevicePrefs(this))
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (blockedPackagesCache.isBlocked(packageName)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onInterrupt() {}
}

/**
 * Tiny wrapper around a locally-cached, comma-separated package list so the
 * accessibility service doesn't need a network call on every window change.
 * MonitoringService refreshes this cache each sync cycle.
 */
class BlockedPackagesCache(private val prefs: DevicePrefs) {
    fun isBlocked(packageName: String): Boolean {
        // Placeholder -- wire this to a DataStore/SharedPreferences set that
        // MonitoringService.syncConfigAndReport() writes after each
        // GET /api/device/config call.
        return false
    }
}
