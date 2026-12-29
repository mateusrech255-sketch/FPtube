package br.com.fpagency.fptube.ui.player

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import br.com.fpagency.fptube.core.AppLogger
import br.com.fpagency.fptube.core.ui.R as UiR
import br.com.fpagency.fptube.core.ui.theme.FPtubeTheme
import br.com.fpagency.fptube.data.SettingsManager
import br.com.fpagency.fptube.morphic.theme.MorphicTheme
import br.com.fpagency.fptube.ui.morphic.player.MorphicAmbientEngine
import br.com.fpagency.fptube.ui.morphic.player.MorphicPlaybackManager
import br.com.fpagency.fptube.ui.morphic.player.MorphicPlayerOverlay
import br.com.fpagency.fptube.update.AppUpdateGateState
import br.com.fpagency.fptube.update.AppUpdateManager
import coil.imageLoader
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@AndroidEntryPoint
class VideoPlayerActivity : ComponentActivity() {

    @Inject
    lateinit var playbackManager: MorphicPlaybackManager

    @Inject
    lateinit var settingsManager: SettingsManager

    @Inject
    lateinit var appUpdateManager: AppUpdateManager

    private var isInPipState by mutableStateOf(false)
    private var autoMiniPlayerCached = true
    private var isMinimizingToMiniPlayer = false

    companion object {
        const val EXTRA_USE_ACTIVE_SESSION = "USE_ACTIVE_SESSION"
    }

    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())

        val useActive = intent.getBooleanExtra(EXTRA_USE_ACTIVE_SESSION, false)
        if (!useActive || !playbackManager.sessionState.value.hasActiveMedia) {
            val incomingUri = intent.data ?: intent.getStringExtra("VIDEO_PATH")?.let { path ->
                MorphicPlaybackManager.toMediaUri(path)
            }
            if (incomingUri == null) {
                finish()
                return
            }
            playbackManager.playUri(uri = incomingUri)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                minimizeOrExit()
            }
        })

        setContent {
            val themeMode by settingsManager.themeMode.collectAsStateWithLifecycle(initialValue = "Sistema")
            val highContrast by settingsManager.highContrastEnabled.collectAsStateWithLifecycle(initialValue = false)
            val seekInterval by settingsManager.seekIntervalSeconds.collectAsStateWithLifecycle(initialValue = 10)
            val ambientEnabled by settingsManager.ambientLightingEnabled.collectAsStateWithLifecycle(initialValue = true)
            val autoMiniPlayer by settingsManager.autoMiniPlayerEnabled.collectAsStateWithLifecycle(initialValue = true)
            val hapticsEnabled by settingsManager.hapticFeedbackEnabled.collectAsStateWithLifecycle(initialValue = true)
            val updateGateState by appUpdateManager.gateState.collectAsStateWithLifecycle()

            LaunchedEffect(updateGateState) {
                if (updateGateState is AppUpdateGateState.UpdateRequired) {
                    playbackManager.stopAndClose()
                    finish()
                }
            }

            LaunchedEffect(autoMiniPlayer) {
                autoMiniPlayerCached = autoMiniPlayer
            }

            FPtubeTheme(
                themeMode = themeMode,
                highContrast = highContrast,
                hapticsEnabled = hapticsEnabled,
                configureSystemBars = false
            ) {
                val context = LocalContext.current
                val session by playbackManager.sessionState.collectAsStateWithLifecycle()
                val timeline by playbackManager.timelineState.collectAsStateWithLifecycle()
                val palette = MorphicTheme.colors
                var isZoomedAspect by remember { mutableStateOf(false) }
                var controlsVisible by remember { mutableStateOf(true) }
                var interactionNonce by remember { mutableStateOf(0) }
                var ambientColor by remember(session.thumbnail, palette.primary) {
                    mutableStateOf(palette.primary)
                }

                LaunchedEffect(session.thumbnail, ambientEnabled) {
                    if (ambientEnabled && !session.thumbnail.isNullOrBlank()) {
                        ambientColor = MorphicAmbientEngine.extractAmbientColor(
                            context = context,
                            imageLoader = context.imageLoader,
                            thumbnailModel = session.thumbnail,
                            fallbackColor = palette.primary
                        )
                    } else {
                        ambientColor = palette.primary
                    }
                }

                LaunchedEffect(controlsVisible, session.isPlaying, interactionNonce) {
                    if (controlsVisible && session.isPlaying && !session.isAudioOnly) {
                        delay(3500L)
                        controlsVisible = false
                    }
                }

                val exoPlayer = playbackManager.getPlayer()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    if (!session.isAudioOnly && exoPlayer != null) {
                        var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

                        DisposableEffect(exoPlayer) {
                            onDispose {
                                playerViewRef?.player = null
                            }
                        }

                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    playerViewRef = this
                                    useController = false
                                    keepScreenOn = true
                                    resizeMode = if (isZoomedAspect) {
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    } else {
                                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                    player = exoPlayer
                                }
                            },
                            update = { view ->
                                if (view.player !== exoPlayer) {
                                    view.player = exoPlayer
                                }
                                view.resizeMode = if (isZoomedAspect) {
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                } else {
                                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (!isInPipState) {
                        MorphicPlayerOverlay(
                            session = session,
                            timeline = timeline,
                            ambientColor = ambientColor,
                            seekIntervalSeconds = seekInterval,
                            isZoomedAspect = isZoomedAspect,
                            controlsVisible = controlsVisible,
                            onToggleControls = {
                                controlsVisible = !controlsVisible
                                interactionNonce++
                            },
                            onBack = { minimizeOrExit() },
                            onTogglePlayPause = {
                                playbackManager.togglePlayPause()
                                interactionNonce++
                            },
                            onSeekTo = {
                                playbackManager.seekTo(it)
                                interactionNonce++
                            },
                            onSeekBy = {
                                playbackManager.seekBy(it)
                                interactionNonce++
                            },
                            onSelectSpeed = {
                                playbackManager.setSpeed(it)
                                interactionNonce++
                            },
                            onToggleAspect = {
                                isZoomedAspect = !isZoomedAspect
                                interactionNonce++
                            },
                            onToggleRotate = {
                                val next = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                                requestedOrientation = next
                                interactionNonce++
                            },
                            onEnterPip = { enterPipIfSupported() },
                            onOpenExternal = { openInExternalPlayer() },
                            onSelectTrack = { track ->
                                if (track == null) playbackManager.disableSubtitles()
                                else playbackManager.selectTrack(track)
                                interactionNonce++
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            appUpdateManager.checkForUpdate(force = false)
        }
    }

    private fun minimizeOrExit() {
        val keepPlaying = autoMiniPlayerCached || playbackManager.sessionState.value.isAudioOnly
        if (keepPlaying) {
            isMinimizingToMiniPlayer = true
        } else {
            playbackManager.pause()
        }
        finish()
    }

    private fun enterPipIfSupported() {
        val session = playbackManager.sessionState.value
        val w = session.videoWidth.coerceAtLeast(16)
        val h = session.videoHeight.coerceAtLeast(9)
        val aspect = Rational(w, h).let { r ->
            val ratio = r.toFloat()
            when {
                ratio < 0.42f -> Rational(10, 23)
                ratio > 2.38f -> Rational(23, 10)
                else -> r
            }
        }
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(aspect)
                .build()
            enterPictureInPictureMode(params)
        }.onFailure { err ->
            AppLogger.w("PiP indisponível: ${err.message}", "VideoPlayerActivity")
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipState = isInPictureInPictureMode
    }

    private fun openInExternalPlayer() {
        val rawUri = playbackManager.sessionState.value.uri ?: return
        try {
            // Convert file:// URIs through FileProvider to prevent FileUriExposedException on Android 11+
            val shareableUri: Uri = if (rawUri.scheme == "file" && !rawUri.path.isNullOrBlank()) {
                FileProvider.getUriForFile(this, "$packageName.fileprovider", File(rawUri.path!!))
            } else {
                rawUri
            }
            val mime = if (playbackManager.sessionState.value.isAudioOnly) "audio/*" else "video/*"
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(shareableUri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(viewIntent, getString(UiR.string.player_open_with)))
        } catch (e: Exception) {
            AppLogger.e("Erro ao abrir player externo", "VideoPlayerActivity", e)
            Toast.makeText(this, getString(UiR.string.player_no_external_app), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isInPictureInPictureMode && !isMinimizingToMiniPlayer && !isChangingConfigurations) {
            val isAudio = playbackManager.sessionState.value.isAudioOnly
            if (!isAudio && !autoMiniPlayerCached) {
                playbackManager.pause()
            }
        }
    }
}
