package br.com.fpagency.fptube.ui.morphic.links

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.BuildConfig
import br.com.fpagency.fptube.core.FormatUtils
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.engine.FastVideoInfo
import br.com.fpagency.fptube.engine.Platform
import br.com.fpagency.fptube.engine.VideoFormat
import br.com.fpagency.fptube.engine.YoutubeDLUtils as EngineUtils
import br.com.fpagency.fptube.morphic.components.MorphicBadge
import br.com.fpagency.fptube.morphic.components.MorphicCard
import br.com.fpagency.fptube.morphic.components.MorphicIconButton
import br.com.fpagency.fptube.morphic.components.MorphicSurface
import br.com.fpagency.fptube.morphic.components.MorphicTextField
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import coil.compose.AsyncImage

/**
 * Proprietary FP Morphic Link Input with explicit Paste action (never polls clipboard in background).
 */
@Composable
fun MorphicLinkInput(
    value: String,
    onValueChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val palette = MorphicTheme.colors
    MorphicTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = stringResource(UiR.string.url_hint),
        isError = isError,
        modifier = modifier,
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Link,
                contentDescription = null,
                tint = if (isError) palette.statusError else palette.primary
            )
        },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (value.isNotEmpty()) {
                    MorphicIconButton(
                        icon = Icons.Default.Clear,
                        contentDescription = stringResource(UiR.string.clear_input),
                        onClick = onClearClick,
                        tint = palette.onSurfaceMuted
                    )
                }
                MorphicIconButton(
                    icon = Icons.Outlined.ContentPaste,
                    contentDescription = stringResource(UiR.string.paste_clipboard),
                    onClick = onPasteClick,
                    tint = palette.primary
                )
            }
        }
    )
}

/**
 * Contextual indicator reflecting real-time URL detection, HTTPS security status,
 * and flavor policy compliance (`play` vs `foss`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MorphicPlatformIndicator(
    rawUrl: String,
    platform: Platform,
    modifier: Modifier = Modifier
) {
    if (rawUrl.isBlank()) return
    val palette = MorphicTheme.colors
    val trimmed = rawUrl.trim()
    val isHttps = trimmed.startsWith("https://", ignoreCase = true)
    val isBlockedYouTube = !BuildConfig.ALLOW_YOUTUBE && platform == Platform.YOUTUBE

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (platform != Platform.UNKNOWN) {
            val badgeColor = if (isBlockedYouTube) {
                palette.statusError.copy(alpha = 0.16f)
            } else {
                palette.primaryContainer
            }
            val contentColor = if (isBlockedYouTube) {
                palette.statusError
            } else {
                palette.onPrimaryContainer
            }
            Row(
                modifier = Modifier
                    .clip(MorphicTheme.shapes.xsShape)
                    .background(badgeColor)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isBlockedYouTube) Icons.Default.Warning else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isBlockedYouTube) {
                        stringResource(UiR.string.error_youtube_disabled_play)
                    } else {
                        platform.displayName
                    },
                    style = MorphicTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (trimmed.length > 8) {
            MorphicBadge(
                text = stringResource(UiR.string.link_unsupported),
                containerColor = palette.statusPaused.copy(alpha = 0.16f),
                contentColor = palette.statusPaused
            )
        }

        if (isHttps && !isBlockedYouTube) {
            Row(
                modifier = Modifier
                    .clip(MorphicTheme.shapes.xsShape)
                    .background(palette.statusCompleted.copy(alpha = if (palette.isDark) 0.16f else 0.12f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = palette.statusCompleted,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(UiR.string.link_valid_https),
                    style = MorphicTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.statusCompleted,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Displays ONLY verified metadata returned by the source extractor.
 * Never fabricates missing duration, views, author, or thumbnail fields.
 */
@Composable
fun MorphicLinkPreviewCard(
    info: FastVideoInfo,
    platformName: String?,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    val durationLabel = FormatUtils.formatDurationSeconds(info.durationSeconds)

    MorphicSurface(
        modifier = modifier.fillMaxWidth(),
        material = MorphicMaterialType.SATIN,
        shape = MorphicTheme.shapes.mdShape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 118.dp, height = 68.dp)
                    .clip(MorphicTheme.shapes.smShape)
                    .background(palette.surfaceElevated)
            ) {
                if (info.thumbnail.isNotBlank()) {
                    AsyncImage(
                        model = info.thumbnail,
                        contentDescription = info.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                if (!durationLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(MorphicTheme.shapes.xsShape)
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = durationLabel,
                            style = MorphicTheme.typography.monoMetric,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = info.title,
                    style = MorphicTheme.typography.titleSmall,
                    color = palette.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (info.author.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = info.author,
                        style = MorphicTheme.typography.bodyMedium,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!platformName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    MorphicBadge(
                        text = platformName,
                        containerColor = palette.primaryContainer,
                        contentColor = palette.onPrimaryContainer
                    )
                }
            }
        }
    }
}

/**
 * Displays real extracted format attributes: resolution/label, container, codec, FPS,
 * bitrate, and estimated size (omitting absent properties cleanly).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MorphicFormatOptionCard(
    format: VideoFormat,
    friendlyName: String,
    friendlyDesc: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    val ext = format.ext?.takeIf { it.isNotBlank() }?.uppercase()
    val codec = FormatUtils.formatCodecDisplay(format.vcodec)
        ?: FormatUtils.formatCodecDisplay(format.acodec)
    val fpsStr = if (format.fps > 30) "${format.fps} FPS" else null
    val bitrateStr = when {
        (format.abr ?: 0) > 0 -> "${format.abr} kbps"
        (format.tbr ?: 0.0) > 0.0 -> "${format.tbr!!.toInt()} kbps"
        else -> null
    }
    val sizeStr = if (format.fileSize > 0L) "~${EngineUtils.formatSize(format.fileSize)}" else null

    MorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        material = if (isSelected) MorphicMaterialType.AURORA else MorphicMaterialType.CORE,
        isSelected = isSelected,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friendlyName,
                    style = MorphicTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) palette.primary else palette.onSurface
                )
                Text(
                    text = friendlyDesc,
                    style = MorphicTheme.typography.bodyMedium,
                    color = palette.onSurfaceMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ext?.let {
                        MorphicBadge(
                            text = it,
                            containerColor = palette.primaryContainer,
                            contentColor = palette.onPrimaryContainer
                        )
                    }
                    codec?.let { MorphicBadge(text = it) }
                    fpsStr?.let { MorphicBadge(text = it, useMonospace = true) }
                    bitrateStr?.let { MorphicBadge(text = it, useMonospace = true) }
                    sizeStr?.let {
                        MorphicBadge(
                            text = it,
                            containerColor = palette.surfaceElevated,
                            contentColor = palette.onSurface,
                            useMonospace = true
                        )
                    }
                }
            }
            RadioButton(
                selected = isSelected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = palette.primary,
                    unselectedColor = palette.outlineStrong
                )
            )
        }
    }
}
