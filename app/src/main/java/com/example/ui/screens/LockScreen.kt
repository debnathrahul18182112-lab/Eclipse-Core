package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GitHubRepoSettings
import com.example.ui.components.EclipseCanvasBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.ObsidianTextField
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEclipsePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonIndigo
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import com.example.ui.theme.Zinc100
import com.example.ui.theme.Zinc400
import com.example.ui.theme.Zinc500
import com.example.ui.theme.Zinc800

@Composable
fun DeveloperLockScreen(
    hasPinConfigured: Boolean,
    initialRepoSettings: GitHubRepoSettings,
    errorMessage: String?,
    onCompleteSetup: (pin: String, token: String, repoSettings: GitHubRepoSettings) -> Unit,
    onUnlockWithPin: (pin: String) -> Unit,
    onClearError: () -> Unit,
    onResetVault: () -> Unit
) {
    val palette = LocalEclipsePalette.current
    EclipseCanvasBackground {
        // Subtle atmospheric hero art at top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_eclipse_hero_1797184793510),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.50f
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.voidBg.copy(alpha = 0.25f),
                                palette.voidBg.copy(alpha = 0.80f),
                                palette.voidBg
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // Emblem
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(NeonCyan, NeonIndigo)),
                        shape = CircleShape
                    )
                    .background(palette.voidBg),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_eclipse_icon_1797184792302),
                    contentDescription = "Eclipse Core emblem",
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "ECLIPSE CORE",
                style = MaterialTheme.typography.headlineLarge.copy(
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Zinc100
            )
            Spacer(Modifier.height(4.dp))
            StatusPill(
                text = if (hasPinConfigured) "LOCAL VAULT LOCKED" else "ZERO-BACKEND GITHUB CONTROL",
                color = if (hasPinConfigured) NeonCyan else NeonIndigo
            )

            Spacer(Modifier.height(24.dp))

            Box(modifier = Modifier.widthIn(max = 460.dp)) {
                if (hasPinConfigured) {
                    PinUnlockCard(
                        errorMessage = errorMessage,
                        onPinComplete = onUnlockWithPin,
                        onClearError = onClearError,
                        onResetVault = onResetVault
                    )
                } else {
                    FirstRunSetupCard(
                        initialRepoSettings = initialRepoSettings,
                        errorMessage = errorMessage,
                        onCompleteSetup = onCompleteSetup,
                        onClearError = onClearError
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FirstRunSetupCard(
    initialRepoSettings: GitHubRepoSettings,
    errorMessage: String?,
    onCompleteSetup: (pin: String, token: String, repoSettings: GitHubRepoSettings) -> Unit,
    onClearError: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    var showRepoConfig by remember { mutableStateOf(false) }
    var owner by remember(initialRepoSettings.owner) { mutableStateOf(initialRepoSettings.owner) }
    var controlRepo by remember(initialRepoSettings.controlRepo) { mutableStateOf(initialRepoSettings.controlRepo) }
    var configPath by remember(initialRepoSettings.configPath) { mutableStateOf(initialRepoSettings.configPath) }
    var branch by remember(initialRepoSettings.branch) { mutableStateOf(initialRepoSettings.branch) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Initialize Developer Vault",
                style = MaterialTheme.typography.titleLarge,
                color = Zinc100
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Set a 4-digit local PIN and your GitHub Personal Access Token (repo + workflow scopes). Credentials are encrypted on-device only.",
            style = MaterialTheme.typography.bodySmall,
            color = Zinc400
        )

        Spacer(Modifier.height(18.dp))

        ObsidianTextField(
            value = pin,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(4)
                pin = filtered
                localValidationError = null
                onClearError()
            },
            label = "4-Digit Developer PIN",
            placeholder = "e.g. 2048",
            monospace = true,
            visualTransformation = PasswordVisualTransformation(),
            leadingIcon = {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonCyan)
            },
            modifier = Modifier.testTag("setup_pin_input")
        )

        Spacer(Modifier.height(12.dp))

        ObsidianTextField(
            value = confirmPin,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(4)
                confirmPin = filtered
                localValidationError = null
                onClearError()
            },
            label = "Confirm 4-Digit PIN",
            placeholder = "Re-enter PIN",
            monospace = true,
            visualTransformation = PasswordVisualTransformation(),
            leadingIcon = {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonIndigo)
            },
            modifier = Modifier.testTag("setup_confirm_pin_input")
        )

        Spacer(Modifier.height(12.dp))

        ObsidianTextField(
            value = token,
            onValueChange = {
                token = it
                localValidationError = null
                onClearError()
            },
            label = "GitHub Personal Access Token (optional now)",
            placeholder = "ghp_... or github_pat_...",
            monospace = true,
            visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
            leadingIcon = {
                Icon(Icons.Filled.Key, contentDescription = null, tint = StatusEmerald)
            },
            trailingIcon = {
                IconButton(onClick = { showToken = !showToken }) {
                    Icon(
                        imageVector = if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (showToken) "Hide token" else "Show token",
                        tint = Zinc400
                    )
                }
            },
            modifier = Modifier.testTag("setup_pat_input")
        )

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Required scopes for live GitHub sync & Actions triggers: repo, workflow. Leave blank to inspect all 8 app profiles locally first.",
            style = MaterialTheme.typography.bodySmall,
            color = Zinc500
        )

        Spacer(Modifier.height(14.dp))

        val palette = LocalEclipsePalette.current
        // Editable GitHub Control Repo Config Accordion
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.inputUnfocusedBg)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showRepoConfig = !showRepoConfig }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("setup_toggle_repo_config"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storage,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Control Repo Config",
                            style = MaterialTheme.typography.labelLarge,
                            color = Zinc100
                        )
                        Text(
                            text = "${owner.trim()}/${controlRepo.trim()} (${branch.trim()})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Zinc400
                        )
                    }
                }
                Icon(
                    imageVector = if (showRepoConfig) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (showRepoConfig) "Collapse repo config" else "Edit repo config",
                    tint = NeonCyan
                )
            }

            AnimatedVisibility(visible = showRepoConfig) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianTextField(
                        value = owner,
                        onValueChange = { owner = it },
                        label = "Owner",
                        placeholder = "debnathrahul18182112-lab",
                        monospace = true,
                        modifier = Modifier.testTag("setup_owner_input")
                    )
                    ObsidianTextField(
                        value = controlRepo,
                        onValueChange = { controlRepo = it },
                        label = "Control Repo",
                        placeholder = "Hikari-Deck",
                        monospace = true,
                        modifier = Modifier.testTag("setup_repo_input")
                    )
                    ObsidianTextField(
                        value = configPath,
                        onValueChange = { configPath = it },
                        label = "File Path",
                        placeholder = "remote-control/apps-config.json",
                        monospace = true,
                        modifier = Modifier.testTag("setup_path_input")
                    )
                    ObsidianTextField(
                        value = branch,
                        onValueChange = { branch = it },
                        label = "Branch",
                        placeholder = "main",
                        monospace = true,
                        modifier = Modifier.testTag("setup_branch_input")
                    )
                }
            }
        }

        val displayError = localValidationError ?: errorMessage
        AnimatedVisibility(visible = !displayError.isNullOrBlank()) {
            Text(
                text = displayError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = StatusRose,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        NeonPrimaryButton(
            text = if (token.isNotBlank()) "Unlock & Sync GitHub" else "Initialize Control Center",
            icon = Icons.Filled.Shield,
            onClick = {
                when {
                    pin.length != 4 -> localValidationError = "PIN must be exactly 4 digits."
                    pin != confirmPin -> localValidationError = "PIN entries do not match."
                    else -> onCompleteSetup(
                        pin,
                        token.trim(),
                        GitHubRepoSettings(
                            owner = owner.trim(),
                            controlRepo = controlRepo.trim(),
                            configPath = configPath.trim().trimStart('/'),
                            branch = branch.trim()
                        )
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("initialize_vault_button")
        )
    }
}

@Composable
private fun PinUnlockCard(
    errorMessage: String?,
    onPinComplete: (String) -> Unit,
    onClearError: () -> Unit,
    onResetVault: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    fun appendDigit(digit: String) {
        if (enteredPin.length >= 4) return
        onClearError()
        val next = enteredPin + digit
        enteredPin = next
        if (next.length == 4) {
            onPinComplete(next)
            enteredPin = ""
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        contentPadding = PaddingValues(22.dp)
    ) {
        Text(
            text = "Enter 4-Digit Developer PIN",
            style = MaterialTheme.typography.titleMedium,
            color = Zinc100,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))

        val palette = LocalEclipsePalette.current
        // 4-dot PIN indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                val filled = index < enteredPin.length
                val hasError = !errorMessage.isNullOrBlank()
                val ringColor = when {
                    hasError -> StatusRose
                    filled -> NeonCyan
                    else -> palette.borderSubtle
                }
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (filled) NeonCyan else palette.cardElevated)
                        .border(1.5.dp, ringColor, CircleShape)
                )
            }
        }

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = StatusRose,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("C", "0", "DEL")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    row.forEach { key ->
                        KeypadCircleButton(
                            label = key,
                            onClick = {
                                when (key) {
                                    "C" -> {
                                        enteredPin = ""
                                        onClearError()
                                    }
                                    "DEL" -> {
                                        if (enteredPin.isNotEmpty()) {
                                            enteredPin = enteredPin.dropLast(1)
                                        }
                                        onClearError()
                                    }
                                    else -> appendDigit(key)
                                }
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        TextButton(
            onClick = { showResetDialog = true },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("reset_vault_button")
        ) {
            Text(
                text = "Forgot PIN? Reset Local Vault",
                style = MaterialTheme.typography.labelMedium,
                color = Zinc400
            )
        }
    }

    val dialogPalette = LocalEclipsePalette.current
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = dialogPalette.dialogOpaque,
            tonalElevation = 0.dp,
            titleContentColor = Zinc100,
            textContentColor = Zinc400,
            title = { Text("Reset Local Vault?") },
            text = {
                Text("This clears your local 4-digit PIN and encrypted GitHub token from this device. Your GitHub repositories will not be modified.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetVault()
                    }
                ) {
                    Text("Reset Vault", color = StatusRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = Zinc400)
                }
            }
        )
    }
}

@Composable
private fun KeypadCircleButton(
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalEclipsePalette.current
    val isAction = label == "C" || label == "DEL"
    Box(
        modifier = Modifier
            .size(66.dp)
            .clip(CircleShape)
            .background(if (isAction) Color.Transparent else palette.cardElevated)
            .border(
                width = 1.dp,
                color = if (isAction) palette.borderSubtle else palette.borderGlass,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        if (label == "DEL") {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Delete digit",
                tint = Zinc400,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = if (isAction) MaterialTheme.typography.labelLarge.fontFamily else JetBrainsMonoFontFamily,
                    fontSize = if (isAction) 14.sp else 22.sp
                ),
                color = if (isAction) Zinc400 else Zinc100
            )
        }
    }
}
