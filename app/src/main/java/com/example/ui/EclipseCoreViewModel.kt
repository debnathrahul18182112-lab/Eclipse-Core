package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppReleaseInfo
import com.example.data.AppRemoteProfile
import com.example.data.AppSelfUpdater
import com.example.data.AppUpdateInfo
import com.example.data.CredentialVault
import com.example.data.DEFAULT_COMMIT_MESSAGE
import com.example.data.DynamicLabModule
import com.example.data.EclipseAppsConfig
import com.example.data.EclipseConfigCodec
import com.example.data.GitHubConfigRepo
import com.example.data.GitHubRepoSettings
import com.example.data.InstallLaunchOutcome
import com.example.data.NoticeBanner
import com.example.data.RepoFileSnapshot
import com.example.data.VersionBumpSnapshot
import com.example.data.WorkflowInfo
import com.example.data.WorkflowRunInfo
import com.example.ui.theme.EclipseAppTheme
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    FLEET,
    RAW_JSON,
    SETTINGS
}

enum class SyncStatus {
    LOCAL_PREVIEW,
    SYNCING,
    SYNCED,
    ERROR
}

data class RepoTelemetryState(
    val loadingRelease: Boolean = false,
    val releaseInfo: AppReleaseInfo? = null,
    val releaseError: String? = null,
    val loadingWorkflows: Boolean = false,
    val workflows: List<WorkflowInfo> = emptyList(),
    val workflowsError: String? = null,
    val triggeringWorkflowId: Long? = null,
    val loadingRuns: Boolean = false,
    val workflowRuns: List<WorkflowRunInfo> = emptyList(),
    val runsError: String? = null,
    val loadingVersionBump: Boolean = false,
    val versionBump: VersionBumpSnapshot? = null,
    val versionBumpError: String? = null,
    val isCommittingBump: Boolean = false,
    val loadingQuickFile: Boolean = false,
    val quickFile: RepoFileSnapshot? = null,
    val quickFileError: String? = null,
    val isCommittingQuickFile: Boolean = false
)

data class SelfUpdateState(
    val isChecking: Boolean = false,
    val updateInfo: AppUpdateInfo? = null,
    val showDialog: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApkPath: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class EclipseUiState(
    val initialized: Boolean = false,
    val isUnlocked: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val hasTokenConfigured: Boolean = false,
    val maskedToken: String = "",
    val lockError: String? = null,
    val appTheme: EclipseAppTheme = EclipseAppTheme.OBSIDIAN_BLUE,
    val selfUpdate: SelfUpdateState = SelfUpdateState(),
    val repoSettings: GitHubRepoSettings = GitHubRepoSettings(),
    val activeTab: MainTab = MainTab.FLEET,
    val selectedAppId: String? = null,
    val config: EclipseAppsConfig = EclipseAppsConfig(),
    val trackedSha: String? = null,
    val hasUnsavedChanges: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_PREVIEW,
    val syncMessage: String = "Local draft loaded. Connect a GitHub PAT to sync live.",
    val isPublishing: Boolean = false,
    val isDetectingIcons: Boolean = false,
    val hasAutoDetectedIconsOnce: Boolean = false,
    val lastPublishedRawUrl: String? = null,
    val lastCommitSha: String? = null,
    val lastCommitUrl: String? = null,
    val toastMessage: String? = null,
    val telemetryByAppId: Map<String, RepoTelemetryState> = emptyMap(),
    val searchQuery: String = ""
)

class EclipseCoreViewModel(application: Application) : AndroidViewModel(application) {

    private val vault = CredentialVault(application.applicationContext)
    private val githubApi = GitHubConfigRepo()
    private val selfUpdater = AppSelfUpdater()

    private val _uiState = MutableStateFlow(EclipseUiState())
    val uiState: StateFlow<EclipseUiState> = _uiState.asStateFlow()

    init {
        loadVaultState()
        checkForAppUpdate(silent = true)
    }

    private fun loadVaultState() {
        viewModelScope.launch {
            val snapshot = vault.getSnapshot()
            _uiState.update {
                it.copy(
                    initialized = true,
                    hasPinConfigured = snapshot.hasPin,
                    hasTokenConfigured = snapshot.hasToken,
                    maskedToken = snapshot.tokenMasked,
                    appTheme = snapshot.appTheme,
                    repoSettings = snapshot.repoSettings,
                    syncStatus = if (snapshot.hasToken) SyncStatus.SYNCING else SyncStatus.LOCAL_PREVIEW
                )
            }
        }
    }

    fun setAppTheme(theme: EclipseAppTheme) {
        _uiState.update { it.copy(appTheme = theme) }
        viewModelScope.launch {
            vault.saveAppTheme(theme)
        }
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        if (_uiState.value.selfUpdate.isChecking || _uiState.value.selfUpdate.isDownloading) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    selfUpdate = state.selfUpdate.copy(
                        isChecking = true,
                        errorMessage = null,
                        statusMessage = if (silent) state.selfUpdate.statusMessage else "Checking GitHub for Eclipse Core updates..."
                    )
                )
            }
            val token = vault.readGitHubToken()
            val result = selfUpdater.checkForUpdate(
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
                token = token
            )
            result.fold(
                onSuccess = { info ->
                    _uiState.update { state ->
                        val statusMsg = if (info.updateAvailable) {
                            "Update available: v${info.latestVersion} (code ${info.latestVersionCode})"
                        } else {
                            "Up to date — v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})"
                        }
                        state.copy(
                            selfUpdate = state.selfUpdate.copy(
                                isChecking = false,
                                updateInfo = info,
                                showDialog = info.updateAvailable,
                                errorMessage = null,
                                statusMessage = statusMsg
                            ),
                            toastMessage = when {
                                silent -> state.toastMessage
                                info.updateAvailable -> "Eclipse Core v${info.latestVersion} is ready to install."
                                else -> "Eclipse Core is up to date (v${BuildConfig.VERSION_NAME})."
                            }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            selfUpdate = state.selfUpdate.copy(
                                isChecking = false,
                                errorMessage = if (silent) null else (err.message ?: "Unable to check for updates."),
                                statusMessage = if (silent) state.selfUpdate.statusMessage else "Update check failed."
                            ),
                            toastMessage = if (silent) state.toastMessage else (err.message ?: "Update check failed.")
                        )
                    }
                }
            )
        }
    }

    fun dismissUpdateDialog() {
        if (_uiState.value.selfUpdate.isDownloading) return
        _uiState.update { state ->
            state.copy(selfUpdate = state.selfUpdate.copy(showDialog = false, errorMessage = null))
        }
    }

    fun startInAppUpdateDownload() {
        val info = _uiState.value.selfUpdate.updateInfo ?: return
        if (_uiState.value.selfUpdate.isDownloading) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    selfUpdate = state.selfUpdate.copy(
                        isDownloading = true,
                        downloadProgress = 0f,
                        downloadedApkPath = null,
                        errorMessage = null,
                        statusMessage = "Downloading Eclipse Core v${info.latestVersion}..."
                    )
                )
            }
            val token = vault.readGitHubToken()
            val ctx = getApplication<Application>().applicationContext
            val downloadResult = selfUpdater.downloadAndVerifyApk(
                context = ctx,
                downloadUrl = info.resolvedDownloadUrl,
                versionName = info.latestVersion,
                token = token,
                onProgress = { progress ->
                    _uiState.update { state ->
                        state.copy(
                            selfUpdate = state.selfUpdate.copy(
                                downloadProgress = progress,
                                statusMessage = if (progress >= 0.999f) {
                                    "Verifying package & signing certificate..."
                                } else if (progress >= 0f) {
                                    "Downloading APK... ${(progress * 100).toInt()}%"
                                } else {
                                    "Downloading APK..."
                                }
                            )
                        )
                    }
                }
            )

            downloadResult.fold(
                onSuccess = { apkFile ->
                    val launchResult = selfUpdater.launchApkInstaller(ctx, apkFile)
                    launchResult.fold(
                        onSuccess = { outcome ->
                            _uiState.update { state ->
                                state.copy(
                                    selfUpdate = state.selfUpdate.copy(
                                        isDownloading = false,
                                        downloadProgress = 1f,
                                        downloadedApkPath = apkFile.absolutePath,
                                        errorMessage = null,
                                        statusMessage = when (outcome) {
                                            InstallLaunchOutcome.INSTALLER_LAUNCHED ->
                                                "Signature verified. Android package installer opened."
                                            InstallLaunchOutcome.UNKNOWN_SOURCES_PERMISSION_REQUIRED ->
                                                "Enable 'Install unknown apps' for Eclipse Core, then tap Install Verified APK."
                                        }
                                    )
                                )
                            }
                        },
                        onFailure = { installErr ->
                            _uiState.update { state ->
                                state.copy(
                                    selfUpdate = state.selfUpdate.copy(
                                        isDownloading = false,
                                        downloadedApkPath = apkFile.absolutePath,
                                        errorMessage = installErr.message ?: "Unable to launch package installer."
                                    )
                                )
                            }
                        }
                    )
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            selfUpdate = state.selfUpdate.copy(
                                isDownloading = false,
                                downloadProgress = 0f,
                                downloadedApkPath = null,
                                errorMessage = err.message ?: "APK download or verification failed."
                            )
                        )
                    }
                }
            )
        }
    }

    fun installVerifiedApk() {
        val path = _uiState.value.selfUpdate.downloadedApkPath ?: return
        val file = File(path)
        val ctx = getApplication<Application>().applicationContext
        val result = selfUpdater.launchApkInstaller(ctx, file)
        result.fold(
            onSuccess = { outcome ->
                _uiState.update { state ->
                    state.copy(
                        selfUpdate = state.selfUpdate.copy(
                            errorMessage = null,
                            statusMessage = when (outcome) {
                                InstallLaunchOutcome.INSTALLER_LAUNCHED ->
                                    "Android package installer opened."
                                InstallLaunchOutcome.UNKNOWN_SOURCES_PERMISSION_REQUIRED ->
                                    "Grant 'Install unknown apps' permission, then tap Install Verified APK."
                            }
                        )
                    )
                }
            },
            onFailure = { err ->
                _uiState.update { state ->
                    state.copy(
                        selfUpdate = state.selfUpdate.copy(
                            errorMessage = err.message ?: "Failed to launch installer."
                        )
                    )
                }
            }
        )
    }

    fun clearLockError() {
        _uiState.update { it.copy(lockError = null) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun completeInitialSetup(pin: String, token: String, repoSettings: GitHubRepoSettings) {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            _uiState.update { it.copy(lockError = "Enter a valid 4-digit numeric PIN.") }
            return
        }
        viewModelScope.launch {
            vault.savePin(pin)
            val defaults = GitHubRepoSettings()
            val normalizedRepo = GitHubRepoSettings(
                owner = repoSettings.owner.trim().ifEmpty { defaults.owner },
                controlRepo = repoSettings.controlRepo.trim().ifEmpty { defaults.controlRepo },
                configPath = repoSettings.configPath.trim().trimStart('/').ifEmpty { defaults.configPath },
                branch = repoSettings.branch.trim().ifEmpty { defaults.branch }
            )
            vault.saveRepoSettings(normalizedRepo)
            if (token.isNotBlank()) {
                vault.saveGitHubToken(token.trim())
            }
            val snapshot = vault.getSnapshot()
            _uiState.update {
                it.copy(
                    hasPinConfigured = snapshot.hasPin,
                    hasTokenConfigured = snapshot.hasToken,
                    maskedToken = snapshot.tokenMasked,
                    repoSettings = snapshot.repoSettings,
                    isUnlocked = true,
                    lockError = null
                )
            }
            if (snapshot.hasToken) {
                syncFromGitHub()
            } else {
                _uiState.update {
                    it.copy(
                        syncStatus = SyncStatus.LOCAL_PREVIEW,
                        syncMessage = "Local preview mode active. Add a GitHub PAT in Settings to sync & publish."
                    )
                }
                maybeAutoDetectMissingIconsOnce()
            }
        }
    }

    fun unlockWithPin(pin: String) {
        viewModelScope.launch {
            val valid = vault.verifyPin(pin)
            if (valid) {
                val hasToken = _uiState.value.hasTokenConfigured
                _uiState.update { it.copy(isUnlocked = true, lockError = null) }
                if (hasToken) {
                    syncFromGitHub()
                } else {
                    maybeAutoDetectMissingIconsOnce()
                }
            } else {
                _uiState.update { it.copy(lockError = "Incorrect 4-digit PIN. Try again.") }
            }
        }
    }

    fun lockNow() {
        _uiState.update {
            it.copy(
                isUnlocked = false,
                selectedAppId = null,
                lockError = null
            )
        }
    }

    fun resetVaultAndLock() {
        viewModelScope.launch {
            val currentTheme = _uiState.value.appTheme
            vault.resetVault()
            _uiState.value = EclipseUiState(
                initialized = true,
                isUnlocked = false,
                hasPinConfigured = false,
                hasTokenConfigured = false,
                appTheme = currentTheme,
                toastMessage = "Local vault cleared."
            )
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab, selectedAppId = null) }
    }

    fun openAppEditor(appId: String) {
        _uiState.update { it.copy(selectedAppId = appId) }
        refreshAppTelemetry(appId)
    }

    fun closeAppEditor() {
        _uiState.update { it.copy(selectedAppId = null) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun syncFromGitHub() {
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            if (token.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        syncStatus = SyncStatus.LOCAL_PREVIEW,
                        syncMessage = "No GitHub PAT stored. Add one in Settings to sync remote-control/apps-config.json."
                    )
                }
                return@launch
            }
            val settings = _uiState.value.repoSettings
            _uiState.update {
                it.copy(
                    syncStatus = SyncStatus.SYNCING,
                    syncMessage = "Fetching ${settings.configPath} from ${settings.owner}/${settings.controlRepo}..."
                )
            }
            val result = githubApi.fetchOrInitializeConfig(settings, token)
            result.fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            config = file.config,
                            trackedSha = file.sha,
                            hasUnsavedChanges = false,
                            syncStatus = SyncStatus.SYNCED,
                            syncMessage = if (file.createdInitially) {
                                "Initialized default 8-app config on GitHub (SHA ${file.sha.take(7)})"
                            } else {
                                "Synced from ${settings.branch} • SHA ${file.sha.take(7)}"
                            },
                            toastMessage = if (file.createdInitially) {
                                "Auto-created ${settings.configPath} with all 8 app profiles"
                            } else {
                                "Config synced from GitHub"
                            }
                        )
                    }
                    maybeAutoDetectMissingIconsOnce()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            syncStatus = SyncStatus.ERROR,
                            syncMessage = err.message ?: "Failed to sync with GitHub.",
                            toastMessage = err.message ?: "GitHub sync failed"
                        )
                    }
                }
            )
        }
    }

    fun publishLiveChanges() {
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            if (token.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        activeTab = MainTab.SETTINGS,
                        selectedAppId = null,
                        toastMessage = "Add a GitHub PAT with repo & workflow scopes in Settings to publish."
                    )
                }
                return@launch
            }
            val state = _uiState.value
            _uiState.update { it.copy(isPublishing = true) }
            val result = githubApi.publishConfig(
                settings = state.repoSettings,
                token = token,
                config = state.config,
                currentSha = state.trackedSha,
                commitMessage = DEFAULT_COMMIT_MESSAGE
            )
            result.fold(
                onSuccess = { published ->
                    _uiState.update {
                        it.copy(
                            isPublishing = false,
                            trackedSha = published.newSha,
                            hasUnsavedChanges = false,
                            syncStatus = SyncStatus.SYNCED,
                            syncMessage = "Published live • SHA ${published.newSha.take(7)}",
                            lastPublishedRawUrl = published.rawUrl,
                            lastCommitSha = published.commitSha,
                            lastCommitUrl = published.commitHtmlUrl,
                            toastMessage = "Published live to ${state.repoSettings.controlRepo}!"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isPublishing = false,
                            syncStatus = SyncStatus.ERROR,
                            syncMessage = err.message ?: "Publish failed.",
                            toastMessage = err.message ?: "Failed to publish changes"
                        )
                    }
                }
            )
        }
    }

    fun dismissPublishBanner() {
        _uiState.update { it.copy(lastPublishedRawUrl = null) }
    }

    // --- App Profile CRUD & Per-App Controls ---

    fun upsertAppProfile(profile: AppRemoteProfile, originalId: String? = null) {
        val cleanId = profile.id.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "")
        if (cleanId.isEmpty()) return
        val normalized = profile.copy(
            id = cleanId,
            name = profile.name.trim().ifEmpty { cleanId },
            sourceRepo = profile.sourceRepo.trim(),
            releaseRepo = profile.releaseRepo.trim().ifEmpty { profile.sourceRepo.trim() }
        )
        mutateConfig { current ->
            val updatedMap = LinkedHashMap(current.apps)
            if (originalId != null && originalId != cleanId) {
                updatedMap.remove(originalId)
            }
            updatedMap[cleanId] = normalized
            current.copy(apps = updatedMap)
        }
        if (originalId != null && _uiState.value.selectedAppId == originalId) {
            _uiState.update { it.copy(selectedAppId = cleanId) }
        }
    }

    fun deleteAppProfile(appId: String) {
        mutateConfig { current ->
            val updatedMap = LinkedHashMap(current.apps)
            updatedMap.remove(appId)
            current.copy(apps = updatedMap)
        }
        if (_uiState.value.selectedAppId == appId) {
            _uiState.update { it.copy(selectedAppId = null) }
        }
    }

    fun updateApp(appId: String, transform: (AppRemoteProfile) -> AppRemoteProfile) {
        mutateConfig { current ->
            val existing = current.apps[appId] ?: return@mutateConfig current
            val updatedMap = LinkedHashMap(current.apps)
            updatedMap[appId] = transform(existing)
            current.copy(apps = updatedMap)
        }
    }

    fun updateMaintenance(appId: String, enabled: Boolean, message: String) {
        updateApp(appId) { it.copy(maintenanceMode = enabled, maintenanceMessage = message) }
    }

    fun updateForceUpdate(appId: String, minVersionCode: Int?, updateUrl: String) {
        updateApp(appId) {
            it.copy(
                minVersionCode = minVersionCode?.takeIf { code -> code > 0 },
                updateUrl = updateUrl.trim()
            )
        }
    }

    fun maybeAutoDetectMissingIconsOnce() {
        val state = _uiState.value
        if (state.hasAutoDetectedIconsOnce || state.isDetectingIcons) return
        val anyMissing = state.config.apps.values.any { it.iconUrl.isBlank() && it.sourceRepo.isNotBlank() }
        if (!anyMissing) {
            _uiState.update { it.copy(hasAutoDetectedIconsOnce = true) }
            return
        }
        _uiState.update { it.copy(hasAutoDetectedIconsOnce = true) }
        autoDetectAllIcons(onlyMissing = true, silent = true)
    }

    fun autoDetectAllIcons(onlyMissing: Boolean = false, silent: Boolean = false) {
        if (_uiState.value.isDetectingIcons) return
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            val owner = _uiState.value.repoSettings.owner
            val branch = _uiState.value.repoSettings.branch
            val targets = _uiState.value.config.apps.values.filter { app ->
                app.sourceRepo.isNotBlank() && (!onlyMissing || app.iconUrl.isBlank())
            }
            if (targets.isEmpty()) {
                if (!silent) {
                    _uiState.update { it.copy(toastMessage = "All apps already have icon URLs configured.") }
                }
                return@launch
            }
            _uiState.update { it.copy(isDetectingIcons = true) }
            val detectedPairs = coroutineScope {
                targets.map { app ->
                    async {
                        val url = githubApi.detectAppIconUrl(
                            owner = owner,
                            sourceRepo = app.sourceRepo,
                            branch = branch,
                            token = token
                        ).getOrNull()
                        app.id to url
                    }
                }.awaitAll()
            }
            var updatedCount = 0
            _uiState.update { state ->
                val updatedMap = LinkedHashMap(state.config.apps)
                detectedPairs.forEach { (appId, foundUrl) ->
                    val existing = updatedMap[appId]
                    if (existing != null && !foundUrl.isNullOrBlank() && existing.iconUrl != foundUrl) {
                        updatedMap[appId] = existing.copy(iconUrl = foundUrl)
                        updatedCount++
                    }
                }
                state.copy(
                    isDetectingIcons = false,
                    config = if (updatedCount > 0) state.config.copy(apps = updatedMap) else state.config,
                    hasUnsavedChanges = state.hasUnsavedChanges || updatedCount > 0,
                    toastMessage = when {
                        silent -> state.toastMessage
                        updatedCount > 0 -> "Auto-detected $updatedCount app icon(s). Tap Publish Live to save."
                        else -> "No new launcher icons found across repositories."
                    }
                )
            }
        }
    }

    fun detectSingleAppIcon(sourceRepo: String, onResult: (String?) -> Unit) {
        val cleanRepo = sourceRepo.trim()
        if (cleanRepo.isEmpty()) {
            onResult(null)
            return
        }
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            val settings = _uiState.value.repoSettings
            val url = githubApi.detectAppIconUrl(
                owner = settings.owner,
                sourceRepo = cleanRepo,
                branch = settings.branch,
                token = token
            ).getOrNull()
            onResult(url)
        }
    }

    fun updateNoticeBanner(appId: String, banner: NoticeBanner) {
        updateApp(appId) { it.copy(noticeBanner = banner) }
    }

    fun setFeatureFlag(appId: String, key: String, value: Boolean) {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return
        updateApp(appId) { app ->
            val updated = LinkedHashMap(app.featureFlags)
            updated[cleanKey] = value
            app.copy(featureFlags = updated)
        }
    }

    fun deleteFeatureFlag(appId: String, key: String) {
        updateApp(appId) { app ->
            val updated = LinkedHashMap(app.featureFlags)
            updated.remove(key)
            app.copy(featureFlags = updated)
        }
    }

    fun setRemoteVariable(appId: String, key: String, value: String, originalKey: String? = null) {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return
        updateApp(appId) { app ->
            val updated = LinkedHashMap(app.remoteVariables)
            if (originalKey != null && originalKey != cleanKey) {
                updated.remove(originalKey)
            }
            updated[cleanKey] = value
            app.copy(remoteVariables = updated)
        }
    }

    fun deleteRemoteVariable(appId: String, key: String) {
        updateApp(appId) { app ->
            val updated = LinkedHashMap(app.remoteVariables)
            updated.remove(key)
            app.copy(remoteVariables = updated)
        }
    }

    fun upsertDynamicLab(appId: String, module: DynamicLabModule, originalId: String? = null) {
        val cleanId = module.id.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "")
        if (cleanId.isEmpty()) return
        val normalized = module.copy(id = cleanId)
        updateApp(appId) { app ->
            val list = app.dynamicModules.toMutableList()
            val targetId = originalId ?: cleanId
            val idx = list.indexOfFirst { it.id == targetId }
            if (idx >= 0) {
                list[idx] = normalized
            } else {
                list.add(normalized)
            }
            app.copy(dynamicModules = list)
        }
    }

    fun toggleDynamicLab(appId: String, moduleId: String, enabled: Boolean) {
        updateApp(appId) { app ->
            app.copy(
                dynamicModules = app.dynamicModules.map { lab ->
                    if (lab.id == moduleId) lab.copy(enabled = enabled) else lab
                }
            )
        }
    }

    fun deleteDynamicLab(appId: String, moduleId: String) {
        updateApp(appId) { app ->
            app.copy(dynamicModules = app.dynamicModules.filterNot { it.id == moduleId })
        }
    }

    fun applyRawJson(rawJson: String): Result<Unit> {
        val parsed = EclipseConfigCodec.fromJsonString(rawJson)
        return parsed.map { newConfig ->
            _uiState.update {
                it.copy(
                    config = newConfig,
                    hasUnsavedChanges = true,
                    toastMessage = "Raw JSON applied to draft. Tap Publish to push live."
                )
            }
        }
    }

    // --- Releases & GitHub Actions Telemetry ---

    fun refreshAppTelemetry(appId: String) {
        val app = _uiState.value.config.apps[appId] ?: return
        val owner = _uiState.value.repoSettings.owner
        val branch = _uiState.value.repoSettings.branch
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            updateTelemetry(appId) {
                it.copy(
                    loadingRelease = true,
                    releaseError = null,
                    loadingWorkflows = true,
                    workflowsError = null,
                    loadingRuns = true,
                    runsError = null,
                    loadingVersionBump = true,
                    versionBumpError = null
                )
            }

            launch {
                val releaseResult = githubApi.fetchLatestRelease(
                    owner = owner,
                    releaseRepo = app.releaseRepo,
                    sourceRepo = app.sourceRepo,
                    token = token
                )
                releaseResult.fold(
                    onSuccess = { info ->
                        updateTelemetry(appId) {
                            it.copy(loadingRelease = false, releaseInfo = info, releaseError = null)
                        }
                    },
                    onFailure = { err ->
                        updateTelemetry(appId) {
                            it.copy(
                                loadingRelease = false,
                                releaseError = err.message ?: "Unable to fetch releases."
                            )
                        }
                    }
                )
            }

            launch {
                val wfResult = githubApi.fetchWorkflows(
                    owner = owner,
                    sourceRepo = app.sourceRepo,
                    token = token
                )
                wfResult.fold(
                    onSuccess = { list ->
                        updateTelemetry(appId) {
                            it.copy(loadingWorkflows = false, workflows = list, workflowsError = null)
                        }
                    },
                    onFailure = { err ->
                        updateTelemetry(appId) {
                            it.copy(
                                loadingWorkflows = false,
                                workflowsError = err.message ?: "Unable to fetch workflows."
                            )
                        }
                    }
                )
            }

            launch {
                val runsResult = githubApi.fetchRecentWorkflowRuns(
                    owner = owner,
                    sourceRepo = app.sourceRepo,
                    token = token,
                    perPage = 3
                )
                runsResult.fold(
                    onSuccess = { runs ->
                        updateTelemetry(appId) {
                            it.copy(loadingRuns = false, workflowRuns = runs, runsError = null)
                        }
                    },
                    onFailure = { err ->
                        updateTelemetry(appId) {
                            it.copy(
                                loadingRuns = false,
                                runsError = err.message ?: "Unable to fetch workflow runs."
                            )
                        }
                    }
                )
            }

            launch {
                val bumpResult = githubApi.fetchVersionBumpSnapshot(
                    owner = owner,
                    sourceRepo = app.sourceRepo,
                    branch = branch,
                    token = token
                )
                bumpResult.fold(
                    onSuccess = { snap ->
                        updateTelemetry(appId) {
                            it.copy(loadingVersionBump = false, versionBump = snap, versionBumpError = null)
                        }
                    },
                    onFailure = { err ->
                        updateTelemetry(appId) {
                            it.copy(
                                loadingVersionBump = false,
                                versionBumpError = err.message ?: "Unable to read app/build.gradle.kts or app/build.gradle."
                            )
                        }
                    }
                )
            }
        }
    }

    fun refreshWorkflowRuns(appId: String) {
        val app = _uiState.value.config.apps[appId] ?: return
        val owner = _uiState.value.repoSettings.owner
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            updateTelemetry(appId) { it.copy(loadingRuns = true, runsError = null) }
            val result = githubApi.fetchRecentWorkflowRuns(owner, app.sourceRepo, token, perPage = 3)
            result.fold(
                onSuccess = { runs ->
                    updateTelemetry(appId) { it.copy(loadingRuns = false, workflowRuns = runs, runsError = null) }
                },
                onFailure = { err ->
                    updateTelemetry(appId) { it.copy(loadingRuns = false, runsError = err.message ?: "Unable to fetch runs.") }
                }
            )
        }
    }

    fun commitVersionBumpAndRelease(
        appId: String,
        nextVersionCode: Int,
        nextVersionName: String,
        releaseNotes: String
    ) {
        val app = _uiState.value.config.apps[appId] ?: return
        val snapshot = _uiState.value.telemetryByAppId[appId]?.versionBump ?: return
        val settings = _uiState.value.repoSettings
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            if (token.isNullOrBlank()) {
                _uiState.update {
                    it.copy(toastMessage = "Add a GitHub PAT with 'repo' scope in Settings to publish releases.")
                }
                return@launch
            }
            updateTelemetry(appId) { it.copy(isCommittingBump = true, versionBumpError = null) }
            val result = githubApi.commitVersionBumpAndRelease(
                owner = settings.owner,
                sourceRepo = app.sourceRepo,
                branch = settings.branch,
                token = token,
                snapshot = snapshot,
                nextVersionCode = nextVersionCode,
                nextVersionName = nextVersionName,
                releaseNotes = releaseNotes
            )
            result.fold(
                onSuccess = { updatedSnap ->
                    updateTelemetry(appId) {
                        it.copy(
                            isCommittingBump = false,
                            versionBump = updatedSnap,
                            versionBumpError = null
                        )
                    }
                    _uiState.update {
                        it.copy(
                            toastMessage = "Committed v${updatedSnap.currentVersionName} (${updatedSnap.currentVersionCode}) to ${app.sourceRepo}. GitHub Actions build started!"
                        )
                    }
                    refreshWorkflowRuns(appId)
                },
                onFailure = { err ->
                    updateTelemetry(appId) {
                        it.copy(
                            isCommittingBump = false,
                            versionBumpError = err.message ?: "Failed to commit version bump."
                        )
                    }
                    _uiState.update {
                        it.copy(toastMessage = err.message ?: "Version bump failed.")
                    }
                }
            )
        }
    }

    fun loadQuickRepoFile(appId: String, path: String) {
        val app = _uiState.value.config.apps[appId] ?: return
        val settings = _uiState.value.repoSettings
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            updateTelemetry(appId) { it.copy(loadingQuickFile = true, quickFileError = null) }
            val result = githubApi.fetchRepoFile(
                owner = settings.owner,
                repo = app.sourceRepo,
                path = path,
                branch = settings.branch,
                token = token
            )
            result.fold(
                onSuccess = { snap ->
                    updateTelemetry(appId) {
                        it.copy(
                            loadingQuickFile = false,
                            quickFile = snap,
                            quickFileError = if (!snap.exists) "${snap.path} does not exist yet — save to create it." else null
                        )
                    }
                },
                onFailure = { err ->
                    updateTelemetry(appId) {
                        it.copy(
                            loadingQuickFile = false,
                            quickFileError = err.message ?: "Unable to load $path."
                        )
                    }
                }
            )
        }
    }

    fun commitQuickRepoFile(appId: String, path: String, content: String, commitMessage: String) {
        val app = _uiState.value.config.apps[appId] ?: return
        val settings = _uiState.value.repoSettings
        val existingSha = _uiState.value.telemetryByAppId[appId]?.quickFile
            ?.takeIf { it.path == path }
            ?.sha
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            if (token.isNullOrBlank()) {
                _uiState.update {
                    it.copy(toastMessage = "Add a GitHub PAT with 'repo' scope in Settings to commit files.")
                }
                return@launch
            }
            updateTelemetry(appId) { it.copy(isCommittingQuickFile = true, quickFileError = null) }
            val result = githubApi.commitRepoFile(
                owner = settings.owner,
                repo = app.sourceRepo,
                path = path,
                content = content,
                currentSha = existingSha,
                branch = settings.branch,
                commitMessage = commitMessage.ifBlank { "Update $path from Eclipse Core" },
                token = token
            )
            result.fold(
                onSuccess = { published ->
                    updateTelemetry(appId) {
                        it.copy(
                            isCommittingQuickFile = false,
                            quickFile = RepoFileSnapshot(
                                path = path,
                                content = content,
                                sha = published.newSha,
                                exists = true
                            ),
                            quickFileError = null
                        )
                    }
                    _uiState.update {
                        it.copy(toastMessage = "Committed $path to ${app.sourceRepo} (${published.commitSha.take(7)})")
                    }
                    refreshWorkflowRuns(appId)
                },
                onFailure = { err ->
                    updateTelemetry(appId) {
                        it.copy(
                            isCommittingQuickFile = false,
                            quickFileError = err.message ?: "Commit failed."
                        )
                    }
                    _uiState.update {
                        it.copy(toastMessage = err.message ?: "Failed to commit $path.")
                    }
                }
            )
        }
    }

    fun triggerWorkflowBuild(appId: String, workflow: WorkflowInfo, branchRef: String) {
        val app = _uiState.value.config.apps[appId] ?: return
        val owner = _uiState.value.repoSettings.owner
        viewModelScope.launch {
            val token = vault.readGitHubToken()
            if (token.isNullOrBlank()) {
                _uiState.update {
                    it.copy(toastMessage = "GitHub PAT with 'workflow' scope required to trigger builds.")
                }
                return@launch
            }
            updateTelemetry(appId) { it.copy(triggeringWorkflowId = workflow.id) }
            val result = githubApi.triggerWorkflowDispatch(
                owner = owner,
                sourceRepo = app.sourceRepo,
                workflowId = workflow.id,
                ref = branchRef,
                token = token
            )
            updateTelemetry(appId) { it.copy(triggeringWorkflowId = null) }
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(toastMessage = "Triggered '${workflow.name}' on ${app.sourceRepo} ($branchRef)")
                    }
                    refreshWorkflowRuns(appId)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(toastMessage = err.message ?: "Failed to trigger workflow.")
                    }
                }
            )
        }
    }

    // --- Settings Persistence ---

    fun updateRepoSettings(settings: GitHubRepoSettings, syncImmediately: Boolean = true) {
        viewModelScope.launch {
            vault.saveRepoSettings(settings)
            _uiState.update {
                it.copy(
                    repoSettings = settings,
                    trackedSha = null,
                    toastMessage = "GitHub repository configuration saved."
                )
            }
            if (syncImmediately && _uiState.value.hasTokenConfigured) {
                syncFromGitHub()
            }
        }
    }

    fun updateGitHubToken(newToken: String) {
        viewModelScope.launch {
            vault.saveGitHubToken(newToken)
            val snapshot = vault.getSnapshot()
            _uiState.update {
                it.copy(
                    hasTokenConfigured = snapshot.hasToken,
                    maskedToken = snapshot.tokenMasked,
                    toastMessage = if (snapshot.hasToken) {
                        "GitHub PAT encrypted & stored locally."
                    } else {
                        "GitHub PAT removed from local vault."
                    }
                )
            }
            if (snapshot.hasToken) {
                syncFromGitHub()
            }
        }
    }

    fun updatePin(newPin: String): Boolean {
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) {
            _uiState.update { it.copy(toastMessage = "PIN must be exactly 4 digits.") }
            return false
        }
        viewModelScope.launch {
            vault.savePin(newPin)
            _uiState.update { it.copy(toastMessage = "Developer PIN updated.") }
        }
        return true
    }

    private fun mutateConfig(transform: (EclipseAppsConfig) -> EclipseAppsConfig) {
        _uiState.update { state ->
            state.copy(
                config = transform(state.config),
                hasUnsavedChanges = true
            )
        }
    }

    private fun updateTelemetry(appId: String, transform: (RepoTelemetryState) -> RepoTelemetryState) {
        _uiState.update { state ->
            val map = state.telemetryByAppId.toMutableMap()
            val current = map[appId] ?: RepoTelemetryState()
            map[appId] = transform(current)
            state.copy(telemetryByAppId = map)
        }
    }
}
