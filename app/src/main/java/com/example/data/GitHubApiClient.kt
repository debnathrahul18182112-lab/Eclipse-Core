package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class RemoteConfigFileResult(
    val config: EclipseAppsConfig,
    val sha: String,
    val createdInitially: Boolean,
    val rawUrl: String
)

data class PublishResult(
    val newSha: String,
    val commitSha: String,
    val commitHtmlUrl: String,
    val rawUrl: String
)

class GitHubApiException(
    val statusCode: Int,
    override val message: String
) : Exception(message)

/**
 * Direct GitHub REST API client (zero backend).
 * Never attaches HTTP body/header logging to avoid leaking personal access tokens.
 */
class GitHubApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val BASE_URL = "https://api.github.com"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    /**
     * Fetches remote-control/apps-config.json via GitHub Contents API.
     * Automatically creates the file with the default 8-app schema if HTTP 404 is returned.
     */
    suspend fun fetchOrInitializeConfig(
        settings: GitHubRepoSettings,
        token: String
    ): Result<RemoteConfigFileResult> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedOwner = encodeSegment(settings.owner)
            val encodedRepo = encodeSegment(settings.controlRepo)
            val encodedPath = encodeRepoPath(settings.configPath)
            val encodedBranch = URLEncoder.encode(settings.branch.trim(), "UTF-8")
            val url = "$BASE_URL/repos/$encodedOwner/$encodedRepo/contents/$encodedPath?ref=$encodedBranch"

            val request = baseRequestBuilder(url, token).get().build()
            httpClient.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> {
                        val json = JSONObject(bodyString)
                        val sha = json.getString("sha")
                        val rawBase64 = json.optString("content", "")
                            .replace("\n", "")
                            .replace("\r", "")
                        val decodedBytes = Base64.decode(rawBase64, Base64.DEFAULT)
                        val decodedJson = String(decodedBytes, Charsets.UTF_8)
                        val parsedConfig = EclipseConfigCodec.fromJsonString(decodedJson).getOrThrow()
                        RemoteConfigFileResult(
                            config = parsedConfig,
                            sha = sha,
                            createdInitially = false,
                            rawUrl = settings.rawGitHubUrl()
                        )
                    }

                    response.code == 404 -> {
                        val defaultConfig = EclipseAppsConfig(
                            schemaVersion = 1,
                            updatedAt = currentIsoTimestamp(),
                            updatedBy = "Eclipse Core",
                            apps = defaultAppProfiles()
                        )
                        val published = publishConfig(
                            settings = settings,
                            token = token,
                            config = defaultConfig,
                            currentSha = null,
                            commitMessage = "Initialize remote-control/apps-config.json from Eclipse Core"
                        ).getOrThrow()
                        RemoteConfigFileResult(
                            config = defaultConfig,
                            sha = published.newSha,
                            createdInitially = true,
                            rawUrl = published.rawUrl
                        )
                    }

                    else -> {
                        throw GitHubApiException(
                            statusCode = response.code,
                            message = parseGitHubErrorMessage(response.code, bodyString)
                        )
                    }
                }
            }
        }
    }

    /**
     * Commits updated apps-config.json to GitHub using the Contents API with SHA tracking.
     */
    suspend fun publishConfig(
        settings: GitHubRepoSettings,
        token: String,
        config: EclipseAppsConfig,
        currentSha: String?,
        commitMessage: String = DEFAULT_COMMIT_MESSAGE
    ): Result<PublishResult> = withContext(Dispatchers.IO) {
        runCatching {
            val stampedConfig = config.copy(
                updatedAt = currentIsoTimestamp(),
                updatedBy = "Eclipse Core"
            )
            val prettyJson = EclipseConfigCodec.toJsonString(stampedConfig, indentSpaces = 2)
            val base64Content = Base64.encodeToString(
                prettyJson.toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )

            val payload = JSONObject().apply {
                put("message", commitMessage)
                put("content", base64Content)
                put("branch", settings.branch.trim())
                if (!currentSha.isNullOrBlank()) {
                    put("sha", currentSha)
                }
            }

            val encodedOwner = encodeSegment(settings.owner)
            val encodedRepo = encodeSegment(settings.controlRepo)
            val encodedPath = encodeRepoPath(settings.configPath)
            val url = "$BASE_URL/repos/$encodedOwner/$encodedRepo/contents/$encodedPath"
            val request = baseRequestBuilder(url, token)
                .put(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw GitHubApiException(
                        statusCode = response.code,
                        message = parseGitHubErrorMessage(response.code, bodyString)
                    )
                }
                val root = JSONObject(bodyString)
                val newSha = root.optJSONObject("content")?.optString("sha", "").orEmpty()
                val commitObj = root.optJSONObject("commit")
                val commitSha = commitObj?.optString("sha", "").orEmpty()
                val commitHtmlUrl = commitObj?.optString("html_url", "").orEmpty()
                PublishResult(
                    newSha = newSha,
                    commitSha = commitSha,
                    commitHtmlUrl = commitHtmlUrl,
                    rawUrl = settings.rawGitHubUrl()
                )
            }
        }
    }

    /**
     * Fetches the latest release tag & APK asset from Release Repo,
     * falling back to Source Repo if Release Repo is empty or has no releases.
     */
    suspend fun fetchLatestRelease(
        owner: String,
        releaseRepo: String,
        sourceRepo: String,
        token: String?
    ): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = owner.trim()
            val primaryRepo = releaseRepo.trim()
            val fallbackRepo = sourceRepo.trim()

            if (primaryRepo.isNotEmpty()) {
                val primaryResult = fetchReleaseForSingleRepo(cleanOwner, primaryRepo, token)
                if (primaryResult != null) {
                    return@runCatching primaryResult.copy(usedFallbackRepo = false)
                }
            }
            if (fallbackRepo.isNotEmpty() && !fallbackRepo.equals(primaryRepo, ignoreCase = true)) {
                val fallbackResult = fetchReleaseForSingleRepo(cleanOwner, fallbackRepo, token)
                if (fallbackResult != null) {
                    return@runCatching fallbackResult.copy(usedFallbackRepo = true)
                }
            }
            null
        }
    }

    private fun fetchReleaseForSingleRepo(
        owner: String,
        repo: String,
        token: String?
    ): AppReleaseInfo? {
        val encodedOwner = encodeSegment(owner)
        val encodedRepo = encodeSegment(repo)
        val latestUrl = "$BASE_URL/repos/$encodedOwner/$encodedRepo/releases/latest"
        val latestJson = executeGetJsonObjectOrNull(latestUrl, token)
        if (latestJson != null) {
            return parseReleaseObject(repo, latestJson)
        }

        // Fallback to first release in list (covers prereleases when /releases/latest returns 404)
        val listUrl = "$BASE_URL/repos/$encodedOwner/$encodedRepo/releases?per_page=1"
        val request = baseRequestBuilder(listUrl, token).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val text = response.body?.string().orEmpty()
            val array = org.json.JSONArray(text)
            if (array.length() == 0) return null
            val first = array.optJSONObject(0) ?: return null
            return parseReleaseObject(repo, first)
        }
    }

    private fun parseReleaseObject(repo: String, obj: JSONObject): AppReleaseInfo {
        val tagName = obj.optString("tag_name", "untagged")
        val releaseName = obj.optString("name", "").ifBlank { tagName }
        val publishedAt = obj.optString("published_at", "")
        val htmlUrl = obj.optString("html_url", "")

        var apkAsset: ReleaseAssetInfo? = null
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val item = assets.optJSONObject(i) ?: continue
                val assetName = item.optString("name", "")
                val downloadUrl = item.optString("browser_download_url", "")
                val size = item.optLong("size", 0L)
                if (assetName.endsWith(".apk", ignoreCase = true)) {
                    apkAsset = ReleaseAssetInfo(assetName, downloadUrl, size)
                    break
                }
            }
            // If no .apk asset found, pick first downloadable asset if available
            if (apkAsset == null && assets.length() > 0) {
                val first = assets.optJSONObject(0)
                if (first != null) {
                    apkAsset = ReleaseAssetInfo(
                        name = first.optString("name", "release-asset"),
                        downloadUrl = first.optString("browser_download_url", ""),
                        sizeBytes = first.optLong("size", 0L)
                    )
                }
            }
        }

        return AppReleaseInfo(
            resolvedRepo = repo,
            usedFallbackRepo = false,
            tagName = tagName,
            releaseName = releaseName,
            publishedAt = publishedAt,
            htmlUrl = htmlUrl,
            apkAsset = apkAsset
        )
    }

    /**
     * Lists GitHub Actions workflows from Source Repo.
     */
    suspend fun fetchWorkflows(
        owner: String,
        sourceRepo: String,
        token: String?
    ): Result<List<WorkflowInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRepo = sourceRepo.trim()
            if (cleanRepo.isEmpty()) return@runCatching emptyList()
            val url = "$BASE_URL/repos/${encodeSegment(owner)}/${encodeSegment(cleanRepo)}/actions/workflows"
            val request = baseRequestBuilder(url, token).get().build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 404) return@runCatching emptyList()
                if (!response.isSuccessful) {
                    throw GitHubApiException(response.code, parseGitHubErrorMessage(response.code, body))
                }
                val root = JSONObject(body)
                val arr = root.optJSONArray("workflows") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val wf = arr.optJSONObject(i) ?: continue
                        add(
                            WorkflowInfo(
                                id = wf.optLong("id", 0L),
                                name = wf.optString("name", "Workflow"),
                                path = wf.optString("path", ""),
                                state = wf.optString("state", "active"),
                                htmlUrl = wf.optString("html_url", "")
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Triggers a GitHub Actions workflow via workflow_dispatch API.
     */
    suspend fun triggerWorkflowDispatch(
        owner: String,
        sourceRepo: String,
        workflowId: Long,
        ref: String,
        token: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_URL/repos/${encodeSegment(owner)}/${encodeSegment(sourceRepo)}/actions/workflows/$workflowId/dispatches"
            val payload = JSONObject().put("ref", ref.trim().ifEmpty { "main" })
            val request = baseRequestBuilder(url, token)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    throw GitHubApiException(response.code, parseGitHubErrorMessage(response.code, body))
                }
            }
        }
    }

    private fun executeGetJsonObjectOrNull(url: String, token: String?): JSONObject? {
        val request = baseRequestBuilder(url, token).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            return runCatching { JSONObject(body) }.getOrNull()
        }
    }

    private fun baseRequestBuilder(url: String, token: String?): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "EclipseCore-Android/1.0")
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer ${token.trim()}")
        }
        return builder
    }

    private fun encodeSegment(segment: String): String {
        return URLEncoder.encode(segment.trim(), "UTF-8").replace("+", "%20")
    }

    private fun encodeRepoPath(path: String): String {
        return path.trim()
            .trimStart('/')
            .split('/')
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .joinToString("/") { segment -> encodeSegment(segment) }
    }

    private fun parseGitHubErrorMessage(statusCode: Int, rawBody: String): String {
        val parsed = runCatching { JSONObject(rawBody).optString("message", "") }.getOrDefault("")
        return when (statusCode) {
            401 -> "Authentication failed (401). Check your GitHub Personal Access Token."
            403 -> "Access denied (403). Ensure your token has 'repo' and 'workflow' scopes."
            404 -> parsed.ifBlank { "Repository or path not found (404)." }
            409 -> "Remote file changed on GitHub (409 SHA conflict). Tap Sync to pull latest."
            422 -> parsed.ifBlank { "Workflow dispatch rejected (422). Confirm workflow supports workflow_dispatch." }
            else -> parsed.ifBlank { "GitHub API error ($statusCode)." }
        }
    }
}
