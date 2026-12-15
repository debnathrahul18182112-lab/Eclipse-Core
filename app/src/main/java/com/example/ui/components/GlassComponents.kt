package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.isSafeHttpUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderIndigo
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEclipsePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonIndigo
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.Zinc100
import com.example.ui.theme.Zinc400
import com.example.ui.theme.Zinc500
import com.example.ui.theme.Zinc800

/**
 * Full-bleed atmospheric obsidian canvas with subtle neon corona ambient blooms.
 */
@Composable
fun EclipseCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalEclipsePalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.voidBg)
            .drawBehind {
                // Top-right cyan eclipse glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowPrimary,
                            palette.glowPrimary.copy(alpha = palette.glowPrimary.alpha * 0.3f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.06f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.88f, size.height * 0.06f)
                )
                // Bottom-left blue corona bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowSecondary,
                            palette.glowSecondary.copy(alpha = palette.glowSecondary.alpha * 0.3f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.85f),
                        radius = size.width * 0.80f
                    ),
                    radius = size.width * 0.80f,
                    center = Offset(size.width * 0.12f, size.height * 0.85f)
                )
            },
        content = content
    )
}

/**
 * Crisp glassmorphic surface with neon-tinted hairline border adapting to Obsidian Blue & AMOLED Ghost.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    elevated: Boolean = false,
    shape: Shape = RoundedCornerShape(20.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalEclipsePalette.current
    val borderBrush = if (accentBorder != null) {
        Brush.linearGradient(
            listOf(
                accentBorder.copy(alpha = 0.65f),
                palette.borderGlass,
                accentBorder.copy(alpha = 0.25f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                palette.borderGlass,
                GlassBorderIndigo.copy(alpha = 0.28f),
                GlassBorderCyan.copy(alpha = 0.22f)
            )
        )
    }

    val fillBrush = Brush.verticalGradient(
        listOf(
            if (elevated) palette.cardElevated else palette.cardSurface,
            palette.cardSurface
        )
    )

    val cardModifier = modifier
        .clip(shape)
        .background(fillBrush)
        .border(BorderStroke(1.dp, borderBrush), shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(
        modifier = cardModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.38f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

@Composable
fun NeonPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    accentGradient: List<Color> = listOf(NeonCyan, NeonIndigo)
) {
    val active = enabled && !loading
    Button(
        onClick = onClick,
        enabled = active,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) {
                    Brush.horizontalGradient(accentGradient)
                } else {
                    Brush.horizontalGradient(listOf(Zinc800, Zinc800))
                }
            ),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = ObsidianVoid,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = Zinc500
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = ObsidianVoid
            )
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun ObsidianTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 8,
    monospace: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val palette = LocalEclipsePalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        placeholder = if (placeholder.isNotEmpty()) {
            {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = if (monospace) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily
                    ),
                    color = Zinc500
                )
            }
        } else null,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = Zinc100,
            fontFamily = if (monospace) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily
        ),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(14.dp),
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
}

@Composable
fun NeonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = NeonCyan
) {
    val palette = LocalEclipsePalette.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.voidBg,
            checkedTrackColor = activeColor,
            checkedBorderColor = activeColor,
            uncheckedThumbColor = Zinc400,
            uncheckedTrackColor = palette.cardElevated,
            uncheckedBorderColor = palette.borderSubtle
        )
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Zinc100
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Zinc400
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

fun parseHexColorOrNull(raw: String): Color? {
    val clean = raw.trim()
    if (!clean.startsWith("#")) return null
    val hex = clean.removePrefix("#")
    return try {
        when (hex.length) {
            6 -> Color(("FF$hex").toLong(16))
            8 -> Color(hex.toLong(16))
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

private object RemoteIconBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(url: String): ImageBitmap? = cache.get(url)

    fun put(url: String, bitmap: ImageBitmap) {
        cache.put(url, bitmap)
    }
}

/**
 * Loads an app's original launcher icon from a remote HTTPS URL with in-memory caching,
 * rounded-square glass border, ContentScale.Crop, and a clean monogram fallback on error.
 */
@Composable
fun RemoteAppIcon(
    iconUrl: String,
    appName: String,
    accentColor: Color,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val cleanUrl = iconUrl.trim()
    var loadedBitmap by remember(cleanUrl) {
        mutableStateOf(if (cleanUrl.isNotEmpty()) RemoteIconBitmapCache.get(cleanUrl) else null)
    }

    LaunchedEffect(cleanUrl) {
        if (cleanUrl.isEmpty() || !isSafeHttpUrl(cleanUrl)) {
            loadedBitmap = null
            return@LaunchedEffect
        }
        val cached = RemoteIconBitmapCache.get(cleanUrl)
        if (cached != null) {
            loadedBitmap = cached
            return@LaunchedEffect
        }
        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "EclipseCore-Android/1.0")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val bytes = conn.inputStream.use { it.readBytes() }
                        if (bytes.isNotEmpty() && bytes.size <= 4 * 1024 * 1024) {
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        } else null
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
        if (fetched != null) {
            RemoteIconBitmapCache.put(cleanUrl, fetched)
            loadedBitmap = fetched
        } else {
            loadedBitmap = null
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.48f), shape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = loadedBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "$appName icon",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = appName.take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor
            )
        }
    }
}

