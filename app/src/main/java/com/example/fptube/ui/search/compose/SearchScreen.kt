package br.com.fpagency.fptube.ui.search.compose

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.fpagency.fptube.core.rememberNotificationPermissionGate
import br.com.fpagency.fptube.core.ui.R
import br.com.fpagency.fptube.engine.PlatformDetector
import br.com.fpagency.fptube.engine.VideoFormat
import br.com.fpagency.fptube.morphic.components.MorphicBottomSheet
import br.com.fpagency.fptube.morphic.components.MorphicButton
import br.com.fpagency.fptube.morphic.components.MorphicEmptyState
import br.com.fpagency.fptube.morphic.components.MorphicErrorState
import br.com.fpagency.fptube.morphic.components.MorphicSegmentOption
import br.com.fpagency.fptube.morphic.components.MorphicSegmentedSelector
import br.com.fpagency.fptube.morphic.components.MorphicSkeleton
import br.com.fpagency.fptube.morphic.components.MorphicSurface
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import br.com.fpagency.fptube.ui.morphic.links.MorphicFormatOptionCard
import br.com.fpagency.fptube.ui.morphic.links.MorphicLinkInput
import br.com.fpagency.fptube.ui.morphic.links.MorphicLinkPreviewCard
import br.com.fpagency.fptube.ui.morphic.links.MorphicPlatformIndicator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    sharedUrl: String? = null,
    onUrlConsumed: () -> Unit = {}
) {
    val palette = MorphicTheme.colors
    val motion = MorphicTheme.motion
    val isExpanded = MorphicTheme.context.windowSizeClass.isExpandedLayout

    var urlText by rememberSaveable { mutableStateOf("") }
    var showSheet by rememberSaveable { mutableStateOf(false) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val qualityMode by viewModel.qualityMode.collectAsStateWithLifecycle(initialValue = "Perguntar sempre")
    val defaultDownloadType by viewModel.defaultDownloadType.collectAsStateWithLifecycle(initialValue = "Vídeo")

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val downloadAddedMsg = stringResource(R.string.download_added)
    val requestNotificationThen = rememberNotificationPermissionGate(viewModel.settingsManager)

    val detectedPlatform = remember(urlText) {
        PlatformDetector.detect(urlText)
    }

    LaunchedEffect(sharedUrl) {
        if (sharedUrl != null && sharedUrl != urlText) {
            urlText = sharedUrl
            viewModel.startSearch(sharedUrl)
            onUrlConsumed()
        }
    }

    LaunchedEffect(uiState, qualityMode) {
        val state = uiState
        if (state is SearchUiState.FastMetadataReady || state is SearchUiState.DeepScanReady) {
            focusManager.clearFocus()
            if (qualityMode == "Perguntar sempre") {
                if (!isExpanded) {
                    showSheet = true
                }
            } else {
                showSheet = false
                val type = if (defaultDownloadType.equals("Áudio", ignoreCase = true)) "audio" else "video"
                val url: String
                val title: String
                val thumb: String
                val channel: String
                when (state) {
                    is SearchUiState.FastMetadataReady -> {
                        url = state.fastInfo.url
                        title = state.fastInfo.title
                        thumb = state.fastInfo.thumbnail
                        channel = state.fastInfo.author
                    }
                    is SearchUiState.DeepScanReady -> {
                        url = state.fastInfo.url
                        title = state.fullInfo.title ?: state.fastInfo.title
                        thumb = state.fullInfo.thumbnail ?: state.fastInfo.thumbnail
                        channel = state.fullInfo.uploader ?: state.fastInfo.author
                    }
                    else -> return@LaunchedEffect
                }
                val format = if (state is SearchUiState.DeepScanReady && qualityMode == "Sempre máxima") {
                    filterFormats(state.consolidatedFormats, type).firstOrNull()
                } else null

                requestNotificationThen {
                    viewModel.download(
                        url = url,
                        title = title,
                        thumb = thumb,
                        channel = channel,
                        format = format,
                        type = type,
                        playerClient = (state as? SearchUiState.DeepScanReady)?.winningClient
                    )
                    urlText = ""
                    Toast.makeText(context, downloadAddedMsg, Toast.LENGTH_SHORT).show()
                }
            }
        } else if (uiState is SearchUiState.Error || uiState is SearchUiState.Idle) {
            showSheet = false
        }
    }

    val handleDownloadAction: (VideoFormat?, String) -> Unit = { format, type ->
        val state = uiState
        showSheet = false
        urlText = ""
        if (state is SearchUiState.FastMetadataReady) {
            requestNotificationThen {
                viewModel.download(
                    url = state.fastInfo.url,
                    title = state.fastInfo.title,
                    thumb = state.fastInfo.thumbnail,
                    channel = state.fastInfo.author,
                    format = format,
                    type = type
                )
                Toast.makeText(context, downloadAddedMsg, Toast.LENGTH_SHORT).show()
            }
        } else if (state is SearchUiState.DeepScanReady) {
            requestNotificationThen {
                viewModel.download(
                    url = state.fastInfo.url,
                    title = state.fullInfo.title ?: state.fastInfo.title,
                    thumb = state.fullInfo.thumbnail ?: state.fastInfo.thumbnail,
                    channel = state.fullInfo.uploader ?: state.fastInfo.author,
                    format = format,
                    type = type,
                    playerClient = state.winningClient
                )
                Toast.makeText(context, downloadAddedMsg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val inputPanel: @Composable (Modifier) -> Unit = { panelMod ->
        Column(
            modifier = panelMod,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_title),
                style = MorphicTheme.typography.displayLarge,
                color = palette.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MorphicTheme.typography.bodyLarge,
                color = palette.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            MorphicSurface(
                modifier = Modifier.fillMaxWidth(),
                material = MorphicMaterialType.SATIN,
                shape = MorphicTheme.shapes.lgShape
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MorphicLinkInput(
                        value = urlText,
                        onValueChange = {
                            urlText = it
                            viewModel.onUrlChanged(it)
                        },
                        onPasteClick = {
                            clipboardManager.getText()?.text?.let { pasted ->
                                urlText = pasted
                                viewModel.onUrlChanged(pasted)
                            }
                        },
                        onClearClick = {
                            urlText = ""
                            viewModel.onUrlChanged("")
                        },
                        isError = uiState is SearchUiState.Error
                    )

                    MorphicPlatformIndicator(
                        rawUrl = urlText,
                        platform = detectedPlatform
                    )

                    MorphicButton(
                        text = stringResource(R.string.download_button),
                        leadingIcon = Icons.Default.Download,
                        onClick = {
                            if (uiState is SearchUiState.FastMetadataReady || uiState is SearchUiState.DeepScanReady) {
                                if (!isExpanded) showSheet = true
                            } else {
                                viewModel.startSearch(urlText)
                            }
                        },
                        enabled = urlText.isNotBlank() && uiState !is SearchUiState.Loading
                    )
                }
            }
        }
    }

    val statusPanel: @Composable (Modifier) -> Unit = { panelMod ->
        Box(
            modifier = panelMod,
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = uiState,
                transitionSpec = { fadeIn(motion.commonSpec()) togetherWith fadeOut(motion.microSpec()) },
                label = "search_status"
            ) { state ->
                when (state) {
                    is SearchUiState.Loading -> {
                        MorphicSurface(
                            modifier = Modifier.fillMaxWidth(),
                            material = MorphicMaterialType.CORE,
                            shape = MorphicTheme.shapes.lgShape
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    color = palette.primary,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = state.message,
                                    style = MorphicTheme.typography.bodyMedium,
                                    color = palette.onSurfaceMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                MorphicSkeleton(height = 64.dp)
                            }
                        }
                    }
                    is SearchUiState.Error -> {
                        MorphicErrorState(
                            icon = Icons.Default.ErrorOutline,
                            title = stringResource(R.string.ops),
                            description = state.message
                        )
                    }
                    is SearchUiState.FastMetadataReady, is SearchUiState.DeepScanReady -> {
                        if (isExpanded) {
                            MorphicSurface(
                                modifier = Modifier.fillMaxWidth(),
                                material = MorphicMaterialType.CORE,
                                shape = MorphicTheme.shapes.lgShape
                            ) {
                                DownloadBottomSheetContent(
                                    uiState = state,
                                    onDownloadClick = handleDownloadAction,
                                    applyBottomInset = false
                                )
                            }
                        } else {
                            val fast = when (state) {
                                is SearchUiState.FastMetadataReady -> state.fastInfo
                                is SearchUiState.DeepScanReady -> state.fastInfo
                                else -> return@AnimatedContent
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MorphicLinkPreviewCard(
                                    info = fast,
                                    platformName = PlatformDetector.detect(fast.url).displayName
                                )
                                MorphicButton(
                                    text = stringResource(R.string.download_now),
                                    leadingIcon = Icons.Default.Download,
                                    onClick = { showSheet = true }
                                )
                            }
                        }
                    }
                    else -> {
                        MorphicEmptyState(
                            icon = Icons.Outlined.FileDownload,
                            title = stringResource(R.string.ready_to_download),
                            description = stringResource(R.string.morphic_link_hint_supported)
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .imePadding()
    ) {
        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                inputPanel(
                    Modifier
                        .weight(0.95f)
                        .verticalScroll(rememberScrollState())
                )
                statusPanel(
                    Modifier
                        .weight(1.05f)
                        .verticalScroll(rememberScrollState())
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                inputPanel(Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(28.dp))
                statusPanel(Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showSheet && !isExpanded) {
        MorphicBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState
        ) {
            DownloadBottomSheetContent(
                uiState = uiState,
                onDownloadClick = handleDownloadAction,
                applyBottomInset = true
            )
        }
    }
}

@Composable
fun DownloadBottomSheetContent(
    uiState: SearchUiState,
    onDownloadClick: (VideoFormat?, String) -> Unit,
    applyBottomInset: Boolean = true
) {
    val palette = MorphicTheme.colors
    var selectedType by rememberSaveable { mutableStateOf("video") }
    var selectedFormatId by rememberSaveable { mutableStateOf<String?>(null) }

    val fastInfo = when (uiState) {
        is SearchUiState.FastMetadataReady -> uiState.fastInfo
        is SearchUiState.DeepScanReady -> uiState.fastInfo
        else -> null
    }
    val fullInfo = if (uiState is SearchUiState.DeepScanReady) uiState.fullInfo else null
    val consolidatedFormats = if (uiState is SearchUiState.DeepScanReady) uiState.consolidatedFormats else null
    val filteredFormats = remember(consolidatedFormats, selectedType) {
        consolidatedFormats?.let { filterFormats(it, selectedType) }
    }

    val selectedFormat = remember(filteredFormats, selectedFormatId) {
        filteredFormats?.firstOrNull { it.formatId == selectedFormatId }
            ?: filteredFormats?.firstOrNull()
    }

    val videoLabel = stringResource(R.string.video_format)
    val audioLabel = stringResource(R.string.audio_format)
    val segmentOptions = remember(videoLabel, audioLabel) {
        listOf(
            MorphicSegmentOption("video", videoLabel, Icons.Default.Movie),
            MorphicSegmentOption("audio", audioLabel, Icons.Default.MusicNote)
        )
    }

    val rootMod = if (applyBottomInset) {
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    } else {
        Modifier.fillMaxWidth()
    }

    Column(modifier = rootMod) {
        Column(
            modifier = Modifier
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp)
        ) {
            fastInfo?.let { info ->
                MorphicLinkPreviewCard(
                    info = info,
                    platformName = PlatformDetector.detect(info.url).displayName
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            MorphicSegmentedSelector(
                options = segmentOptions,
                selectedId = selectedType,
                onSelected = {
                    selectedType = it
                    selectedFormatId = null
                }
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = if (selectedType == "audio") {
                    stringResource(R.string.audio_qualities_available)
                } else {
                    stringResource(R.string.available_resolutions)
                },
                style = MorphicTheme.typography.labelLarge,
                color = palette.onSurfaceMuted
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredFormats != null) {
                if (filteredFormats.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_formats_found),
                        style = MorphicTheme.typography.bodyMedium,
                        color = palette.onSurfaceMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    filteredFormats.forEach { format ->
                        val (friendlyName, friendlyDesc) = getFriendlyInfo(format)
                        MorphicFormatOptionCard(
                            format = format,
                            friendlyName = friendlyName,
                            friendlyDesc = friendlyDesc,
                            isSelected = selectedFormat?.formatId == format.formatId,
                            onClick = { selectedFormatId = format.formatId }
                        )
                    }
                }
            } else if (uiState is SearchUiState.FastMetadataReady && uiState.isScanningFormats) {
                MorphicSurface(
                    modifier = Modifier.fillMaxWidth(),
                    material = MorphicMaterialType.CORE,
                    shape = MorphicTheme.shapes.mdShape
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.primary
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.scanning_resolutions_title),
                                style = MorphicTheme.typography.titleSmall,
                                color = palette.onSurface
                            )
                            Text(
                                text = stringResource(R.string.scanning_resolutions_desc),
                                style = MorphicTheme.typography.bodyMedium,
                                color = palette.onSurfaceMuted
                            )
                        }
                    }
                }
            } else if (uiState is SearchUiState.FastMetadataReady) {
                MorphicSurface(
                    modifier = Modifier.fillMaxWidth(),
                    material = MorphicMaterialType.CORE,
                    shape = MorphicTheme.shapes.mdShape
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = palette.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.single_quality),
                                style = MorphicTheme.typography.titleSmall,
                                color = palette.onSurface
                            )
                            Text(
                                text = stringResource(R.string.single_quality_desc),
                                style = MorphicTheme.typography.bodyMedium,
                                color = palette.onSurfaceMuted
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            MorphicButton(
                text = stringResource(R.string.download_now),
                leadingIcon = Icons.Default.Download,
                onClick = { onDownloadClick(selectedFormat, selectedType) },
                enabled = (selectedFormat != null) || (fullInfo == null && uiState is SearchUiState.FastMetadataReady)
            )
        }
    }
}

private val HEIGHT_NOTE_REGEX = Regex("""(\d{3,4})p""")
private val DIMENSIONS_REGEX = Regex("""\d+x(\d{3,4})""")

private fun parseHeightFromFormat(format: VideoFormat): Int {
    if (format.width > 0 && format.height > 0) {
        return minOf(format.width, format.height)
    }
    if (format.height > 0) return format.height
    format.formatNote?.let { note ->
        val match = HEIGHT_NOTE_REGEX.find(note)
        if (match != null) return match.groupValues[1].toIntOrNull() ?: 0
    }
    format.format?.let { fmt ->
        val matchNote = HEIGHT_NOTE_REGEX.find(fmt)
        if (matchNote != null) return matchNote.groupValues[1].toIntOrNull() ?: 0
        val matchRes = DIMENSIONS_REGEX.find(fmt)
        if (matchRes != null) return matchRes.groupValues[1].toIntOrNull() ?: 0
    }
    return 0
}

private fun filterFormats(allFormats: List<VideoFormat>, type: String): List<VideoFormat> {
    return when (type) {
        "video" -> allFormats.filter {
            parseHeightFromFormat(it) > 0 ||
                (it.vcodec != null && it.vcodec != "none") ||
                allFormats.size == 1
        }
        "audio" -> allFormats.filter {
            (it.vcodec == "none") ||
                (parseHeightFromFormat(it) <= 0 && it.acodec != null && it.acodec != "none")
        }
        else -> allFormats
    }.sortedWith(
        compareByDescending<VideoFormat> { parseHeightFromFormat(it) }
            .thenByDescending { it.fps }
            .thenByDescending { it.tbr }
    )
}

@Composable
private fun getFriendlyInfo(format: VideoFormat): Pair<String, String> {
    val height = parseHeightFromFormat(format)
    val isVideo = height > 0 || (format.vcodec != null && format.vcodec != "none")

    return if (!isVideo) {
        val abr = format.abr ?: 0
        val bitrate = if (abr > 0) "${abr}K" else ""
        stringResource(R.string.audio_mp3_m4a, bitrate) to stringResource(R.string.compatible_most_devices)
    } else {
        when {
            height >= 2160 -> stringResource(R.string.quality_ultra_hd) to stringResource(R.string.quality_max_desc, height)
            height >= 1440 -> stringResource(R.string.quality_quad_hd) to stringResource(R.string.quality_superior_desc, height)
            height >= 1080 -> stringResource(R.string.quality_full_hd) to stringResource(R.string.quality_cinema_desc)
            height >= 720 -> stringResource(R.string.quality_high) to stringResource(R.string.quality_high_desc)
            height >= 480 -> stringResource(R.string.quality_medium) to stringResource(R.string.quality_medium_desc)
            height > 0 -> stringResource(R.string.quality_low, height) to stringResource(R.string.quality_low_desc)
            else -> stringResource(R.string.quality_default) to stringResource(R.string.quality_default_desc)
        }
    }
}
