package com.example.kyudo.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.kyudo.model.GithubReleaseUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object GithubAutoUpdater {
    const val RELEASES_API_URL =
        "https://api.github.com/repos/Kyudo-Tournament/Kyudo-Grand-Tournament-V2/releases/latest"
    const val APK_CACHE_FILENAME = "kyudo_update.apk"

    /**
     * Extracts the trailing build integer from a tag_name like "v1.0.101" -> 101.
     */
    fun extractTrailingBuildNumber(tagName: String): Int? {
        val match = Regex("(\\d+)\\s*$").find(tagName.trim())
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    /**
     * Queries GitHub Releases latest endpoint on Dispatchers.IO with a 5s timeout and User-Agent header.
     * Fails silently and returns null if offline or if no newer release is found.
     */
    suspend fun checkForUpdate(installedVersionCode: Int): GithubReleaseUpdate? =
        withContext(Dispatchers.IO) {
            try {
                val url = URL(RELEASES_API_URL)
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Kyudo-Grand-Tournament-Android")
                }

                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    connection.disconnect()
                    return@withContext null
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()

                val json = JSONObject(body)
                val tagName = json.optString("tag_name", "")
                val remoteBuild = extractTrailingBuildNumber(tagName) ?: return@withContext null

                if (remoteBuild <= installedVersionCode) {
                    return@withContext null
                }

                val assets = json.optJSONArray("assets") ?: return@withContext null
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                        apkUrl = downloadUrl
                        break
                    }
                }

                val finalApkUrl = apkUrl ?: return@withContext null
                val title = json.optString("name", "").ifBlank { "Release $tagName" }
                val notes = json.optString("body", "").ifBlank {
                    "New tournament update ($tagName) available for installation."
                }

                GithubReleaseUpdate(
                    tagName = tagName,
                    remoteBuildNumber = remoteBuild,
                    releaseTitle = title,
                    releaseNotes = notes,
                    apkDownloadUrl = finalApkUrl
                )
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Downloads the APK from browser_download_url to context.cacheDir/kyudo_update.apk,
     * reporting progress (0.0f..1.0f).
     */
    suspend fun downloadApkToCache(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        try {
            val targetFile = File(context.cacheDir, APK_CACHE_FILENAME)
            if (targetFile.exists()) {
                targetFile.delete()
            }

            val connection = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 15000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Kyudo-Grand-Tournament-Android")
            }

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                connection.disconnect()
                return@withContext null
            }

            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L

            connection.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
            connection.disconnect()
            onProgress(1f)
            targetFile
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Checks unknown-sources install permission and triggers FileProvider APK install intent.
     * Returns true if the install intent was launched, or false if the user was redirected to
     * ACTION_MANAGE_UNKNOWN_APP_SOURCES first.
     */
    fun installDownloadedApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                return false
            }
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }
}
