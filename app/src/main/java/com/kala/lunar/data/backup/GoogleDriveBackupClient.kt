package com.kala.lunar.data.backup

import android.app.PendingIntent
import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

sealed class DriveAuthState {
    data class Authorized(val accessToken: String) : DriveAuthState()
    data class NeedsResolution(val pendingIntent: PendingIntent) : DriveAuthState()
    data class Error(val message: String) : DriveAuthState()
}

@Singleton
class GoogleDriveBackupClient @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        const val FOLDER_NAME = "Kala_Backups"
        const val FILE_NAME = "Kala_Cycle_Journal.md"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun requestDriveToken(): DriveAuthState = suspendCancellableCoroutine { cont ->
        val authClient = Identity.getAuthorizationClient(context)
        val req = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()
        authClient.authorize(req)
            .addOnSuccessListener { result ->
                when {
                    result.hasResolution() && result.pendingIntent != null ->
                        cont.resume(DriveAuthState.NeedsResolution(result.pendingIntent!!))
                    !result.accessToken.isNullOrBlank() ->
                        cont.resume(DriveAuthState.Authorized(result.accessToken!!))
                    else ->
                        cont.resume(DriveAuthState.Error("No Drive access token returned. Verify OAuth client setup."))
                }
            }
            .addOnFailureListener { e ->
                cont.resume(DriveAuthState.Error(e.localizedMessage ?: "Google authorization failed"))
            }
    }

    suspend fun uploadMarkdownJournal(
        accessToken: String,
        markdownContent: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = findOrCreateFolder(accessToken)
            val existingFileId = findFileInFolder(accessToken, folderId, FILE_NAME)
            if (existingFileId != null) {
                val url = "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=media"
                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .patch(markdownContent.toRequestBody("text/markdown; charset=utf-8".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Drive update failed (${resp.code}): ${resp.body?.string()}")
                }
                existingFileId
            } else {
                val metadata = buildJsonObject {
                    put("name", FILE_NAME)
                    put("mimeType", "text/markdown")
                    putJsonArray("parents") { add(kotlinx.serialization.json.JsonPrimitive(folderId)) }
                }.toString()
                val multipart = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(metadata.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .addPart(markdownContent.toRequestBody("text/markdown; charset=utf-8".toMediaType()))
                    .build()
                val req = Request.Builder()
                    .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
                    .header("Authorization", "Bearer $accessToken")
                    .post(multipart)
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Drive upload failed (${resp.code}): $body")
                    json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.content ?: "uploaded"
                }
            }
        }
    }

    suspend fun downloadMarkdownJournal(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = findFolder(accessToken)
                ?: error("Folder '$FOLDER_NAME' not found in Drive.")
            val fileId = findFileInFolder(accessToken, folderId, FILE_NAME)
                ?: error("Backup file '$FILE_NAME' not found in Drive.")
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("Drive download failed (${resp.code}): $body")
                body
            }
        }
    }

    suspend fun uploadNamedBytes(
        accessToken: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = findOrCreateFolder(accessToken)
            val existingFileId = findFileInFolder(accessToken, folderId, fileName)
            if (existingFileId != null) {
                val url = "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=media"
                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .patch(bytes.toRequestBody(mimeType.toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Drive update failed (${resp.code})")
                }
                existingFileId
            } else {
                val metadata = buildJsonObject {
                    put("name", fileName)
                    put("mimeType", mimeType)
                    putJsonArray("parents") { add(kotlinx.serialization.json.JsonPrimitive(folderId)) }
                }.toString()
                val multipart = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(metadata.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .addPart(bytes.toRequestBody(mimeType.toMediaType()))
                    .build()
                val req = Request.Builder()
                    .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
                    .header("Authorization", "Bearer $accessToken")
                    .post(multipart)
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Drive upload failed (${resp.code}): $body")
                    json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.content ?: "uploaded"
                }
            }
        }
    }

    suspend fun downloadNamedBytes(
        accessToken: String,
        fileName: String
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = findFolder(accessToken)
                ?: error("Folder '$FOLDER_NAME' not found in Drive.")
            val fileId = findFileInFolder(accessToken, folderId, fileName)
                ?: error("File '$fileName' not found in Drive.")
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Drive download failed (${resp.code})")
                resp.body?.bytes() ?: error("Empty Drive file.")
            }
        }
    }

    private fun findFolder(token: String): String? {
        val q = "name='$FOLDER_NAME' and mimeType='application/vnd.google-apps.folder' and trashed=false"
        val encoded = URLEncoder.encode(q, "UTF-8")
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$encoded&fields=files(id,name)")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            return root["files"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
        }
    }

    private fun findOrCreateFolder(token: String): String {
        findFolder(token)?.let { return it }
        val meta = buildJsonObject {
            put("name", FOLDER_NAME)
            put("mimeType", "application/vnd.google-apps.folder")
        }.toString()
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files")
            .header("Authorization", "Bearer $token")
            .post(meta.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Could not create Drive folder (${resp.code}): $raw")
            return json.parseToJsonElement(raw).jsonObject["id"]?.jsonPrimitive?.content
                ?: error("Missing folder id")
        }
    }

    private fun findFileInFolder(token: String, folderId: String, fileName: String): String? {
        val q = "name='$fileName' and '$folderId' in parents and trashed=false"
        val encoded = URLEncoder.encode(q, "UTF-8")
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$encoded&fields=files(id,name)")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            return root["files"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
        }
    }
}
