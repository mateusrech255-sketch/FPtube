package br.com.fpagency.fptube.ui.morphic.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.morphic.components.MorphicIconButton
import br.com.fpagency.fptube.morphic.components.MorphicProgress
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.materials.morphicMaterial
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import coil.compose.AsyncImage
import coil.imageLoader

/**
 * Integrated Morphic MiniPlayer designed to dock seamlessly into the MorphicBar monolith.
 * Reads timeline progress via lambda inside the Draw phase to avoid recomposing the host screen.
 */
@Composable
fun MorphicMiniPlayer(
    session: MorphicPlaybackSession,
    progressProvider: () -> Float,
    seekSeconds: Int,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekForward: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    val tier = MorphicTheme.quality
    val contextState = MorphicTheme.context
    val haptics = MorphicTheme.haptics
    val motion = MorphicTheme.motion
    val context = LocalContext.current

    var ambientTint by remember(session.thumbnail, palette.primary) {
        mutableStateOf(palette.primary)
    }

    val allowAmbient = contextState.ambientEnabled &&
        !contextState.isPowerSaveMode &&
        !motion.effectiveReduceMotion &&
        tier.supportsAmbientLighting

    LaunchedEffect(session.thumbnail, allowAmbient) {
        if (allowAmbient && !session.thumbnail.isNullOrBlank()) {
            ambientTint = MorphicAmbientEngine.extractAmbientColor(
                context = context,
                imageLoader = context.imageLoader,
                thumbnailModel = session.thumbnail,
                fallbackColor = palette.primary
            )
        } else {
            ambientTint = palette.primary
        }
    }

    val expandDesc = stringResource(UiR.string.miniplayer_expand)
    val closeDesc = stringResource(UiR.string.miniplayer_close)
    val playPauseDesc = stringResource(if (session.isPlaying) UiR.string.pause else UiR.string.play)
    val forwardDesc = stringResource(UiR.string.player_forward_seconds, seekSeconds)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .morphicMaterial(
                type = MorphicMaterialType.SATIN,
                shape = MorphicTheme.shapes.mdShape,
                palette = palette,
                qualityTier = tier,
                accentColor = ambientTint,
                isActiveState = session.isPlaying
            )
            .drawBehind {
                if (allowAmbient) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                ambientTint.copy(alpha = if (palette.isDark) 0.16f else 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                }
            }
    ) {
        MorphicProgress(
            progressProvider = progressProvider,
            color = ambientTint,
            trackColor = palette.outline.copy(alpha = 0.35f),
            height = 2.5.dp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "$expandDesc: ${session.title}" }
                .clickable(role = Role.Button) {
                    haptics?.perform(MorphicHapticKind.TAP)
                    onExpand()
                }
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MorphicTheme.shapes.xsShape)
                    .background(palette.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!session.thumbnail.isNullOrBlank()) {
                    AsyncImage(
                        model = session.thumbnail,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = ambientTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = session.title,
                    style = MorphicTheme.typography.titleSmall,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOfNotNull(session.channel, session.platform)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        style = MorphicTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                        color = palette.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            MorphicIconButton(
                icon = if (session.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = playPauseDesc,
                onClick = onTogglePlayPause,
                tint = palette.onSurface
            )
            MorphicIconButton(
                icon = Icons.Filled.Forward10,
                contentDescription = forwardDesc,
                onClick = onSeekForward,
                tint = palette.onSurfaceMuted
            )
            MorphicIconButton(
                icon = Icons.Filled.Close,
                contentDescription = closeDesc,
                onClick = onClose,
                tint = palette.onSurfaceMuted
            )
        }
    }
}
