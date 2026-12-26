package com.sabbirtop111.sabbircloud.core.update

import com.sabbirtop111.sabbircloud.core.common.SafeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

/**
 * An anonymous read of a public endpoint, so a check reveals no more than visiting the releases
 * page.
 */
class UpdateChecker(
    private val currentVersion: String
) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun newerRelease(): Result<AppRelease?> = withContext(Dispatchers.IO) {
        val release = runCatching {
            json.decodeFromString(GitHubRelease.serializer(), fetchLatestWithRetry())
        }.getOrElse { apiError ->
            // The API host can be slow or unreachable on some networks while github.com
            // itself works; fall back to the web redirect to at least detect the version.
            SafeLog.w(TAG, "API check failed, trying web fallback", apiError)
            return@withContext runCatching { fetchViaWebRedirect() }
                .onFailure { SafeLog.w(TAG, "Update check failed", it) }
        }

        if (release.draft || release.preRelease) return@withContext Result.success(null)
        val latest = release.tag.removePrefix("v").trim()
        if (!isNewer(latest, currentVersion)) return@withContext Result.success(null)

        val asset = release.apkAsset()
        Result.success(
            AppRelease(
                version = latest,
                notes = release.body.orEmpty().trim(),
                pageUrl = release.pageUrl,
                apkUrl = asset?.url,
                apkSizeBytes = asset?.size ?: 0
            )
        )
    }

    private fun fetchLatestWithRetry(): String {
        var failure: Throwable? = null
        repeat(2) {
            try {
                return fetchLatest()
            } catch (throwable: Throwable) {
                failure = throwable
            }
        }
        throw failure ?: IllegalStateException("Update check failed")
    }

    /**
     * Follows the /releases/latest web redirect to the newest tag page. Detects the version
     * only (no notes or direct APK link), which is enough to offer the release page.
     */
    private fun fetchViaWebRedirect(): AppRelease? {
        val connection =
            (URL(WEB_LATEST_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }

        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error("HTTP ${connection.responseCode}")
            }
            val pageUrl = connection.url.toString()
            val tag = pageUrl.substringAfter("/releases/tag/").trim().trimEnd('/')
            val latest = tag.removePrefix("v").trim()
            if (!isNewer(latest, currentVersion)) return null

            val abi = abiToken() ?: "universal"
            return AppRelease(
                version = latest,
                notes = "",
                pageUrl = pageUrl,
                apkUrl = "https://github.com/Gamersabbir/TeleCloud/releases/download/" +
                    "$tag/SABBIR-Cloud-$latest-$abi-release.apk",
                apkSizeBytes = 0
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun GitHubRelease.apkAsset(): GitHubReleaseAsset? {
        val byAbi = abiToken()?.let { token -> assets.firstOrNull { it.name.contains("-$token-") } }
        return byAbi ?: assets.firstOrNull { it.name.endsWith("-universal-release.apk") }
    }

    private fun abiToken(): String? {
        val arch = System.getProperty("os.arch")?.lowercase().orEmpty()
        return when {
            arch.contains("aarch64") -> "arm64-v8a"
            arch.contains("arm") -> "armeabi-v7a"
            arch.contains("x86_64") || arch.contains("amd64") -> "x86_64"
            arch.contains("x86") -> "x86"
            else -> null
        }
    }

    private fun fetchLatest(): String {
        val connection = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }

        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error("HTTP ${connection.responseCode}")
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /** Compares dotted numbers so 1.10 counts as newer than 1.9. */
    private fun isNewer(candidate: String, current: String): Boolean {
        val left = candidate.numbers()
        val right = current.removePrefix("v").numbers()
        if (left.isEmpty()) return false

        for (index in 0 until maxOf(left.size, right.size)) {
            val a = left.getOrElse(index) { 0 }
            val b = right.getOrElse(index) { 0 }
            if (a != b) return a > b
        }

        return false
    }

    private fun String.numbers(): List<Int> = split('.', '-', '_')
        .mapNotNull { part -> part.takeWhile(Char::isDigit).toIntOrNull() }

    private companion object {
        const val TAG = "UpdateChecker"
        const val RELEASES_URL =
            "https://api.github.com/repos/Gamersabbir/TeleCloud/releases/latest"
        const val USER_AGENT = "SABBIR-Cloud"
        const val TIMEOUT_MS = 30_000
        const val WEB_LATEST_URL =
            "https://github.com/Gamersabbir/TeleCloud/releases/latest"
    }
}
