package com.rafaqat.tok.config

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import com.rafaqat.tok.BuildConfig
import com.rafaqat.tok.data.model.RemoteAppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val latestVersionName: String,
    val latestVersionCode: Long,
    val updateUrl: String,
    val releaseNotes: String,
    val isForceUpdate: Boolean = false
)

object AppUpdateChecker {
    private const val TAG = "AppUpdateChecker"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val VERSION_PATTERNS = listOf(
        Regex("""Latest\s+Version\s+([0-9]+(?:\.[0-9]+)+)""", RegexOption.IGNORE_CASE),
        Regex(""""softwareVersion"\s*:\s*"([0-9]+(?:\.[0-9]+)+)"""", RegexOption.IGNORE_CASE),
        Regex(""""versionName"\s*:\s*"([0-9]+(?:\.[0-9]+)+)"""", RegexOption.IGNORE_CASE),
        Regex("""data-dt-version=["']([0-9]+(?:\.[0-9]+)+)["']""", RegexOption.IGNORE_CASE)
    )

    fun compareVersionNames(remote: String, local: String): Int {
        val cleanRemote = remote.trim().removePrefix("v").removePrefix("V")
        val cleanLocal = local.trim().removePrefix("v").removePrefix("V")
        if (cleanRemote.isBlank() || cleanLocal.isBlank()) return 0
        val rParts = cleanRemote.split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val lParts = cleanLocal.split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    fun checkFromRemoteConfig(
        remoteConfig: RemoteAppConfig,
        currentVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): AppUpdateInfo? {
        val codeNewer = remoteConfig.latestVersionCode > currentVersionCode
        val nameNewer = remoteConfig.latestVersionName.isNotBlank() &&
            compareVersionNames(remoteConfig.latestVersionName, currentVersionName) > 0
        if (!codeNewer && !nameNewer) return null

        val targetVersionName = remoteConfig.latestVersionName.ifBlank {
            if (codeNewer) "v${remoteConfig.latestVersionCode}" else currentVersionName
        }
        val url = remoteConfig.updateUrl.trim().ifBlank { PlayStoreLinkHelper.APP_STORE_URL }
        val notes = remoteConfig.updateMessage.trim().ifBlank {
            "A new version of Vibza ($targetVersionName) is ready on APKPure with live ads, bug fixes, and faster performance."
        }
        return AppUpdateInfo(
            latestVersionName = targetVersionName,
            latestVersionCode = maxOf(remoteConfig.latestVersionCode, currentVersionCode),
            updateUrl = url,
            releaseNotes = notes,
            isForceUpdate = remoteConfig.forceUpdate
        )
    }

    suspend fun checkLiveStoreUpdate(
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return@withContext null
        try {
            val req = Request.Builder()
                .url(PlayStoreLinkHelper.APP_STORE_URL)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val html = resp.body?.string().orEmpty()
                if (html.isBlank()) return@withContext null

                for (pattern in VERSION_PATTERNS) {
                    val found = pattern.find(html)?.groupValues?.getOrNull(1)?.trim()
                    if (!found.isNullOrBlank() && compareVersionNames(found, currentVersionName) > 0) {
                        return@withContext AppUpdateInfo(
                            latestVersionName = found,
                            latestVersionCode = BuildConfig.VERSION_CODE.toLong() + 1L,
                            updateUrl = PlayStoreLinkHelper.APP_STORE_URL,
                            releaseNotes = "Vibza v$found is now live on APKPure! Tap Update Now to download the latest release.",
                            isForceUpdate = false
                        )
                    }
                }
            }
            null
        } catch (t: Throwable) {
            Log.d(TAG, "APKPure update check skipped: ${t.message}")
            null
        }
    }

    fun openUpdateUrl(context: Context, url: String) {
        val cleanUrl = url.trim().ifBlank { PlayStoreLinkHelper.APP_STORE_URL }
        val normalized = if (cleanUrl.startsWith("http://", ignoreCase = true) ||
            cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            cleanUrl
        } else {
            "https://$cleanUrl"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open update page.", Toast.LENGTH_SHORT).show()
        }
    }
}
