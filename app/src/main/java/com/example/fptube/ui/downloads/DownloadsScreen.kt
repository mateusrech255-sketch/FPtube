package br.com.fpagency.fptube.ui.downloads

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.fpagency.fptube.core.ShareUtils
import br.com.fpagency.fptube.core.ui.R
import br.com.fpagency.fptube.data.DownloadEntity
import br.com.fpagency.fptube.data.DownloadStatus
import br.com.fpagency.fptube.morphic.components.MorphicBottomSheet
import br.com.fpagency.fptube.morphic.components.MorphicButton
import br.com.fpagency.fptube.morphic.components.MorphicButtonStyle
import br.com.fpagency.fptube.morphic.components.MorphicChip
import br.com.fpagency.fptube.morphic.components.MorphicDialog
import br.com.fpagency.fptube.morphic.components.MorphicEmptyState
import br.com.fpagency.fptube.morphic.components.MorphicIconButton
import br.com.fpagency.fptube.morphic.components.MorphicSearchBar
import br.com.fpagency.fptube.morphic.components.MorphicTextField
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import br.com.fpagency.fptube.ui.morphic.downloads.MorphicDownloadCard
import br.com.fpagency.fptube.ui.morphic.downloads.MorphicDownloadSummary
import br.com.fpagency.fptube.ui.morphic.downloads.MorphicMediaDetailsContent
import br.com.fpagency.fptube.ui.morphic.downloads.MorphicSortOrderList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    viewModel: DownloadsViewModel = hiltViewModel(),
    onPlayClick: (DownloadEntity) -> Unit,
    onListenMiniPlayer: (DownloadEntity) -> Unit = onPlayClick
) {
    val palette = MorphicTheme.colors
    val isExpanded = MorphicTheme.context.windowSizeClass.isExpandedLayout

    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val mediaTypeFilter by viewModel.mediaTypeFilter.collectAsStateWithLifecycle()
    val platformFilter by viewModel.platformFilter.collectAsStateWithLifecycle()
    val availablePlatforms by viewModel.availablePlatforms.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val availableStorageText by viewModel.availableStorageText.collectAsStateWithLifecycle()

    var downloadToDelete by remember { mutableStateOf<DownloadEntity?>(null) }
    var downloadToRename by remember { mutableStateOf<DownloadEntity?>(null) }
    var downloadForErrorDetails by remember { mutableStateOf<DownloadEntity?>(null) }
    var downloadForDetails by remember { mutableStateOf<DownloadEntity?>(null) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showSortDialog by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clipboardManager = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val useGrid = isExpanded && downloads.size >= 4

    Scaffold(
        containerColor = palette.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = palette.surfaceTitanium,
                        titleContentColor = palette.onSurface
                    ),
                    title = {
                        Text(
                            text = stringResource(R.string.selection_mode_count, selectedIds.size),
                            style = MorphicTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    navigationIcon = {
                        MorphicIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = stringResource(R.string.close),
                            onClick = { viewModel.toggleSelectionMode() },
                            tint = palette.onSurface
                        )
                    },
                    actions = {
                        if (selectedIds.size < downloads.size) {
                            MorphicIconButton(
                                icon = Icons.Default.SelectAll,
                                contentDescription = stringResource(R.string.select_all),
                                onClick = { viewModel.selectAll() },
                                tint = palette.onSurface
                            )
                        } else {
                            MorphicIconButton(
                                icon = Icons.Default.Deselect,
                                contentDescription = stringResource(R.string.deselect_all),
                                onClick = { viewModel.deselectAll() },
                                tint = palette.onSurface
                            )
                        }
                        MorphicIconButton(
                            icon = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete_selected),
                            enabled = selectedIds.isNotEmpty(),
                            onClick = { showDeleteConfirm = true },
                            tint = palette.statusError
                        )
                    }
                )
            } else if (isSearchActive) {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = palette.surfaceTitanium,
                        titleContentColor = palette.onSurface
                    ),
                    title = {
                        MorphicSearchBar(
                            query = searchQuery,
                            onQueryChange = { viewModel.setSearchQuery(it) },
                            placeholder = stringResource(R.string.search_downloads),
                            clearContentDescription = stringResource(R.string.clear),
                            onSearch = { focusManager.clearFocus() }
                        )
                    },
                    navigationIcon = {
                        MorphicIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            onClick = {
                                isSearchActive = false
                                viewModel.setSearchQuery("")
                            },
                            tint = palette.onSurface
                        )
                    }
                )
            } else {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = palette.canvas,
                        titleContentColor = palette.onSurface
                    ),
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.downloads),
                                style = MorphicTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.onSurface
                            )
                            if (summary.totalCount > 0) {
                                Text(
                                    text = stringResource(R.string.completed_downloads_count, summary.completedCount),
                                    style = MorphicTheme.typography.labelSmall,
                                    color = palette.onSurfaceMuted
                                )
                            }
                        }
                    },
                    actions = {
                        MorphicIconButton(
                            icon = Icons.Default.Sort,
                            contentDescription = stringResource(R.string.sort_by),
                            onClick = { showSortDialog = true },
                            tint = palette.onSurface
                        )
                        MorphicIconButton(
                            icon = Icons.Default.Search,
                            contentDescription = stringResource(R.string.search),
                            onClick = { isSearchActive = true },
                            tint = palette.onSurface
                        )
                        MorphicIconButton(
                            icon = Icons.Default.Checklist,
                            contentDescription = stringResource(R.string.selection_toggle),
                            onClick = { viewModel.toggleSelectionMode() },
                            tint = palette.onSurface
                        )
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(palette.canvas)
        ) {
            if (summary.totalCount > 0 && !isSearchActive && !isSelectionMode) {
                MorphicDownloadSummary(
                    summary = summary,
                    currentStatusFilter = statusFilter,
                    availableStorageText = availableStorageText,
                    onStatusSelect = { viewModel.setStatusFilter(it) }
                )
            }

            if (summary.totalCount > 0 && !isSelectionMode) {
                MorphicFilterChipsBar(
                    statusFilter = statusFilter,
                    mediaTypeFilter = mediaTypeFilter,
                    platformFilter = platformFilter,
                    availablePlatforms = availablePlatforms,
                    onStatusSelected = { viewModel.setStatusFilter(it) },
                    onMediaSelected = { viewModel.setMediaTypeFilter(it) },
                    onPlatformSelected = { viewModel.setPlatformFilter(it) }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (downloads.isEmpty()) {
                    MorphicEmptyState(
                        icon = Icons.Outlined.DownloadForOffline,
                        title = stringResource(R.string.no_downloads),
                        description = if (searchQuery.isNotEmpty() || statusFilter != StatusFilter.ALL || mediaTypeFilter != MediaTypeFilter.ALL || platformFilter != "ALL") {
                            stringResource(R.string.no_filter_results)
                        } else {
                            stringResource(R.string.no_downloads_desc)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (useGrid) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 310.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        gridItems(
                            items = downloads,
                            key = { it.id },
                            contentType = { if (it.status == DownloadStatus.COMPLETED) 1 else 0 }
                        ) { download ->
                            MorphicDownloadCard(
                                download = download,
                                isSelectionMode = isSelectionMode,
                                isSelectedProvider = { selectedIds.contains(download.id) },
                                onPlayClick = { onPlayClick(download) },
                                onListenMiniPlayer = { onListenMiniPlayer(download) },
                                onDetailsClick = { downloadForDetails = download },
                                onDeleteClick = { downloadToDelete = download },
                                onRenameClick = { downloadToRename = download },
                                onErrorDetailsClick = { downloadForErrorDetails = download },
                                onShareClick = { ShareUtils.shareFile(context, download.filePath, download.downloadType) },
                                onCancelClick = { viewModel.onAction(download, "CANCEL") },
                                onPauseClick = { viewModel.onAction(download, "PAUSE") },
                                onResumeClick = { viewModel.onAction(download, "RESUME") },
                                onToggleSelection = { viewModel.toggleSelection(download.id) },
                                onLongClick = {
                                    if (!isSelectionMode) {
                                        viewModel.toggleSelectionMode()
                                        viewModel.toggleSelection(download.id)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = downloads,
                            key = { it.id },
                            contentType = { if (it.status == DownloadStatus.COMPLETED) 1 else 0 }
                        ) { download ->
                            MorphicDownloadCard(
                                download = download,
                                isSelectionMode = isSelectionMode,
                                isSelectedProvider = { selectedIds.contains(download.id) },
                                onPlayClick = { onPlayClick(download) },
                                onListenMiniPlayer = { onListenMiniPlayer(download) },
                                onDetailsClick = { downloadForDetails = download },
                                onDeleteClick = { downloadToDelete = download },
                                onRenameClick = { downloadToRename = download },
                                onErrorDetailsClick = { downloadForErrorDetails = download },
                                onShareClick = { ShareUtils.shareFile(context, download.filePath, download.downloadType) },
                                onCancelClick = { viewModel.onAction(download, "CANCEL") },
                                onPauseClick = { viewModel.onAction(download, "PAUSE") },
                                onResumeClick = { viewModel.onAction(download, "RESUME") },
                                onToggleSelection = { viewModel.toggleSelection(download.id) },
                                onLongClick = {
                                    if (!isSelectionMode) {
                                        viewModel.toggleSelectionMode()
                                        viewModel.toggleSelection(download.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSortDialog) {
        MorphicDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text(stringResource(R.string.sort_by)) },
            text = {
                MorphicSortOrderList(
                    current = sortOrder,
                    onSelect = {
                        viewModel.setSortOrder(it)
                        showSortDialog = false
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    downloadForDetails?.let { selected ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        MorphicBottomSheet(
            onDismissRequest = { downloadForDetails = null },
            sheetState = sheetState
        ) {
            Box(modifier = Modifier.navigationBarsPadding()) {
                MorphicMediaDetailsContent(download = selected)
            }
        }
    }

    downloadToDelete?.let { item ->
        MorphicDialog(
            onDismissRequest = { downloadToDelete = null },
            title = { Text(stringResource(R.string.delete_video_title)) },
            text = { Text(stringResource(R.string.delete_video_confirmation, item.title)) },
            confirmButton = {
                MorphicButton(
                    text = stringResource(R.string.delete),
                    style = MorphicButtonStyle.DESTRUCTIVE,
                    fillMaxWidth = false,
                    onClick = {
                        viewModel.onAction(item, "DELETE")
                        downloadToDelete = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { downloadToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDeleteConfirm) {
        MorphicDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_selected)) },
            text = { Text(stringResource(R.string.confirm_delete_multiple, selectedIds.size)) },
            confirmButton = {
                MorphicButton(
                    text = stringResource(R.string.delete),
                    style = MorphicButtonStyle.DESTRUCTIVE,
                    fillMaxWidth = false,
                    onClick = {
                        viewModel.deleteSelected()
                        showDeleteConfirm = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    downloadToRename?.let { item ->
        var text by rememberSaveable(item.id) { mutableStateOf(item.title) }
        MorphicDialog(
            onDismissRequest = { downloadToRename = null },
            title = { Text(stringResource(R.string.rename_file_title)) },
            text = {
                MorphicTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = stringResource(R.string.new_name_label)
                )
            },
            confirmButton = {
                MorphicButton(
                    text = stringResource(R.string.ok),
                    fillMaxWidth = false,
                    onClick = {
                        viewModel.updateTitle(item, text)
                        downloadToRename = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { downloadToRename = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    downloadForErrorDetails?.let { item ->
        val errorMsg = item.lastError ?: stringResource(R.string.unknown)
        val stackTrace = item.stackTrace.orEmpty()
        val fullLog = if (stackTrace.isNotBlank()) "$errorMsg\n\n$stackTrace" else errorMsg
        val copiedToastText = stringResource(R.string.copied_to_clipboard)

        MorphicDialog(
            onDismissRequest = { downloadForErrorDetails = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = palette.statusError,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.error_details))
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                        .background(palette.surfaceCarbon, MorphicTheme.shapes.smShape)
                        .padding(12.dp)
                ) {
                    Text(
                        text = errorMsg,
                        style = MorphicTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.statusError
                    )
                    if (stackTrace.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stackTrace,
                            style = MorphicTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = palette.onSurfaceMuted
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(fullLog))
                        Toast.makeText(context, copiedToastText, Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.copy_log))
                }
            },
            dismissButton = {
                TextButton(onClick = { downloadForErrorDetails = null }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}

@Composable
private fun MorphicFilterChipsBar(
    statusFilter: StatusFilter,
    mediaTypeFilter: MediaTypeFilter,
    platformFilter: String,
    availablePlatforms: List<String>,
    onStatusSelected: (StatusFilter) -> Unit,
    onMediaSelected: (MediaTypeFilter) -> Unit,
    onPlatformSelected: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "filter_all", contentType = "chip") {
            MorphicChip(
                label = stringResource(R.string.filter_all),
                selected = statusFilter == StatusFilter.ALL && mediaTypeFilter == MediaTypeFilter.ALL && platformFilter == "ALL",
                onClick = {
                    onStatusSelected(StatusFilter.ALL)
                    onMediaSelected(MediaTypeFilter.ALL)
                    onPlatformSelected("ALL")
                }
            )
        }
        item(key = "status_active", contentType = "chip") {
            MorphicChip(
                label = stringResource(R.string.status_active),
                selected = statusFilter == StatusFilter.ACTIVE,
                onClick = { onStatusSelected(if (statusFilter == StatusFilter.ACTIVE) StatusFilter.ALL else StatusFilter.ACTIVE) }
            )
        }
        item(key = "status_completed", contentType = "chip") {
            MorphicChip(
                label = stringResource(R.string.status_completed_filter),
                selected = statusFilter == StatusFilter.COMPLETED,
                onClick = { onStatusSelected(if (statusFilter == StatusFilter.COMPLETED) StatusFilter.ALL else StatusFilter.COMPLETED) }
            )
        }
        item(key = "status_paused", contentType = "chip") {
            MorphicChip(
                label = stringResource(R.string.status_paused_filter),
                selected = statusFilter == StatusFilter.PAUSED,
                onClick = { onStatusSelected(if (statusFilter == StatusFilter.PAUSED) StatusFilter.ALL else StatusFilter.PAUSED) }
            )
        }
        item(key = "status_failed", contentType = "chip") {
            MorphicChip(
                label = stringResource(R.string.status_failed_filter),
                selected = statusFilter == StatusFilter.FAILED,
                onClick = { onStatusSelected(if (statusFilter == StatusFilter.FAILED) StatusFilter.ALL else StatusFilter.FAILED) }
            )
        }
        item(key = "media_video", contentType = "chip") {
            MorphicChip(
                label = stringResource(R.string.filter_video),
                selected = mediaTypeFilter == MediaTypeFilter.VIDEO,
                leadingIcon = Icons.Default.Movie,
                onClick = { onMediaSelected(if (mediaTypeFilter == MediaTypeFilter.VIDEO) MediaTypeFilter.ALL else MediaTypeFilter.VIDEO) }
            )
        }
        item(key = "media_audio", contentType = "chip") {
            MorphicChip(
                label = stringResource(R.string.filter_music),
                selected = mediaTypeFilter == MediaTypeFilter.AUDIO,
                leadingIcon = Icons.Default.MusicNote,
                onClick = { onMediaSelected(if (mediaTypeFilter == MediaTypeFilter.AUDIO) MediaTypeFilter.ALL else MediaTypeFilter.AUDIO) }
            )
        }
        items(
            items = availablePlatforms,
            key = { "platform_$it" },
            contentType = { "chip" }
        ) { platform ->
            MorphicChip(
                label = platform,
                selected = platformFilter.equals(platform, ignoreCase = true),
                onClick = {
                    onPlatformSelected(if (platformFilter.equals(platform, ignoreCase = true)) "ALL" else platform)
                }
            )
        }
    }
}
