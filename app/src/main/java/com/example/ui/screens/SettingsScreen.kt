package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.GitHubRepoSettings
import com.example.data.HIKARI_DECK_LIVE_URL
import com.example.ui.EclipseUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmoledElevated
import com.example.ui.theme.AmoledVoid
import com.example.ui.theme.EclipseAppTheme
import com.example.ui.theme.LocalEclipsePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonIndigo
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import com.example.ui.theme.Zinc100
import com.example.ui.theme.Zinc400
import com.example.ui.theme.Zinc500

@Composable
fun SettingsScreen(
    uiState: EclipseUiState,
    bottomContentPadding: Dp,
    onSelectTheme: (EclipseAppTheme) -> Unit,
    onCheckForUpdates: () -> Unit,
    onSaveRepoSettings: (GitHubRepoSettings) -> Unit,
    onUpdateToken: (String) -> Unit,
    onUpdatePin: (String) -> Boolean,
    onSyncNow: () -> Unit,
    onLockNow: () -> Unit,
    onResetVault: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var owner by remember(uiState.repoSettings.owner) { mutableStateOf(uiState.repoSettings.owner) }
    var controlRepo by remember(uiState.repoSettings.controlRepo) { mutableStateOf(uiState.repoSettings.controlRepo) }
    var configPath by remember(uiState.repoSettings.configPath) { mutableStateOf(uiState.repoSettings.configPath) }
    var branch by remember(uiState.repoSettings.branch) { mutableStateOf(uiState.repoSettings.branch) }

    var newToken by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }

    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    var showResetConfirm by remember { mutableStateOf(false) }
    val palette = LocalEclipsePalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader(
            title = "Control Center Settings",
            subtitle = "Theme, instant auto-updater, GitHub REST API & encrypted vault"
        )

        // Appearance & Theme Switcher Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = NeonCyan
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Appearance Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = Zinc100
                    )
                }
                StatusPill(
                    text = uiState.appTheme.label.uppercase(),
                    color = NeonCyan,
                    leadingDot = false
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Switch between Obsidian Blue and pure-black AMOLED Ghost with 100% opaque dialogs.",
                style = MaterialTheme.typography.bodySmall,
                color = Zinc400
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EclipseAppTheme.entries.forEach { themeOption ->
                    val selected = uiState.appTheme == themeOption
                    val bgPreview = if (themeOption == EclipseAppTheme.OBSIDIAN_BLUE) ObsidianVoid else AmoledVoid
                    val cardPreview = if (themeOption == EclipseAppTheme.OBSIDIAN_BLUE) ObsidianElevated else AmoledElevated
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) NeonCyan.copy(alpha = 0.12f) else palette.inputUnfocusedBg)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) NeonCyan else palette.borderSubtle,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectTheme(themeOption) }
                            .padding(12.dp)
                            .testTag("theme_option_${themeOption.key}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(bgPreview)
                                        .border(1.dp, palette.borderSubtle, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(cardPreview)
                                        .border(1.dp, NeonCyan.copy(alpha = 0.6f), CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(NeonCyan)
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected theme",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = themeOption.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) NeonCyan else Zinc100
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (themeOption == EclipseAppTheme.OBSIDIAN_BLUE) {
                                "#0A0E1A • Cyan glow"
                            } else {
                                "#000000 • #0E0E12 cards"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Zinc400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // GitHub Target Repository Configuration
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = NeonCyan
        ) {
            Text(
                text = "GitHub Control Repository",
                style = MaterialTheme.typography.titleMedium,
                color = Zinc100
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "All remote app toggles, banners, flags, and dynamic labs commit directly to this file.",
                style = MaterialTheme.typography.bodySmall,
                color = Zinc400
            )

            Spacer(Modifier.height(14.dp))

            ObsidianTextField(
                value = owner,
                onValueChange = { owner = it },
                label = "GitHub Owner / Org",
                placeholder = "debnathrahul18182112-lab",
                monospace = true,
                modifier = Modifier.testTag("settings_owner_input")
            )
            Spacer(Modifier.height(10.dp))
            ObsidianTextField(
                value = controlRepo,
                onValueChange = { controlRepo = it },
                label = "Control Repository",
                placeholder = "Hikari-Deck",
                monospace = true,
                modifier = Modifier.testTag("settings_repo_input")
            )
            Spacer(Modifier.height(10.dp))
            ObsidianTextField(
                value = configPath,
                onValueChange = { configPath = it },
                label = "Config File Path",
                placeholder = "remote-control/apps-config.json",
                monospace = true,
                modifier = Modifier.testTag("settings_path_input")
            )
            Spacer(Modifier.height(10.dp))
            ObsidianTextField(
                value = branch,
                onValueChange = { branch = it },
                label = "Branch",
                placeholder = "main",
                monospace = true,
                modifier = Modifier.testTag("settings_branch_input")
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonPrimaryButton(
                    text = "Save & Sync",
                    icon = Icons.Filled.Save,
                    enabled = owner.isNotBlank() && controlRepo.isNotBlank() && configPath.isNotBlank() && branch.isNotBlank(),
                    onClick = {
                        onSaveRepoSettings(
                            GitHubRepoSettings(
                                owner = owner.trim(),
                                controlRepo = controlRepo.trim(),
                                configPath = configPath.trim().trimStart('/'),
                                branch = branch.trim()
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_repo_settings_button")
                )
                TextButton(
                    onClick = onSyncNow,
                    modifier = Modifier.testTag("settings_sync_now_button")
                ) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pull", color = NeonCyan)
                }
            }
        }

        // GitHub Personal Access Token Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = if (uiState.hasTokenConfigured) StatusEmerald else StatusAmber
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "GitHub Personal Access Token",
                    style = MaterialTheme.typography.titleMedium,
                    color = Zinc100
                )
                StatusPill(
                    text = if (uiState.hasTokenConfigured) "STORED" else "NOT SET",
                    color = if (uiState.hasTokenConfigured) StatusEmerald else StatusAmber
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (uiState.hasTokenConfigured) {
                    "Encrypted locally in SharedPreferences: ${uiState.maskedToken}"
                } else {
                    "Requires 'repo' and 'workflow' scopes to read/commit configs and trigger Actions."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Zinc400
            )

            Spacer(Modifier.height(12.dp))
            ObsidianTextField(
                value = newToken,
                onValueChange = { newToken = it },
                label = if (uiState.hasTokenConfigured) "Replace GitHub PAT" else "Enter GitHub PAT",
                placeholder = "ghp_... or github_pat_...",
                monospace = true,
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = StatusEmerald) },
                trailingIcon = {
                    IconButton(onClick = { showToken = !showToken }) {
                        Icon(
                            imageVector = if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showToken) "Hide token" else "Show token",
                            tint = Zinc400
                        )
                    }
                },
                modifier = Modifier.testTag("settings_pat_input")
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonPrimaryButton(
                    text = "Save Token",
                    icon = Icons.Filled.Shield,
                    enabled = newToken.trim().isNotEmpty(),
                    onClick = {
                        onUpdateToken(newToken.trim())
                        newToken = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_pat_button")
                )
                if (uiState.hasTokenConfigured) {
                    TextButton(
                        onClick = { onUpdateToken("") },
                        modifier = Modifier.testTag("clear_pat_button")
                    ) {
                        Text("Clear", color = StatusRose)
                    }
                }
            }
        }

        // Raw GitHub URL + Hikari-Deck Quick Links
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = NeonIndigo,
            contentPadding = PaddingValues(16.dp)
        ) {
            Text(
                text = "Endpoints & Quick Links",
                style = MaterialTheme.typography.titleMedium,
                color = Zinc100
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Raw GitHub JSON URL", style = MaterialTheme.typography.labelSmall, color = Zinc500)
                    Text(
                        text = uiState.repoSettings.rawGitHubUrl(),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onCopyText("Raw GitHub URL", uiState.repoSettings.rawGitHubUrl()) },
                    modifier = Modifier.testTag("settings_copy_raw_url")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy raw URL", tint = NeonCyan)
                }
            }

            Spacer(Modifier.height(10.dp))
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
                    Icon(Icons.Filled.Public, contentDescription = null, tint = NeonIndigo, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Hikari-Deck Live Portal", style = MaterialTheme.typography.titleSmall, color = Zinc100)
                        Text(
                            text = HIKARI_DECK_LIVE_URL,
                            style = MaterialTheme.typography.labelSmall,
                            color = Zinc400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = { onOpenUrl(HIKARI_DECK_LIVE_URL) }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open Hikari-Deck", tint = NeonCyan)
                }
            }
        }

        // Security & Developer PIN Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Developer Lock Security",
                style = MaterialTheme.typography.titleMedium,
                color = Zinc100
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ObsidianTextField(
                    value = newPin,
                    onValueChange = {
                        newPin = it.filter { ch -> ch.isDigit() }.take(4)
                        pinError = null
                    },
                    label = "New 4-Digit PIN",
                    monospace = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f)
                )
                ObsidianTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter { ch -> ch.isDigit() }.take(4)
                        pinError = null
                    },
                    label = "Confirm PIN",
                    monospace = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f)
                )
            }
            if (!pinError.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(pinError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = StatusRose)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonPrimaryButton(
                    text = "Update PIN",
                    icon = Icons.Filled.Lock,
                    enabled = newPin.length == 4 && confirmPin.length == 4,
                    onClick = {
                        if (newPin != confirmPin) {
                            pinError = "PIN entries do not match."
                        } else if (onUpdatePin(newPin)) {
                            newPin = ""
                            confirmPin = ""
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("update_pin_button")
                )
                TextButton(
                    onClick = onLockNow,
                    modifier = Modifier.testTag("settings_lock_now_button")
                ) {
                    Text("Lock Now", color = NeonCyan)
                }
            }

            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.testTag("settings_reset_vault_button")
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = StatusRose, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Wipe Local Vault & Reset", color = StatusRose)
            }
        }

        // App Updates & About Card
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_about_card"),
            accentBorder = NeonCyan
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "About & Auto-Updater",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )
                StatusPill(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    color = NeonIndigo,
                    leadingDot = false
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenUrl("https://github.com/debnathrahul18182112-lab") }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_eclipse_icon_1797184792302),
                        contentDescription = "Eclipse Core emblem",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        Text(
                            text = "Built by Rahul Debnath",
                            style = MaterialTheme.typography.titleMedium,
                            color = Zinc100
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "@debnathrahul18182112-lab",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Eclipse Core • Developer Control Center",
                            style = MaterialTheme.typography.bodySmall,
                            color = Zinc400
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open GitHub profile",
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            val updateState = uiState.selfUpdate
            val statusLine = updateState.errorMessage ?: updateState.statusMessage
            if (!statusLine.isNullOrBlank()) {
                Text(
                    text = statusLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (updateState.errorMessage != null) StatusAmber else StatusEmerald
                )
                Spacer(Modifier.height(10.dp))
            }

            NeonPrimaryButton(
                text = if (updateState.isChecking) "Checking for Updates..." else "Check for Updates",
                icon = Icons.Filled.SystemUpdate,
                loading = updateState.isChecking,
                enabled = !updateState.isChecking && !updateState.isDownloading,
                accentGradient = listOf(NeonCyan, NeonIndigo),
                onClick = onCheckForUpdates,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_check_updates_button")
            )
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.dialogOpaque,
            tonalElevation = 0.dp,
            titleContentColor = Zinc100,
            textContentColor = Zinc400,
            title = { Text("Wipe Local Vault?") },
            text = {
                Text("This clears your local PIN, encrypted GitHub PAT, and repo settings on this device. Remote GitHub files remain untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetVault()
                    }
                ) {
                    Text("Wipe Vault", color = StatusRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = Zinc400)
                }
            }
        )
    }
}
