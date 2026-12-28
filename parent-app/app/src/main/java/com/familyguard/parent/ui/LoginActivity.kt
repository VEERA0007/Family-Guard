package com.familyguard.parent.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.familyguard.parent.R
import com.familyguard.parent.data.ParentPrefs
import com.familyguard.parent.net.ApiClient
import com.familyguard.parent.net.RegisterOrLoginRequest
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var prefs: ParentPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = ParentPrefs(this)
        setContentView(R.layout.activity_login)

        if (prefs.isLoggedIn) {
            goToChildList()
            return
        }
        // Wire emailInput/passwordInput + loginButton -> login(email, password)
        // and registerButton -> register(email, password)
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
