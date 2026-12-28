package com.familyguard.child.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.familyguard.child.data.DevicePrefs

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (DevicePrefs(context).isPaired) {
                MonitoringService.start(context)
            }
        }
    }
}
