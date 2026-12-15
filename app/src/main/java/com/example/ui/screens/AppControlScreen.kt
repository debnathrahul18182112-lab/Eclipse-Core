package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppRemoteProfile
import com.example.data.DynamicLabModule
import com.example.data.NoticeBanner
import com.example.data.NoticeSeverity
import com.example.data.WorkflowInfo
import com.example.ui.RepoTelemetryState
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.NeonSwitch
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

private enum class ControlSection(val label: String, val icon: ImageVector) {
    STATUS("Status & Update", Icons.Filled.Build),
    NOTICE("Notice", Icons.Filled.Campaign),
    FLAGS("Flags", Icons.Filled.Flag),
    VARIABLES("Variables", Icons.Filled.Tune),
    LABS("Dynamic Labs", Icons.Filled.Science),
    RELEASES("Releases & Build", Icons.Filled.RocketLaunch)
}

@Composable
fun AppControlScreen(
    app: AppRemoteProfile,
    allApps: List<AppRemoteProfile>,
    owner: String,
    defaultBranch: String,
    hasTokenConfigured: Boolean,
    telemetry: RepoTelemetryState,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onSelectApp: (String) -> Unit,
    onEditProfile: (AppRemoteProfile) -> Unit,
    onDetectSingleIcon: (String, (String?) -> Unit) -> Unit,
    onDeleteProfile: () -> Unit,
    onUpdateMaintenance: (Boolean, String) -> Unit,
    onUpdateForceUpdate: (Int?, String) -> Unit,
    onUpdateNotice: (NoticeBanner) -> Unit,
    onSetFlag: (String, Boolean) -> Unit,
    onDeleteFlag: (String) -> Unit,
    onSetVariable: (key: String, value: String, originalKey: String?) -> Unit,
    onDeleteVariable: (String) -> Unit,
    onUpsertLab: (DynamicLabModule, String?) -> Unit,
    onToggleLab: (String, Boolean) -> Unit,
    onDeleteLab: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onRefreshRuns: () -> Unit,
    onCommitVersionBump: (nextCode: Int, nextName: String, releaseNotes: String) -> Unit,
    onLoadQuickFile: (String) -> Unit,
    onCommitQuickFile: (path: String, content: String, commitMessage: String) -> Unit,
    onTriggerWorkflow: (WorkflowInfo, String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    BackHandler { onBack() }

    var activeSection by rememberSaveable { mutableStateOf(ControlSection.STATUS) }
    var showEditAppDialog by remember { mutableStateOf(false) }
    var showDeleteAppDialog by remember { mutableStateOf(false) }
    val appAccent = remember(app.remoteVariables["accent_hex"]) {
        parseHexColorOrNull(app.remoteVariables["accent_hex"].orEmpty()) ?: NeonCyan
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top App Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to app fleet",
                        tint = Zinc100
                    )
                }
                RemoteAppIcon(
                    iconUrl = app.iconUrl,
                    appName = app.name,
                    accentColor = appAccent,
                    size = 38.dp,
                    cornerRadius = 11.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Zinc100,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = if (app.maintenanceMode) "MAINT" else "LIVE",
                            color = if (app.maintenanceMode) StatusAmber else StatusEmerald
                        )
                    }
                    Text(
                        text = "${app.sourceRepo} → ${app.releaseRepo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row {
                IconButton(
                    onClick = { showEditAppDialog = true },
                    modifier = Modifier.testTag("edit_app_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit app profile",
                        tint = NeonCyan
                    )
                }
                IconButton(
                    onClick = { showDeleteAppDialog = true },
                    modifier = Modifier.testTag("delete_app_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete app profile",
                        tint = StatusRose
                    )
                }
            }
        }

        // Quick App Switcher Ribbon with real icons
        if (allApps.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allApps.forEach { item ->
                    val selected = item.id == app.id
                    val itemAccent = parseHexColorOrNull(item.remoteVariables["accent_hex"].orEmpty()) ?: NeonCyan
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) itemAccent.copy(alpha = 0.16f) else ObsidianElevated.copy(alpha = 0.65f))
                            .border(
                                width = 1.dp,
                                color = if (selected) itemAccent.copy(alpha = 0.65f) else Zinc800,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { if (!selected) onSelectApp(item.id) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("app_switcher_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RemoteAppIcon(
                            iconUrl = item.iconUrl,
                            appName = item.name,
                            accentColor = itemAccent,
                            size = 22.dp,
                            cornerRadius = 6.dp
                        )
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (selected) Zinc100 else Zinc400,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        // Section Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlSection.entries.forEach { section ->
                val selected = activeSection == section
                FilterChip(
                    selected = selected,
                    onClick = { activeSection = section },
                    label = {
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.18f),
                        selectedLabelColor = NeonCyan,
                        selectedLeadingIconColor = NeonCyan,
                        containerColor = ObsidianElevated.copy(alpha = 0.7f),
                        labelColor = Zinc400,
                        iconColor = Zinc400
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = Zinc800,
                        selectedBorderColor = NeonCyan.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("section_tab_${section.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Active Control Panel
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeSection) {
                ControlSection.STATUS -> {
                    item(key = "status_panel") {
                        MaintenanceControlPanel(
                            app = app,
                            onUpdateMaintenance = onUpdateMaintenance,
                            onUpdateForceUpdate = onUpdateForceUpdate
                        )
                    }
                }
                ControlSection.NOTICE -> {
                    item(key = "notice_panel") {
                        NoticeBannerControlPanel(
                            banner = app.noticeBanner,
                            onUpdateNotice = onUpdateNotice
                        )
                    }
                }
                ControlSection.FLAGS -> {
                    item(key = "flags_panel") {
                        FeatureFlagsControlPanel(
                            flags = app.featureFlags,
                            onSetFlag = onSetFlag,
                            onDeleteFlag = onDeleteFlag
                        )
                    }
                }
                ControlSection.VARIABLES -> {
                    item(key = "vars_panel") {
                        RemoteVariablesControlPanel(
                            variables = app.remoteVariables,
                            onSetVariable = onSetVariable,
                            onDeleteVariable = onDeleteVariable
                        )
                    }
                }
                ControlSection.LABS -> {
                    item(key = "labs_panel") {
                        DynamicLabsControlPanel(
                            labs = app.dynamicModules,
                            onUpsertLab = onUpsertLab,
                            onToggleLab = onToggleLab,
                            onDeleteLab = onDeleteLab
                        )
                    }
                }
                ControlSection.RELEASES -> {
                    item(key = "releases_panel") {
                        ReleasesAndActionsPanel(
                            app = app,
                            owner = owner,
                            defaultBranch = defaultBranch,
                            hasTokenConfigured = hasTokenConfigured,
                            telemetry = telemetry,
                            onRefresh = onRefreshTelemetry,
                            onRefreshRuns = onRefreshRuns,
                            onCommitVersionBump = onCommitVersionBump,
                            onLoadQuickFile = onLoadQuickFile,
                            onCommitQuickFile = onCommitQuickFile,
                            onTriggerWorkflow = onTriggerWorkflow,
                            onOpenUrl = onOpenUrl
                        )
                    }
                }
            }
        }
    }

    if (showEditAppDialog) {
        AppProfileEditorDialog(
            existing = app,
            onDetectIcon = onDetectSingleIcon,
            onDismiss = { showEditAppDialog = false },
            onSave = { updated ->
                onEditProfile(updated)
                showEditAppDialog = false
            }
        )
    }

    if (showDeleteAppDialog) {
        val dialogPalette = LocalEclipsePalette.current
        AlertDialog(
            onDismissRequest = { showDeleteAppDialog = false },
            containerColor = dialogPalette.dialogOpaque,
            tonalElevation = 0.dp,
            titleContentColor = Zinc100,
            textContentColor = Zinc400,
            title = { Text("Remove ${app.name}?") },
            text = {
                Text("This removes '${app.id}' from your remote-control/apps-config.json draft. Publish changes to commit removal to GitHub.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAppDialog = false
                        onDeleteProfile()
                    }
                ) {
                    Text("Remove", color = StatusRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAppDialog = false }) {
                    Text("Cancel", color = Zinc400)
                }
            }
        )
    }
}

@Composable
private fun MaintenanceControlPanel(
    app: AppRemoteProfile,
    onUpdateMaintenance: (Boolean, String) -> Unit,
    onUpdateForceUpdate: (Int?, String) -> Unit
) {
    var minVersionInput by remember(app.id, app.minVersionCode) {
        mutableStateOf(app.minVersionCode?.toString().orEmpty())
    }
    var updateUrlInput by remember(app.id, app.updateUrl) {
        mutableStateOf(app.updateUrl)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = if (app.maintenanceMode) StatusAmber else StatusEmerald
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Maintenance Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (app.maintenanceMode) {
                            "Users will see the maintenance lock screen on next config poll."
                        } else {
                            "App is operating normally for all users."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc400
                    )
                }
                Spacer(Modifier.width(12.dp))
                NeonSwitch(
                    checked = app.maintenanceMode,
                    onCheckedChange = { onUpdateMaintenance(it, app.maintenanceMessage) },
                    activeColor = StatusAmber,
                    modifier = Modifier.testTag("maintenance_mode_switch")
                )
            }

            Spacer(Modifier.height(16.dp))

            ObsidianTextField(
                value = app.maintenanceMessage,
                onValueChange = { onUpdateMaintenance(app.maintenanceMode, it) },
                label = "Maintenance Message",
                placeholder = "Describe downtime window or reason...",
                singleLine = false,
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.testTag("maintenance_message_input")
            )
        }

        // Force-Update Control Card (minVersionCode + updateUrl)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = if (app.minVersionCode != null && app.minVersionCode > 0) StatusRose else NeonIndigo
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
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = if (app.minVersionCode != null) StatusRose else NeonIndigo,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Force-Update Control",
                            style = MaterialTheme.typography.titleMedium,
                            color = Zinc100
                        )
                        Text(
                            text = "Trigger in-app update prompts when client versionCode is below threshold.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Zinc400
                        )
                    }
                }
                if (app.minVersionCode != null && app.minVersionCode > 0) {
                    StatusPill(
                        text = ">= v${app.minVersionCode}",
                        color = StatusRose,
                        leadingDot = false
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            ObsidianTextField(
                value = minVersionInput,
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }.take(7)
                    minVersionInput = digitsOnly
                    onUpdateForceUpdate(digitsOnly.toIntOrNull(), updateUrlInput)
                },
                label = "Minimum Version Code (optional)",
                placeholder = "e.g. 12 (leave blank to disable)",
                monospace = true,
                modifier = Modifier.testTag("force_update_min_version_input")
            )

            Spacer(Modifier.height(10.dp))

            ObsidianTextField(
                value = updateUrlInput,
                onValueChange = { url ->
                    updateUrlInput = url
                    onUpdateForceUpdate(minVersionInput.toIntOrNull(), url)
                },
                label = "Update Download URL (optional)",
                placeholder = "https://github.com/.../releases/latest",
                monospace = true,
                modifier = Modifier.testTag("force_update_url_input")
            )
        }

        // Live Client Preview
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = if (app.maintenanceMode) StatusAmber else Zinc800
        ) {
            Text(
                text = "CLIENT PREVIEW",
                style = MaterialTheme.typography.labelSmall,
                color = Zinc500
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (app.maintenanceMode) Icons.Filled.WarningAmber else Icons.Filled.Build,
                    contentDescription = null,
                    tint = if (app.maintenanceMode) StatusAmber else StatusEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = if (app.maintenanceMode) "${app.name} Under Maintenance" else "${app.name} Operational",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (app.maintenanceMode) {
                            app.maintenanceMessage.ifBlank { "Scheduled maintenance in progress." }
                        } else {
                            "All remote services and features are live."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc400
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeBannerControlPanel(
    banner: NoticeBanner,
    onUpdateNotice: (NoticeBanner) -> Unit
) {
    val severityColor = when (banner.severity) {
        NoticeSeverity.INFO -> StatusSky
        NoticeSeverity.WARNING -> StatusAmber
        NoticeSeverity.UPDATE -> NeonViolet
    }
    val severityIcon = when (banner.severity) {
        NoticeSeverity.INFO -> Icons.Filled.Info
        NoticeSeverity.WARNING -> Icons.Filled.WarningAmber
        NoticeSeverity.UPDATE -> Icons.Filled.SystemUpdate
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = if (banner.enabled) severityColor else null
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Notice Banner",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Text(
                        text = "Broadcast an announcement, alert, or update prompt to clients.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc400
                    )
                }
                Spacer(Modifier.width(12.dp))
                NeonSwitch(
                    checked = banner.enabled,
                    onCheckedChange = { onUpdateNotice(banner.copy(enabled = it)) },
                    activeColor = severityColor,
                    modifier = Modifier.testTag("notice_enabled_switch")
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "SEVERITY",
                style = MaterialTheme.typography.labelSmall,
                color = Zinc500
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoticeSeverity.entries.forEach { sev ->
                    val active = banner.severity == sev
                    val chipColor = when (sev) {
                        NoticeSeverity.INFO -> StatusSky
                        NoticeSeverity.WARNING -> StatusAmber
                        NoticeSeverity.UPDATE -> NeonViolet
                    }
                    FilterChip(
                        selected = active,
                        onClick = { onUpdateNotice(banner.copy(severity = sev)) },
                        label = { Text(sev.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipColor.copy(alpha = 0.2f),
                            selectedLabelColor = chipColor,
                            containerColor = ObsidianElevated,
                            labelColor = Zinc400
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = Zinc800,
                            selectedBorderColor = chipColor.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.testTag("severity_chip_${sev.value}")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            ObsidianTextField(
                value = banner.title,
                onValueChange = { onUpdateNotice(banner.copy(title = it)) },
                label = "Banner Title",
                placeholder = "e.g. New Engine v2.4 Available",
                modifier = Modifier.testTag("notice_title_input")
            )
            Spacer(Modifier.height(10.dp))
            ObsidianTextField(
                value = banner.message,
                onValueChange = { onUpdateNotice(banner.copy(message = it)) },
                label = "Banner Message",
                placeholder = "Concise update notes or status alert...",
                singleLine = false,
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.testTag("notice_message_input")
            )
            Spacer(Modifier.height(10.dp))
            ObsidianTextField(
                value = banner.actionUrl,
                onValueChange = { onUpdateNotice(banner.copy(actionUrl = it)) },
                label = "Action URL (optional)",
                placeholder = "https://github.com/...",
                monospace = true,
                modifier = Modifier.testTag("notice_url_input")
            )
        }

        // Live Banner Preview
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = severityColor
        ) {
            Text(
                text = "IN-APP BANNER PREVIEW (${if (banner.enabled) "VISIBLE" else "HIDDEN"})",
                style = MaterialTheme.typography.labelSmall,
                color = Zinc500
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(severityColor.copy(alpha = 0.14f))
                    .border(1.dp, severityColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = severityIcon,
                    contentDescription = null,
                    tint = severityColor,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = banner.title.ifBlank { "Announcement Title" },
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = banner.message.ifBlank { "Your live notice message will render here." },
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc400
                    )
                    if (banner.actionUrl.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = banner.actionUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = severityColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeatureFlagsControlPanel(
    flags: Map<String, Boolean>,
    onSetFlag: (String, Boolean) -> Unit,
    onDeleteFlag: (String) -> Unit
) {
    var newFlagKey by remember { mutableStateOf("") }
    val presets = listOf("show_labs_tab", "enable_ai_fallback", "enable_beta_ui", "enable_fast_sync")

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Add Feature Flag",
                style = MaterialTheme.typography.titleMedium,
                color = Zinc100
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ObsidianTextField(
                    value = newFlagKey,
                    onValueChange = { newFlagKey = it.replace(" ", "_") },
                    label = "Flag Key",
                    placeholder = "e.g. show_labs_tab",
                    monospace = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_flag_key_input")
                )
                NeonPrimaryButton(
                    text = "Add",
                    icon = Icons.Filled.Add,
                    enabled = newFlagKey.trim().isNotEmpty(),
                    onClick = {
                        onSetFlag(newFlagKey.trim(), true)
                        newFlagKey = ""
                    },
                    modifier = Modifier.testTag("add_flag_button")
                )
            }

            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.filterNot { flags.containsKey(it) }.forEach { preset ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianElevated)
                            .border(1.dp, Zinc800, RoundedCornerShape(8.dp))
                            .clickable { onSetFlag(preset, true) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+ $preset",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
            }
        }

        if (flags.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No feature flags configured yet.",
                    style = MaterialTheme.typography.titleSmall,
                    color = Zinc400
                )
            }
        } else {
            flags.entries.forEach { (key, value) ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = Zinc100
                            )
                            Text(
                                text = if (value) "ENABLED" else "DISABLED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (value) StatusEmerald else Zinc500
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NeonSwitch(
                                checked = value,
                                onCheckedChange = { onSetFlag(key, it) },
                                modifier = Modifier.testTag("flag_switch_$key")
                            )
                            IconButton(
                                onClick = { onDeleteFlag(key) },
                                modifier = Modifier.testTag("delete_flag_$key")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete flag $key",
                                    tint = StatusRose
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RemoteVariablesControlPanel(
    variables: Map<String, String>,
    onSetVariable: (key: String, value: String, originalKey: String?) -> Unit,
    onDeleteVariable: (String) -> Unit
) {
    var editingPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(
            title = "Remote Variables & Endpoints",
            subtitle = "API URLs, AI model lists, web reader domains, or hex colors",
            trailing = {
                NeonPrimaryButton(
                    text = "Add Var",
                    icon = Icons.Filled.Add,
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_variable_button")
                )
            }
        )

        if (variables.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No remote variables configured.",
                    style = MaterialTheme.typography.titleSmall,
                    color = Zinc100
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Add endpoints, comma-separated model lists, or custom accent hex codes like #22D3EE.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zinc400
                )
            }
        } else {
            variables.entries.forEach { (key, value) ->
                val hexColor = parseHexColorOrNull(value)
                val csvItems = if (value.contains(",")) {
                    value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                } else {
                    emptyList()
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = NeonCyan
                                )
                                if (hexColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(hexColor)
                                            .border(1.dp, Zinc100.copy(alpha = 0.5f), CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            if (csvItems.size > 1) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    csvItems.forEach { token ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ObsidianElevated)
                                                .border(1.dp, Zinc800, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = token,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Zinc100
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = value.ifBlank { "(empty)" },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = Zinc100
                                )
                            }
                        }

                        Row {
                            IconButton(
                                onClick = { editingPair = key to value },
                                modifier = Modifier.testTag("edit_var_$key")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit $key", tint = NeonIndigo)
                            }
                            IconButton(
                                onClick = { onDeleteVariable(key) },
                                modifier = Modifier.testTag("delete_var_$key")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete $key", tint = StatusRose)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingPair != null) {
        RemoteVariableDialog(
            initialKey = editingPair?.first.orEmpty(),
            initialValue = editingPair?.second.orEmpty(),
            isEdit = editingPair != null,
            onDismiss = {
                showAddDialog = false
                editingPair = null
            },
            onSave = { k, v ->
                onSetVariable(k, v, editingPair?.first)
                showAddDialog = false
                editingPair = null
            }
        )
    }
}

@Composable
private fun RemoteVariableDialog(
    initialKey: String,
    initialValue: String,
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var key by remember(initialKey) { mutableStateOf(initialKey) }
    var value by remember(initialValue) { mutableStateOf(initialValue) }

    val dialogPalette = LocalEclipsePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogPalette.dialogOpaque,
        tonalElevation = 0.dp,
        titleContentColor = Zinc100,
        textContentColor = Zinc400,
        title = { Text(if (isEdit) "Edit Remote Variable" else "Add Remote Variable") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ObsidianTextField(
                    value = key,
                    onValueChange = { key = it.replace(" ", "_") },
                    label = "Variable Key",
                    placeholder = "e.g. api_base_url or ai_models",
                    monospace = true
                )
                ObsidianTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = "Value (string, hex, or comma-separated list)",
                    placeholder = "e.g. #22D3EE or model-a,model-b",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    monospace = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = key.trim().isNotEmpty(),
                onClick = { onSave(key.trim(), value.trim()) }
            ) {
                Text("Save", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Zinc400)
            }
        }
    )
}
