package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.isSafeHttpUrl
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.EclipseCanvasBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.screens.AppControlScreen
import com.example.ui.screens.DeveloperLockScreen
import com.example.ui.screens.FleetDashboardScreen
import com.example.ui.screens.RawJsonEditorModal
import com.example.ui.screens.RawJsonScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EclipseCoreTheme
import com.example.ui.theme.LocalEclipsePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonIndigo
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.Zinc100
import com.example.ui.theme.Zinc400

private data class NavDestination(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val Destinations = listOf(
    NavDestination(MainTab.FLEET, "Fleet", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavDestination(MainTab.RAW_JSON, "Raw JSON", Icons.Filled.DataObject, Icons.Outlined.DataObject),
    NavDestination(MainTab.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun EclipseCoreApp(
    viewModel: EclipseCoreViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showRawJsonModal by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.toastMessage) {
        val message = uiState.toastMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearToast()
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        coroutineScope.launch {
            snackbarHostState.showSnackbar("Copied $label to clipboard")
        }
    }

    fun openExternalUrl(rawUrl: String) {
        if (!isSafeHttpUrl(rawUrl)) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl.trim())).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    EclipseCoreTheme(appTheme = uiState.appTheme) {
        val palette = LocalEclipsePalette.current

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                !uiState.initialized -> {
                    EclipseCanvasBackground {}
                }

                !uiState.isUnlocked -> {
                    DeveloperLockScreen(
                        hasPinConfigured = uiState.hasPinConfigured,
                        initialRepoSettings = uiState.repoSettings,
                        errorMessage = uiState.lockError,
                        onCompleteSetup = viewModel::completeInitialSetup,
                        onUnlockWithPin = viewModel::unlockWithPin,
                        onClearError = viewModel::clearLockError,
                        onResetVault = viewModel::resetVaultAndLock
                    )
                }

                else -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavigationRail = maxWidth >= 700.dp

                        EclipseCanvasBackground {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (useNavigationRail) {
                                    NavigationRail(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .statusBarsPadding()
                                            .navigationBarsPadding(),
                                        containerColor = palette.navBarSurface,
                                        contentColor = Zinc100
                                    ) {
                                        Spacer(Modifier.height(16.dp))
                                        Destinations.forEach { dest ->
                                            val selected = uiState.selectedAppId == null && uiState.activeTab == dest.tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(dest.tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = dest.label
                                                    )
                                                },
                                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = NeonCyan,
                                                    selectedTextColor = NeonCyan,
                                                    indicatorColor = NeonCyan.copy(alpha = 0.16f),
                                                    unselectedIconColor = Zinc400,
                                                    unselectedTextColor = Zinc400
                                                ),
                                                modifier = Modifier.testTag("nav_tab_${dest.tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                Scaffold(
                                    modifier = Modifier.weight(1f),
                                    containerColor = Color.Transparent,
                                    contentWindowInsets = WindowInsets.statusBars,
                                    snackbarHost = {
                                        SnackbarHost(hostState = snackbarHostState) { data ->
                                            Snackbar(
                                                snackbarData = data,
                                                containerColor = palette.dialogOpaque,
                                                contentColor = Zinc100,
                                                actionColor = NeonCyan,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                        }
                                    },
                                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (useNavigationRail) Modifier.navigationBarsPadding() else Modifier)
                        ) {
                            // Published confirmation banner with copyable Raw GitHub URL
                            AnimatedVisibility(
                                visible = !uiState.lastPublishedRawUrl.isNullOrBlank(),
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut()
                            ) {
                                PublishedRawUrlBanner(
                                    rawUrl = uiState.lastPublishedRawUrl.orEmpty(),
                                    commitSha = uiState.lastCommitSha.orEmpty(),
                                    onCopy = {
                                        copyToClipboard("Raw GitHub URL", uiState.lastPublishedRawUrl.orEmpty())
                                    },
                                    onDismiss = viewModel::dismissPublishBanner
                                )
                            }

                            // Sticky Publish Live Changes Bar
                            StickyPublishBar(
                                hasUnsavedChanges = uiState.hasUnsavedChanges,
                                isPublishing = uiState.isPublishing,
                                targetLabel = "${uiState.repoSettings.controlRepo}/${uiState.repoSettings.configPath}",
                                onOpenRawJsonModal = { showRawJsonModal = true },
                                onPublish = viewModel::publishLiveChanges
                            )

                            if (!useNavigationRail) {
                                NavigationBar(
                                    containerColor = palette.navBarSurface,
                                    contentColor = Zinc100,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    Destinations.forEach { dest ->
                                        val selected = uiState.selectedAppId == null && uiState.activeTab == dest.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = NeonCyan,
                                                selectedTextColor = NeonCyan,
                                                indicatorColor = NeonCyan.copy(alpha = 0.16f),
                                                unselectedIconColor = Zinc400,
                                                unselectedTextColor = Zinc400
                                            ),
                                            modifier = Modifier.testTag("nav_tab_${dest.tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                            .padding(bottom = innerPadding.calculateBottomPadding()),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            val activeApp = uiState.selectedAppId?.let { uiState.config.apps[it] }
                            if (activeApp != null) {
                                AppControlScreen(
                                    app = activeApp,
                                    allApps = uiState.config.apps.values.toList(),
                                    owner = uiState.repoSettings.owner,
                                    defaultBranch = uiState.repoSettings.branch,
                                    hasTokenConfigured = uiState.hasTokenConfigured,
                                    telemetry = uiState.telemetryByAppId[activeApp.id] ?: RepoTelemetryState(),
                                    bottomContentPadding = 24.dp,
                                    onBack = viewModel::closeAppEditor,
                                    onSelectApp = viewModel::openAppEditor,
                                    onEditProfile = { updated ->
                                        viewModel.upsertAppProfile(updated, originalId = activeApp.id)
                                    },
                                    onDetectSingleIcon = viewModel::detectSingleAppIcon,
                                    onDeleteProfile = { viewModel.deleteAppProfile(activeApp.id) },
                                    onUpdateMaintenance = { enabled, message ->
                                        viewModel.updateMaintenance(activeApp.id, enabled, message)
                                    },
                                    onUpdateForceUpdate = { minCode, updateUrl ->
                                        viewModel.updateForceUpdate(activeApp.id, minCode, updateUrl)
                                    },
                                    onUpdateNotice = { banner ->
                                        viewModel.updateNoticeBanner(activeApp.id, banner)
                                    },
                                    onSetFlag = { key, value ->
                                        viewModel.setFeatureFlag(activeApp.id, key, value)
                                    },
                                    onDeleteFlag = { key ->
                                        viewModel.deleteFeatureFlag(activeApp.id, key)
                                    },
                                    onSetVariable = { key, value, originalKey ->
                                        viewModel.setRemoteVariable(activeApp.id, key, value, originalKey)
                                    },
                                    onDeleteVariable = { key ->
                                        viewModel.deleteRemoteVariable(activeApp.id, key)
                                    },
                                    onUpsertLab = { module, originalId ->
                                        viewModel.upsertDynamicLab(activeApp.id, module, originalId)
                                    },
                                    onToggleLab = { labId, enabled ->
                                        viewModel.toggleDynamicLab(activeApp.id, labId, enabled)
                                    },
                                    onDeleteLab = { labId ->
                                        viewModel.deleteDynamicLab(activeApp.id, labId)
                                    },
                                    onRefreshTelemetry = { viewModel.refreshAppTelemetry(activeApp.id) },
                                    onRefreshRuns = { viewModel.refreshWorkflowRuns(activeApp.id) },
                                    onCommitVersionBump = { nextCode, nextName, notes ->
                                        viewModel.commitVersionBumpAndRelease(activeApp.id, nextCode, nextName, notes)
                                    },
                                    onLoadQuickFile = { path ->
                                        viewModel.loadQuickRepoFile(activeApp.id, path)
                                    },
                                    onCommitQuickFile = { path, content, commitMsg ->
                                        viewModel.commitQuickRepoFile(activeApp.id, path, content, commitMsg)
                                    },
                                    onTriggerWorkflow = { wf, ref ->
                                        viewModel.triggerWorkflowBuild(activeApp.id, wf, ref)
                                    },
                                    onOpenUrl = ::openExternalUrl
                                )
                            } else {
                                when (uiState.activeTab) {
                                    MainTab.FLEET -> FleetDashboardScreen(
                                        uiState = uiState,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSelectApp = viewModel::openAppEditor,
                                        onAddApp = { profile -> viewModel.upsertAppProfile(profile) },
                                        onAutoDetectAllIcons = { viewModel.autoDetectAllIcons(onlyMissing = false) },
                                        onDetectSingleIcon = viewModel::detectSingleAppIcon,
                                        onSyncNow = viewModel::syncFromGitHub,
                                        onLockNow = viewModel::lockNow,
                                        onOpenUrl = ::openExternalUrl,
                                        onOpenSettings = { viewModel.selectTab(MainTab.SETTINGS) },
                                        bottomContentPadding = 24.dp
                                    )

                                    MainTab.RAW_JSON -> RawJsonScreen(
                                        config = uiState.config,
                                        rawGitHubUrl = uiState.repoSettings.rawGitHubUrl(),
                                        trackedSha = uiState.trackedSha,
                                        bottomContentPadding = 24.dp,
                                        onApplyJson = viewModel::applyRawJson,
                                        onCopyText = { label, value ->
                                            copyToClipboard(label, value)
                                        }
                                    )

                                    MainTab.SETTINGS -> SettingsScreen(
                                        uiState = uiState,
                                        bottomContentPadding = 24.dp,
                                        onSelectTheme = viewModel::setAppTheme,
                                        onCheckForUpdates = { viewModel.checkForAppUpdate(silent = false) },
                                        onSaveRepoSettings = { settings ->
                                            viewModel.updateRepoSettings(settings, syncImmediately = true)
                                        },
                                        onUpdateToken = viewModel::updateGitHubToken,
                                        onUpdatePin = viewModel::updatePin,
                                        onSyncNow = viewModel::syncFromGitHub,
                                        onLockNow = viewModel::lockNow,
                                        onResetVault = viewModel::resetVaultAndLock,
                                        onCopyText = { label, value ->
                                            copyToClipboard(label, value)
                                        },
                                        onOpenUrl = ::openExternalUrl
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showRawJsonModal) {
                RawJsonEditorModal(
                    config = uiState.config,
                    rawGitHubUrl = uiState.repoSettings.rawGitHubUrl(),
                    trackedSha = uiState.trackedSha,
                    onApplyJson = viewModel::applyRawJson,
                    onCopyText = { label, value -> copyToClipboard(label, value) },
                    onDismiss = { showRawJsonModal = false }
                )
            }
                        }
                    }
                }
            }

            // Root-level 100% opaque In-App Auto-Updater Dialog
            if (uiState.selfUpdate.showDialog && uiState.selfUpdate.updateInfo?.updateAvailable == true) {
                AppUpdateDialog(
                    updateState = uiState.selfUpdate,
                    onStartUpdate = viewModel::startInAppUpdateDownload,
                    onInstallVerifiedApk = viewModel::installVerifiedApk,
                    onDismiss = viewModel::dismissUpdateDialog
                )
            }
        }
    }
}

@Composable
private fun StickyPublishBar(
    hasUnsavedChanges: Boolean,
    isPublishing: Boolean,
    targetLabel: String,
    onOpenRawJsonModal: () -> Unit,
    onPublish: () -> Unit
) {
    val palette = LocalEclipsePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.surface,
                        palette.cardElevated
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (hasUnsavedChanges) NeonCyan.copy(alpha = 0.50f) else palette.borderSubtle
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (hasUnsavedChanges) "UNPUBLISHED DRAFT CHANGES" else "REMOTE CONFIG READY",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (hasUnsavedChanges) StatusAmber else StatusEmerald
            )
            Text(
                text = targetLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Zinc400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = onOpenRawJsonModal,
            modifier = Modifier.testTag("open_raw_json_modal_button")
        ) {
            Icon(
                imageVector = Icons.Filled.DataObject,
                contentDescription = "Preview or edit raw JSON",
                tint = NeonCyan
            )
        }
        Spacer(Modifier.width(4.dp))
        NeonPrimaryButton(
            text = if (isPublishing) "Publishing..." else "Publish Live",
            icon = Icons.Filled.CloudUpload,
            loading = isPublishing,
            accentGradient = if (hasUnsavedChanges) {
                listOf(NeonCyan, NeonIndigo)
            } else {
                listOf(StatusEmerald, NeonCyan)
            },
            onClick = onPublish,
            modifier = Modifier.testTag("publish_live_changes_button")
        )
    }
}

@Composable
private fun PublishedRawUrlBanner(
    rawUrl: String,
    commitSha: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("published_raw_url_banner"),
        accentBorder = StatusEmerald,
        elevated = true,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = StatusEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (commitSha.isNotBlank()) {
                            "Published Live (${commitSha.take(7)})"
                        } else {
                            "Published Live to GitHub"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusEmerald
                    )
                    Text(
                        text = rawUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc100,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("banner_copy_raw_url_button")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Raw GitHub URL", tint = NeonCyan)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Dismiss publish notice", tint = Zinc400)
            }
        }
    }
}
