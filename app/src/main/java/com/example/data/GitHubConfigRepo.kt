package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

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
 * Direct GitHub REST API engine powered by built-in HttpURLConnection, org.json, and Coroutines.
 * Handles remote-control/apps-config.json sync/commits, GitHub Releases lookup, and Actions dispatches.
 */
class GitHubConfigRepo {

    companion object {
        private const val BASE_URL = "https://api.github.com"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 20_000
    }

    private data class HttpResponse(
        val code: Int,
        val body: String
    ) {
        val isSuccessful: Boolean get() = code in 200..299
    }

    /**
     * Fetches remote-control/apps-config.json via GitHub Contents API.
     * Decodes Base64, stores file SHA, and auto-creates the default 8-app JSON if HTTP 404 is returned.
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

            val response = executeRequest(
                method = "GET",
                urlString = url,
                token = token
            )
            when {
                response.isSuccessful -> {
                    val json = JSONObject(response.body)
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
                        message = parseGitHubErrorMessage(response.code, response.body)
                    )
                }
            }
        }
    }

    /**
     * Commits updated apps-config.json to GitHub using Base64 encoding and SHA tracking.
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

            val response = executeRequest(
                method = "PUT",
                urlString = url,
                token = token,
                jsonBody = payload.toString()
            )
            if (!response.isSuccessful) {
                throw GitHubApiException(
                    statusCode = response.code,
                    message = parseGitHubErrorMessage(response.code, response.body)
                )
            }

            val root = JSONObject(response.body)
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

    /**
     * Fetches the latest release tag & direct APK download URL from Release Repo,
     * falling back to Source Repo if Release Repo has no published releases.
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
        val latestResp = executeRequest("GET", latestUrl, token)
        if (latestResp.isSuccessful && latestResp.body.isNotBlank()) {
            val obj = runCatching { JSONObject(latestResp.body) }.getOrNull()
            if (obj != null) return parseReleaseObject(repo, obj)
        }

        // Fallback to first release in list (covers prereleases when /releases/latest returns 404)
        val listUrl = "$BASE_URL/repos/$encodedOwner/$encodedRepo/releases?per_page=1"
        val listResp = executeRequest("GET", listUrl, token)
        if (!listResp.isSuccessful || listResp.body.isBlank()) return null
        val array = runCatching { JSONArray(listResp.body) }.getOrNull() ?: return null
        if (array.length() == 0) return null
        val first = array.optJSONObject(0) ?: return null
        return parseReleaseObject(repo, first)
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
     * Lists available GitHub Actions workflows from Source Repo.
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
            val response = executeRequest("GET", url, token)
            if (response.code == 404) return@runCatching emptyList()
            if (!response.isSuccessful) {
                throw GitHubApiException(response.code, parseGitHubErrorMessage(response.code, response.body))
            }
            val root = JSONObject(response.body)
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

    /**
     * Triggers a GitHub Actions workflow via workflow_dispatch API:
     * POST /repos/{owner}/{repo}/actions/workflows/{workflow_id}/dispatches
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
            val response = executeRequest(
                method = "POST",
                urlString = url,
                token = token,
                jsonBody = payload.toString()
            )
            if (!response.isSuccessful) {
                throw GitHubApiException(response.code, parseGitHubErrorMessage(response.code, response.body))
            }
        }
    }

    /**
     * Auto-detects the highest-resolution launcher icon in a repository using the GitHub Git Trees API:
     * GET /repos/{owner}/{sourceRepo}/git/trees/{branch}?recursive=1
     */
    suspend fun detectAppIconUrl(
        owner: String,
        sourceRepo: String,
        branch: String = "main",
        token: String?
    ): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = owner.trim()
            val cleanRepo = sourceRepo.trim()
            if (cleanOwner.isEmpty() || cleanRepo.isEmpty()) return@runCatching null

            val candidateBranches = listOf(branch.trim().ifEmpty { "main" }, "main", "master").distinct()
            for (ref in candidateBranches) {
                val url = "$BASE_URL/repos/${encodeSegment(cleanOwner)}/${encodeSegment(cleanRepo)}/git/trees/${encodeSegment(ref)}?recursive=1"
                val response = executeRequest("GET", url, token)
                if (!response.isSuccessful || response.body.isBlank()) continue

                val root = JSONObject(response.body)
                val tree = root.optJSONArray("tree") ?: continue
                var bestPath: String? = null
                var bestScore = Int.MAX_VALUE

                for (i in 0 until tree.length()) {
                    val item = tree.optJSONObject(i) ?: continue
                    if (item.optString("type") != "blob") continue
                    val path = item.optString("path", "")
                    val score = rankIconPath(path)
                    if (score < bestScore) {
                        bestScore = score
                        bestPath = path
                    }
                }

                if (bestPath != null) {
                    val encodedPath = encodeRepoPath(bestPath)
                    return@runCatching "https://raw.githubusercontent.com/${encodeSegment(cleanOwner)}/${encodeSegment(cleanRepo)}/${encodeSegment(ref)}/$encodedPath"
                }
                return@runCatching null
            }
            null
        }
    }

    private fun rankIconPath(path: String): Int {
        val lower = path.lowercase()
        val isRaster = lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")
        if (!isRaster) return Int.MAX_VALUE
        if (lower.contains("ic_launcher_background") || lower.contains("/test/") || lower.contains("/androidtest/")) {
            return Int.MAX_VALUE
        }
        val fileName = lower.substringAfterLast('/')
        return when {
            lower.contains("mipmap-xxxhdpi/") && fileName.startsWith("ic_launcher") && !fileName.contains("round") -> 1
            lower.contains("mipmap-xxxhdpi/") && fileName.startsWith("ic_launcher") -> 2
            lower.contains("mipmap-xxhdpi/") && fileName.startsWith("ic_launcher") && !fileName.contains("round") -> 3
            lower.contains("mipmap-xxhdpi/") && fileName.startsWith("ic_launcher") -> 4
            lower.contains("ic_launcher_foreground") -> 5
            lower.contains("mipmap-xhdpi/") && fileName.startsWith("ic_launcher") -> 6
            lower.contains("mipmap-hdpi/") && fileName.startsWith("ic_launcher") -> 7
            fileName == "icon.png" || fileName == "icon.webp" || fileName == "app_icon.png" -> 8
            fileName == "logo.png" || fileName == "logo.webp" -> 9
            fileName.startsWith("ic_launcher") -> 10
            fileName.contains("eclipse_icon") || fileName.contains("app_logo") -> 11
            else -> Int.MAX_VALUE
        }
    }

    /**
     * Fetches the latest GitHub Actions workflow runs for live build status monitoring:
     * GET /repos/{owner}/{sourceRepo}/actions/runs?per_page=3
     */
    suspend fun fetchRecentWorkflowRuns(
        owner: String,
        sourceRepo: String,
        token: String?,
        perPage: Int = 3
    ): Result<List<WorkflowRunInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRepo = sourceRepo.trim()
            if (cleanRepo.isEmpty()) return@runCatching emptyList()
            val url = "$BASE_URL/repos/${encodeSegment(owner)}/${encodeSegment(cleanRepo)}/actions/runs?per_page=$perPage"
            val response = executeRequest("GET", url, token)
            if (response.code == 404) return@runCatching emptyList()
            if (!response.isSuccessful) {
                throw GitHubApiException(response.code, parseGitHubErrorMessage(response.code, response.body))
            }
            val root = JSONObject(response.body)
            val arr = root.optJSONArray("workflow_runs") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val run = arr.optJSONObject(i) ?: continue
                    val headCommitMsg = run.optJSONObject("head_commit")
                        ?.optString("message", "")
                        ?.lineSequence()
                        ?.firstOrNull()
                        .orEmpty()
                    val title = run.optString("display_title", "").ifBlank { headCommitMsg }
                        .ifBlank { run.optString("name", "Workflow Run") }
                    add(
                        WorkflowRunInfo(
                            id = run.optLong("id", 0L),
                            name = run.optString("name", "Workflow"),
                            displayTitle = title,
                            status = run.optString("status", "queued"),
                            conclusion = run.optString("conclusion", ""),
                            createdAt = run.optString("created_at", ""),
                            updatedAt = run.optString("updated_at", ""),
                            htmlUrl = run.optString("html_url", ""),
                            headBranch = run.optString("head_branch", "main"),
                            headSha = run.optString("head_sha", "")
                        )
                    )
                }
            }
        }
    }

    /**
     * Reads any UTF-8 text file from a repository via GitHub Contents API.
     */
    suspend fun fetchRepoFile(
        owner: String,
        repo: String,
        path: String,
        branch: String = "main",
        token: String?
    ): Result<RepoFileSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = path.trim().trimStart('/')
            val encodedBranch = URLEncoder.encode(branch.trim().ifEmpty { "main" }, "UTF-8")
            val url = "$BASE_URL/repos/${encodeSegment(owner)}/${encodeSegment(repo)}/contents/${encodeRepoPath(cleanPath)}?ref=$encodedBranch"
            val response = executeRequest("GET", url, token)
            when {
                response.code == 404 -> RepoFileSnapshot(
                    path = cleanPath,
                    content = "",
                    sha = null,
                    exists = false
                )
                !response.isSuccessful -> throw GitHubApiException(
                    response.code,
                    parseGitHubErrorMessage(response.code, response.body)
                )
                else -> {
                    val json = JSONObject(response.body)
                    val sha = json.optString("sha", "").ifBlank { null }
                    val rawBase64 = json.optString("content", "")
                        .replace("\n", "")
                        .replace("\r", "")
                    val decoded = if (rawBase64.isNotEmpty()) {
                        String(Base64.decode(rawBase64, Base64.DEFAULT), Charsets.UTF_8)
                    } else {
                        ""
                    }
                    RepoFileSnapshot(
                        path = cleanPath,
                        content = decoded,
                        sha = sha,
                        exists = true
                    )
                }
            }
        }
    }

    /**
     * Commits a UTF-8 text file to a repository via GitHub Contents API.
     */
    suspend fun commitRepoFile(
        owner: String,
        repo: String,
        path: String,
        content: String,
        currentSha: String?,
        branch: String = "main",
        commitMessage: String,
        token: String
    ): Result<PublishResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = path.trim().trimStart('/')
            val cleanBranch = branch.trim().ifEmpty { "main" }
            val base64Content = Base64.encodeToString(
                content.toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )
            val payload = JSONObject().apply {
                put("message", commitMessage.trim().ifEmpty { "Update $cleanPath from Eclipse Core" })
                put("content", base64Content)
                put("branch", cleanBranch)
                if (!currentSha.isNullOrBlank()) {
                    put("sha", currentSha)
                }
            }
            val url = "$BASE_URL/repos/${encodeSegment(owner)}/${encodeSegment(repo)}/contents/${encodeRepoPath(cleanPath)}"
            val response = executeRequest("PUT", url, token, payload.toString())
            if (!response.isSuccessful) {
                throw GitHubApiException(response.code, parseGitHubErrorMessage(response.code, response.body))
            }
            val root = JSONObject(response.body)
            val newSha = root.optJSONObject("content")?.optString("sha", "").orEmpty()
            val commitObj = root.optJSONObject("commit")
            PublishResult(
                newSha = newSha,
                commitSha = commitObj?.optString("sha", "").orEmpty(),
                commitHtmlUrl = commitObj?.optString("html_url", "").orEmpty(),
                rawUrl = "https://raw.githubusercontent.com/${encodeSegment(owner)}/${encodeSegment(repo)}/${encodeSegment(cleanBranch)}/${encodeRepoPath(cleanPath)}"
            )
        }
    }

    /**
     * Reads app/build.gradle.kts and remote.json from Source Repo to prepare 1-Tap Version Bump & Release.
     */
    suspend fun fetchVersionBumpSnapshot(
        owner: String,
        sourceRepo: String,
        branch: String = "main",
        token: String?
    ): Result<VersionBumpSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val gradleFile = fetchRepoFile(owner, sourceRepo, "app/build.gradle.kts", branch, token).getOrThrow()
            val remoteFile = fetchRepoFile(owner, sourceRepo, "remote.json", branch, token).getOrDefault(
                RepoFileSnapshot("remote.json", "", null, false)
            )
            val versionCodeRegex = Regex("""\bversionCode\s*=?\s*(\d+)""")
            val versionNameRegex = Regex("""\bversionName\s*=?\s*"([^"]+)"""")
            val currentCode = versionCodeRegex.find(gradleFile.content)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val currentName = versionNameRegex.find(gradleFile.content)?.groupValues?.getOrNull(1).orEmpty()

            val currentNotes = if (remoteFile.exists && remoteFile.content.isNotBlank()) {
                runCatching { JSONObject(remoteFile.content).optString("releaseNotes", "") }.getOrDefault("")
            } else {
                ""
            }

            VersionBumpSnapshot(
                gradlePath = "app/build.gradle.kts",
                gradleContent = gradleFile.content,
                gradleSha = gradleFile.sha,
                currentVersionCode = currentCode,
                currentVersionName = currentName,
                remoteJsonContent = remoteFile.content,
                remoteJsonSha = remoteFile.sha,
                remoteJsonExists = remoteFile.exists,
                currentReleaseNotes = currentNotes
            )
        }
    }

    /**
     * Surgically updates ONLY versionCode and versionName in app/build.gradle.kts (never modifying
     * signingConfigs or namespace) and updates latestVersion, latestVersionCode, releaseNotes in remote.json.
     */
    suspend fun commitVersionBumpAndRelease(
        owner: String,
        sourceRepo: String,
        branch: String = "main",
        token: String,
        snapshot: VersionBumpSnapshot,
        nextVersionCode: Int,
        nextVersionName: String,
        releaseNotes: String
    ): Result<VersionBumpSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            require(snapshot.gradleContent.isNotBlank()) {
                "app/build.gradle.kts was not found in $sourceRepo."
            }
            val cleanName = nextVersionName.trim()
            require(cleanName.isNotEmpty() && !cleanName.contains("\"") && !cleanName.contains("\n")) {
                "Enter a valid versionName (e.g. 1.2.0)."
            }
            require(nextVersionCode > 0) { "versionCode must be a positive integer." }

            val versionCodeRegex = Regex("""(\bversionCode\s*=?\s*)\d+""")
            val versionNameRegex = Regex("""(\bversionName\s*=?\s*)"[^"]*"""")
            require(versionCodeRegex.containsMatchIn(snapshot.gradleContent) && versionNameRegex.containsMatchIn(snapshot.gradleContent)) {
                "Could not locate versionCode and versionName in app/build.gradle.kts."
            }

            val updatedGradle = snapshot.gradleContent
                .replaceFirst(versionCodeRegex, "$1$nextVersionCode")
                .replaceFirst(versionNameRegex, "$1\"$cleanName\"")

            val gradleCommit = commitRepoFile(
                owner = owner,
                repo = sourceRepo,
                path = snapshot.gradlePath,
                content = updatedGradle,
                currentSha = snapshot.gradleSha,
                branch = branch,
                commitMessage = "Bump version to v$cleanName ($nextVersionCode) from Eclipse Core",
                token = token
            ).getOrThrow()

            val remoteJsonObj = if (snapshot.remoteJsonExists && snapshot.remoteJsonContent.isNotBlank()) {
                runCatching { JSONObject(snapshot.remoteJsonContent) }.getOrElse { JSONObject() }
            } else {
                JSONObject()
            }
            remoteJsonObj.put("latestVersion", cleanName)
            remoteJsonObj.put("latestVersionCode", nextVersionCode)
            remoteJsonObj.put("releaseNotes", releaseNotes.trim())
            val updatedRemoteJson = remoteJsonObj.toString(2)

            val remoteCommit = commitRepoFile(
                owner = owner,
                repo = sourceRepo,
                path = "remote.json",
                content = updatedRemoteJson,
                currentSha = snapshot.remoteJsonSha,
                branch = branch,
                commitMessage = "Update remote.json for v$cleanName ($nextVersionCode) from Eclipse Core",
                token = token
            ).getOrThrow()

            snapshot.copy(
                gradleContent = updatedGradle,
                gradleSha = gradleCommit.newSha,
                currentVersionCode = nextVersionCode,
                currentVersionName = cleanName,
                remoteJsonContent = updatedRemoteJson,
                remoteJsonSha = remoteCommit.newSha,
                remoteJsonExists = true,
                currentReleaseNotes = releaseNotes.trim()
            )
        }
    }

    private fun executeRequest(
        method: String,
        urlString: String,
        token: String?,
        jsonBody: String? = null
    ): HttpResponse {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            useCaches = false
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "EclipseCore-Android/1.0")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer ${token.trim()}")
            }
            if (jsonBody != null) {
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                doOutput = true
            }
        }

        return try {
            if (jsonBody != null) {
                val payloadBytes = jsonBody.toByteArray(Charsets.UTF_8)
                connection.outputStream.use { out ->
                    out.write(payloadBytes)
                    out.flush()
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
            HttpResponse(code = code, body = responseText)
        } finally {
            connection.disconnect()
        }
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
