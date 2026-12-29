package br.com.fpagency.fptube.ui.morphic.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.core.ui.theme.FPtubeTheme
import br.com.fpagency.fptube.data.DownloadEntity
import br.com.fpagency.fptube.data.DownloadStatus
import br.com.fpagency.fptube.morphic.navigation.MorphicBar
import br.com.fpagency.fptube.morphic.navigation.MorphicNavDestination
import br.com.fpagency.fptube.ui.morphic.downloads.MorphicDownloadCard
import br.com.fpagency.fptube.ui.morphic.player.MorphicMiniPlayer
import br.com.fpagency.fptube.ui.morphic.player.MorphicPlaybackSession

@Preview(name = "Morphic Bar (Dark)")
@Composable
fun MorphicBarDarkPreview() {
    FPtubeTheme(themeMode = "Escuro", configureSystemBars = false) {
        MorphicBar(
            destinations = listOf(
                MorphicNavDestination("search", "Buscar", Icons.Outlined.Search, Icons.Filled.Search),
                MorphicNavDestination("downloads", "Downloads", Icons.Outlined.Download, Icons.Filled.Download, badgeCount = 2),
                MorphicNavDestination("settings", "Config.", Icons.Outlined.Settings, Icons.Filled.Settings)
            ),
            selectedIndex = 1,
            onSelect = {},
            activeDownloadProgressProvider = { 0.62f },
            miniPlayerContent = {
                MorphicMiniPlayer(
                    session = MorphicPlaybackSession(
                        title = "Demo Audiovisual FPtube",
                        channel = "FP Agency",
                        platform = "Vimeo",
                        isPlaying = true
                    ),
                    progressProvider = { 0.45f },
                    seekSeconds = 10,
                    onExpand = {},
                    onTogglePlayPause = {},
                    onSeekForward = {},
                    onClose = {},
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        )
    }
}

@Preview(name = "Morphic Download Cards (Light)")
@Composable
fun MorphicDownloadCardsLightPreview() {
    FPtubeTheme(themeMode = "Claro", configureSystemBars = false) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MorphicDownloadCard(
                download = DownloadEntity(
                    id = 1,
                    url = "https://example.com/v1",
                    title = "Documentário Arquitetura Digital",
                    channel = "FP Agency",
                    platform = "VIMEO",
                    resolution = "1080p",
                    codec = "avc1.640028",
                    fps = 60,
                    progress = 64,
                    downloadedSize = 32L * 1024 * 1024,
                    totalSize = 50L * 1024 * 1024,
                    status = DownloadStatus.DOWNLOADING,
                    speed = "4.8 MB/s",
                    eta = "4s",
                    downloadType = "video"
                ),
                isSelectionMode = false,
                isSelectedProvider = { false },
                onPlayClick = {},
                onListenMiniPlayer = {},
                onDetailsClick = {},
                onDeleteClick = {},
                onRenameClick = {},
                onErrorDetailsClick = {},
                onShareClick = {},
                onCancelClick = {},
                onPauseClick = {},
                onResumeClick = {},
                onToggleSelection = {},
                onLongClick = {}
            )
            MorphicDownloadCard(
                download = DownloadEntity(
                    id = 2,
                    url = "https://example.com/v2",
                    title = "Trilha Sonora Acústica",
                    channel = "FP Audio",
                    platform = "SOUNDCLOUD",
                    resolution = "192k",
                    codec = "mp4a.40.2",
                    progress = 100,
                    downloadedSize = 8L * 1024 * 1024,
                    totalSize = 8L * 1024 * 1024,
                    status = DownloadStatus.COMPLETED,
                    duration = "04:12",
                    downloadType = "audio"
                ),
                isSelectionMode = false,
                isSelectedProvider = { false },
                onPlayClick = {},
                onListenMiniPlayer = {},
                onDetailsClick = {},
                onDeleteClick = {},
                onRenameClick = {},
                onErrorDetailsClick = {},
                onShareClick = {},
                onCancelClick = {},
                onPauseClick = {},
                onResumeClick = {},
                onToggleSelection = {},
                onLongClick = {}
            )
        }
    }
}
