package br.com.fpagency.fptube.ui.share

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.fpagency.fptube.MainActivity
import br.com.fpagency.fptube.core.rememberNotificationPermissionGate
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.morphic.components.MorphicBottomSheet
import br.com.fpagency.fptube.morphic.components.MorphicButton
import br.com.fpagency.fptube.morphic.components.MorphicDialog
import br.com.fpagency.fptube.morphic.components.MorphicSurface
import br.com.fpagency.fptube.morphic.materials.MorphicMaterialType
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import br.com.fpagency.fptube.ui.search.compose.DownloadBottomSheetContent
import br.com.fpagency.fptube.ui.search.compose.SearchUiState
import br.com.fpagency.fptube.ui.search.compose.SearchViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareScreen(
    sharedUrl: String?,
    onDismiss: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val palette = MorphicTheme.colors
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val qualityMode by viewModel.qualityMode.collectAsStateWithLifecycle(initialValue = "Perguntar sempre")
    val defaultDownloadType by viewModel.defaultDownloadType.collectAsStateWithLifecycle(initialValue = "Vídeo")

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSheet by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    val requestNotificationThen = rememberNotificationPermissionGate(viewModel.settingsManager)

    LaunchedEffect(sharedUrl) {
        if (sharedUrl != null) {
            viewModel.startSearch(sharedUrl)
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(uiState, qualityMode) {
        val state = uiState
        if (state is SearchUiState.FastMetadataReady || state is SearchUiState.DeepScanReady) {
            if (qualityMode == "Perguntar sempre") {
                showSheet = true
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

                requestNotificationThen {
                    viewModel.download(
                        url = url,
                        title = title,
                        thumb = thumb,
                        channel = channel,
                        format = null,
                        type = type,
                        playerClient = (state as? SearchUiState.DeepScanReady)?.winningClient
                    )
                    showSuccessDialog = true
                }
            }
        } else if (uiState is SearchUiState.Error) {
            showSheet = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
    ) {
        val loadingState = uiState as? SearchUiState.Loading
        if (loadingState != null) {
            MorphicSurface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                material = MorphicMaterialType.SATIN,
                shape = MorphicTheme.shapes.lgShape
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = palette.primary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = loadingState.message,
                        style = MorphicTheme.typography.bodyMedium,
                        color = palette.onSurface
                    )
                }
            }
        }
    }

    if (showSheet) {
        MorphicBottomSheet(
            onDismissRequest = {
                showSheet = false
                onDismiss()
            },
            sheetState = sheetState
        ) {
            val errorState = uiState as? SearchUiState.Error
            if (errorState != null) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .navigationBarsPadding()
                ) {
                    Text(
                        text = stringResource(UiR.string.share_error_title),
                        style = MorphicTheme.typography.titleLarge,
                        color = palette.statusError
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorState.message,
                        style = MorphicTheme.typography.bodyMedium,
                        color = palette.onSurfaceMuted
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    MorphicButton(
                        text = stringResource(UiR.string.close),
                        onClick = onDismiss
                    )
                }
            } else {
                DownloadBottomSheetContent(
                    uiState = uiState,
                    onDownloadClick = { format, type ->
                        val state = uiState
                        showSheet = false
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
                                showSuccessDialog = true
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
                                showSuccessDialog = true
                            }
                        }
                    }
                )
            }
        }
    }

    if (showSuccessDialog) {
        MorphicDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(UiR.string.share_started_title)) },
            text = { Text(stringResource(UiR.string.share_started_desc)) },
            confirmButton = {
                MorphicButton(
                    text = stringResource(UiR.string.view_downloads),
                    fillMaxWidth = false,
                    onClick = {
                        val intent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra("INITIAL_ROUTE", "downloads")
                        }
                        context.startActivity(intent)
                        onDismiss()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(UiR.string.notif_permission_not_now))
                }
            }
        )
    }
}
