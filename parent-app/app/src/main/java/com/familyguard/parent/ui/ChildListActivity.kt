package com.familyguard.parent.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.ChildDto
import com.familyguard.parent.net.CreateChildRequest
import com.familyguard.parent.update.UpdateChecker
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

/**
 * Shows every child profile under this parent account. Tapping one opens
 * either PairingActivity (if the device hasn't been paired yet) or
 * ChildDashboardActivity; the FAB creates a new profile and immediately
 * shows its pairing code.
 */
class ChildListActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private lateinit var adapter: ChildAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var emptyStateText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        setContentView(R.layout.activity_child_list)
        UpdateChecker.checkAndPrompt(this)

        val recyclerView = findViewById<RecyclerView>(R.id.childrenList)
        emptyStateText = findViewById(R.id.emptyStateText)
        swipeRefresh = findViewById(R.id.swipeRefresh)

        adapter = ChildAdapter(emptyList()) { child ->
            if (child.paired == 1) openDashboard(child.id, child.name) else openPairing(child.id, child.name)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        swipeRefresh.setOnRefreshListener { refresh() }
        findViewById<FloatingActionButton>(R.id.addChildFab).setOnClickListener { promptCreateChild() }

        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        swipeRefresh.isRefreshing = true
        lifecycleScope.launch {
            runCatching { ApiClient.create(prefs).listChildren() }
                .onSuccess { children ->
                    adapter.submitList(children)
                    emptyStateText.visibility = if (children.isEmpty()) View.VISIBLE else View.GONE
                }
            swipeRefresh.isRefreshing = false
        }
    }

    private fun promptCreateChild() {
        val input = EditText(this)
        input.hint = "Child's name"
        AlertDialog.Builder(this)
            .setTitle("Add a child")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) createChild(name)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createChild(name: String) = lifecycleScope.launch {
        runCatching { ApiClient.create(prefs).createChild(CreateChildRequest(name)) }
            .onSuccess {
                refresh()
                openPairing(it.id, it.name)
            }
    }

    private fun openDashboard(childId: String, childName: String) {
        val intent = Intent(this, ChildDashboardActivity::class.java)
        intent.putExtra("childId", childId)
        intent.putExtra("childName", childName)
        startActivity(intent)
    }

    private fun openPairing(childId: String, childName: String) {
        val intent = Intent(this, PairingActivity::class.java)
        intent.putExtra("childId", childId)
        intent.putExtra("childName", childName)
        startActivity(intent)
    }
}
