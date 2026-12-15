package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

const val HIKARI_DECK_LIVE_URL = "https://debnathrahul18182112-lab.github.io/Hikari-Deck/"
const val DEFAULT_COMMIT_MESSAGE = "Update remote config from Eclipse Core"

enum class NoticeSeverity(val value: String, val label: String) {
    INFO("info", "Info"),
    WARNING("warning", "Warning"),
    UPDATE("update", "Update");

    companion object {
        fun fromValue(raw: String?): NoticeSeverity =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: INFO
    }
}

enum class LabModuleMode(val value: String, val label: String) {
    URL("url", "Remote URL"),
    INLINE_HTML("inline_html", "Inline HTML/CSS/JS");

    companion object {
        fun fromValue(raw: String?): LabModuleMode =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: URL
    }
}

data class GitHubRepoSettings(
    val owner: String = "debnathrahul18182112-lab",
    val controlRepo: String = "Hikari-Deck",
    val configPath: String = "remote-control/apps-config.json",
    val branch: String = "main"
) {
    fun rawGitHubUrl(): String {
        val cleanPath = configPath.trimStart('/')
        return "https://raw.githubusercontent.com/${owner.trim()}/${controlRepo.trim()}/${branch.trim()}/$cleanPath"
    }
}

data class NoticeBanner(
    val enabled: Boolean = false,
    val title: String = "",
    val message: String = "",
    val severity: NoticeSeverity = NoticeSeverity.INFO,
    val actionUrl: String = ""
)

data class DynamicLabModule(
    val id: String,
    val title: String,
    val description: String = "",
    val enabled: Boolean = true,
    val mode: LabModuleMode = LabModuleMode.URL,
    val content: String = ""
)

data class AppRemoteProfile(
    val id: String,
    val name: String,
    val sourceRepo: String,
    val releaseRepo: String,
    val iconUrl: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Scheduled maintenance in progress. Please check back shortly.",
    val minVersionCode: Int? = null,
    val updateUrl: String = "",
    val noticeBanner: NoticeBanner = NoticeBanner(),
    val featureFlags: Map<String, Boolean> = linkedMapOf(
        "show_labs_tab" to true,
        "enable_ai_fallback" to true,
        "enable_beta_ui" to false
    ),
    val remoteVariables: Map<String, String> = linkedMapOf(),
    val dynamicModules: List<DynamicLabModule> = emptyList()
)

data class EclipseAppsConfig(
    val schemaVersion: Int = 1,
    val updatedAt: String = currentIsoTimestamp(),
    val updatedBy: String = "Eclipse Core",
    val apps: Map<String, AppRemoteProfile> = defaultAppProfiles()
)

data class ReleaseAssetInfo(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

data class AppReleaseInfo(
    val resolvedRepo: String,
    val usedFallbackRepo: Boolean,
    val tagName: String,
    val releaseName: String,
    val publishedAt: String,
    val htmlUrl: String,
    val apkAsset: ReleaseAssetInfo?
)

data class WorkflowInfo(
    val id: Long,
    val name: String,
    val path: String,
    val state: String,
    val htmlUrl: String
)

data class WorkflowRunInfo(
    val id: Long,
    val name: String,
    val displayTitle: String,
    val status: String,
    val conclusion: String,
    val createdAt: String,
    val updatedAt: String,
    val htmlUrl: String,
    val headBranch: String,
    val headSha: String
) {
    val effectiveState: String
        get() = when {
            status.equals("completed", ignoreCase = true) && conclusion.isNotBlank() -> conclusion.lowercase(Locale.US)
            status.isNotBlank() -> status.lowercase(Locale.US)
            else -> "unknown"
        }
}

data class RepoFileSnapshot(
    val path: String,
    val content: String,
    val sha: String?,
    val exists: Boolean
)

data class VersionBumpSnapshot(
    val gradlePath: String = "app/build.gradle.kts",
    val gradleContent: String = "",
    val gradleSha: String? = null,
    val currentVersionCode: Int? = null,
    val currentVersionName: String = "",
    val remoteJsonContent: String = "",
    val remoteJsonSha: String? = null,
    val remoteJsonExists: Boolean = false,
    val currentReleaseNotes: String = ""
)

fun currentIsoTimestamp(): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    return formatter.format(Date())
}

fun defaultAppProfiles(): LinkedHashMap<String, AppRemoteProfile> {
    val profiles = listOf(
        AppRemoteProfile(
            id = "akari",
            name = "AKARI",
            sourceRepo = "AKARI",
            releaseRepo = "AKARI-RELEASE",
            remoteVariables = linkedMapOf(
                "accent_hex" to "#22D3EE",
                "ai_models" to "gemini-2.5-flash,gemini-2.5-pro"
            )
        ),
        AppRemoteProfile(
            id = "auraplay",
            name = "AuraPlay",
            sourceRepo = "AURA-PLAY",
            releaseRepo = "AURA-PLAY-RELEASE",
            remoteVariables = linkedMapOf(
                "accent_hex" to "#818CF8"
            )
        ),
        AppRemoteProfile(
            id = "komatrack",
            name = "KomaTrack",
            sourceRepo = "KomaTrack",
            releaseRepo = "KomaTrack",
            remoteVariables = linkedMapOf(
                "accent_hex" to "#38BDF8"
            )
        ),
        AppRemoteProfile(
            id = "yomi",
            name = "Yomi / KomaVault",
            sourceRepo = "KomaVault",
            releaseRepo = "KomaVault",
            remoteVariables = linkedMapOf(
                "accent_hex" to "#A78BFA"
            )
        ),
        AppRemoteProfile(
            id = "kana",
            name = "Kana / KomaTL",
            sourceRepo = "KomaTL",
            releaseRepo = "KomaTL",
            remoteVariables = linkedMapOf(
                "accent_hex" to "#34D399"
            )
        ),
        AppRemoteProfile(
            id = "hypershield",
            name = "HyperShield",
            sourceRepo = "HyperShield",
            releaseRepo = "HyperShield",
            remoteVariables = linkedMapOf(
                "accent_hex" to "#F59E0B"
            )
        ),
        AppRemoteProfile(
            id = "secretnote",
            name = "SecretNote",
            sourceRepo = "Secret-Note",
            releaseRepo = "Secret-Note",
            remoteVariables = linkedMapOf(
                "accent_hex" to "#38BDF8"
            )
        ),
        AppRemoteProfile(
            id = "cstudio",
            name = "C Studio",
            sourceRepo = "C-compiler-",
            releaseRepo = "C-compiler-",
            remoteVariables = linkedMapOf(
                "accent_hex" to "#22D3EE"
            )
        )
    )
    return LinkedHashMap<String, AppRemoteProfile>().apply {
        profiles.forEach { put(it.id, it) }
    }
}

object EclipseConfigCodec {

    fun toJsonString(config: EclipseAppsConfig, indentSpaces: Int = 2): String {
        val root = JSONObject()
        root.put("schemaVersion", config.schemaVersion)
        root.put("updatedAt", config.updatedAt)
        root.put("updatedBy", config.updatedBy)

        val appsObj = JSONObject()
        config.apps.forEach { (key, app) ->
            val appObj = JSONObject()
            appObj.put("id", app.id)
            appObj.put("name", app.name)
            appObj.put("sourceRepo", app.sourceRepo)
            appObj.put("releaseRepo", app.releaseRepo)
            if (app.iconUrl.isNotBlank()) {
                appObj.put("iconUrl", app.iconUrl)
            }
            appObj.put("maintenanceMode", app.maintenanceMode)
            appObj.put("maintenanceMessage", app.maintenanceMessage)
            if (app.minVersionCode != null && app.minVersionCode > 0) {
                appObj.put("minVersionCode", app.minVersionCode)
            }
            if (app.updateUrl.isNotBlank()) {
                appObj.put("updateUrl", app.updateUrl)
            }

            val noticeObj = JSONObject()
            noticeObj.put("enabled", app.noticeBanner.enabled)
            noticeObj.put("title", app.noticeBanner.title)
            noticeObj.put("message", app.noticeBanner.message)
            noticeObj.put("severity", app.noticeBanner.severity.value)
            noticeObj.put("actionUrl", app.noticeBanner.actionUrl)
            appObj.put("noticeBanner", noticeObj)

            val flagsObj = JSONObject()
            app.featureFlags.forEach { (flagKey, flagValue) ->
                flagsObj.put(flagKey, flagValue)
            }
            appObj.put("featureFlags", flagsObj)

            val varsObj = JSONObject()
            app.remoteVariables.forEach { (varKey, varValue) ->
                varsObj.put(varKey, varValue)
            }
            appObj.put("remoteVariables", varsObj)

            val labsArr = JSONArray()
            app.dynamicModules.forEach { lab ->
                val labObj = JSONObject()
                labObj.put("id", lab.id)
                labObj.put("title", lab.title)
                labObj.put("description", lab.description)
                labObj.put("enabled", lab.enabled)
                labObj.put("mode", lab.mode.value)
                labObj.put("content", lab.content)
                labsArr.put(labObj)
            }
            appObj.put("dynamicModules", labsArr)

            appsObj.put(key, appObj)
        }
        root.put("apps", appsObj)
        return root.toString(indentSpaces)
    }

    fun fromJsonString(rawJson: String): Result<EclipseAppsConfig> = runCatching {
        val root = JSONObject(rawJson)
        val schemaVersion = root.optInt("schemaVersion", 1)
        val updatedAt = root.optString("updatedAt", currentIsoTimestamp())
        val updatedBy = root.optString("updatedBy", "Eclipse Core")

        val appsMap = LinkedHashMap<String, AppRemoteProfile>()
        val appsObj = root.optJSONObject("apps")
        if (appsObj != null) {
            val keys = appsObj.keys()
            while (keys.hasNext()) {
                val appKey = keys.next()
                val appObj = appsObj.optJSONObject(appKey) ?: continue
                val noticeObj = appObj.optJSONObject("noticeBanner")
                val notice = if (noticeObj != null) {
                    NoticeBanner(
                        enabled = noticeObj.optBoolean("enabled", false),
                        title = noticeObj.optString("title", ""),
                        message = noticeObj.optString("message", ""),
                        severity = NoticeSeverity.fromValue(noticeObj.optString("severity", "info")),
                        actionUrl = noticeObj.optString("actionUrl", "")
                    )
                } else {
                    NoticeBanner()
                }

                val flags = LinkedHashMap<String, Boolean>()
                val flagsObj = appObj.optJSONObject("featureFlags")
                if (flagsObj != null) {
                    val fKeys = flagsObj.keys()
                    while (fKeys.hasNext()) {
                        val fk = fKeys.next()
                        flags[fk] = flagsObj.optBoolean(fk, false)
                    }
                }

                val vars = LinkedHashMap<String, String>()
                val varsObj = appObj.optJSONObject("remoteVariables")
                if (varsObj != null) {
                    val vKeys = varsObj.keys()
                    while (vKeys.hasNext()) {
                        val vk = vKeys.next()
                        vars[vk] = varsObj.optString(vk, "")
                    }
                }

                val labs = mutableListOf<DynamicLabModule>()
                val labsArr = appObj.optJSONArray("dynamicModules") ?: appObj.optJSONArray("dynamicLabs")
                if (labsArr != null) {
                    for (i in 0 until labsArr.length()) {
                        val labObj = labsArr.optJSONObject(i) ?: continue
                        val labId = labObj.optString("id", "lab_${i + 1}")
                        labs.add(
                            DynamicLabModule(
                                id = labId,
                                title = labObj.optString("title", labId),
                                description = labObj.optString("description", ""),
                                enabled = labObj.optBoolean("enabled", true),
                                mode = LabModuleMode.fromValue(labObj.optString("mode", "url")),
                                content = labObj.optString("content", "")
                            )
                        )
                    }
                }

                val id = appObj.optString("id", appKey).ifBlank { appKey }
                val minCodeRaw = if (appObj.has("minVersionCode") && !appObj.isNull("minVersionCode")) {
                    appObj.optInt("minVersionCode", 0).takeIf { it > 0 }
                } else null
                appsMap[id] = AppRemoteProfile(
                    id = id,
                    name = appObj.optString("name", id),
                    sourceRepo = appObj.optString("sourceRepo", ""),
                    releaseRepo = appObj.optString("releaseRepo", ""),
                    iconUrl = appObj.optString("iconUrl", ""),
                    maintenanceMode = appObj.optBoolean("maintenanceMode", false),
                    maintenanceMessage = appObj.optString(
                        "maintenanceMessage",
                        "Scheduled maintenance in progress. Please check back shortly."
                    ),
                    minVersionCode = minCodeRaw,
                    updateUrl = appObj.optString("updateUrl", ""),
                    noticeBanner = notice,
                    featureFlags = flags,
                    remoteVariables = vars,
                    dynamicModules = labs
                )
            }
        }

        EclipseAppsConfig(
            schemaVersion = schemaVersion,
            updatedAt = updatedAt,
            updatedBy = updatedBy,
            apps = if (appsMap.isEmpty()) defaultAppProfiles() else appsMap
        )
    }
}

fun isSafeHttpUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return false
    val lower = trimmed.lowercase(Locale.US)
    return (lower.startsWith("https://") || lower.startsWith("http://")) &&
        !trimmed.any { it.isWhitespace() }
}
