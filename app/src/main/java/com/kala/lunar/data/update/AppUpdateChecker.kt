package com.kala.lunar.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.kala.lunar.BuildConfig
import com.kala.lunar.domain.model.AppUpdateInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Checks GitHub Releases (SenseGamein1/Kala) for newer signed APK builds,
 * downloads into cacheDir/updates/, and opens Android's Package Installer.
 * Always respects the user's Strict Offline / Air-Gap switch.
 */
@Singleton
class AppUpdateChecker @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun checkLatestRelease(strictOffline: Boolean): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        if (strictOffline) {
            return@withContext Result.failure(IllegalStateException("Strict Offline Mode is active. Turn it off in Vault to check updates."))
        }
        runCatching {
            val req = Request.Builder()
                .url(RELEASE_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Kala-Android/${BuildConfig.VERSION_NAME}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Update check HTTP ${resp.code}")
                val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty().removePrefix("v").trim()
                val body = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull ?: REPO_RELEASES_URL
                val apkUrl = obj["assets"]?.jsonArray?.firstOrNull { el ->
                    el.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.endsWith(".apk", true) == true
                }?.jsonObject?.get("browser_download_url")?.jsonPrimitive?.contentOrNull.orEmpty()

                val current = BuildConfig.VERSION_NAME.substringBefore("-").trim()
                if (tag.isNotBlank() && isNewerVersion(tag, current) && apkUrl.isNotBlank()) {
                    AppUpdateInfo(
                        latestVersion = tag,
                        releaseNotes = body.ifBlank { "New signed release available on GitHub." },
                        apkDownloadUrl = apkUrl,
                        htmlUrl = htmlUrl
                    )
                } else {
                    null
                }
            }
        }
    }

    suspend fun downloadAndPrepareInstall(
        update: AppUpdateInfo,
        strictOffline: Boolean,
        onProgress: (Float) -> Unit
    ): Result<Uri> = withContext(Dispatchers.IO) {
        if (strictOffline) return@withContext Result.failure(IllegalStateException("Strict Offline Mode blocks downloads."))
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val outFile = File(dir, "kala_${update.latestVersion}.apk")
            val req = Request.Builder().url(update.apkDownloadUrl).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val body = resp.body ?: error("Empty update package.")
                val total = body.contentLength()
                var read = 0L
                val buf = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    outFile.outputStream().use { output ->
                        while (true) {
                            val n = input.read(buf)
                            if (n == -1) break
                            output.write(buf, 0, n)
                            read += n
                            if (total > 0L) onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            onProgress(1f)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }

    fun launchInstaller(apkUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun isNewerVersion(remote: String, local: String): Boolean {
        val r = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val l = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val n = maxOf(r.size, l.size)
        for (i in 0 until n) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }

    companion object {
        const val RELEASE_API_URL = "https://api.github.com/repos/SenseGamein1/Kala/releases/latest"
        const val REPO_RELEASES_URL = "https://github.com/SenseGamein1/Kala/releases/latest"
        const val CREATOR_NAME = "Shreyansh Mishra"
        const val SUPPORT_EMAIL = "sensegamein@gmail.com"
        const val REPO_URL = "https://github.com/SenseGamein1/Kala"
    }
}
