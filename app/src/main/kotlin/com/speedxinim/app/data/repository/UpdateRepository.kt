package com.speedxinim.app.data.repository

import com.speedxinim.app.AppConfig
import com.speedxinim.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateCheckResult {
    data object Idle : UpdateCheckResult()
    data object Checking : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    data object NoReleasesYet : UpdateCheckResult()
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseNotes: String,
        val downloadUrl: String
    ) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * Consulta a GitHub Releases API do repositório oficial IlkerSobrinho/SpeedXinim.
 */
class UpdateRepository {

    suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val conn = (URL(AppConfig.LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "SpeedXinim-Android/${BuildConfig.VERSION_NAME}")
        }

        try {
            val code = conn.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.NoReleasesYet
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    "Não consegui falar com o GitHub agora (código $code). Tente novamente em instantes!"
                )
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            val cleanRemote = tag.removePrefix("v").removePrefix("V")
            val currentVersion = BuildConfig.VERSION_NAME

            if (isNewerVersion(cleanRemote, currentVersion)) {
                val releaseNotes = json.optString("body", "Novas melhorias do Xinim!")
                    .ifBlank { "Novas melhorias do Xinim!" }
                val htmlUrl = json.optString("html_url", AppConfig.RELEASES_PAGE_URL)

                var apkUrl = htmlUrl
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", htmlUrl)
                            break
                        }
                    }
                }

                UpdateCheckResult.UpdateAvailable(
                    latestVersion = tag.ifBlank { cleanRemote },
                    releaseNotes = releaseNotes,
                    downloadUrl = apkUrl
                )
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Sem conexão para verificar atualizações agora.")
        } finally {
            conn.disconnect()
        }
    }

    private fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
