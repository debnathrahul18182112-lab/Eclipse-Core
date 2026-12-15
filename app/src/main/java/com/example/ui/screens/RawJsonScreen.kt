package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EclipseAppsConfig
import com.example.data.EclipseConfigCodec
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEclipsePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonIndigo
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import com.example.ui.theme.Zinc100
import com.example.ui.theme.Zinc400
import com.example.ui.theme.Zinc500
import org.json.JSONObject

@Composable
fun RawJsonScreen(
    config: EclipseAppsConfig,
    rawGitHubUrl: String,
    trackedSha: String?,
    bottomContentPadding: Dp,
    onApplyJson: (String) -> Result<Unit>,
    onCopyText: (label: String, value: String) -> Unit
) {
    val serializedFromState = remember(config) {
        EclipseConfigCodec.toJsonString(config, indentSpaces = 2)
    }

    var editorText by remember { mutableStateOf(serializedFromState) }
    var isLocallyEdited by remember { mutableStateOf(false) }

    LaunchedEffect(serializedFromState) {
        if (!isLocallyEdited) {
            editorText = serializedFromState
        }
    }

    val validationError = remember(editorText) {
        try {
            val parsed = JSONObject(editorText)
            if (!parsed.has("apps")) "Missing top-level 'apps' object." else null
        } catch (e: Exception) {
            e.message ?: "Invalid JSON syntax"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = "Raw JSON Inspector & Editor",
            subtitle = "Live schema for remote-control/apps-config.json",
            trailing = {
                StatusPill(
                    text = if (validationError == null) "VALID JSON" else "SYNTAX ERROR",
                    color = if (validationError == null) StatusEmerald else StatusRose
                )
            }
        )

        // Copyable Raw GitHub URL card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = NeonIndigo,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RAW GITHUB ENDPOINT URL",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonIndigo
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = rawGitHubUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = Zinc100,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!trackedSha.isNullOrBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Tracked SHA: $trackedSha",
                            style = MaterialTheme.typography.labelSmall,
                            color = Zinc500,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { onCopyText("Raw GitHub URL", rawGitHubUrl) },
                    modifier = Modifier.testTag("copy_raw_url_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy Raw GitHub URL",
                        tint = NeonCyan
                    )
                }
            }
        }

        // Toolbar Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    runCatching { JSONObject(editorText).toString(2) }.onSuccess { formatted ->
                        editorText = formatted
                    }
                },
                enabled = validationError == null,
                modifier = Modifier.testTag("format_json_button")
            ) {
                Icon(Icons.Filled.FormatAlignLeft, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Format", color = NeonCyan)
            }

            TextButton(
                onClick = {
                    editorText = serializedFromState
                    isLocallyEdited = false
                },
                enabled = isLocallyEdited,
                modifier = Modifier.testTag("revert_json_button")
            ) {
                Icon(Icons.Filled.Restore, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset", color = if (isLocallyEdited) StatusAmber else Zinc500)
            }

            Spacer(Modifier.weight(1f))

            TextButton(
                onClick = { onCopyText("Config JSON", editorText) },
                modifier = Modifier.testTag("copy_json_button")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = Zinc400, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy JSON", color = Zinc400)
            }
        }

        if (validationError != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StatusRose.copy(alpha = 0.14f))
                    .border(1.dp, StatusRose.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = validationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusRose
                )
            }
        }

        // Monospace JSON Editor
        val palette = LocalEclipsePalette.current
        OutlinedTextField(
            value = editorText,
            onValueChange = {
                editorText = it
                isLocallyEdited = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("raw_json_editor_input"),
            label = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.DataObject, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("apps-config.json", style = MaterialTheme.typography.labelMedium)
                }
            },
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = Zinc100
            ),
            minLines = 16,
            maxLines = 40,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = palette.borderSubtle,
                focusedContainerColor = palette.inputFocusedBg,
                unfocusedContainerColor = palette.inputUnfocusedBg,
                focusedLabelColor = NeonCyan,
                unfocusedLabelColor = Zinc400,
                cursorColor = NeonCyan
            )
        )

        NeonPrimaryButton(
            text = if (isLocallyEdited) "Apply Raw JSON to Draft" else "JSON Synced With Visual Editor",
            icon = Icons.Filled.Check,
            enabled = isLocallyEdited && validationError == null,
            onClick = {
                onApplyJson(editorText).onSuccess {
                    isLocallyEdited = false
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("apply_raw_json_button")
        )
    }
}

@Composable
fun RawJsonEditorModal(
    config: EclipseAppsConfig,
    rawGitHubUrl: String,
    trackedSha: String?,
    onApplyJson: (String) -> Result<Unit>,
    onCopyText: (label: String, value: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalEclipsePalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.dialogOpaque,
            tonalElevation = 0.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DataObject,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Raw JSON Preview & Editor",
                            style = MaterialTheme.typography.titleMedium,
                            color = Zinc100
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_raw_json_modal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Raw JSON modal",
                            tint = Zinc100
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    RawJsonScreen(
                        config = config,
                        rawGitHubUrl = rawGitHubUrl,
                        trackedSha = trackedSha,
                        bottomContentPadding = 24.dp,
                        onApplyJson = { json ->
                            onApplyJson(json).onSuccess { onDismiss() }
                        },
                        onCopyText = onCopyText
                    )
                }
            }
        }
    }
}

