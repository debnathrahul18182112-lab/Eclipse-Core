package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
import com.example.data.AppRemoteProfile
import com.example.data.WorkflowRunInfo
import com.example.data.isSafeHttpUrl
import com.example.ui.RepoTelemetryState
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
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
fun VersionBumpAndReleaseCard(
    app: AppRemoteProfile,
    hasTokenConfigured: Boolean,
    telemetry: RepoTelemetryState,
    onRefresh: () -> Unit,
    onCommitVersionBump: (nextCode: Int, nextName: String, releaseNotes: String) -> Unit
) {
    val snapshot = telemetry.versionBump
    val currentCode = snapshot?.currentVersionCode
    val currentName = snapshot?.currentVersionName.orEmpty()

    var nextVersionCodeText by remember(app.id, currentCode) {
        mutableStateOf(if (currentCode != null) (currentCode + 1).toString() else "")
    }
    var nextVersionName by remember(app.id, currentName) {
        mutableStateOf(suggestNextVersionName(currentName))
    }
    var releaseNotes by remember(app.id, snapshot?.currentReleaseNotes) {
        mutableStateOf(snapshot?.currentReleaseNotes.orEmpty())
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = NeonViolet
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
                    imageVector = Icons.Filled.NewReleases,
                    contentDescription = null,
                    tint = NeonViolet,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Bump Version & Release",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Text(
                        text = "Updates ${snapshot?.gradlePath ?: "app/build.gradle(.kts)"} & remote.json in ${app.sourceRepo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("refresh_version_bump_button")
            ) {
                if (telemetry.loadingVersionBump) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = NeonViolet
                    )
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reload gradle version", tint = NeonViolet)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when {
            telemetry.loadingVersionBump && snapshot == null -> {
                Text(
                    text = "Reading Gradle config and remote.json from ${app.sourceRepo}...",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zinc400
                )
            }

            snapshot == null || snapshot.gradleContent.isBlank() -> {
                Text(
                    text = telemetry.versionBumpError ?: "Could not load app/build.gradle.kts or app/build.gradle from ${app.sourceRepo}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusAmber
                )
            }

            else -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "Current: v${currentName.ifBlank { "?" }}",
                        color = NeonCyan,
                        leadingDot = false
                    )
                    StatusPill(
                        text = "Code: ${currentCode?.toString() ?: "?"}",
                        color = NeonIndigo,
                        leadingDot = false
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianTextField(
                        value = nextVersionName,
                        onValueChange = { nextVersionName = it },
                        label = "Next versionName",
                        placeholder = "e.g. 1.2.0",
                        monospace = true,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("bump_version_name_input")
                    )
                    ObsidianTextField(
                        value = nextVersionCodeText,
                        onValueChange = { raw ->
                            nextVersionCodeText = raw.filter { it.isDigit() }.take(7)
                        },
                        label = "Next Code (+1)",
                        placeholder = "2",
                        monospace = true,
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("bump_version_code_input")
                    )
                }

                Spacer(Modifier.height(10.dp))

                ObsidianTextField(
                    value = releaseNotes,
                    onValueChange = { releaseNotes = it },
                    label = "Release Notes (saved to remote.json)",
                    placeholder = "What changed in this release?",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.testTag("bump_release_notes_input")
                )

                if (!telemetry.versionBumpError.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = telemetry.versionBumpError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRose
                    )
                }

                Spacer(Modifier.height(12.dp))

                val parsedCode = nextVersionCodeText.toIntOrNull()
                NeonPrimaryButton(
                    text = if (telemetry.isCommittingBump) "Committing Release..." else "Commit & Build Release",
                    icon = Icons.Filled.CloudUpload,
                    loading = telemetry.isCommittingBump,
                    enabled = hasTokenConfigured &&
                        !telemetry.isCommittingBump &&
                        parsedCode != null && parsedCode > 0 &&
                        nextVersionName.trim().isNotEmpty(),
                    accentGradient = listOf(NeonViolet, NeonCyan),
                    onClick = {
                        if (parsedCode != null) {
                            onCommitVersionBump(parsedCode, nextVersionName.trim(), releaseNotes.trim())
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commit_version_bump_button")
                )

                if (!hasTokenConfigured) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Add a GitHub PAT with 'repo' scope in Settings to commit version bumps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusAmber
                    )
                }
            }
        }
    }
}

@Composable
fun LiveActionsMonitorCard(
    app: AppRemoteProfile,
    telemetry: RepoTelemetryState,
    onRefreshRuns: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = StatusSky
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
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = StatusSky,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Live Build Status Monitor",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                    Text(
                        text = "Latest 3 GitHub Actions runs in ${app.sourceRepo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc400
                    )
                }
            }
            IconButton(
                onClick = onRefreshRuns,
                modifier = Modifier.testTag("refresh_runs_button")
            ) {
                if (telemetry.loadingRuns) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = StatusSky
                    )
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh build runs", tint = StatusSky)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when {
            telemetry.loadingRuns && telemetry.workflowRuns.isEmpty() -> {
                Text(
                    text = "Checking GitHub Actions runs...",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zinc400
                )
            }

            telemetry.runsError != null -> {
                Text(
                    text = telemetry.runsError,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusRose
                )
            }

            telemetry.workflowRuns.isEmpty() -> {
                Text(
                    text = "No recent workflow runs found in ${app.sourceRepo}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zinc400
                )
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    telemetry.workflowRuns.forEach { run ->
                        WorkflowRunItemRow(run = run, onOpenUrl = onOpenUrl)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkflowRunItemRow(
    run: WorkflowRunInfo,
    onOpenUrl: (String) -> Unit
) {
    val state = run.effectiveState
    val statusColor = when (state) {
        "success" -> StatusEmerald
        "failure", "timed_out", "action_required" -> StatusRose
        "in_progress" -> NeonCyan
        "queued", "waiting", "pending" -> StatusSky
        else -> StatusAmber
    }
    val statusLabel = state.replace("_", " ").uppercase()
    val timestamp = (run.updatedAt.ifBlank { run.createdAt })
        .replace("T", " ")
        .removeSuffix("Z")
        .take(16)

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(text = statusLabel, color = statusColor)
                if (run.headSha.isNotBlank()) {
                    Text(
                        text = run.headSha.take(7),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Zinc500
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = run.displayTitle,
                style = MaterialTheme.typography.titleSmall,
                color = Zinc100,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = listOf(run.name, run.headBranch, timestamp).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = Zinc400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSafeHttpUrl(run.htmlUrl)) {
            IconButton(
                onClick = { onOpenUrl(run.htmlUrl) },
                modifier = Modifier.testTag("open_run_logs_${run.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open build logs on GitHub",
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickRepoFileEditorCard(
    app: AppRemoteProfile,
    hasTokenConfigured: Boolean,
    telemetry: RepoTelemetryState,
    onLoadQuickFile: (String) -> Unit,
    onCommitQuickFile: (path: String, content: String, commitMessage: String) -> Unit
) {
    val quickPaths = remember {
        listOf(
            "remote.json",
            "app/build.gradle.kts",
            "app/build.gradle",
            ".github/workflows/build-apk.yml"
        )
    }
    var selectedPath by remember(app.id) { mutableStateOf<String?>(null) }
    var editorText by remember(app.id) { mutableStateOf("") }
    var commitMessage by remember(app.id) { mutableStateOf("") }

    LaunchedEffect(telemetry.quickFile) {
        val loaded = telemetry.quickFile
        if (loaded != null) {
            selectedPath = loaded.path
            editorText = loaded.content
            commitMessage = "Update ${loaded.path} from Eclipse Core"
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = NeonIndigo
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Code,
                contentDescription = null,
                tint = NeonIndigo,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = "Quick File Edit (Lite)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Zinc100
                )
                Text(
                    text = "Inspect & commit small edits directly to ${app.sourceRepo}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zinc400
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickPaths.forEach { path ->
                val isSelected = selectedPath == path
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedPath = path
                        onLoadQuickFile(path)
                    },
                    label = {
                        Text(
                            text = path,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonIndigo.copy(alpha = 0.22f),
                        selectedLabelColor = NeonCyan,
                        containerColor = ObsidianElevated,
                        labelColor = Zinc400
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = Zinc800,
                        selectedBorderColor = NeonCyan.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("quick_file_chip_${path.replace("/", "_").replace(".", "_")}")
                )
            }
        }

        if (telemetry.loadingQuickFile) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = NeonCyan
                )
                Text(
                    text = "Loading ${selectedPath.orEmpty()}...",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zinc400
                )
            }
        }

        if (!telemetry.quickFileError.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = telemetry.quickFileError,
                style = MaterialTheme.typography.bodySmall,
                color = StatusAmber
            )
        }

        val activePath = selectedPath
        if (activePath != null && !telemetry.loadingQuickFile) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = editorText,
                onValueChange = { editorText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_file_editor_input"),
                label = {
                    Text(
                        text = activePath,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                },
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    color = Zinc100
                ),
                minLines = 8,
                maxLines = 18,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Zinc800,
                    focusedContainerColor = ObsidianVoid.copy(alpha = 0.9f),
                    unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.55f),
                    focusedLabelColor = NeonCyan,
                    unfocusedLabelColor = Zinc400,
                    cursorColor = NeonCyan
                )
            )

            Spacer(Modifier.height(10.dp))

            ObsidianTextField(
                value = commitMessage,
                onValueChange = { commitMessage = it },
                label = "Commit Message",
                placeholder = "Update $activePath from Eclipse Core"
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonPrimaryButton(
                    text = if (telemetry.isCommittingQuickFile) "Committing..." else "Commit File",
                    icon = Icons.Filled.Save,
                    loading = telemetry.isCommittingQuickFile,
                    enabled = hasTokenConfigured && !telemetry.isCommittingQuickFile,
                    onClick = { onCommitQuickFile(activePath, editorText, commitMessage) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("commit_quick_file_button")
                )
                TextButton(
                    onClick = { onLoadQuickFile(activePath) },
                    enabled = !telemetry.loadingQuickFile
                ) {
                    Text("Reload", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun suggestNextVersionName(current: String): String {
    val clean = current.trim()
    if (clean.isEmpty()) return "1.0.1"
    val parts = clean.split(".")
    val lastNum = parts.lastOrNull()?.toIntOrNull() ?: return "$clean.1"
    return (parts.dropLast(1) + (lastNum + 1).toString()).joinToString(".")
}
