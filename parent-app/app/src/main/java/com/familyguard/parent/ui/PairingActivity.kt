package com.familyguard.parent.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Shows the 6-digit code (valid 10 minutes) to type into the child app. */
class PairingActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private var childId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pairing)

        prefs = ParentPrefs(this)
        childId = intent.getStringExtra("childId")
        val childName = intent.getStringExtra("childName")

        val titleText = findViewById<TextView>(R.id.childNameTitle)
        titleText.text = childName ?: "Pair this device"

        findViewById<Button>(R.id.newCodeButton).setOnClickListener { requestNewCode() }

        requestNewCode()
    }

    private fun requestNewCode() {
        val id = childId ?: return
        val codeText = findViewById<TextView>(R.id.pairingCodeText)
        val expiryText = findViewById<TextView>(R.id.expiryText)

        lifecycleScope.launch {
            runCatching { ApiClient.create(prefs).createPairingCode(id) }
                .onSuccess { response ->
                    codeText.text = response.code
                    val expiryDate = Date(response.expiresAt)
                    expiryText.text = "Code expires at ${SimpleDateFormat("h:mm a", Locale.US).format(expiryDate)}"
                }
                .onFailure {
                    Toast.makeText(this@PairingActivity, "Couldn't generate a code. Try again.", Toast.LENGTH_SHORT).show()
                }
        }
    }
}
