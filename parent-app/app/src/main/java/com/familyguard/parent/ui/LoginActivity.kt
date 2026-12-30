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

class LoginActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        setContentView(R.layout.activity_login)
        UpdateChecker.checkAndPrompt(this)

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
            if (email.isBlank() || password.isBlank()) {
                Toast.makeText(this, "Enter email and password", Toast.LENGTH_SHORT).show()
            } else {
                login(email, password)
            }
        }

        findViewById<Button>(R.id.registerButton).setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            if (email.isBlank() || password.length < 8) {
                Toast.makeText(this, "Password must be at least 8 characters", Toast.LENGTH_SHORT).show()
            } else {
                register(email, password)
            }
        }
    }

    private fun login(email: String, password: String) = lifecycleScope.launch {
        runCatching {
            ApiClient.create(prefs).login(RegisterOrLoginRequest(email, password))
        }.onSuccess {
            prefs.authToken = it.token
            goToChildList()
        }.onFailure {
            Toast.makeText(this@LoginActivity, "Login failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun register(email: String, password: String) = lifecycleScope.launch {
        runCatching {
            ApiClient.create(prefs).register(RegisterOrLoginRequest(email, password))
        }.onSuccess {
            prefs.authToken = it.token
            goToChildList()
        }.onFailure {
            Toast.makeText(this@LoginActivity, "Registration failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun goToChildList() {
        startActivity(Intent(this, ChildListActivity::class.java))
        finish()
    }
}
