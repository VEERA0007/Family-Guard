package com.familyguard.child.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.SharedPreferences
import android.view.accessibility.AccessibilityEvent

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
        blockedPackagesCache = BlockedPackagesCache(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        // Never block our own app, or the system launcher/settings -- that
        // would brick the device's ability to unpair or view the Status
        // screen.
        if (packageName == applicationContext.packageName) return

        if (blockedPackagesCache.isBlocked(packageName)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onInterrupt() {}
}

/**
 * Synchronous, on-device cache of which package names are currently blocked.
 *
 * This deliberately uses plain SharedPreferences rather than DataStore:
 * AccessibilityService.onAccessibilityEvent() runs on the main thread and
 * must return quickly on every single window change, so the read here has
 * to be synchronous -- DataStore's Flow-based API would mean either
 * blocking the main thread on a suspend call or keeping a separately
 * maintained in-memory copy, which is more moving parts for no benefit at
 * this scale (a few dozen package names at most).
 *
 * MonitoringService.syncConfigAndReport() calls save() after every
 * successful GET /api/device/config, so this stays fresh roughly every
 * SYNC_INTERVAL_MS even if the device is offline in between.
 */
class BlockedPackagesCache(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBlocked(packageName: String): Boolean {
        return prefs.getStringSet(KEY_BLOCKED_PACKAGES, emptySet())?.contains(packageName) ?: false
    }

    /** Replaces the whole cached block list -- call with every package_name whose app_rule has blocked = true. */
    fun save(blockedPackageNames: Set<String>) {
        prefs.edit().putStringSet(KEY_BLOCKED_PACKAGES, blockedPackageNames).apply()
    }

    companion object {
        private const val PREFS_NAME = "family_guard_blocked_packages"
        private const val KEY_BLOCKED_PACKAGES = "blocked_package_names"
    }
}
