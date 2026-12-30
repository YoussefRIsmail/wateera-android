package com.wateera.app.core.updater

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseNoteSection(
    val heading: String,
    val items: List<String>
)

sealed class UpdateCheckResult {
    data object Idle : UpdateCheckResult()
    data object Checking : UpdateCheckResult()
    data object NoReleasesPublished : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseNotes: String,
        val sections: List<ReleaseNoteSection>,
        val downloadUrl: String,
        val releasePageUrl: String
    ) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object GitHubUpdateChecker {
    const val REPO_OWNER = "YoussefRIsmail"
    const val REPO_NAME = "wateera-android"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val REPO_RELEASES_PAGE = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Wateera-Android/$currentVersion")
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            val code = conn.responseCode
            if (code == 404) {
                conn.disconnect()
                return@withContext UpdateCheckResult.NoReleasesPublished
            }
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext UpdateCheckResult.Error("تعذر الاتصال بـ GitHub (HTTP $code)")
            }
            val body = conn.inputStream.bufferedReader().readText()
            conn.disconnect()

            val obj = json.parseToJsonElement(body).jsonObject
            val tagName = obj["tag_name"]?.jsonPrimitive?.content.orEmpty()
            val cleanLatest = tagName.removePrefix("v").removePrefix("V").trim()
            val releaseNotes = obj["body"]?.jsonPrimitive?.content.orEmpty()
            val htmlUrl = obj["html_url"]?.jsonPrimitive?.content ?: REPO_RELEASES_PAGE
            val apkAssets = obj["assets"]?.jsonArray
                ?.mapNotNull { it.jsonObject["browser_download_url"]?.jsonPrimitive?.content }
                ?.filter { it.endsWith(".apk", ignoreCase = true) }
                .orEmpty()
            val apkUrl = apkAssets.firstOrNull {
                it.contains("release", ignoreCase = true) && !it.contains("debug", ignoreCase = true)
            } ?: apkAssets.firstOrNull() ?: htmlUrl

            if (isNewerVersion(latest = cleanLatest, current = currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    currentVersion = currentVersion,
                    latestVersion = cleanLatest,
                    releaseNotes = releaseNotes,
                    sections = parseReleaseNotesSections(releaseNotes),
                    downloadUrl = apkUrl,
                    releasePageUrl = htmlUrl
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("تحقق من الاتصال بالإنترنت وحاول تاني")
        }
    }

    /**
     * Parses CHANGELOG_AR.md / GitHub Release Markdown body into structured user-friendly Arabic sections
     * (e.g. ✨ الجديد في التحديث, 🎨 تحسينات الشكل والسلاسة, 🛠️ إصلاحات مهمة).
     */
    fun parseReleaseNotesSections(rawBody: String): List<ReleaseNoteSection> {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) {
            return listOf(
                ReleaseNoteSection(
                    heading = "✨ الجديد في التحديث",
                    items = listOf("تحديث جديد لتحسين الأداء والاستقرار وتجربة الاستخدام في وتيرة.")
                )
            )
        }

        val sections = mutableListOf<Pair<String, MutableList<String>>>()
        var currentHeading = "✨ الجديد في التحديث"
        var currentItems = mutableListOf<String>()

        trimmed.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.isBlank() -> Unit
                line.startsWith("# ") || line.startsWith("## ") -> {
                    // Top title or "## v2.2.1" version header — skip so UI renders clean badge instead
                }
                line.startsWith("### ") -> {
                    if (currentItems.isNotEmpty()) {
                        sections.add(currentHeading to currentItems)
                    }
                    currentHeading = line.removePrefix("### ").replace("**", "").replace("__", "").trim()
                    currentItems = mutableListOf()
                }
                else -> {
                    val cleanedItem = line
                        .removePrefix("- ")
                        .removePrefix("* ")
                        .removePrefix("• ")
                        .replace("**", "")
                        .replace("__", "")
                        .replace("`", "")
                        .trim()
                    if (cleanedItem.isNotBlank()) {
                        currentItems.add(cleanedItem)
                    }
                }
            }
        }
        if (currentItems.isNotEmpty()) {
            sections.add(currentHeading to currentItems)
        }

        if (sections.isEmpty()) {
            return listOf(
                ReleaseNoteSection(
                    heading = "✨ الجديد في التحديث",
                    items = listOf("تحديث جديد لتحسين الأداء والاستقرار وتجربة الاستخدام في وتيرة.")
                )
            )
        }
        return sections.map { (h, list) -> ReleaseNoteSection(heading = h, items = list) }
    }

    /**
     * Downloads APK directly into cacheDir/updates/wateera-update.apk with live progress (0f..1f).
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(dir, "wateera-update.apk")
            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                error("فشل تحميل التحديث (HTTP $code)")
            }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            conn.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    val buf = ByteArray(8192)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            conn.disconnect()
            outFile
        }
    }

    fun installApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Full SemVer comparison supporting pre-release tags (e.g. 2.2.0-beta.1 < 2.2.0).
     */
    fun isNewerVersion(latest: String, current: String): Boolean {
        val cleanL = latest.removePrefix("v").removePrefix("V").removeSuffix("-debug").trim()
        val cleanC = current.removePrefix("v").removePrefix("V").removeSuffix("-debug").trim()
        val lMain = cleanL.substringBefore("-").split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val cMain = cleanC.substringBefore("-").split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val maxLen = maxOf(lMain.size, cMain.size)
        for (i in 0 until maxLen) {
            val l = lMain.getOrElse(i) { 0 }
            val c = cMain.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        val lPre = cleanL.substringAfter("-", "")
        val cPre = cleanC.substringAfter("-", "")
        return when {
            lPre.isEmpty() && cPre.isNotEmpty() -> true // stable > pre-release
            lPre.isNotEmpty() && cPre.isEmpty() -> false // pre-release < stable
            lPre.isNotEmpty() && cPre.isNotEmpty() -> lPre > cPre
            else -> false
        }
    }
}
