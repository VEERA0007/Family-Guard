package com.familyguard.parent.update

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import com.familyguard.parent.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread

/**
 * Checks GitHub Releases for a newer build of this app and, if found, offers
 * to download and install it. There is no way for a normal sideloaded app to
 * silently replace itself on Android without root or device-owner status, so
 * this always asks the user to tap "Install" once the APK has downloaded --
 * that final tap opens the system package installer.
 *
 * Release workflow (see .github/workflows/android.yml): every push to main
 * that builds successfully publishes a GitHub Release tagged "latest" with
 * child-app.apk and parent-app.apk attached, named after a monotonically
 * increasing versionCode so this check is a simple integer comparison.
 */
object UpdateChecker {
    private const val RELEASES_API = "https://api.github.com/repos/VEERA0007/Family-Guard/releases/latest"
    private const val ASSET_NAME = "parent-app.apk"
    private val client = OkHttpClient()

    fun checkAndPrompt(activity: Activity) {
        thread {
            runCatching { fetchLatest() }.getOrNull()?.let { latest ->
                if (latest.versionCode > BuildConfig.VERSION_CODE) {
                    activity.runOnUiThread { promptInstall(activity, latest) }
                }
            }
        }
    }

    private data class LatestRelease(val versionCode: Int, val versionName: String, val downloadUrl: String)

    private fun fetchLatest(): LatestRelease? {
        val request = Request.Builder().url(RELEASES_API).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            val json = JSONObject(body)
            val tagName = json.optString("tag_name") // e.g. "build-42"
            val versionCode = tagName.substringAfterLast('-').toIntOrNull() ?: return null
            val assets = json.optJSONArray("assets") ?: return null
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("name") == ASSET_NAME) {
                    val url = asset.optString("browser_download_url")
                    return LatestRelease(versionCode, tagName, url)
                }
            }
            return null
        }
    }

    private fun promptInstall(activity: Activity, latest: LatestRelease) {
        AlertDialog.Builder(activity)
            .setTitle("Update available")
            .setMessage("A newer version of Family Guard Parent (${latest.versionName}) is ready. Download and install it now?")
            .setPositiveButton("Update") { _, _ -> downloadAndInstall(activity, latest) }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun downloadAndInstall(activity: Activity, latest: LatestRelease) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(activity, "Allow \"install unknown apps\" for Family Guard Parent, then try again", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}"))
            activity.startActivity(intent)
            return
        }

        Toast.makeText(activity, "Downloading update…", Toast.LENGTH_SHORT).show()
        thread {
            runCatching {
                val dir = File(activity.cacheDir, "updates").apply { mkdirs() }
                val file = File(dir, ASSET_NAME)
                val request = Request.Builder().url(latest.downloadUrl).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("download_failed_${response.code}")
                    FileOutputStream(file).use { out -> response.body?.byteStream()?.copyTo(out) }
                }
                file
            }.onSuccess { file ->
                activity.runOnUiThread { launchInstaller(activity, file) }
            }.onFailure {
                activity.runOnUiThread {
                    Toast.makeText(activity, "Update download failed. Try again later.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun launchInstaller(activity: Activity, file: File) {
        val uri: Uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(intent)
    }
}
