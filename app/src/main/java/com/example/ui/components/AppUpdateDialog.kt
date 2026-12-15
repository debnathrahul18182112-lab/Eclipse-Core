package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.SelfUpdateState
import com.example.ui.theme.LocalEclipsePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonIndigo
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.Zinc100
import com.example.ui.theme.Zinc400
import com.example.ui.theme.Zinc500

@Composable
fun AppUpdateDialog(
    updateState: SelfUpdateState,
    onStartUpdate: () -> Unit,
    onInstallVerifiedApk: () -> Unit,
    onDismiss: () -> Unit
) {
    val info = updateState.updateInfo ?: return
    val palette = LocalEclipsePalette.current
    val hasVerifiedApk = !updateState.downloadedApkPath.isNullOrBlank() && !updateState.isDownloading

    Dialog(
        onDismissRequest = {
            if (!updateState.isDownloading) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !updateState.isDownloading,
            dismissOnClickOutside = !updateState.isDownloading
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_update_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = palette.dialogOpaque,
            tonalElevation = 0.dp,
            shadowElevation = 18.dp,
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(NeonCyan.copy(alpha = 0.16f))
                            .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Eclipse Core Update",
                            style = MaterialTheme.typography.titleLarge,
                            color = Zinc100
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) → v${info.latestVersion} (code ${info.latestVersionCode})",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = "IN-APP VERIFIED APK",
                        color = StatusEmerald
                    )
                    StatusPill(
                        text = info.source.uppercase(),
                        color = NeonIndigo,
                        leadingDot = false
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "RELEASE NOTES",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Zinc500
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp, max = 180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.inputUnfocusedBg)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = info.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = Zinc100,
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                }

                if (updateState.isDownloading) {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = updateState.statusMessage ?: "Downloading update...",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        if (updateState.downloadProgress >= 0f) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${(updateState.downloadProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Zinc100
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (updateState.downloadProgress >= 0f) {
                        LinearProgressIndicator(
                            progress = { updateState.downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = NeonCyan,
                            trackColor = palette.cardElevated,
                            strokeCap = StrokeCap.Round
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = NeonCyan,
                            trackColor = palette.cardElevated,
                            strokeCap = StrokeCap.Round
                        )
                    }
                } else if (!updateState.errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StatusAmber.copy(alpha = 0.14f))
                            .border(1.dp, StatusAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = StatusAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = updateState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusAmber
                        )
                    }
                } else if (hasVerifiedApk && !updateState.statusMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StatusEmerald.copy(alpha = 0.14f))
                            .border(1.dp, StatusEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = StatusEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = updateState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusEmerald
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !updateState.isDownloading,
                        modifier = Modifier.testTag("update_dialog_later_button")
                    ) {
                        Text(
                            text = "Later",
                            color = if (updateState.isDownloading) Zinc500 else Zinc400
                        )
                    }
                    if (hasVerifiedApk) {
                        NeonPrimaryButton(
                            text = "Install Verified APK",
                            icon = Icons.Filled.InstallMobile,
                            accentGradient = listOf(StatusEmerald, NeonCyan),
                            onClick = onInstallVerifiedApk,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("update_dialog_install_button")
                        )
                    } else {
                        NeonPrimaryButton(
                            text = if (updateState.isDownloading) "Downloading..." else "Update Now",
                            icon = Icons.Filled.Download,
                            loading = updateState.isDownloading,
                            enabled = !updateState.isDownloading,
                            accentGradient = listOf(NeonCyan, NeonIndigo),
                            onClick = onStartUpdate,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("update_dialog_update_now_button")
                        )
                    }
                }
            }
        }
    }
}
