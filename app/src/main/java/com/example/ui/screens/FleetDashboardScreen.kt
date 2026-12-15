package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppRemoteProfile
import com.example.data.HIKARI_DECK_LIVE_URL
import com.example.ui.EclipseUiState
import com.example.ui.SyncStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.RemoteAppIcon
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.parseHexColorOrNull
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEclipsePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonIndigo
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import com.example.ui.theme.StatusSky
import com.example.ui.theme.Zinc100
import com.example.ui.theme.Zinc400
import com.example.ui.theme.Zinc500
import com.example.ui.theme.Zinc800

@Composable
fun FleetDashboardScreen(
    uiState: EclipseUiState,
    onSearchChange: (String) -> Unit,
    onSelectApp: (String) -> Unit,
    onAddApp: (AppRemoteProfile) -> Unit,
    onAutoDetectAllIcons: () -> Unit,
    onDetectSingleIcon: (String, (String?) -> Unit) -> Unit,
    onSyncNow: () -> Unit,
    onLockNow: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenSettings: () -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    var showAddAppDialog by remember { mutableStateOf(false) }

    val allApps = remember(uiState.config.apps) {
        uiState.config.apps.values.toList()
    }
    val filteredApps = remember(allApps, uiState.searchQuery) {
        val q = uiState.searchQuery.trim()
        if (q.isEmpty()) allApps else allApps.filter { app ->
            app.name.contains(q, ignoreCase = true) ||
                app.id.contains(q, ignoreCase = true) ||
                app.sourceRepo.contains(q, ignoreCase = true) ||
                app.releaseRepo.contains(q, ignoreCase = true)
        }
    }

    val liveCount = remember(allApps) { allApps.count { !it.maintenanceMode } }
    val maintenanceCount = remember(allApps) { allApps.count { it.maintenanceMode } }
    val activeNoticesCount = remember(allApps) { allApps.count { it.noticeBanner.enabled } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Atmospheric Hero Header
        item(key = "hero_header") {
            EclipseFleetHeroCard(
                uiState = uiState,
                onSyncNow = onSyncNow,
                onLockNow = onLockNow,
                onOpenSettings = onOpenSettings
            )
        }

        // Quick Fleet Metrics
        item(key = "fleet_metrics") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricGlassTile(
                    label = "FLEET",
                    value = allApps.size.toString(),
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricGlassTile(
                    label = "LIVE",
                    value = liveCount.toString(),
                    accent = StatusEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricGlassTile(
                    label = "MAINT",
                    value = maintenanceCount.toString(),
                    accent = if (maintenanceCount > 0) StatusAmber else Zinc400,
                    modifier = Modifier.weight(1f)
                )
                MetricGlassTile(
                    label = "NOTICES",
                    value = activeNoticesCount.toString(),
                    accent = if (activeNoticesCount > 0) NeonIndigo else Zinc400,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Hikari-Deck Quick Link Card
        item(key = "hikari_deck_card") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hikari_deck_portal_card"),
                accentBorder = NeonIndigo,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                onClick = { onOpenUrl(HIKARI_DECK_LIVE_URL) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeonIndigo.copy(alpha = 0.16f))
                                .border(1.dp, NeonIndigo.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = NeonIndigo,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Hikari-Deck Live Portal",
                                style = MaterialTheme.typography.titleMedium,
                                color = Zinc100
                            )
                            Text(
                                text = "debnathrahul18182112-lab.github.io/Hikari-Deck",
                                style = MaterialTheme.typography.labelSmall,
                                color = Zinc400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open Hikari-Deck live site",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Section Header + Auto-Detect Icons + Search + Add App
        item(key = "fleet_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Managed App Fleet",
                    subtitle = "${uiState.repoSettings.owner}/${uiState.repoSettings.controlRepo}",
                    trailing = {
                        NeonPrimaryButton(
                            text = "Add App",
                            icon = Icons.Filled.Add,
                            onClick = { showAddAppDialog = true },
                            modifier = Modifier.testTag("add_app_button")
                        )
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onAutoDetectAllIcons,
                        enabled = !uiState.isDetectingIcons,
                        modifier = Modifier.testTag("auto_detect_all_icons_button")
                    ) {
                        if (uiState.isDetectingIcons) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = NeonCyan
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isDetectingIcons) "Detecting Icons..." else "Auto-Detect All Icons",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                    }
                    val detectedCount = allApps.count { it.iconUrl.isNotBlank() }
                    Text(
                        text = "$detectedCount/${allApps.size} icons linked",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc500
                    )
                }
                ObsidianTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    label = "Filter apps or repos",
                    placeholder = "Search AKARI, AuraPlay, KomaTrack...",
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Zinc400)
                    },
                    modifier = Modifier.testTag("fleet_search_input")
                )
            }
        }

        // App Profile Cards
        items(filteredApps, key = { it.id }) { app ->
            AppFleetCard(
                app = app,
                onClick = { onSelectApp(app.id) }
            )
        }

        if (filteredApps.isEmpty()) {
            item(key = "empty_search") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Text(
                        text = "No apps match \"${uiState.searchQuery}\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Clear the filter or add a new app profile to remote-control/apps-config.json.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc400
                    )
                }
            }
        }
    }

    if (showAddAppDialog) {
        AppProfileEditorDialog(
            existing = null,
            onDetectIcon = onDetectSingleIcon,
            onDismiss = { showAddAppDialog = false },
            onSave = { newProfile ->
                onAddApp(newProfile)
                showAddAppDialog = false
            }
        )
    }
}

@Composable
private fun EclipseFleetHeroCard(
    uiState: EclipseUiState,
    onSyncNow: () -> Unit,
    onLockNow: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val statusColor = when (uiState.syncStatus) {
        SyncStatus.SYNCED -> StatusEmerald
        SyncStatus.SYNCING -> NeonCyan
        SyncStatus.LOCAL_PREVIEW -> NeonIndigo
        SyncStatus.ERROR -> StatusRose
    }
    val statusLabel = when (uiState.syncStatus) {
        SyncStatus.SYNCED -> "GITHUB SYNCED"
        SyncStatus.SYNCING -> "SYNCING..."
        SyncStatus.LOCAL_PREVIEW -> "LOCAL DRAFT"
        SyncStatus.ERROR -> "SYNC ERROR"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(NeonCyan.copy(alpha = 0.45f), NeonIndigo.copy(alpha = 0.35f))
                ),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_eclipse_hero_1797184793510),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.55f
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianVoid.copy(alpha = 0.62f),
                            ObsidianVoid.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_eclipse_icon_1797184792302),
                        contentDescription = "Eclipse Core logo",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.dp, NeonCyan.copy(alpha = 0.6f), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        Text(
                            text = "ECLIPSE CORE",
                            style = MaterialTheme.typography.titleLarge.copy(
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Zinc100
                        )
                        Text(
                            text = "Developer Control Center",
                            style = MaterialTheme.typography.bodySmall,
                            color = Zinc400
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onSyncNow,
                        modifier = Modifier.testTag("sync_github_button")
                    ) {
                        if (uiState.syncStatus == SyncStatus.SYNCING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = NeonCyan
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Sync from GitHub",
                                tint = NeonCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onLockNow,
                        modifier = Modifier.testTag("lock_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Lock control center",
                            tint = Zinc400
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusPill(text = statusLabel, color = statusColor)
                if (!uiState.hasTokenConfigured) {
                    TextButton(
                        onClick = onOpenSettings,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Connect GitHub PAT →",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                } else if (!uiState.trackedSha.isNullOrBlank()) {
                    Text(
                        text = "SHA ${uiState.trackedSha.take(7)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc400
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = uiState.syncMessage,
                style = MaterialTheme.typography.bodySmall,
                color = Zinc400,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricGlassTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accent
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Zinc500
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppFleetCard(
    app: AppRemoteProfile,
    onClick: () -> Unit
) {
    val accentColor = remember(app.remoteVariables["accent_hex"]) {
        parseHexColorOrNull(app.remoteVariables["accent_hex"].orEmpty()) ?: NeonCyan
    }
    val enabledFlags = app.featureFlags.values.count { it }
    val enabledLabs = app.dynamicModules.count { it.enabled }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_card_${app.id}"),
        accentBorder = if (app.maintenanceMode) StatusAmber else null,
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Original App Icon (with graceful fallback)
                RemoteAppIcon(
                    iconUrl = app.iconUrl,
                    appName = app.name,
                    accentColor = accentColor,
                    size = 46.dp,
                    cornerRadius = 14.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Zinc100,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (app.sourceRepo == app.releaseRepo) {
                            "${app.id} • ${app.sourceRepo}"
                        } else {
                            "${app.id} • ${app.sourceRepo} → ${app.releaseRepo}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = if (app.maintenanceMode) "MAINT" else "LIVE",
                    color = if (app.maintenanceMode) StatusAmber else StatusEmerald
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Configure ${app.name}",
                    tint = Zinc500,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniBadgeChip(
                icon = Icons.Filled.Flag,
                label = "$enabledFlags/${app.featureFlags.size} Flags",
                color = StatusSky
            )
            MiniBadgeChip(
                icon = Icons.Filled.Tune,
                label = "${app.remoteVariables.size} Vars",
                color = NeonViolet
            )
            MiniBadgeChip(
                icon = Icons.Filled.Science,
                label = "$enabledLabs/${app.dynamicModules.size} Labs",
                color = NeonCyan
            )
            if (app.noticeBanner.enabled) {
                MiniBadgeChip(
                    icon = Icons.Filled.Campaign,
                    label = "Notice: ${app.noticeBanner.severity.label}",
                    color = StatusAmber
                )
            }
            if (app.minVersionCode != null && app.minVersionCode > 0) {
                MiniBadgeChip(
                    icon = Icons.Filled.SystemUpdate,
                    label = "Min v${app.minVersionCode}",
                    color = StatusRose
                )
            }
        }
    }
}

@Composable
private fun MiniBadgeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianElevated.copy(alpha = 0.85f))
            .border(1.dp, Zinc800, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Zinc400
        )
    }
}

@Composable
fun AppProfileEditorDialog(
    existing: AppRemoteProfile?,
    onDetectIcon: ((String, (String?) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (AppRemoteProfile) -> Unit
) {
    var id by remember(existing) { mutableStateOf(existing?.id.orEmpty()) }
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var sourceRepo by remember(existing) { mutableStateOf(existing?.sourceRepo.orEmpty()) }
    var releaseRepo by remember(existing) { mutableStateOf(existing?.releaseRepo.orEmpty()) }
    var iconUrl by remember(existing) { mutableStateOf(existing?.iconUrl.orEmpty()) }
    var detectingIcon by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val palette = LocalEclipsePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.dialogOpaque,
        tonalElevation = 0.dp,
        titleContentColor = Zinc100,
        textContentColor = Zinc400,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RemoteAppIcon(
                    iconUrl = iconUrl,
                    appName = name.ifBlank { id.ifBlank { "EC" } },
                    accentColor = NeonCyan,
                    size = 36.dp,
                    cornerRadius = 10.dp
                )
                Text(if (existing == null) "Add App Profile" else "Edit App Profile")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ObsidianTextField(
                    value = id,
                    onValueChange = {
                        id = it.lowercase().replace(Regex("[^a-z0-9_-]"), "")
                        error = null
                    },
                    label = "App ID (slug)",
                    placeholder = "e.g. akari",
                    monospace = true
                )
                ObsidianTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = "Display Name",
                    placeholder = "e.g. AKARI"
                )
                ObsidianTextField(
                    value = sourceRepo,
                    onValueChange = {
                        sourceRepo = it
                        error = null
                    },
                    label = "Source Repo",
                    placeholder = "e.g. AKARI",
                    monospace = true
                )
                ObsidianTextField(
                    value = releaseRepo,
                    onValueChange = {
                        releaseRepo = it
                        error = null
                    },
                    label = "Release Repo (falls back to Source Repo)",
                    placeholder = "e.g. AKARI-RELEASE",
                    monospace = true
                )
                ObsidianTextField(
                    value = iconUrl,
                    onValueChange = {
                        iconUrl = it
                        error = null
                    },
                    label = "Icon URL (auto-detected or custom override)",
                    placeholder = "https://raw.githubusercontent.com/...",
                    monospace = true,
                    trailingIcon = if (onDetectIcon != null) {
                        {
                            IconButton(
                                enabled = !detectingIcon && sourceRepo.isNotBlank(),
                                onClick = {
                                    detectingIcon = true
                                    onDetectIcon(sourceRepo.trim()) { detected ->
                                        detectingIcon = false
                                        if (!detected.isNullOrBlank()) {
                                            iconUrl = detected
                                        } else {
                                            error = "No launcher icon found in ${sourceRepo.trim()}."
                                        }
                                    }
                                }
                            ) {
                                if (detectingIcon) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = NeonCyan
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Auto-detect icon from Source Repo",
                                        tint = NeonCyan
                                    )
                                }
                            }
                        }
                    } else null
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRose
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanId = id.trim()
                    val cleanName = name.trim()
                    if (cleanId.isEmpty() || cleanName.isEmpty()) {
                        error = "App ID and Display Name are required."
                        return@TextButton
                    }
                    val cleanSource = sourceRepo.trim()
                    val cleanRelease = releaseRepo.trim().ifEmpty { cleanSource }
                    val updated = existing?.copy(
                        id = cleanId,
                        name = cleanName,
                        sourceRepo = cleanSource,
                        releaseRepo = cleanRelease,
                        iconUrl = iconUrl.trim()
                    ) ?: AppRemoteProfile(
                        id = cleanId,
                        name = cleanName,
                        sourceRepo = cleanSource,
                        releaseRepo = cleanRelease,
                        iconUrl = iconUrl.trim()
                    )
                    onSave(updated)
                }
            ) {
                Text("Save Profile", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Zinc400)
            }
        }
    )
}
