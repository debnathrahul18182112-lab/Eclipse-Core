package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppRemoteProfile
import com.example.data.DynamicLabModule
import com.example.data.HIKARI_DECK_LIVE_URL
import com.example.data.LabModuleMode
import com.example.data.WorkflowInfo
import com.example.data.isSafeHttpUrl
import com.example.ui.RepoTelemetryState
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.NeonSwitch
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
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
import com.example.ui.theme.Zinc100
import com.example.ui.theme.Zinc400
import com.example.ui.theme.Zinc500
import com.example.ui.theme.Zinc800
import java.util.Locale

@Composable
fun DynamicLabsControlPanel(
    labs: List<DynamicLabModule>,
    onUpsertLab: (DynamicLabModule, String?) -> Unit,
    onToggleLab: (String, Boolean) -> Unit,
    onDeleteLab: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingLab by remember { mutableStateOf<DynamicLabModule?>(null) }
    var previewLab by remember { mutableStateOf<DynamicLabModule?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(
            title = "Dynamic Labs / Mini-Modules",
            subtitle = "Ship WebView tools via URL or inline HTML/CSS/JS with zero APK update",
            trailing = {
                NeonPrimaryButton(
                    text = "New Lab",
                    icon = Icons.Filled.Add,
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_lab_button")
                )
            }
        )

        if (labs.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No Dynamic Lab modules yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = Zinc100
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Create remote URL or inline HTML/CSS/JS mini-tools that Android clients can render instantly inside an in-app WebView.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zinc400
                )
            }
        } else {
            labs.forEach { lab ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lab_card_${lab.id}"),
                    accentBorder = if (lab.enabled) NeonCyan else null,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = lab.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Zinc100,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusPill(
                                    text = if (lab.mode == LabModuleMode.URL) "URL" else "INLINE HTML",
                                    color = if (lab.mode == LabModuleMode.URL) NeonCyan else NeonViolet,
                                    leadingDot = false
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "id: ${lab.id}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Zinc500
                            )
                        }

                        NeonSwitch(
                            checked = lab.enabled,
                            onCheckedChange = { onToggleLab(lab.id, it) },
                            modifier = Modifier.testTag("lab_switch_${lab.id}")
                        )
                    }

                    if (lab.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = lab.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Zinc400
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianVoid.copy(alpha = 0.8f))
                            .border(1.dp, Zinc800, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = lab.content.ifBlank { "(no content configured)" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Zinc400,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { previewLab = lab },
                            enabled = lab.content.isNotBlank(),
                            modifier = Modifier.testTag("preview_lab_${lab.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Preview,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Preview Module", color = NeonCyan)
                        }
                        IconButton(
                            onClick = { editingLab = lab },
                            modifier = Modifier.testTag("edit_lab_${lab.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit lab", tint = NeonIndigo)
                        }
                        IconButton(
                            onClick = { onDeleteLab(lab.id) },
                            modifier = Modifier.testTag("delete_lab_${lab.id}")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete lab", tint = StatusRose)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingLab != null) {
        DynamicLabEditorDialog(
            existing = editingLab,
            onDismiss = {
                showAddDialog = false
                editingLab = null
            },
            onSave = { module ->
                onUpsertLab(module, editingLab?.id)
                showAddDialog = false
                editingLab = null
            }
        )
    }

    previewLab?.let { module ->
        LabWebViewPreviewDialog(
            module = module,
            onDismiss = { previewLab = null }
        )
    }
}

@Composable
private fun DynamicLabEditorDialog(
    existing: DynamicLabModule?,
    onDismiss: () -> Unit,
    onSave: (DynamicLabModule) -> Unit
) {
    var id by remember(existing) { mutableStateOf(existing?.id.orEmpty()) }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var mode by remember(existing) { mutableStateOf(existing?.mode ?: LabModuleMode.URL) }
    var content by remember(existing) { mutableStateOf(existing?.content.orEmpty()) }
    var enabled by remember(existing) { mutableStateOf(existing?.enabled ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    val palette = LocalEclipsePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.dialogOpaque,
        tonalElevation = 0.dp,
        titleContentColor = Zinc100,
        textContentColor = Zinc400,
        title = { Text(if (existing == null) "Add Dynamic Lab Module" else "Edit Dynamic Lab") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ObsidianTextField(
                    value = id,
                    onValueChange = {
                        id = it.lowercase().replace(Regex("[^a-z0-9_-]"), "")
                        error = null
                    },
                    label = "Module ID",
                    placeholder = "e.g. token_calculator",
                    monospace = true
                )
                ObsidianTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        error = null
                    },
                    label = "Title",
                    placeholder = "e.g. Quick Token Counter"
                )
                ObsidianTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description",
                    placeholder = "Short description for users"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabModuleMode.entries.forEach { item ->
                        val selected = mode == item
                        FilterChip(
                            selected = selected,
                            onClick = { mode = item },
                            label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (item == LabModuleMode.URL) Icons.Filled.Link else Icons.Filled.Code,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan,
                                selectedLeadingIconColor = NeonCyan,
                                containerColor = palette.inputUnfocusedBg,
                                labelColor = Zinc400,
                                iconColor = Zinc400
                            )
                        )
                    }
                }
                ObsidianTextField(
                    value = content,
                    onValueChange = {
                        content = it
                        error = null
                    },
                    label = if (mode == LabModuleMode.URL) "Tool URL (https://...)" else "Inline HTML / CSS / JS",
                    placeholder = if (mode == LabModuleMode.URL) {
                        "https://debnathrahul18182112-lab.github.io/..."
                    } else {
                        "<!doctype html><html><body style='background:#09090B;color:#F4F4F5'>...</body></html>"
                    },
                    singleLine = mode == LabModuleMode.URL,
                    minLines = if (mode == LabModuleMode.URL) 1 else 5,
                    maxLines = if (mode == LabModuleMode.URL) 2 else 8,
                    monospace = true
                )
                if (mode == LabModuleMode.INLINE_HTML && content.isBlank()) {
                    TextButton(
                        onClick = {
                            content = """<!doctype html>
<html>
<head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>body{margin:0;padding:24px;background:#09090B;color:#F4F4F5;font-family:sans-serif}
.card{background:#181820;border:1px solid #22D3EE;border-radius:16px;padding:18px}</style></head>
<body><div class="card"><h3>Eclipse Lab Module</h3><p>Live inline HTML/CSS/JS preview active.</p></div></body>
</html>"""
                        }
                    ) {
                        Text("Insert Starter HTML Template", color = NeonCyan)
                    }
                }
                if (!error.isNullOrBlank()) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = StatusRose)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanId = id.trim()
                    val cleanTitle = title.trim()
                    val cleanContent = content.trim()
                    when {
                        cleanId.isEmpty() || cleanTitle.isEmpty() ->
                            error = "Module ID and Title are required."
                        mode == LabModuleMode.URL && !isSafeHttpUrl(cleanContent) ->
                            error = "URL mode requires a valid http:// or https:// address."
                        else -> onSave(
                            DynamicLabModule(
                                id = cleanId,
                                title = cleanTitle,
                                description = description.trim(),
                                enabled = enabled,
                                mode = mode,
                                content = cleanContent
                            )
                        )
                    }
                }
            ) {
                Text("Save Module", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Zinc400)
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LabWebViewPreviewDialog(
    module: DynamicLabModule,
    onDismiss: () -> Unit
) {
    val palette = LocalEclipsePalette.current
    val isValidUrl = module.mode != LabModuleMode.URL || isSafeHttpUrl(module.content)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = palette.dialogOpaque,
            tonalElevation = 0.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.cardElevated)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lab Preview: ${module.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Zinc100,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Sandboxed WebView (${module.mode.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Zinc100)
                    }
                }

                if (!isValidUrl) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Blocked unsafe URL scheme. Only https:// and http:// URLs are permitted.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusRose
                        )
                    }
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val nextUrl = request?.url?.toString().orEmpty()
                                        return !isSafeHttpUrl(nextUrl)
                                    }
                                }
                                if (module.mode == LabModuleMode.URL) {
                                    loadUrl(module.content.trim())
                                } else {
                                    loadDataWithBaseURL(
                                        "https://eclipse-core.local/",
                                        module.content,
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ReleasesAndActionsPanel(
    app: AppRemoteProfile,
    owner: String,
    defaultBranch: String,
    hasTokenConfigured: Boolean,
    telemetry: RepoTelemetryState,
    onRefresh: () -> Unit,
    onRefreshRuns: () -> Unit,
    onCommitVersionBump: (nextCode: Int, nextName: String, releaseNotes: String) -> Unit,
    onLoadQuickFile: (String) -> Unit,
    onCommitQuickFile: (path: String, content: String, commitMessage: String) -> Unit,
    onTriggerWorkflow: (WorkflowInfo, String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var dispatchBranch by remember(defaultBranch) { mutableStateOf(defaultBranch.ifBlank { "main" }) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1-Tap Version Bump & Release Publisher
        VersionBumpAndReleaseCard(
            app = app,
            hasTokenConfigured = hasTokenConfigured,
            telemetry = telemetry,
            onRefresh = onRefresh,
            onCommitVersionBump = onCommitVersionBump
        )

        // Live GitHub Actions Build Status Monitor (latest 3 runs)
        LiveActionsMonitorCard(
            app = app,
            telemetry = telemetry,
            onRefreshRuns = onRefreshRuns,
            onOpenUrl = onOpenUrl
        )

        // Latest Release Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = StatusEmerald
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Latest Release & APK",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Text(
                        text = "Primary: ${app.releaseRepo} • Fallback: ${app.sourceRepo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc400
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_telemetry_button")
                ) {
                    if (telemetry.loadingRelease) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = NeonCyan
                        )
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh releases", tint = NeonCyan)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when {
                telemetry.loadingRelease && telemetry.releaseInfo == null -> {
                    Text(
                        text = "Querying GitHub Releases API...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc400
                    )
                }
                telemetry.releaseError != null -> {
                    Text(
                        text = telemetry.releaseError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRose
                    )
                }
                telemetry.releaseInfo == null -> {
                    Text(
                        text = "No published releases found in ${app.releaseRepo} or ${app.sourceRepo}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc400
                    )
                }
                else -> {
                    val release = telemetry.releaseInfo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(text = release.tagName, color = StatusEmerald)
                        StatusPill(
                            text = if (release.usedFallbackRepo) {
                                "Fallback: ${release.resolvedRepo}"
                            } else {
                                release.resolvedRepo
                            },
                            color = if (release.usedFallbackRepo) StatusAmber else NeonCyan,
                            leadingDot = false
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = release.releaseName,
                        style = MaterialTheme.typography.titleSmall,
                        color = Zinc100
                    )
                    if (release.publishedAt.isNotBlank()) {
                        Text(
                            text = "Published: ${release.publishedAt.take(10)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Zinc500
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (release.apkAsset != null && isSafeHttpUrl(release.apkAsset.downloadUrl)) {
                            NeonPrimaryButton(
                                text = "APK (${formatFileSize(release.apkAsset.sizeBytes)})",
                                icon = Icons.Filled.Download,
                                onClick = { onOpenUrl(release.apkAsset.downloadUrl) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_apk_button")
                            )
                        }
                        if (isSafeHttpUrl(release.htmlUrl)) {
                            TextButton(
                                onClick = { onOpenUrl(release.htmlUrl) },
                                modifier = Modifier.testTag("open_release_page_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("GitHub Release", color = NeonCyan)
                            }
                        }
                    }
                }
            }
        }

        // GitHub Actions Workflows Panel
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = NeonCyan
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RocketLaunch,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "GitHub Actions (${app.sourceRepo})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Text(
                        text = "1-tap workflow_dispatch build trigger",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc400
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            ObsidianTextField(
                value = dispatchBranch,
                onValueChange = { dispatchBranch = it },
                label = "Dispatch Branch / Ref",
                placeholder = "main",
                monospace = true
            )

            Spacer(Modifier.height(12.dp))

            when {
                telemetry.loadingWorkflows -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = NeonCyan
                        )
                        Text(
                            text = "Loading workflows from $owner/${app.sourceRepo}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Zinc400
                        )
                    }
                }
                telemetry.workflowsError != null -> {
                    Text(
                        text = telemetry.workflowsError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRose
                    )
                }
                telemetry.workflows.isEmpty() -> {
                    Text(
                        text = "No workflows found in $owner/${app.sourceRepo}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc400
                    )
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        telemetry.workflows.forEach { wf ->
                            val isTriggering = telemetry.triggeringWorkflowId == wf.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.72f))
                                    .border(1.dp, Zinc800, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = wf.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Zinc100,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = wf.path.ifBlank { wf.state },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Zinc500,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                NeonPrimaryButton(
                                    text = "Trigger Build",
                                    icon = Icons.Filled.PlayArrow,
                                    loading = isTriggering,
                                    enabled = hasTokenConfigured && !isTriggering,
                                    onClick = { onTriggerWorkflow(wf, dispatchBranch.trim().ifEmpty { "main" }) },
                                    modifier = Modifier.testTag("trigger_workflow_${wf.id}")
                                )
                            }
                        }
                    }
                }
            }

            if (!hasTokenConfigured) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Add a GitHub PAT with 'workflow' scope in Settings to enable 1-tap workflow dispatch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusAmber
                )
            }
        }

        // Quick Repo File Editor (Lite)
        QuickRepoFileEditorCard(
            app = app,
            hasTokenConfigured = hasTokenConfigured,
            telemetry = telemetry,
            onLoadQuickFile = onLoadQuickFile,
            onCommitQuickFile = onCommitQuickFile
        )

        // Hikari-Deck Quick Link
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = NeonIndigo,
            onClick = { onOpenUrl(HIKARI_DECK_LIVE_URL) }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = NeonIndigo)
                    Column {
                        Text(
                            text = "Open Hikari-Deck Live Site",
                            style = MaterialTheme.typography.titleSmall,
                            color = Zinc100
                        )
                        Text(
                            text = HIKARI_DECK_LIVE_URL,
                            style = MaterialTheme.typography.labelSmall,
                            color = Zinc400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open Hikari-Deck",
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Download"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        "${bytes / 1024} KB"
    }
}
