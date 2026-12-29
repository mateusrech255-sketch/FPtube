package br.com.fpagency.fptube.engine

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class RemoteReleaseInfo(
    val version: String,
    val updateUrl: String = AppUpdateChecker.OFFICIAL_UPDATE_URL
)

/**
 * Verificador remoto seguro (HTTPS) de novas versões do FPtube.
 *
 * Consulta tanto a API oficial de releases do GitHub (incluindo a tag contínua `FPtube-APK`
 * com assets `fptube-vX.Y.Z.apk` publicados por `.github/workflows/release.yml`) quanto a
 * página/manifesto oficial em `https://fpagency.com.br/fptube`, mantendo sempre fallback
 * seguro e bloqueando URLs não confiáveis ou pré-lançamentos.
 */
object AppUpdateChecker {

    const val OFFICIAL_UPDATE_URL = "https://fpagency.com.br/fptube"
    const val GITHUB_RELEASES_API_URL =
        "https://api.github.com/repos/mateusrech255-sketch/FPtube/releases?per_page=5"

    private const val MAX_UPDATE_PAYLOAD_BYTES = 256 * 1024

    private val ALLOWED_UPDATE_HOSTS = setOf(
        "fpagency.com.br",
        "www.fpagency.com.br",
        "github.com"
    )
    private val SEGMENT_REGEX = Regex("""^\d{1,6}$""")
    private val PRERELEASE_SUFFIX_REGEX =
        Regex("""alpha|beta|rc|dev|snapshot|preview""", RegexOption.IGNORE_CASE)
    private val APK_ASSET_VERSION_REGEX =
        Regex("""^fptube-v(\d+(?:\.\d+)+)(-[a-zA-Z0-9._-]+)?\.apk$""", RegexOption.IGNORE_CASE)
    private val TAG_VERSION_REGEX =
        Regex("""^v?(\d+(?:\.\d+)+)$""", RegexOption.IGNORE_CASE)
    private val TITLE_VERSION_REGEX =
        Regex("""\bfptube\s+v?(\d+(?:\.\d+)+)\b""", RegexOption.IGNORE_CASE)
    private val HTML_APK_VERSION_REGEX =
        Regex("""fptube-v(\d+(?:\.\d+)+)\.apk""", RegexOption.IGNORE_CASE)
    private val HTML_META_VERSION_REGEX =
        Regex("""data-fptube-version=["']v?(\d+(?:\.\d+)+)["']""", RegexOption.IGNORE_CASE)

    fun isPreReleaseVersion(rawVersion: String?): Boolean {
        if (rawVersion.isNullOrBlank()) return false
        val withoutBuild = rawVersion.trim().substringBefore("+")
        val dashIndex = withoutBuild.indexOf('-')
        if (dashIndex < 0) return false
        val suffix = withoutBuild.substring(dashIndex + 1)
        return PRERELEASE_SUFFIX_REGEX.containsMatchIn(suffix)
    }

    fun parseVersionSegments(
        rawVersion: String?,
        allowFlavorSuffix: Boolean = false
    ): List<Int>? {
        if (rawVersion.isNullOrBlank()) return null
        val cleaned = rawVersion.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("+")
        val numericPart = if (cleaned.contains('-')) {
            if (!allowFlavorSuffix && isPreReleaseVersion(rawVersion)) {
                return null
            }
            cleaned.substringBefore("-")
        } else {
            cleaned
        }
        val parts = numericPart.split(".")
        if (parts.size !in 2..5) return null
        val segments = ArrayList<Int>(parts.size)
        for (part in parts) {
            if (!SEGMENT_REGEX.matches(part)) return null
            val number = part.toIntOrNull() ?: return null
            segments.add(number)
        }
        return segments
    }

    fun compareSegmentLists(a: List<Int>, b: List<Int>): Int {
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun isRemoteVersionNewer(currentVersion: String, remoteVersion: String): Boolean {
        if (isPreReleaseVersion(remoteVersion)) return false
        val currentSegments = parseVersionSegments(currentVersion, allowFlavorSuffix = true) ?: return false
        val remoteSegments = parseVersionSegments(remoteVersion, allowFlavorSuffix = false) ?: return false
        return compareSegmentLists(remoteSegments, currentSegments) > 0
    }

    fun sanitizeUpdateUrl(candidateUrl: String?): String {
        if (candidateUrl.isNullOrBlank()) return OFFICIAL_UPDATE_URL
        val trimmed = candidateUrl.trim()
        if (!NetworkSecurityUtils.isSafeExternalUrl(trimmed, requireHttps = true, resolveDns = false)) {
            return OFFICIAL_UPDATE_URL
        }
        return try {
            val host = URL(trimmed).host?.lowercase()?.trim() ?: return OFFICIAL_UPDATE_URL
            if (host in ALLOWED_UPDATE_HOSTS) trimmed else OFFICIAL_UPDATE_URL
        } catch (_: Exception) {
            OFFICIAL_UPDATE_URL
        }
    }

    fun extractLatestFromGitHubReleasesJson(rawJson: String): RemoteReleaseInfo? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null

        val releases = try {
            when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> JSONArray().put(JSONObject(trimmed))
                else -> return null
            }
        } catch (_: Exception) {
            return null
        }

        var bestVersion: String? = null
        var bestSegments: List<Int>? = null

        fun considerCandidate(rawVersion: String?) {
            if (rawVersion.isNullOrBlank() || isPreReleaseVersion(rawVersion)) return
            val segments = parseVersionSegments(rawVersion, allowFlavorSuffix = false) ?: return
            val normalized = rawVersion.trim().removePrefix("v").removePrefix("V").substringBefore("+")
            if (bestSegments == null || compareSegmentLists(segments, bestSegments!!) > 0) {
                bestSegments = segments
                bestVersion = normalized
            }
        }

        for (i in 0 until releases.length()) {
            val release = releases.optJSONObject(i) ?: continue
            if (release.optBoolean("draft", false) || release.optBoolean("prerelease", false)) {
                continue
            }

            // 1. Assets (`fptube-v1.0.2.apk`, suportando tag contínua FPtube-APK)
            val assets = release.optJSONArray("assets")
            if (assets != null) {
                for (j in 0 until assets.length()) {
                    val assetName = assets.optJSONObject(j)?.optString("name", "")?.trim().orEmpty()
                    val match = APK_ASSET_VERSION_REGEX.matchEntire(assetName) ?: continue
                    val versionCore = match.groupValues[1]
                    val suffix = match.groupValues[2]
                    if (suffix.isNotEmpty() && isPreReleaseVersion("$versionCore$suffix")) continue
                    considerCandidate(versionCore)
                }
            }

            // 2. Tag semântica (`v1.0.2` ou `1.0.2`)
            val tagName = release.optString("tag_name", "").trim()
            TAG_VERSION_REGEX.matchEntire(tagName)?.let { match ->
                considerCandidate(match.groupValues[1])
            }

            // 3. Título explícito (`FPtube v1.0.2` / `FPtube 1.0.2`)
            val title = release.optString("name", "").trim()
            TITLE_VERSION_REGEX.find(title)?.let { match ->
                considerCandidate(match.groupValues[1])
            }
        }

        return bestVersion?.let { RemoteReleaseInfo(version = it, updateUrl = OFFICIAL_UPDATE_URL) }
    }

    fun extractLatestFromOfficialPagePayload(rawPayload: String): RemoteReleaseInfo? {
        val trimmed = rawPayload.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.startsWith("{")) {
            return try {
                val json = JSONObject(trimmed)
                val rawVersion = json.optString("latestVersion", "")
                    .ifBlank { json.optString("versionName", "") }
                    .ifBlank { json.optString("version", "") }
                    .trim()
                if (rawVersion.isEmpty() || isPreReleaseVersion(rawVersion)) return null
                parseVersionSegments(rawVersion, allowFlavorSuffix = false) ?: return null
                val normalized = rawVersion.removePrefix("v").removePrefix("V").substringBefore("+")
                val safeUrl = sanitizeUpdateUrl(json.optString("updateUrl", ""))
                RemoteReleaseInfo(version = normalized, updateUrl = safeUrl)
            } catch (_: Exception) {
                null
            }
        }

        var bestVersion: String? = null
        var bestSegments: List<Int>? = null

        fun considerCandidate(candidate: String) {
            if (isPreReleaseVersion(candidate)) return
            val segments = parseVersionSegments(candidate, allowFlavorSuffix = false) ?: return
            if (bestSegments == null || compareSegmentLists(segments, bestSegments!!) > 0) {
                bestSegments = segments
                bestVersion = candidate.trim().removePrefix("v").removePrefix("V")
            }
        }

        HTML_APK_VERSION_REGEX.findAll(trimmed).forEach { match ->
            considerCandidate(match.groupValues[1])
        }
        HTML_META_VERSION_REGEX.findAll(trimmed).forEach { match ->
            considerCandidate(match.groupValues[1])
        }

        return bestVersion?.let { RemoteReleaseInfo(version = it, updateUrl = OFFICIAL_UPDATE_URL) }
    }

    fun fetchLatestRemoteRelease(currentVersionName: String): RemoteReleaseInfo? {
        val userAgent = "FPtube/$currentVersionName (Android)"
        val githubInfo = fetchEndpoint(
            url = GITHUB_RELEASES_API_URL,
            acceptHeader = "application/vnd.github+json",
            userAgent = userAgent,
            parser = ::extractLatestFromGitHubReleasesJson
        )
        val officialInfo = fetchEndpoint(
            url = OFFICIAL_UPDATE_URL,
            acceptHeader = "application/json,text/html",
            userAgent = userAgent,
            parser = ::extractLatestFromOfficialPagePayload
        )

        return when {
            githubInfo == null -> officialInfo
            officialInfo == null -> githubInfo
            else -> {
                val ghSegments = parseVersionSegments(githubInfo.version, allowFlavorSuffix = false)
                val offSegments = parseVersionSegments(officialInfo.version, allowFlavorSuffix = false)
                when {
                    ghSegments == null -> officialInfo
                    offSegments == null -> githubInfo
                    compareSegmentLists(offSegments, ghSegments) > 0 -> officialInfo
                    else -> githubInfo
                }
            }
        }
    }

    private fun fetchEndpoint(
        url: String,
        acceptHeader: String,
        userAgent: String,
        parser: (String) -> RemoteReleaseInfo?
    ): RemoteReleaseInfo? {
        var connection: HttpURLConnection? = null
        return try {
            val opened = NetworkSecurityUtils.openSafeConnectionWithRedirects(
                startUrl = url,
                maxRedirects = 3,
                connectTimeoutMs = 6000,
                readTimeoutMs = 8000,
                requireHttps = true,
                headers = mapOf(
                    "Accept" to acceptHeader,
                    "User-Agent" to userAgent
                ),
                preserveCookies = false
            ) ?: return null

            connection = opened.second
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return null
            }
            val body = connection.inputStream.use { stream ->
                NetworkSecurityUtils.readBoundedText(stream, maxBytes = MAX_UPDATE_PAYLOAD_BYTES)
            }
            parser(body)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
