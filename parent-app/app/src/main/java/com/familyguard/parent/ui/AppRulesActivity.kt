package com.familyguard.parent.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.SetAppRuleRequest
import kotlinx.coroutines.launch

/** List of installed apps on the child device with a block switch and optional per-app daily limit. */
class AppRulesActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private lateinit var childId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        childId = intent.getStringExtra("childId")!!
        setContentView(R.layout.activity_app_rules)
        loadApps()
    }

    private fun loadApps() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getApps(childId) }
            .onSuccess { apps -> /* bind to RecyclerView; each row's switch -> setBlocked(pkg, checked) */ }
    }

    private fun setBlocked(packageName: String, blocked: Boolean) = lifecycleScope.launch {
        ApiClient.create(prefs).setAppRule(childId, packageName, SetAppRuleRequest(blocked, null))
    }
}
