package com.familyguard.parent.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.ChildDto
import com.familyguard.parent.net.CreateChildRequest
import kotlinx.coroutines.launch

/**
 * Shows every child profile under this parent account. Tapping one opens
 * ChildDashboardActivity; a "+" action creates a new profile and immediately
 * shows its pairing code (see PairingActivity) for the child device.
 */
class ChildListActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private var children: List<ChildDto> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        setContentView(R.layout.activity_child_list)
        refresh()
        // Wire a RecyclerView to `children`, item click -> openDashboard(child.id),
        // and an "add child" FAB -> createChild(name).
    }

    private fun refresh() = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).listChildren() }
            .onSuccess { children = it /* notify adapter */ }
    }

    private fun createChild(name: String) = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).createChild(CreateChildRequest(name)) }
            .onSuccess {
                refresh()
                val intent = Intent(this@ChildListActivity, PairingActivity::class.java)
                intent.putExtra("childId", it.id)
                intent.putExtra("childName", it.name)
                startActivity(intent)
            }
    }

    private fun openDashboard(childId: String, childName: String) {
        val intent = Intent(this, ChildDashboardActivity::class.java)
        intent.putExtra("childId", childId)
        intent.putExtra("childName", childName)
        startActivity(intent)
    }
}
