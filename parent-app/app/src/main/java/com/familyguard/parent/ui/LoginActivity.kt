package com.familyguard.parent.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.RegisterOrLoginRequest
import com.familyguard.parent.update.UpdateChecker
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.UnknownHostException
import retrofit2.HttpException

class LoginActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs
    private lateinit var serverUrlInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        setContentView(R.layout.activity_login)
        UpdateChecker.checkAndPrompt(this)

        serverUrlInput = findViewById(R.id.serverUrlInput)
        serverUrlInput.setText(prefs.serverBaseUrl)

        if (prefs.isLoggedIn) {
            goToChildList()
            return
        }

        val emailInput = findViewById<EditText>(R.id.emailInput)
        val passwordInput = findViewById<EditText>(R.id.passwordInput)
        // Pre-fill this account's own login so opening the app is a single tap.
        // The backend seeds this exact account on first run (see backend/src/db/seed.js).
        emailInput.setText("Veere.official199@gmail.com")
        passwordInput.setText("202701")

        findViewById<Button>(R.id.loginButton).setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            if (!saveServerUrl()) return@setOnClickListener
            if (email.isBlank() || password.isBlank()) {
                Toast.makeText(this, "Enter email and password", Toast.LENGTH_SHORT).show()
            } else {
                login(email, password)
            }
        }

        findViewById<Button>(R.id.registerButton).setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            if (!saveServerUrl()) return@setOnClickListener
            if (email.isBlank() || password.length < 8) {
                Toast.makeText(this, "Password must be at least 8 characters", Toast.LENGTH_SHORT).show()
            } else {
                register(email, password)
            }
        }
    }

    /** Returns false (and shows a Toast) if the server address field is empty or malformed. */
    private fun saveServerUrl(): Boolean {
        var url = serverUrlInput.text.toString().trim()
        if (url.isBlank()) {
            Toast.makeText(this, "Enter the backend server's address first", Toast.LENGTH_LONG).show()
            return false
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://$url"
        }
        if (!url.endsWith("/")) url = "$url/"
        serverUrlInput.setText(url)
        prefs.serverBaseUrl = url
        return true
    }

    private fun login(email: String, password: String) = lifecycleScope.launch {
        runCatching {
            ApiClient.create(prefs).login(RegisterOrLoginRequest(email, password))
        }.onSuccess {
            prefs.authToken = it.token
            goToChildList()
        }.onFailure { showNetworkOrAuthError(it, "Login") }
    }

    private fun register(email: String, password: String) = lifecycleScope.launch {
        runCatching {
            ApiClient.create(prefs).register(RegisterOrLoginRequest(email, password))
        }.onSuccess {
            prefs.authToken = it.token
            goToChildList()
        }.onFailure { showNetworkOrAuthError(it, "Registration") }
    }

    /**
     * "Login failed" with no further detail is the single most common support
     * question for this app -- it almost always means the phone can't reach
     * the server address entered above (wrong IP, backend not running, or
     * phone/server not on the same network), not a wrong password. Tell the
     * user which of those it is instead of a generic failure message.
     */
    private fun showNetworkOrAuthError(error: Throwable, action: String) {
        val message = when (error) {
            is UnknownHostException ->
                "Can't find that server address. Check it's typed correctly (e.g. http://192.168.1.10:4000/) and that your phone has internet/Wi-Fi on."
            is IOException ->
                "Couldn't reach the server at ${prefs.serverBaseUrl}. Make sure the backend is running and your phone can reach that address (same Wi-Fi network, or a public URL)."
            is HttpException ->
                if (error.code() == 401) "$action failed: wrong email or password."
                else "$action failed: server returned an error (${error.code()})."
            else -> "$action failed: ${error.message ?: "unknown error"}"
        }
        Toast.makeText(this@LoginActivity, message, Toast.LENGTH_LONG).show()
    }

    private fun goToChildList() {
        startActivity(Intent(this, ChildListActivity::class.java))
        finish()
    }
}
