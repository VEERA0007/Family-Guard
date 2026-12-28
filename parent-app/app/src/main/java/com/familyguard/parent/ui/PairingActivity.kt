package com.familyguard.parent.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import kotlinx.coroutines.launch

/** Shows the 6-digit code (valid 10 minutes) to type into the child app. */
class PairingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pairing)
        val childId = intent.getStringExtra("childId") ?: return
        val prefs = ParentPrefs(this)

        lifecycleScope.launch {
            runCatching { ApiClient.create(prefs).createPairingCode(childId) }
                .onSuccess { /* show it.code and a countdown to it.expiresAt in the layout */ }
        }
    }
}
