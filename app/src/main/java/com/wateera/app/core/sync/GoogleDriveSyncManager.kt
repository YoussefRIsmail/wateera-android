package com.wateera.app.core.sync

import android.content.Context
import android.os.Build
import com.wateera.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

const val WATEERA_MASTER_EMAIL = "yousefzaky25@outlook.com"

@Serializable
data class RegisteredDevice(
    val deviceId: String,
    val email: String = "",
    val model: String = "${Build.MANUFACTURER} ${Build.MODEL}",
    val androidVersion: String = "Android ${Build.VERSION.RELEASE}",
    val appVersion: String = BuildConfig.VERSION_NAME,
    val firstSeenMillis: Long = System.currentTimeMillis(),
    val lastSeenMillis: Long = System.currentTimeMillis()
)

@Serializable
data class DeviceRegistryPayload(
    val masterEmail: String = WATEERA_MASTER_EMAIL,
    val updatedAt: Long = System.currentTimeMillis(),
    val devices: List<RegisteredDevice> = emptyList()
)

/**
 * Pure helper mapping non-2xx HTTP status codes to clear Egyptian Arabic error messages.
 * Unit-tested in GoogleDriveSyncErrorTest.
 */
object DriveHttpErrors {
    fun messageForStatus(code: Int, errorBody: String = ""): String = when (code) {
        400 -> "طلب غير صالح إلى Google Drive (400)"
        401 -> "انتهت صلاحية الجلسة — سجّل دخول بحساب Google تاني (401)"
        403 -> "مفيش صلاحية كافية على Google Drive (403)"
        404 -> "الملف مش موجود على Google Drive (404)"
        429 -> "طلبات كتير في وقت قصير — استنى شوية وحاول تاني (429)"
        in 500..599 -> "خادم Google Drive مشغول مؤقتاً ($code)"
        else -> "حدث خطأ أثناء الاتصال بـ Google Drive (HTTP $code)"
    }
}

/**
 * 100% free, zero-server Google Drive REST API v3 sync manager (drive.file scope)
 * with safe non-2xx errorStream handling and Master device registry.
 */
@Singleton
class GoogleDriveSyncManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val folderName = "Wateera Backups"
    private val backupFileName = "wateera-latest.wateera"
    private val registryFileName = "wateera_devices.json"

    suspend fun uploadEncryptedBackup(accessToken: String, bytes: ByteArray): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = getOrCreateFolder(accessToken)
            val existingId = findFileInFolder(accessToken, folderId, backupFileName)
            uploadFileBytes(accessToken, folderId, existingId, backupFileName, "application/octet-stream", bytes)
            "تم رفع النسخة المشفّرة بنجاح إلى Google Drive ($folderName)"
        }
    }

    suspend fun downloadEncryptedBackup(accessToken: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = getOrCreateFolder(accessToken)
            val fileId = findFileInFolder(accessToken, folderId, backupFileName)
                ?: error("مفيش نسخة احتياطية محفوظة على Google Drive لسه")
            downloadFileBytes(accessToken, fileId)
        }
    }

    suspend fun syncDeviceRegistry(
        accessToken: String,
        currentDevice: RegisteredDevice
    ): Result<DeviceRegistryPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = getOrCreateFolder(accessToken)
            val existingId = findFileInFolder(accessToken, folderId, registryFileName)
            val existing = if (existingId != null) {
                runCatching {
                    val raw = downloadFileBytes(accessToken, existingId).toString(Charsets.UTF_8)
                    json.decodeFromString<DeviceRegistryPayload>(raw)
                }.getOrDefault(DeviceRegistryPayload())
            } else {
                DeviceRegistryPayload()
            }
            val map = existing.devices.associateBy { it.deviceId }.toMutableMap()
            val prev = map[currentDevice.deviceId]
            map[currentDevice.deviceId] = currentDevice.copy(
                firstSeenMillis = prev?.firstSeenMillis ?: currentDevice.firstSeenMillis,
                lastSeenMillis = System.currentTimeMillis()
            )
            val updated = DeviceRegistryPayload(
                masterEmail = WATEERA_MASTER_EMAIL,
                updatedAt = System.currentTimeMillis(),
                devices = map.values.sortedByDescending { it.lastSeenMillis }
            )
            val rawBytes = json.encodeToString(updated).toByteArray(Charsets.UTF_8)
            uploadFileBytes(accessToken, folderId, existingId, registryFileName, "application/json", rawBytes)
            updated
        }
    }

    private fun readBodyOrThrow(conn: HttpURLConnection): String {
        val code = conn.responseCode
        if (code !in 200..299) {
            val errBody = runCatching { conn.errorStream?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
            conn.disconnect()
            error(DriveHttpErrors.messageForStatus(code, errBody))
        }
        val body = conn.inputStream.bufferedReader().readText()
        conn.disconnect()
        return body
    }

    private fun getOrCreateFolder(accessToken: String): String {
        val q = URLEncoder.encode("name='$folderName' and mimeType='application/vnd.google-apps.folder' and trashed=false", "UTF-8")
        val searchConn = (URL("https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $accessToken")
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        val body = readBodyOrThrow(searchConn)
        val files = json.parseToJsonElement(body).jsonObject["files"]?.jsonArray
        val foundId = files?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
        if (!foundId.isNullOrBlank()) return foundId

        val createConn = (URL("https://www.googleapis.com/drive/v3/files").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        OutputStreamWriter(createConn.outputStream, Charsets.UTF_8).use {
            it.write("""{"name":"$folderName","mimeType":"application/vnd.google-apps.folder"}""")
        }
        val createBody = readBodyOrThrow(createConn)
        return json.parseToJsonElement(createBody).jsonObject["id"]?.jsonPrimitive?.content
            ?: error("تعذر إنشاء مجلد Wateera Backups على Google Drive")
    }

    private fun findFileInFolder(accessToken: String, folderId: String, fileName: String): String? {
        val q = URLEncoder.encode("name='$fileName' and '$folderId' in parents and trashed=false", "UTF-8")
        val conn = (URL("https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $accessToken")
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        val body = readBodyOrThrow(conn)
        return json.parseToJsonElement(body).jsonObject["files"]?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
    }

    private fun uploadFileBytes(
        accessToken: String,
        folderId: String,
        existingFileId: String?,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ) {
        val boundary = "wateera_boundary_${System.currentTimeMillis()}"
        val endpoint = if (existingFileId != null) {
            "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=multipart"
        } else {
            "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
        }
        val metadata = if (existingFileId != null) {
            """{"name":"$fileName"}"""
        } else {
            """{"name":"$fileName","parents":["$folderId"]}"""
        }
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = if (existingFileId != null) "PATCH" else "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            connectTimeout = 15_000
            readTimeout = 20_000
        }
        conn.outputStream.use { out ->
            out.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n".toByteArray(Charsets.UTF_8))
            out.write("--$boundary\r\nContent-Type: $mimeType\r\n\r\n".toByteArray(Charsets.UTF_8))
            out.write(bytes)
            out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
        }
        readBodyOrThrow(conn)
    }

    private fun downloadFileBytes(accessToken: String, fileId: String): ByteArray {
        val conn = (URL("https://www.googleapis.com/drive/v3/files/$fileId?alt=media").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer $accessToken")
            connectTimeout = 15_000
            readTimeout = 20_000
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            val errBody = runCatching { conn.errorStream?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
            conn.disconnect()
            error(DriveHttpErrors.messageForStatus(code, errBody))
        }
        val bytes = conn.inputStream.use { it.readBytes() }
        conn.disconnect()
        return bytes
    }
}
