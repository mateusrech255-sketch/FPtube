package br.com.fpagency.fptube.ui.morphic.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import br.com.fpagency.fptube.core.AppLogger
import br.com.fpagency.fptube.data.DownloadEntity
import br.com.fpagency.fptube.data.SettingsManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class MorphicTrackOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val trackType: Int,
    val groupIndex: Int,
    val trackIndex: Int
)

@Immutable
data class MorphicPlaybackSession(
    val mediaKey: String? = null,
    val uri: Uri? = null,
    val title: String = "",
    val channel: String? = null,
    val platform: String? = null,
    val thumbnail: String? = null,
    val isAudioOnly: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val errorMessage: String? = null,
    val usingSoftwareFallback: Boolean = false,
    val audioTracks: List<MorphicTrackOption> = emptyList(),
    val subtitleTracks: List<MorphicTrackOption> = emptyList()
) {
    val hasActiveMedia: Boolean get() = uri != null
}

@Immutable
data class MorphicPlaybackTimeline(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val bufferedFraction: Float
        get() = if (durationMs > 0L) (bufferedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Single shared Media3 ExoPlayer + MediaSession controller powering both
 * the full-screen Morphic Player / Cinema experience and the Morphic MiniPlayer.
 *
 * Guarantees:
 * - Zero player recreation on theme changes, rotation, or navigation between tabs.
 * - Automatic hardware-first codec selection with software fallback on decoder errors.
 * - High-frequency timeline updates isolated from structural session state.
 * - Bounded LRU resume-position persistence in DataStore (max 50 entries).
 */
@OptIn(UnstableApi::class)
@Singleton
class MorphicPlaybackManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsManager: SettingsManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var positionTickerJob: Job? = null
    private var lastTracksRef: Tracks = Tracks.EMPTY
    private var lastSaveTimestampMs = 0L

    private val _sessionState = MutableStateFlow(MorphicPlaybackSession())
    val sessionState: StateFlow<MorphicPlaybackSession> = _sessionState.asStateFlow()

    private val _timelineState = MutableStateFlow(MorphicPlaybackTimeline())
    val timelineState: StateFlow<MorphicPlaybackTimeline> = _timelineState.asStateFlow()

    fun getPlayer(): ExoPlayer? = exoPlayer

    fun playDownload(download: DownloadEntity) {
        val rawPath = download.filePath ?: return
        val parsedUri = toMediaUri(rawPath)
        val isAudio = download.downloadType.equals("audio", ignoreCase = true) ||
            download.mimeType?.startsWith("audio/") == true
        playUri(
            uri = parsedUri,
            mediaKey = "dl_${download.id}",
            title = download.title,
            channel = download.channel,
            platform = download.platform,
            thumbnail = download.thumbnail,
            isAudioOnly = isAudio
        )
    }

    fun playUri(
        uri: Uri,
        mediaKey: String = uri.toString(),
        title: String? = null,
        channel: String? = null,
        platform: String? = null,
        thumbnail: String? = null,
        isAudioOnly: Boolean = false
    ) {
        val current = _sessionState.value
        if (current.uri == uri && exoPlayer != null && current.errorMessage == null) {
            if (!current.isPlaying) {
                exoPlayer?.play()
            }
            return
        }

        val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment.orEmpty()
        _sessionState.value = MorphicPlaybackSession(
            mediaKey = mediaKey,
            uri = uri,
            title = resolvedTitle,
            channel = channel,
            platform = platform,
            thumbnail = thumbnail,
            isAudioOnly = isAudioOnly,
            isBuffering = true
        )
        _timelineState.value = MorphicPlaybackTimeline()

        scope.launch {
            val defaultSpeed = runCatching { settingsManager.defaultPlaybackSpeed.first() }.getOrDefault(1.0f)
            val resumeEnabled = runCatching { settingsManager.resumePlaybackEnabled.first() }.getOrDefault(true)
            val savedPos = if (resumeEnabled) loadSavedPosition(mediaKey) else 0L
            startOrReusePlayer(
                uri = uri,
                mediaKey = mediaKey,
                title = resolvedTitle,
                channel = channel,
                startPositionMs = savedPos,
                playbackSpeed = defaultSpeed,
                preferSoftwareDecoder = false
            )
        }
    }

    private fun startOrReusePlayer(
        uri: Uri,
        mediaKey: String,
        title: String,
        channel: String?,
        startPositionMs: Long,
        playbackSpeed: Float,
        preferSoftwareDecoder: Boolean
    ) {
        val activePlayer = exoPlayer?.takeIf { preferSoftwareDecoder == _sessionState.value.usingSoftwareFallback }
            ?: run {
                releaseInternal()
                buildPlayer(preferSoftwareDecoder).also { created ->
                    exoPlayer = created
                    mediaSession = runCatching {
                        MediaSession.Builder(context, created).build()
                    }.getOrNull()
                }
            }

        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(channel)
            .build()
        val item = MediaItem.Builder()
            .setMediaId(mediaKey)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()

        _sessionState.update {
            it.copy(
                playbackSpeed = playbackSpeed,
                usingSoftwareFallback = preferSoftwareDecoder,
                errorMessage = null
            )
        }
        activePlayer.setPlaybackSpeed(playbackSpeed)
        activePlayer.setMediaItem(item, startPositionMs.coerceAtLeast(0L))
        activePlayer.prepare()
        activePlayer.playWhenReady = true
        startTimelineTicker()
    }

    private fun buildPlayer(preferSoftwareDecoder: Boolean): ExoPlayer {
        val codecSelector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val infos = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder
            )
            infos.sortedByDescending { info ->
                val name = info.name.lowercase()
                val isSoftware = name.startsWith("c2.android.") || name.startsWith("omx.google.")
                val isGoldfish = name.contains("goldfish")
                when {
                    preferSoftwareDecoder && isSoftware -> 2
                    isGoldfish -> -1
                    isSoftware -> 1
                    else -> 2
                }
            }
        }

        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(codecSelector)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(playerListener)
            }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _sessionState.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startTimelineTicker()
            } else {
                saveCurrentPositionAsync(force = true)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val ended = playbackState == Player.STATE_ENDED
            _sessionState.update { it.copy(isBuffering = buffering, isEnded = ended) }
            if (ended) {
                _sessionState.value.mediaKey?.let { key ->
                    scope.launch(Dispatchers.IO) { clearSavedPosition(key) }
                }
            }
            syncTimelineSnapshot()
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _sessionState.update {
                it.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            lastTracksRef = tracks
            val audioList = mutableListOf<MorphicTrackOption>()
            val subtitleList = mutableListOf<MorphicTrackOption>()
            tracks.groups.forEachIndexed { groupIdx, group ->
                val type = group.type
                if (type != C.TRACK_TYPE_AUDIO && type != C.TRACK_TYPE_TEXT) return@forEachIndexed
                for (i in 0 until group.length) {
                    if (!group.isTrackSupported(i)) continue
                    val fmt = group.getTrackFormat(i)
                    val label = fmt.label?.takeIf { it.isNotBlank() }
                        ?: fmt.language?.uppercase()?.takeIf { it.isNotBlank() }
                        ?: "Track ${i + 1}"
                    val opt = MorphicTrackOption(
                        id = "${type}_${groupIdx}_$i",
                        label = label,
                        isSelected = group.isTrackSelected(i),
                        trackType = type,
                        groupIndex = groupIdx,
                        trackIndex = i
                    )
                    if (type == C.TRACK_TYPE_AUDIO) audioList.add(opt) else subtitleList.add(opt)
                }
            }
            _sessionState.update {
                it.copy(audioTracks = audioList, subtitleTracks = subtitleList)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            AppLogger.e("MorphicPlaybackManager error: ${error.message}", "MorphicPlayer", error)
            val snap = _sessionState.value
            val pos = exoPlayer?.currentPosition?.coerceAtLeast(0L) ?: 0L
            if (!snap.usingSoftwareFallback && snap.uri != null && snap.mediaKey != null) {
                AppLogger.w("Fallback automático para decoder de software no MorphicPlaybackManager", "MorphicPlayer")
                startOrReusePlayer(
                    uri = snap.uri,
                    mediaKey = snap.mediaKey,
                    title = snap.title,
                    channel = snap.channel,
                    startPositionMs = pos,
                    playbackSpeed = snap.playbackSpeed,
                    preferSoftwareDecoder = true
                )
            } else {
                _sessionState.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = error.localizedMessage ?: error.message ?: "Playback error"
                    )
                }
            }
        }
    }

    fun togglePlayPause() {
        val p = exoPlayer ?: return
        if (p.playbackState == Player.STATE_ENDED) {
            p.seekTo(0L)
            p.play()
        } else if (p.isPlaying) {
            p.pause()
        } else {
            p.play()
        }
    }

    fun pause() {
        exoPlayer?.pause()
        saveCurrentPositionAsync(force = true)
    }

    fun seekTo(positionMs: Long) {
        val p = exoPlayer ?: return
        val clamped = positionMs.coerceIn(0L, p.duration.coerceAtLeast(0L))
        p.seekTo(clamped)
        syncTimelineSnapshot()
    }

    fun seekBy(deltaMs: Long) {
        val p = exoPlayer ?: return
        seekTo(p.currentPosition + deltaMs)
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        exoPlayer?.setPlaybackSpeed(clamped)
        _sessionState.update { it.copy(playbackSpeed = clamped) }
    }

    fun selectTrack(option: MorphicTrackOption?) {
        val p = exoPlayer ?: return
        val builder = p.trackSelectionParameters.buildUpon()
        if (option == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        } else {
            val group = lastTracksRef.groups.getOrNull(option.groupIndex) ?: return
            builder.setTrackTypeDisabled(option.trackType, false)
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
        }
        p.trackSelectionParameters = builder.build()
    }

    fun disableSubtitles() {
        selectTrack(null)
    }

    fun stopAndClose() {
        saveCurrentPositionAsync(force = true)
        releaseInternal()
        _sessionState.value = MorphicPlaybackSession()
        _timelineState.value = MorphicPlaybackTimeline()
    }

    private fun startTimelineTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val p = exoPlayer ?: break
                syncTimelineSnapshot()
                if (p.isPlaying) {
                    saveCurrentPositionAsync(force = false)
                    delay(250L)
                } else {
                    delay(600L)
                }
            }
        }
    }

    private fun syncTimelineSnapshot() {
        val p = exoPlayer ?: return
        _timelineState.value = MorphicPlaybackTimeline(
            positionMs = p.currentPosition.coerceAtLeast(0L),
            durationMs = p.duration.coerceAtLeast(0L),
            bufferedMs = p.bufferedPosition.coerceAtLeast(0L)
        )
    }

    private fun saveCurrentPositionAsync(force: Boolean) {
        val p = exoPlayer ?: return
        val key = _sessionState.value.mediaKey ?: return
        val duration = p.duration
        val pos = p.currentPosition
        if (duration <= 10_000L) return
        val now = System.currentTimeMillis()
        if (!force && now - lastSaveTimestampMs < 5_000L) return
        lastSaveTimestampMs = now

        scope.launch(Dispatchers.IO) {
            val resumeEnabled = runCatching { settingsManager.resumePlaybackEnabled.first() }.getOrDefault(true)
            if (!resumeEnabled) return@launch
            if (pos >= duration - 5_000L || pos < 2_000L) {
                clearSavedPosition(key)
            } else {
                persistPosition(key, pos)
            }
        }
    }

    private suspend fun loadSavedPosition(mediaKey: String): Long {
        return runCatching {
            val json = JSONObject(settingsManager.playbackPositionsJson.first())
            json.optLong(mediaKey, 0L)
        }.getOrDefault(0L)
    }

    private suspend fun persistPosition(mediaKey: String, posMs: Long) {
        runCatching {
            val json = JSONObject(settingsManager.playbackPositionsJson.first())
            json.remove(mediaKey)
            json.put(mediaKey, posMs)
            // Keep bounded LRU of max 50 entries
            while (json.length() > 50) {
                val oldestKey = json.keys().next()
                json.remove(oldestKey)
            }
            settingsManager.updatePlaybackPositionsJson(json.toString())
        }
    }

    private suspend fun clearSavedPosition(mediaKey: String) {
        runCatching {
            val json = JSONObject(settingsManager.playbackPositionsJson.first())
            if (json.has(mediaKey)) {
                json.remove(mediaKey)
                settingsManager.updatePlaybackPositionsJson(json.toString())
            }
        }
    }

    private fun releaseInternal() {
        positionTickerJob?.cancel()
        positionTickerJob = null
        mediaSession?.release()
        mediaSession = null
        exoPlayer?.removeListener(playerListener)
        exoPlayer?.release()
        exoPlayer = null
    }

    companion object {
        fun toMediaUri(path: String): Uri = when {
            path.startsWith("content://") || path.startsWith("file://") -> Uri.parse(path)
            else -> Uri.fromFile(File(path))
        }
    }
}
