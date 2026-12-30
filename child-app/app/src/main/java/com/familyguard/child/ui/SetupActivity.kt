package com.familyguard.child.ui

import android.Manifest
import android.app.AppOpsManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.familyguard.child.R
import com.familyguard.child.data.DevicePrefs
import com.familyguard.child.net.ApiClient
import com.familyguard.child.net.PairRequest
import com.familyguard.child.service.MonitoringService
import com.familyguard.child.update.UpdateChecker
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import java.io.IOException
import java.net.UnknownHostException
import retrofit2.HttpException

/**
 * First-run flow:
 *  1. Enter the 6-digit pairing code shown in the parent app.
 *  2. Grant usage-access, location, notification and accessibility permissions,
 *     each with an explanation of what it's used for -- no permission is
 *     requested silently.
 *  3. Start the always-on MonitoringService and hand off to StatusActivity,
 *     which is the screen this device's user can open any time to see
 *     exactly what is being shared and to unpair.
 */
class SetupActivity : AppCompatActivity() {

    private lateinit var prefs: DevicePrefs
    private lateinit var serverUrlInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = DevicePrefs(this)
        setContentView(R.layout.activity_setup)
        UpdateChecker.checkAndPrompt(this)

        serverUrlInput = findViewById(R.id.serverUrlInput)
        serverUrlInput.setText(prefs.serverBaseUrl)

        if (prefs.isPaired) {
            goToStatus()
            return
        }

        val codeInput = findViewById<EditText>(R.id.codeInput)
        val pairButton = findViewById<Button>(R.id.pairButton)

        pairButton.setOnClickListener {
            val code = codeInput.text.toString().trim()
            if (!saveServerUrl()) return@setOnClickListener
            if (code.length != 6) {
                Toast.makeText(this, "Enter the 6-digit code from the parent app", Toast.LENGTH_SHORT).show()
            } else {
                pairButton.isEnabled = false
                pairDevice(code)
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

    private fun pairDevice(code: String) {
        lifecycleScope.launch {
            runCatching {
                val api = ApiClient.create(prefs)
                val response = api.pair(PairRequest(code))
                prefs.deviceToken = response.deviceToken
                prefs.childName = response.childName
            }.onSuccess {
                requestRuntimePermissions()
            }.onFailure { error ->
                Toast.makeText(this@SetupActivity, pairingErrorMessage(error), Toast.LENGTH_LONG).show()
                findViewById<Button>(R.id.pairButton).isEnabled = true
            }
        }
    }

    /**
     * A generic "invalid or expired code" message hides the most common real
     * cause: this phone simply can't reach the server address entered above
     * (wrong IP, backend not running, or not on the same network as it).
     */
    private fun pairingErrorMessage(error: Throwable): String = when (error) {
        is UnknownHostException ->
            "Can't find that server address. Check it's typed correctly (e.g. http://192.168.1.10:4000/) and that this phone has internet/Wi-Fi on."
        is IOException ->
            "Couldn't reach the server at ${prefs.serverBaseUrl}. Make sure the backend is running and this phone can reach that address (same Wi-Fi network, or a public URL)."
        is HttpException ->
            if (error.code() == 404 || error.code() == 400) "That code is invalid or has expired -- get a new one from the parent app."
            else "Pairing failed: server returned an error (${error.code()})."
        else -> "Pairing failed: ${error.message ?: "unknown error"}"
    }

    private fun requestRuntimePermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        ActivityCompat.requestPermissions(this, permissions.toTypedArray(), REQUEST_CODE_PERMISSIONS)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            promptUsageAccessIfNeeded()
        }
    }

    private fun promptUsageAccessIfNeeded() {
        if (!hasUsageAccess()) {
            Toast.makeText(this, "Please allow usage access so screen-time reports work", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        } else {
            finishSetup()
        }
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun finishSetup() {
        // Accessibility service (for app blocking) still needs an explicit,
        // user-visible toggle in system Settings -- it cannot be auto-enabled.
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        MonitoringService.start(this)
        goToStatus()
    }

    private fun goToStatus() {
        startActivity(Intent(this, StatusActivity::class.java))
        finish()
    }

    companion object {
        private const val REQUEST_CODE_PERMISSIONS = 42
    }
}
