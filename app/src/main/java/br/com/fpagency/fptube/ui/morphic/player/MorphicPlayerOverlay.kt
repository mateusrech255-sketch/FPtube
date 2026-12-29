package br.com.fpagency.fptube.ui.morphic.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.core.FormatUtils
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.morphic.components.MorphicBadge
import br.com.fpagency.fptube.morphic.components.MorphicButton
import br.com.fpagency.fptube.morphic.components.MorphicCompactButton
import br.com.fpagency.fptube.morphic.components.MorphicDialog
import br.com.fpagency.fptube.morphic.components.MorphicIconButton
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

/**
 * Morphic Player & Morphic Cinema overlay controls.
 * Never overlays filters, tint, or blur over the video frame itself — preserving
 * original color accuracy, sharpness, HDR, and aspect ratio.
 */
@Composable
fun MorphicPlayerOverlay(
    session: MorphicPlaybackSession,
    timeline: MorphicPlaybackTimeline,
    ambientColor: Color,
    seekIntervalSeconds: Int,
    isZoomedAspect: Boolean,
    controlsVisible: Boolean,
    onToggleControls: () -> Unit,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleAspect: () -> Unit,
    onToggleRotate: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenExternal: () -> Unit,
    onSelectTrack: (MorphicTrackOption?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val haptics = MorphicTheme.haptics

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var seekPulseLabel by remember { mutableStateOf<String?>(null) }

    val rewindLabel = stringResource(UiR.string.player_rewind_seconds, seekIntervalSeconds)
    val forwardLabel = stringResource(UiR.string.player_forward_seconds, seekIntervalSeconds)

    LaunchedEffect(seekPulseLabel) {
        if (seekPulseLabel != null) {
            delay(650L)
            seekPulseLabel = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Optional audio-only stage with subtle ambient backdrop (zero impact on video frames)
        if (session.isAudioOnly) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ambientColor.copy(alpha = 0.34f),
                                Color.Black
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!session.thumbnail.isNullOrBlank()) {
                    AsyncImage(
                        model = session.thumbnail,
                        contentDescription = session.title,
                        modifier = Modifier
                            .size(220.dp)
                            .clip(MorphicTheme.shapes.xlShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .clip(MorphicTheme.shapes.xlShape)
                            .background(ambientColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }
            }
        }

        // Gesture layer: single tap toggles controls; double tap left/right seeks smoothly
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(seekIntervalSeconds) {
                        detectTapGestures(
                            onTap = { onToggleControls() },
                            onDoubleTap = {
                                haptics?.perform(MorphicHapticKind.TICK)
                                onSeekBy(-seekIntervalSeconds * 1000L)
                                seekPulseLabel = "-${seekIntervalSeconds}s"
                            }
                        )
                    }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(seekIntervalSeconds) {
                        detectTapGestures(
                            onTap = { onToggleControls() },
                            onDoubleTap = {
                                haptics?.perform(MorphicHapticKind.TICK)
                                onSeekBy(seekIntervalSeconds * 1000L)
                                seekPulseLabel = "+${seekIntervalSeconds}s"
                            }
                        )
                    }
            )
        }

        // Brief double-tap seek indicator
        AnimatedVisibility(
            visible = seekPulseLabel != null,
            enter = fadeIn(motion.microSpec()),
            exit = fadeOut(motion.microSpec()),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(MorphicTheme.shapes.pillShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = seekPulseLabel.orEmpty(),
                    style = MorphicTheme.typography.monoMetric.copy(fontSize = MorphicTheme.typography.titleMedium.fontSize),
                    color = Color.White
                )
            }
        }

        // Playback error state with external fallback
        if (session.errorMessage != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(MorphicTheme.shapes.lgShape)
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = palette.statusError,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(UiR.string.player_error_title),
                    style = MorphicTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = session.errorMessage,
                    style = MorphicTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                MorphicButton(
                    text = stringResource(UiR.string.player_open_external),
                    fillMaxWidth = false,
                    onClick = onOpenExternal
                )
            }
        }

        // Contextual Cinema controls overlay
        AnimatedVisibility(
            visible = controlsVisible && session.errorMessage == null,
            enter = fadeIn(motion.commonSpec()),
            exit = fadeOut(motion.microSpec()),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top gradient bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.76f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphicIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(UiR.string.player_minimize),
                        onClick = onBack,
                        tint = Color.White
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = session.title,
                            style = MorphicTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!session.channel.isNullOrBlank()) {
                            Text(
                                text = session.channel,
                                style = MorphicTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!session.isAudioOnly) {
                        MorphicIconButton(
                            icon = Icons.Filled.AspectRatio,
                            contentDescription = stringResource(
                                if (isZoomedAspect) UiR.string.player_aspect_fit else UiR.string.player_aspect_zoom
                            ),
                            onClick = onToggleAspect,
                            tint = Color.White
                        )
                        MorphicIconButton(
                            icon = Icons.Filled.PictureInPictureAlt,
                            contentDescription = stringResource(UiR.string.player_pip),
                            onClick = onEnterPip,
                            tint = Color.White
                        )
                        MorphicIconButton(
                            icon = Icons.Filled.ScreenRotation,
                            contentDescription = stringResource(UiR.string.player_rotate),
                            onClick = onToggleRotate,
                            tint = Color.White
                        )
                    }
                    MorphicIconButton(
                        icon = Icons.Default.Share,
                        contentDescription = stringResource(UiR.string.player_open_external),
                        onClick = onOpenExternal,
                        tint = Color.White
                    )
                }

                // Center playback controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MorphicIconButton(
                        icon = Icons.Filled.Replay10,
                        contentDescription = rewindLabel,
                        onClick = { onSeekBy(-seekIntervalSeconds * 1000L) },
                        tint = Color.White,
                        containerColor = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.size(52.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .clickable(role = Role.Button) {
                                haptics?.perform(MorphicHapticKind.TAP)
                                onTogglePlayPause()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (session.isBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (session.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(if (session.isPlaying) UiR.string.pause else UiR.string.play),
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    MorphicIconButton(
                        icon = Icons.Filled.Forward10,
                        contentDescription = forwardLabel,
                        onClick = { onSeekBy(seekIntervalSeconds * 1000L) },
                        tint = Color.White,
                        containerColor = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.size(52.dp)
                    )
                }

                // Bottom timeline and controls bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    var isDragging by remember { mutableStateOf(false) }
                    var dragFraction by remember { mutableFloatStateOf(0f) }

                    val displayFraction = if (isDragging) dragFraction else timeline.progressFraction
                    val displayPosMs = if (isDragging && timeline.durationMs > 0L) {
                        (dragFraction * timeline.durationMs).toLong()
                    } else {
                        timeline.positionMs
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${FormatUtils.formatPlaybackTimeMs(displayPosMs)} / ${FormatUtils.formatPlaybackTimeMs(timeline.durationMs)}",
                            style = MorphicTheme.typography.monoMetric,
                            color = Color.White
                        )
                        if (session.videoHeight > 0 && !session.isAudioOnly) {
                            MorphicBadge(
                                text = "${session.videoHeight}p",
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White,
                                useMonospace = true
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val trackY = size.height / 2f - 2.dp.toPx()
                                val trackH = 4.dp.toPx()
                                val r = CornerRadius(trackH / 2f, trackH / 2f)
                                val bufWidth = size.width * timeline.bufferedFraction
                                if (bufWidth > 0f) {
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.28f),
                                        topLeft = androidx.compose.ui.geometry.Offset(0f, trackY),
                                        size = Size(bufWidth, trackH),
                                        cornerRadius = r
                                    )
                                }
                            }
                    ) {
                        Slider(
                            value = displayFraction,
                            onValueChange = { frac ->
                                isDragging = true
                                dragFraction = frac
                            },
                            onValueChangeFinished = {
                                if (timeline.durationMs > 0L) {
                                    onSeekTo((dragFraction * timeline.durationMs).toLong())
                                }
                                isDragging = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = ambientColor,
                                inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MorphicCompactButton(
                            text = "${session.playbackSpeed}x",
                            leadingIcon = Icons.Filled.Speed,
                            isSecondary = true,
                            onClick = { showSpeedDialog = true }
                        )
                        if (session.audioTracks.size > 1 || session.subtitleTracks.isNotEmpty()) {
                            MorphicCompactButton(
                                text = stringResource(UiR.string.player_tracks),
                                leadingIcon = Icons.Filled.Subtitles,
                                isSecondary = true,
                                onClick = { showTracksDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        MorphicDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text(stringResource(UiR.string.player_speed)) },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) {
                                    onSelectSpeed(spd)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = session.playbackSpeed == spd, onClick = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${spd}x",
                                style = MorphicTheme.typography.monoMetric.copy(fontSize = MorphicTheme.typography.bodyLarge.fontSize),
                                color = palette.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text(stringResource(UiR.string.close))
                }
            }
        )
    }

    if (showTracksDialog) {
        MorphicDialog(
            onDismissRequest = { showTracksDialog = false },
            title = { Text(stringResource(UiR.string.player_tracks)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (session.audioTracks.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Audiotrack, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(UiR.string.player_audio_track),
                                style = MorphicTheme.typography.titleSmall,
                                color = palette.primary
                            )
                        }
                        session.audioTracks.forEach { track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectTrack(track)
                                        showTracksDialog = false
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = track.isSelected, onClick = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(track.label, color = palette.onSurface)
                            }
                        }
                    }
                    if (session.subtitleTracks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = palette.outline)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(UiR.string.player_subtitles),
                            style = MorphicTheme.typography.titleSmall,
                            color = palette.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTrack(null)
                                    showTracksDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = session.subtitleTracks.none { it.isSelected }, onClick = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(UiR.string.player_subtitles_off), color = palette.onSurface)
                        }
                        session.subtitleTracks.forEach { sub ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectTrack(sub)
                                        showTracksDialog = false
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = sub.isSelected, onClick = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(sub.label, color = palette.onSurface)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTracksDialog = false }) {
                    Text(stringResource(UiR.string.close))
                }
            }
        )
    }
}
