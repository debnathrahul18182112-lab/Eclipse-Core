package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val latestVersion: String,
    val latestVersionCode: Int,
    val releaseNotes: String,
    val apkUrl: String,
    val downloadUrl: String,
    val updateAvailable: Boolean,
    val source: String
) {
    val resolvedDownloadUrl: String
        get() = downloadUrl.ifBlank { apkUrl }.ifBlank { AppSelfUpdater.DEFAULT_APK_URL }
}

enum class InstallLaunchOutcome {
    INSTALLER_LAUNCHED,
    UNKNOWN_SOURCES_PERMISSION_REQUIRED
}

/**
 * Built-in instant in-app auto-updater for Eclipse Core.
 * Checks GitHub Contents API (`remote.json` with raw media type & no-cache) with a
 * `releases/latest` fallback, downloads the APK silently with progress, verifies HTTP 200,
 * ZIP/APK magic bytes, package ID, and signing certificate match, then launches the system
 * PackageInstaller via FileProvider.
 */
class AppSelfUpdater {

    companion object {
        const val REPO_OWNER = "debnathrahul18182112-lab"
        const val REPO_NAME = "Eclipse-Core"
        const val REMOTE_JSON_API_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/contents/remote.json"
        const val RELEASES_LATEST_API_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        const val DEFAULT_APK_URL =
            "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest/download/Eclipse-Core-latest.apk"

        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_REDIRECTS = 6
        private const val USER_AGENT = "EclipseCore-Android-Updater"
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        currentVersionName: String,
        token: String? = null
    ): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        val primary = fetchFromRemoteJson(currentVersionCode, token)
        if (primary.isSuccess) {
            return@withContext primary
        }
        val fallback = fetchFromLatestRelease(currentVersionCode, currentVersionName, token)
        if (fallback.isSuccess) {
            return@withContext fallback
        }
        val primaryMsg = primary.exceptionOrNull()?.message.orEmpty()
        val fallbackMsg = fallback.exceptionOrNull()?.message.orEmpty()
        Result.failure(
            IllegalStateException(
                "Update check failed. remote.json: $primaryMsg | releases/latest: $fallbackMsg"
            )
        )
    }

    private fun fetchFromRemoteJson(
        currentVersionCode: Int,
        token: String?
    ): Result<AppUpdateInfo> = runCatching {
        val conn = openGetConnection(
            urlString = REMOTE_JSON_API_URL,
            acceptHeader = "application/vnd.github.raw+json",
            token = token
        )
        try {
            val code = conn.responseCode
            val body = readResponseBody(conn, code)
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            val parsed = parsePossiblyWrappedJson(body)
            val latestVersion = parsed.optString("latestVersion", "").trim().ifEmpty {
                parsed.optString("versionName", "").trim()
            }
            val latestVersionCode = parsed.optInt("latestVersionCode", -1).takeIf { it > 0 }
                ?: parsed.optInt("versionCode", 0)
            if (latestVersionCode <= 0) {
                throw IllegalStateException("remote.json missing valid latestVersionCode")
            }
            val releaseNotes = parsed.optString("releaseNotes", "").trim()
                .ifEmpty { "Performance improvements and stability fixes." }
            val apkUrl = parsed.optString("apkUrl", "").trim().ifEmpty { DEFAULT_APK_URL }
            val downloadUrl = parsed.optString("downloadUrl", "").trim().ifEmpty { apkUrl }

            AppUpdateInfo(
                latestVersion = latestVersion.ifEmpty { "v$latestVersionCode" },
                latestVersionCode = latestVersionCode,
                releaseNotes = releaseNotes,
                apkUrl = apkUrl,
                downloadUrl = downloadUrl,
                updateAvailable = latestVersionCode > currentVersionCode,
                source = "remote.json"
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchFromLatestRelease(
        currentVersionCode: Int,
        currentVersionName: String,
        token: String?
    ): Result<AppUpdateInfo> = runCatching {
        val conn = openGetConnection(
            urlString = RELEASES_LATEST_API_URL,
            acceptHeader = "application/vnd.github+json",
            token = token
        )
        try {
            val code = conn.responseCode
            val body = readResponseBody(conn, code)
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            val obj = JSONObject(body)
            val tagName = obj.optString("tag_name", "").trim()
            val cleanVersion = tagName.removePrefix("v").removePrefix("V").ifEmpty { currentVersionName }
            val releaseNotes = obj.optString("body", "").trim()
                .ifEmpty { "New GitHub Release $tagName is available." }

            var resolvedApkUrl = ""
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.equals("Eclipse-Core-latest.apk", ignoreCase = true) && url.isNotBlank()) {
                        resolvedApkUrl = url
                        break
                    }
                    if (resolvedApkUrl.isBlank() && name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                        resolvedApkUrl = url
                    }
                }
            }
            if (resolvedApkUrl.isBlank()) {
                resolvedApkUrl = DEFAULT_APK_URL
            }

            val newerBySemver = compareVersionStrings(cleanVersion, currentVersionName) > 0
            val inferredVersionCode = if (newerBySemver) currentVersionCode + 1 else currentVersionCode

            AppUpdateInfo(
                latestVersion = cleanVersion,
                latestVersionCode = inferredVersionCode,
                releaseNotes = releaseNotes,
                apkUrl = resolvedApkUrl,
                downloadUrl = resolvedApkUrl,
                updateAvailable = newerBySemver,
                source = "releases/latest"
            )
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        downloadUrl: String,
        versionName: String,
        token: String? = null,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var targetFile: File? = null
        runCatching {
            val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.cacheDir, "updates")
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }
            val safeVersion = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifEmpty { "latest" }
            val outFile = File(downloadsDir, "Eclipse-Core-v$safeVersion.apk")
            targetFile = outFile
            if (outFile.exists()) {
                outFile.delete()
            }

            val conn = openDownloadConnectionWithRedirects(downloadUrl, token)
            try {
                val status = conn.responseCode
                if (status != HttpURLConnection.HTTP_OK) {
                    throw IllegalStateException("APK download failed with HTTP $status.")
                }

                val contentType = conn.contentType?.lowercase().orEmpty()
                if (contentType.startsWith("text/html") || contentType.startsWith("application/json")) {
                    throw IllegalStateException(
                        "Server returned $contentType instead of an Android APK package."
                    )
                }

                val totalBytes = conn.contentLengthLong
                BufferedInputStream(conn.inputStream).use { input ->
                    val buffer = ByteArray(16 * 1024)
                    var firstChunkChecked = false
                    var downloadedBytes = 0L

                    FileOutputStream(outFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            if (!firstChunkChecked) {
                                firstChunkChecked = true
                                if (read < 4 ||
                                    buffer[0] != 0x50.toByte() ||
                                    buffer[1] != 0x4B.toByte() ||
                                    buffer[2] != 0x03.toByte() ||
                                    buffer[3] != 0x04.toByte()
                                ) {
                                    throw IllegalStateException(
                                        "Downloaded file is not a valid APK/ZIP archive."
                                    )
                                }
                            }
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0L) {
                                val pct = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                onProgress(pct)
                            } else {
                                onProgress(-1f)
                            }
                        }
                        output.flush()
                    }
                    if (!firstChunkChecked || downloadedBytes < 1024L) {
                        throw IllegalStateException("Downloaded APK file is empty or truncated.")
                    }
                }
            } finally {
                conn.disconnect()
            }

            onProgress(1f)
            verifyApkPackageAndSignature(context, outFile)
            outFile
        }.onFailure {
            runCatching { targetFile?.delete() }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<InstallLaunchOutcome> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0L) {
            "Downloaded APK is missing. Please download the update again."
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return@runCatching InstallLaunchOutcome.UNKNOWN_SOURCES_PERMISSION_REQUIRED
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        InstallLaunchOutcome.INSTALLER_LAUNCHED
    }

    private fun verifyApkPackageAndSignature(context: Context, apkFile: File) {
        val pm = context.packageManager
        val installedInfo = getInstalledPackageInfoWithSignatures(pm, context.packageName)
            ?: throw IllegalStateException("Unable to inspect installed app signing certificate.")
        val archiveInfo = getArchivePackageInfoWithSignatures(pm, apkFile.absolutePath)
            ?: throw IllegalStateException("Downloaded APK failed Android package archive parsing.")

        if (archiveInfo.packageName != context.packageName) {
            throw IllegalStateException(
                "APK package mismatch: expected ${context.packageName}, got ${archiveInfo.packageName}."
            )
        }

        val installedDigests = extractSignatureSha256Digests(installedInfo)
        val archiveDigests = extractSignatureSha256Digests(archiveInfo)

        if (installedDigests.isEmpty() || archiveDigests.isEmpty()) {
            throw IllegalStateException("Unable to verify APK signing certificates.")
        }

        val signatureMatches = installedDigests.any { it in archiveDigests }
        if (!signatureMatches) {
            throw IllegalStateException(
                "Signing certificate mismatch. The downloaded APK was signed with a different key and cannot safely upgrade this installation."
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfoWithSignatures(
        pm: PackageManager,
        packageName: String
    ): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else {
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            }
        } else {
            pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
        }
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfoWithSignatures(
        pm: PackageManager,
        archivePath: String
    ): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    archivePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else {
                pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNING_CERTIFICATES)
            }
        } else {
            pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNATURES)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSignatureSha256Digests(info: PackageInfo): Set<String> {
        val signatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory ?: signingInfo.apkContentsSigners
            }
        } else {
            info.signatures ?: emptyArray()
        }
        return signatures.map { sig -> sha256Hex(sig.toByteArray()) }.toSet()
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun openGetConnection(
        urlString: String,
        acceptHeader: String,
        token: String?
    ): HttpURLConnection {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            useCaches = false
            setRequestProperty("Accept", acceptHeader)
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("Pragma", "no-cache")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", USER_AGENT)
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer ${token.trim()}")
            }
        }
        return conn
    }

    private fun openDownloadConnectionWithRedirects(
        startUrl: String,
        token: String?
    ): HttpURLConnection {
        var currentUrl = startUrl
        var hops = 0
        while (hops <= MAX_REDIRECTS) {
            val parsed = URL(currentUrl)
            val conn = (parsed.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", USER_AGENT)
                if (!token.isNullOrBlank() && parsed.host.equals("api.github.com", ignoreCase = true)) {
                    setRequestProperty("Authorization", "Bearer ${token.trim()}")
                }
            }
            val status = conn.responseCode
            if (status in listOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308
                )
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect response missing Location header.")
                }
                currentUrl = URL(parsed, location).toString()
                hops++
                continue
            }
            return conn
        }
        throw IllegalStateException("Too many redirects while downloading APK.")
    }

    private fun readResponseBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    private fun parsePossiblyWrappedJson(rawBody: String): JSONObject {
        val obj = JSONObject(rawBody)
        if (obj.has("content") && obj.optString("encoding").equals("base64", ignoreCase = true)) {
            val b64 = obj.getString("content").replace("\n", "").replace("\r", "")
            val decoded = String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
            return JSONObject(decoded)
        }
        return obj
    }

    private fun compareVersionStrings(candidate: String, current: String): Int {
        val a = candidate.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val b = current.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }
}
