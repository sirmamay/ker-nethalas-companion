package com.sirmamay.kernethalas.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val tagName: String,
    val notes: String,
    val apkUrl: String
)

object UpdateChecker {
    private const val OWNER = "sirmamay"
    private const val REPO = "ker-nethalas-companion"
    private const val RELEASES_URL =
        "https://api.github.com/repos/$OWNER/$REPO/releases?per_page=20"

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun compareVersions(a: String, b: String): Int {
        val aParts = normalizeVersion(a).split(".").mapNotNull { it.toIntOrNull() }
        val bParts = normalizeVersion(b).split(".").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(aParts.size, bParts.size)
        for (i in 0 until maxLen) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean =
        compareVersions(remoteTag, currentVersion) > 0

    private fun extractApkUrl(releaseJson: JSONObject): String {
        val assets = releaseJson.optJSONArray("assets") ?: return ""
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            if (name.endsWith(".apk", ignoreCase = true)) {
                return asset.optString("browser_download_url", "")
            }
        }
        return ""
    }

    private fun cleanReleaseNotes(rawBody: String): String {
        val cleanedLines = rawBody
            .replace("\r\n", "\n")
            .lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                        !line.startsWith("**Full Changelog**", ignoreCase = true) &&
                        !line.startsWith("<!--") &&
                        !line.startsWith("## What's Changed", ignoreCase = true)
            }
        return cleanedLines.joinToString("\n")
    }

    suspend fun checkForUpdate(currentVersion: String): ReleaseUpdateInfo? =
        withContext(Dispatchers.IO) {
            val conn = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "KerNethalasCompanion-Updater")
                connectTimeout = 8000
                readTimeout = 8000
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val releasesArray = JSONArray(body)

                val newerReleases = mutableListOf<JSONObject>()
                for (i in 0 until releasesArray.length()) {
                    val rel = releasesArray.optJSONObject(i) ?: continue
                    if (rel.optBoolean("draft", false) || rel.optBoolean("prerelease", false)) continue
                    val tag = rel.optString("tag_name", "").trim()
                    if (tag.isNotEmpty() && isNewerVersion(tag, currentVersion)) {
                        newerReleases.add(rel)
                    }
                }

                if (newerReleases.isEmpty()) return@withContext null

                // Ordenar de la versión más reciente a la más antigua
                newerReleases.sortWith { r1, r2 ->
                    compareVersions(
                        r2.optString("tag_name", ""),
                        r1.optString("tag_name", "")
                    )
                }

                // Buscar el release más reciente que ya tenga su APK compilado
                val targetRelease = newerReleases.firstOrNull { extractApkUrl(it).isNotEmpty() }
                    ?: return@withContext null
                val targetTag = targetRelease.optString("tag_name", "").trim()
                val apkUrl = extractApkUrl(targetRelease)

                // Incluir solo cambios hasta la versión que realmente tiene APK
                val relevantReleases = newerReleases.filter { rel ->
                    compareVersions(rel.optString("tag_name", ""), targetTag) <= 0
                }

                val notesBuilder = StringBuilder()
                if (relevantReleases.size > 1) {
                    notesBuilder.append("Cambios acumulados (${relevantReleases.size} versiones):\n\n")
                }

                relevantReleases.forEachIndexed { idx, rel ->
                    val tag = rel.optString("tag_name", "").trim()
                    val cleaned = cleanReleaseNotes(rel.optString("body", ""))
                    if (idx > 0) notesBuilder.append("\n\n")
                    notesBuilder.append("▸ $tag\n")
                    notesBuilder.append(cleaned.ifBlank { "• Mejoras y correcciones generales." })
                }

                ReleaseUpdateInfo(
                    tagName = targetTag,
                    notes = notesBuilder.toString().take(4000),
                    apkUrl = apkUrl
                )
            } catch (_: Exception) {
                null
            } finally {
                conn.disconnect()
            }
        }

    suspend fun downloadApk(context: Context, apkUrl: String): File? =
        withContext(Dispatchers.IO) {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "update.apk")
            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "KerNethalasCompanion-Updater")
                connectTimeout = 10000
                readTimeout = 30000
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
                outFile
            } catch (_: Exception) {
                null
            } finally {
                conn.disconnect()
            }
        }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return false
        }

        val authority = "${context.packageName}.fileprovider"
        val apkUri = FileProvider.getUriForFile(context, authority, apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }
}