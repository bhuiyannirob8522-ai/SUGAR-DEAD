package com.example.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val isDirectApk: Boolean,
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface LiveLevelsResult {
    data object NotConfigured : LiveLevelsResult
    data class Success(val payload: LiveLevelsPayload, val rawJson: String) : LiveLevelsResult
    data class Error(val message: String) : LiveLevelsResult
}

class GitHubSyncManager {
    private val maxResponseBytes = 262_144 // 256 KB guard

    suspend fun checkLatestRelease(
        rawRepo: String,
        currentVersionName: String,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = LiveContentValidator.normalizeGithubRepo(rawRepo)
        if (repo.isBlank()) return@withContext UpdateCheckResult.NotConfigured
        if (!LiveContentValidator.isValidGithubRepo(repo)) {
            return@withContext UpdateCheckResult.Error("Enter repo as username/repo-name")
        }

        val url = "https://api.github.com/repos/$repo/releases/latest"
        val body = httpGetSafe(url, allowedHost = "api.github.com")
            ?: return@withContext UpdateCheckResult.Error("No release found or offline")

        runCatching {
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            if (tag.isBlank()) return@withContext UpdateCheckResult.UpToDate(currentVersionName)

            val isNewer = LiveContentValidator.compareVersions(tag, currentVersionName) > 0
            if (!isNewer) return@withContext UpdateCheckResult.UpToDate(currentVersionName)

            val releaseName = json.optString("name", "Version $tag").trim().ifBlank { "Version $tag" }.take(60)
            val notes = json.optString("body", "New improvements and bug fixes!").trim()
                .ifBlank { "New improvements and bug fixes!" }
                .take(400)

            var apkUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val dl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && LiveContentValidator.isSafeDownloadUrl(dl)) {
                        apkUrl = dl
                        break
                    }
                }
            }

            val htmlUrl = json.optString("html_url", "https://github.com/$repo/releases/latest")
            val chosenUrl = when {
                apkUrl != null -> apkUrl
                LiveContentValidator.isSafeDownloadUrl(htmlUrl) -> htmlUrl
                else -> "https://github.com/$repo/releases/latest"
            }

            UpdateCheckResult.Available(
                AppUpdateInfo(
                    latestVersion = tag,
                    releaseTitle = releaseName,
                    releaseNotes = notes,
                    downloadUrl = chosenUrl,
                    isDirectApk = apkUrl != null,
                )
            )
        }.getOrElse {
            UpdateCheckResult.Error("Could not read release info")
        }
    }

    suspend fun fetchLiveLevels(
        rawRepo: String,
        branch: String = "main",
    ): LiveLevelsResult = withContext(Dispatchers.IO) {
        val repo = LiveContentValidator.normalizeGithubRepo(rawRepo)
        if (repo.isBlank()) return@withContext LiveLevelsResult.NotConfigured
        if (!LiveContentValidator.isValidGithubRepo(repo)) {
            return@withContext LiveLevelsResult.Error("Enter repo as username/repo-name")
        }
        val safeBranch = branch.replace(Regex("[^A-Za-z0-9_.-]"), "").ifBlank { "main" }
        val url = "https://raw.githubusercontent.com/$repo/$safeBranch/live_levels.json"
        val body = httpGetSafe(url, allowedHost = "raw.githubusercontent.com")
            ?: return@withContext LiveLevelsResult.Error("live_levels.json not found or offline")

        val parsed = LiveContentValidator.parseLiveLevelsJson(body)
            ?: return@withContext LiveLevelsResult.Error("Invalid live_levels.json format")

        LiveLevelsResult.Success(parsed, body)
    }

    private fun httpGetSafe(urlString: String, allowedHost: String): String? {
        return runCatching {
            val url = URL(urlString)
            if (!url.protocol.equals("https", ignoreCase = true)) return null
            if (!url.host.equals(allowedHost, ignoreCase = true)) return null

            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 8_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/vnd.github+json, application/json")
                setRequestProperty("User-Agent", "SugarPop-Android")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                conn.inputStream.use { stream ->
                    val buffer = ByteArray(4096)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > maxResponseBytes) return null
                        out.write(buffer, 0, read)
                    }
                    out.toString("UTF-8")
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
