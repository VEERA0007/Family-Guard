package com.familyguard.parent.ui

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.AppWithRuleDto
import com.familyguard.parent.net.SetAppRuleRequest
import kotlinx.coroutines.launch

/** List of installed apps on the child device with a block switch and optional per-app daily limit. */
class AppRulesActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private lateinit var childId: String
    private lateinit var adapter: AppRulesAdapter
    private lateinit var emptyText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        childId = intent.getStringExtra("childId")!!
        setContentView(R.layout.activity_app_rules)

        emptyText = findViewById(R.id.emptyAppsText)
        val recyclerView = findViewById<RecyclerView>(R.id.appRulesList)
        adapter = AppRulesAdapter(emptyList()) { app, checked -> setBlocked(app, checked) }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        loadApps()
    }

    private fun loadApps() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).getApps(childId) }
            .onSuccess { apps ->
                adapter.submitList(apps)
                emptyText.visibility = if (apps.isEmpty()) View.VISIBLE else View.GONE
            }
    }

    private fun setBlocked(app: AppWithRuleDto, blocked: Boolean) = lifecycleScope.launch {
        runCatching {
            ApiClient.create(prefs).setAppRule(
                childId, app.package_name, SetAppRuleRequest(blocked, app.daily_limit_minutes)
            )
        }
    }
}
