package br.com.fpagency.fptube.ui.morphic.downloads

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PauseCircleFilled
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PlayCircleFilled
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.core.FormatUtils
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.data.DownloadEntity
import br.com.fpagency.fptube.data.DownloadStatus
import br.com.fpagency.fptube.morphic.components.MorphicBadge
import br.com.fpagency.fptube.morphic.components.MorphicCompactButton
import br.com.fpagency.fptube.morphic.components.MorphicIconButton
import br.com.fpagency.fptube.morphic.components.MorphicProgress
import br.com.fpagency.fptube.morphic.components.MorphicSurface
import br.com.fpagency.fptube.morphic.haptics.MorphicHapticKind
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import br.com.fpagency.fptube.ui.downloads.DownloadSortOrder
import br.com.fpagency.fptube.ui.downloads.DownloadSummary
import br.com.fpagency.fptube.ui.downloads.StatusFilter
import coil.compose.AsyncImage

/**
 * Compact FP Morphic telemetry summary header reflecting real engine state
 * (active count, queue count, completed count, aggregate speed, and free storage).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MorphicDownloadSummary(
    summary: DownloadSummary,
    currentStatusFilter: StatusFilter,
    availableStorageText: String,
    onStatusSelect: (StatusFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    MorphicSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        material = MorphicMaterialType.CARBON,
        shape = MorphicTheme.shapes.mdShape
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MorphicSummaryPill(
                    icon = Icons.Default.Bolt,
                    label = stringResource(UiR.string.active_downloads_count, summary.activeCount),
                    color = palette.statusDownloading,
                    selected = currentStatusFilter == StatusFilter.ACTIVE && summary.activeCount > 0,
                    onClick = {
                        onStatusSelect(if (currentStatusFilter == StatusFilter.ACTIVE) StatusFilter.ALL else StatusFilter.ACTIVE)
                    }
                )
                MorphicSummaryPill(
                    icon = Icons.Default.HourglassEmpty,
                    label = stringResource(UiR.string.queued_downloads_count, summary.queuedCount),
                    color = palette.statusQueued,
                    selected = false,
                    onClick = {
                        onStatusSelect(if (currentStatusFilter == StatusFilter.ACTIVE) StatusFilter.ALL else StatusFilter.ACTIVE)
                    }
                )
                MorphicSummaryPill(
                    icon = Icons.Default.CheckCircle,
                    label = stringResource(UiR.string.completed_downloads_count, summary.completedCount),
                    color = palette.statusCompleted,
                    selected = currentStatusFilter == StatusFilter.COMPLETED,
                    onClick = {
                        onStatusSelect(if (currentStatusFilter == StatusFilter.COMPLETED) StatusFilter.ALL else StatusFilter.COMPLETED)
                    }
                )
                if (summary.failedCount > 0) {
                    MorphicSummaryPill(
                        icon = Icons.Default.Warning,
                        label = summary.failedCount.toString(),
                        color = palette.statusError,
                        selected = currentStatusFilter == StatusFilter.FAILED,
                        onClick = {
                            onStatusSelect(if (currentStatusFilter == StatusFilter.FAILED) StatusFilter.ALL else StatusFilter.FAILED)
                        }
                    )
                }
            }

            if (summary.aggregateActiveSpeedLabel != null || availableStorageText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (summary.aggregateActiveSpeedLabel != null) {
                        Text(
                            text = summary.aggregateActiveSpeedLabel,
                            style = MorphicTheme.typography.monoMetric,
                            color = palette.statusDownloading
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (availableStorageText.isNotBlank()) {
                        Text(
                            text = stringResource(UiR.string.storage_available_short, availableStorageText),
                            style = MorphicTheme.typography.labelSmall,
                            color = palette.onSurfaceMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MorphicSummaryPill(
    icon: ImageVector,
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = MorphicTheme.colors
    val haptics = MorphicTheme.haptics
    val bg = if (selected) color.copy(alpha = if (palette.isDark) 0.22f else 0.14f) else Color.Transparent

    Row(
        modifier = Modifier
            .clip(MorphicTheme.shapes.xsShape)
            .background(bg)
            .clickable(role = Role.Button) {
                haptics?.perform(MorphicHapticKind.TICK)
                onClick()
            }
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MorphicTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) palette.onSurface else palette.onSurfaceMuted,
            maxLines = 1
        )
    }
}

/**
 * Isolated FP Morphic Download & Media Library Card.
 * Receives selection state via lambda (`isSelectedProvider`) to keep multi-selection O(1).
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun MorphicDownloadCard(
    download: DownloadEntity,
    isSelectionMode: Boolean,
    isSelectedProvider: () -> Boolean,
    onPlayClick: () -> Unit,
    onListenMiniPlayer: () -> Unit,
    onDetailsClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onRenameClick: () -> Unit,
    onErrorDetailsClick: () -> Unit,
    onShareClick: () -> Unit,
    onCancelClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    val tier = MorphicTheme.quality
    val isSelected = isSelectedProvider()

    val isPreparing = download.status == DownloadStatus.DOWNLOADING &&
        download.progress == 0 &&
        download.speed.isNullOrBlank()
    val isProcessing = download.status == DownloadStatus.DOWNLOADING && download.progress >= 98

    val statusText: String
    val statusColor: Color
    val statusIcon: ImageVector
    when {
        isPreparing -> {
            statusText = stringResource(UiR.string.status_preparing)
            statusColor = palette.statusPreparing
            statusIcon = Icons.Default.Downloading
        }
        isProcessing -> {
            statusText = stringResource(UiR.string.status_merging)
            statusColor = palette.statusProcessing
            statusIcon = Icons.Default.Downloading
        }
        download.status == DownloadStatus.DOWNLOADING -> {
            statusText = stringResource(UiR.string.status_downloading)
            statusColor = palette.statusDownloading
            statusIcon = Icons.Default.Downloading
        }
        download.status == DownloadStatus.QUEUED -> {
            statusText = stringResource(UiR.string.status_queued)
            statusColor = palette.statusQueued
            statusIcon = Icons.Default.HourglassEmpty
        }
        download.status == DownloadStatus.PAUSED -> {
            statusText = stringResource(UiR.string.status_paused)
            statusColor = palette.statusPaused
            statusIcon = Icons.Default.PauseCircleFilled
        }
        download.status == DownloadStatus.COMPLETED -> {
            statusText = stringResource(UiR.string.status_completed)
            statusColor = palette.statusCompleted
            statusIcon = Icons.Default.CheckCircle
        }
        download.status == DownloadStatus.FAILED -> {
            statusText = stringResource(UiR.string.status_failed)
            statusColor = palette.statusError
            statusIcon = Icons.Default.Error
        }
        else -> {
            statusText = stringResource(UiR.string.status_cancelled)
            statusColor = palette.statusCancelled
            statusIcon = Icons.Default.Cancel
        }
    }

    val quality = remember(download.resolution, download.downloadType) {
        FormatUtils.formatQualityDisplay(download.resolution, download.downloadType)
    }
    val container = remember(download.filePath, download.mimeType, download.downloadType) {
        FormatUtils.formatContainerDisplay(download.filePath, download.mimeType, download.downloadType)
    }
    val fps = remember(download.fps) { FormatUtils.formatFpsDisplay(download.fps) }
    val codec = remember(download.codec) { FormatUtils.formatCodecDisplay(download.codec) }

    val cardMaterial = when {
        isSelected -> MorphicMaterialType.AURORA
        download.status == DownloadStatus.DOWNLOADING -> MorphicMaterialType.SATIN
        else -> MorphicMaterialType.CORE
    }

    MorphicSurface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    when {
                        isSelectionMode -> onToggleSelection()
                        download.status == DownloadStatus.COMPLETED -> onPlayClick()
                        else -> onDetailsClick()
                    }
                },
                onLongClick = onLongClick
            ),
        material = cardMaterial,
        shape = MorphicTheme.shapes.adaptiveCorner(MorphicTheme.shapes.md, active = isSelected),
        accentColor = if (isSelected) palette.primary else statusColor,
        isSelected = isSelected,
        isActiveState = download.status == DownloadStatus.DOWNLOADING,
        borderOverrideColor = if (isSelected) palette.primary else null
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelection() },
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .align(Alignment.CenterVertically)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(width = 112.dp, height = 66.dp)
                            .clip(MorphicTheme.shapes.smShape)
                            .background(palette.surfaceElevated)
                    ) {
                        AsyncImage(
                            model = download.thumbnail,
                            contentDescription = download.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        if (!download.duration.isNullOrEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .clip(MorphicTheme.shapes.xsShape)
                                    .background(Color.Black.copy(alpha = 0.78f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = download.duration.orEmpty(),
                                    style = MorphicTheme.typography.monoMetric.copy(fontSize = MorphicTheme.typography.labelSmall.fontSize),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        val isAudio = download.downloadType.equals("audio", ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                                .clip(MorphicTheme.shapes.xsShape)
                                .background(Color.Black.copy(alpha = 0.78f))
                                .padding(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isAudio) Icons.Default.MusicNote else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = download.title,
                            style = MorphicTheme.typography.titleSmall,
                            color = palette.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val channelAndPlatform = listOfNotNull(
                            download.channel?.takeIf { it.isNotBlank() },
                            download.platform?.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")

                        if (channelAndPlatform.isNotEmpty()) {
                            Text(
                                text = channelAndPlatform,
                                style = MorphicTheme.typography.labelSmall,
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        FlowRow(
                            modifier = Modifier.padding(top = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            quality?.let {
                                MorphicBadge(
                                    text = it,
                                    containerColor = palette.primaryContainer,
                                    contentColor = palette.onPrimaryContainer
                                )
                            }
                            container?.let { MorphicBadge(text = it) }
                            fps?.let { MorphicBadge(text = it, useMonospace = true) }
                            codec?.let { MorphicBadge(text = it) }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = statusText,
                                style = MorphicTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Live transfer metrics (never fabricated, zero Main Thread disk I/O)
                if (download.status != DownloadStatus.COMPLETED && download.status != DownloadStatus.CANCELLED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val progressFraction = (download.progress.coerceIn(0, 100)) / 100f
                    val isIndeterminate = (isPreparing || download.status == DownloadStatus.QUEUED) &&
                        progressFraction <= 0f &&
                        tier != br.com.fpagency.fptube.morphic.performance.MorphicQualityTier.ESSENTIAL

                    MorphicProgress(
                        progressProvider = { progressFraction },
                        color = statusColor,
                        indeterminate = isIndeterminate && download.status == DownloadStatus.DOWNLOADING,
                        height = 5.dp
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sizeText = FormatUtils.formatSizeProgress(
                            downloadedSize = download.downloadedSize,
                            totalSize = download.totalSize,
                            progress = download.progress
                        )
                        val infoText = when (download.status) {
                            DownloadStatus.DOWNLOADING -> buildString {
                                append("${download.progress}%")
                                if (sizeText.isNotEmpty()) append(" · $sizeText")
                                if (!download.speed.isNullOrBlank()) append(" · ${download.speed}")
                            }
                            DownloadStatus.PAUSED -> buildString {
                                append("${download.progress}%")
                                if (sizeText.isNotEmpty()) append(" · $sizeText")
                            }
                            DownloadStatus.FAILED -> stringResource(UiR.string.error_friendly_msg)
                            DownloadStatus.QUEUED -> stringResource(UiR.string.status_waiting)
                            else -> ""
                        }
                        Text(
                            text = infoText,
                            style = if (download.status == DownloadStatus.DOWNLOADING) {
                                MorphicTheme.typography.monoMetric.copy(fontWeight = FontWeight.Normal)
                            } else {
                                MorphicTheme.typography.labelSmall
                            },
                            color = palette.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (download.status == DownloadStatus.DOWNLOADING && !download.eta.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = download.eta.orEmpty(),
                                style = MorphicTheme.typography.monoMetric,
                                color = palette.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (!isSelectionMode) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(modifier = Modifier.weight(1f)) {
                            if (download.status == DownloadStatus.COMPLETED) {
                                MorphicIconButton(
                                    icon = Icons.Default.Share,
                                    contentDescription = stringResource(UiR.string.share),
                                    onClick = onShareClick
                                )
                                MorphicIconButton(
                                    icon = Icons.Filled.GraphicEq,
                                    contentDescription = stringResource(UiR.string.listen_audio),
                                    onClick = onListenMiniPlayer
                                )
                            }
                            MorphicIconButton(
                                icon = Icons.Default.Info,
                                contentDescription = stringResource(UiR.string.media_details),
                                onClick = onDetailsClick
                            )
                            MorphicIconButton(
                                icon = Icons.Default.Edit,
                                contentDescription = stringResource(UiR.string.rename),
                                onClick = onRenameClick
                            )
                            MorphicIconButton(
                                icon = Icons.Default.Delete,
                                contentDescription = stringResource(UiR.string.delete),
                                onClick = onDeleteClick,
                                tint = palette.statusError
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            when (download.status) {
                                DownloadStatus.DOWNLOADING -> {
                                    MorphicCompactButton(text = stringResource(UiR.string.pause), onClick = onPauseClick)
                                    MorphicCompactButton(text = stringResource(UiR.string.cancel), onClick = onCancelClick, isSecondary = true)
                                }
                                DownloadStatus.PAUSED -> {
                                    MorphicCompactButton(text = stringResource(UiR.string.resume), onClick = onResumeClick)
                                    MorphicCompactButton(text = stringResource(UiR.string.cancel), onClick = onCancelClick, isSecondary = true)
                                }
                                DownloadStatus.COMPLETED -> {
                                    MorphicCompactButton(
                                        text = stringResource(UiR.string.watch),
                                        leadingIcon = Icons.Outlined.PlayCircleFilled,
                                        onClick = onPlayClick
                                    )
                                }
                                DownloadStatus.FAILED -> {
                                    MorphicCompactButton(text = stringResource(UiR.string.retry), onClick = onResumeClick)
                                    MorphicCompactButton(text = stringResource(UiR.string.view_details), onClick = onErrorDetailsClick, isSecondary = true)
                                }
                                DownloadStatus.CANCELLED -> {
                                    MorphicCompactButton(text = stringResource(UiR.string.retry), onClick = onResumeClick)
                                }
                                DownloadStatus.QUEUED -> {
                                    MorphicCompactButton(text = stringResource(UiR.string.cancel), onClick = onCancelClick, isSecondary = true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MorphicMediaDetailsContent(
    download: DownloadEntity,
    modifier: Modifier = Modifier
) {
    val palette = MorphicTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(UiR.string.media_details),
            style = MorphicTheme.typography.titleLarge,
            color = palette.onSurface
        )
        Text(
            text = download.title,
            style = MorphicTheme.typography.titleSmall,
            color = palette.primary
        )
        HorizontalDivider(color = palette.outline.copy(alpha = 0.6f))

        DetailRow(stringResource(UiR.string.detail_platform), download.platform)
        DetailRow(stringResource(UiR.string.detail_channel), download.channel)
        DetailRow(stringResource(UiR.string.detail_resolution), FormatUtils.formatQualityDisplay(download.resolution, download.downloadType))
        val formatInfo = listOfNotNull(
            FormatUtils.formatContainerDisplay(download.filePath, download.mimeType, download.downloadType),
            FormatUtils.formatCodecDisplay(download.codec),
            FormatUtils.formatFpsDisplay(download.fps)
        ).joinToString(" • ")
        DetailRow(stringResource(UiR.string.detail_format), formatInfo.takeIf { it.isNotBlank() })
        DetailRow(stringResource(UiR.string.detail_duration), download.duration)
        val sizeValue = maxOf(download.totalSize, download.downloadedSize)
        DetailRow(stringResource(UiR.string.detail_size), if (sizeValue > 0L) FormatUtils.formatSize(sizeValue) else null)
        DetailRow(stringResource(UiR.string.detail_location), download.filePath)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    val palette = MorphicTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MorphicTheme.typography.labelSmall,
            color = palette.onSurfaceMuted
        )
        Text(
            text = value,
            style = MorphicTheme.typography.bodyMedium,
            color = palette.onSurface
        )
    }
}

@Composable
fun MorphicSortOrderList(
    current: DownloadSortOrder,
    onSelect: (DownloadSortOrder) -> Unit
) {
    val palette = MorphicTheme.colors
    val options = listOf(
        DownloadSortOrder.DATE_DESC to stringResource(UiR.string.sort_date_desc),
        DownloadSortOrder.DATE_ASC to stringResource(UiR.string.sort_date_asc),
        DownloadSortOrder.NAME_ASC to stringResource(UiR.string.sort_name),
        DownloadSortOrder.SIZE_DESC to stringResource(UiR.string.sort_size),
        DownloadSortOrder.DURATION_DESC to stringResource(UiR.string.sort_duration),
        DownloadSortOrder.PLATFORM_ASC to stringResource(UiR.string.sort_platform),
        DownloadSortOrder.MEDIA_TYPE to stringResource(UiR.string.sort_media_type)
    )
    Column {
        options.forEach { (order, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MorphicTheme.shapes.smShape)
                    .clickable(role = Role.RadioButton) { onSelect(order) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = current == order, onClick = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MorphicTheme.typography.bodyLarge,
                    color = palette.onSurface
                )
            }
        }
    }
}
