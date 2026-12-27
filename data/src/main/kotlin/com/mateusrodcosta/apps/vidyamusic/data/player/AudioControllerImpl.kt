package com.mateusrodcosta.apps.vidyamusic.data.player

import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.mateusrodcosta.apps.vidyamusic.data.R
import com.mateusrodcosta.apps.vidyamusic.domain.entity.TrackEntity
import com.mateusrodcosta.apps.vidyamusic.domain.player.AudioController
import com.mateusrodcosta.apps.vidyamusic.domain.player.PlayerState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.milliseconds

@Single
internal class AudioControllerImpl(
    private val context: Context,
    private val trackMapper: TrackMapper
) : AudioController {

    private val _playerState = MutableStateFlow(PlayerState.IDLE)
    override val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _currentTrack = MutableStateFlow<TrackEntity?>(null)
    override val currentTrack: StateFlow<TrackEntity?> = _currentTrack.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    override val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _bufferedPositionMs = MutableStateFlow(0L)
    override val bufferedPositionMs: StateFlow<Long> = _bufferedPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    override val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _isRepeatOneEnabled = MutableStateFlow(false)
    override val isRepeatOneEnabled: StateFlow<Boolean> = _isRepeatOneEnabled.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val controllerDeferred = CompletableDeferred<MediaController>()
    private var progressJob: Job? = null
    private var playlistSetupJob: Job? = null
    private var hasProgressSubscribers = false
    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var activePlaylistId: String? = null
    private var activeTrackCount = 0
    private var tracksById: Map<Int, TrackEntity> = emptyMap()
    private var trackIndexById: Map<Int, Int> = emptyMap()

    init {
        val sessionToken =
            SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            runCatching { controllerFuture?.get() }
                .onSuccess { controller ->
                    if (controller != null) {
                        mediaController = controller
                        controller.addListener(playerListener)
                        val currentId = controller.currentMediaItem?.mediaId?.toIntOrNull()
                        if (currentId != null && _currentTrack.value == null) {
                            _currentTrack.value = tracksById[currentId]
                        }
                        updateState()
                        controllerDeferred.complete(controller)
                    }
                }
        }, ContextCompat.getMainExecutor(context))

        combine(
            _currentPositionMs.subscriptionCount,
            _bufferedPositionMs.subscriptionCount,
        ) { positionSubscribers, bufferedSubscribers ->
            positionSubscribers > 0 || bufferedSubscribers > 0
        }
            .distinctUntilChanged()
            .onEach { hasSubscribers ->
                hasProgressSubscribers = hasSubscribers
                if (hasSubscribers) {
                    syncProgress()
                    if (mediaController?.isPlaying == true) {
                        startPollingProgress()
                    }
                } else {
                    stopPollingProgress()
                }
            }
            .launchIn(scope)
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) = updateState()
        override fun onIsPlayingChanged(isPlaying: Boolean) = updateState()
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = updateState()
        override fun onTimelineChanged(timeline: Timeline, reason: Int) = updateState()

        override fun onRepeatModeChanged(repeatMode: Int) {
            _isRepeatOneEnabled.value = repeatMode == Player.REPEAT_MODE_ONE
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val trackId = mediaItem?.mediaId?.toIntOrNull()
            _currentTrack.value = trackId?.let { tracksById[it] }
            updateState()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            syncProgress()
        }

        override fun onPlayerError(error: PlaybackException) {
            updateState()
            if (error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
            ) {
                Toast.makeText(
                    context,
                    R.string.audio_controller_lost_connection,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun resolveDurationMs(player: Player): Long {
        val duration = player.duration
        return if (duration == C.TIME_UNSET || duration < 0L) 0L else duration
    }

    private fun updateState() {
        val player = mediaController ?: return

        _playerState.value = when {
            player.playerError != null -> PlayerState.ERROR
            player.playbackState == Player.STATE_BUFFERING && player.playWhenReady -> PlayerState.BUFFERING
            player.isPlaying -> PlayerState.PLAYING
            (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING) &&
                !player.playWhenReady -> PlayerState.PAUSED
            player.playbackState == Player.STATE_READY && !player.isPlaying -> PlayerState.PAUSED
            else -> PlayerState.IDLE
        }

        _isRepeatOneEnabled.value = player.repeatMode == Player.REPEAT_MODE_ONE
        syncProgress()

        if (player.isPlaying && hasProgressSubscribers) {
            startPollingProgress()
        } else {
            stopPollingProgress()
        }
    }

    private fun syncProgress() {
        val player = mediaController ?: return
        val duration = resolveDurationMs(player)
        _durationMs.value = duration
        val rawPosition = player.currentPosition.coerceAtLeast(0L)
        val rawBuffered = player.bufferedPosition.coerceAtLeast(0L)
        _currentPositionMs.value = if (duration > 0L) rawPosition.coerceAtMost(duration) else rawPosition
        _bufferedPositionMs.value = if (duration > 0L) rawBuffered.coerceAtMost(duration) else rawBuffered
    }

    private fun startPollingProgress() {
        if (!hasProgressSubscribers || progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (true) {
                syncProgress()
                delay(1000L.milliseconds)
            }
        }
    }

    private fun stopPollingProgress() {
        progressJob?.cancel()
        progressJob = null
    }

    private inline fun withController(crossinline block: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            block(controller)
        } else {
            scope.launch {
                block(controllerDeferred.await())
            }
        }
    }

    override fun startPlaylist(
        tracks: List<TrackEntity>,
        startIndex: Int,
        playlistId: String?,
    ) {
        playlistSetupJob?.cancel()
        if (tracks.isEmpty()) return

        playlistSetupJob = scope.launch {
            val prepared = withContext(Dispatchers.Default) {
                val mapCapacity = ((tracks.size / 0.75f).toInt() + 1).coerceAtLeast(16)
                val byId = HashMap<Int, TrackEntity>(mapCapacity)
                val indexById = HashMap<Int, Int>(mapCapacity)
                val items = ArrayList<MediaItem>(tracks.size)

                for (i in tracks.indices) {
                    val track = tracks[i]
                    byId[track.id] = track
                    indexById[track.id] = i
                    items.add(trackMapper.mapToMediaItem(track))
                }

                PreparedPlaylist(
                    playlistId = playlistId,
                    trackCount = tracks.size,
                    tracksById = byId,
                    trackIndexById = indexById,
                    mediaItems = items,
                )
            }

            val controller = mediaController ?: controllerDeferred.await()

            activePlaylistId = prepared.playlistId
            activeTrackCount = prepared.trackCount
            tracksById = prepared.tracksById
            trackIndexById = prepared.trackIndexById

            val safeStartIndex = startIndex.coerceIn(0, prepared.mediaItems.lastIndex)
            _currentTrack.value = tracks[safeStartIndex]
            _currentPositionMs.value = 0L
            _bufferedPositionMs.value = 0L
            _durationMs.value = 0L

            controller.apply {
                setMediaItems(prepared.mediaItems, safeStartIndex, 0L)
                prepare()
                play()
            }
        }
    }

    override fun playTrack(playlistId: String, trackId: Int): Boolean {
        if (playlistSetupJob?.isActive == true) return false
        if (activePlaylistId == null || activePlaylistId != playlistId) return false

        val player = mediaController ?: return false
        if (player.mediaItemCount != activeTrackCount) return false

        val queueIndex = trackIndexById[trackId] ?: return false
        tracksById[trackId]?.let { _currentTrack.value = it }
        _currentPositionMs.value = 0L
        _bufferedPositionMs.value = 0L
        _durationMs.value = 0L

        if (player.playbackState == Player.STATE_IDLE) {
            player.prepare()
        }
        player.seekTo(queueIndex, 0L)
        player.play()
        return true
    }

    override fun play() {
        withController { player ->
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            } else if (player.playbackState == Player.STATE_ENDED) {
                player.seekToDefaultPosition()
            }
            player.play()
        }
    }

    override fun pause() {
        withController { player ->
            player.pause()
        }
    }

    override fun stop() {
        withController { player ->
            player.stop()
        }
    }

    override fun skipToNext() {
        withController { player ->
            player.seekToNext()
        }
    }

    override fun skipToPrevious() {
        withController { player ->
            player.seekToPrevious()
        }
    }

    override fun seekTo(positionMs: Long) {
        val duration = _durationMs.value
        val targetPosition = if (duration > 0L) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        _currentPositionMs.value = targetPosition
        withController { player ->
            player.seekTo(targetPosition)
        }
    }

    override fun toggleRepeatMode() {
        val nextRepeatOne = !_isRepeatOneEnabled.value
        _isRepeatOneEnabled.value = nextRepeatOne
        withController { player ->
            val targetMode = if (nextRepeatOne) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_ALL
            }
            player.repeatMode = targetMode
        }
    }

    private class PreparedPlaylist(
        val playlistId: String?,
        val trackCount: Int,
        val tracksById: Map<Int, TrackEntity>,
        val trackIndexById: Map<Int, Int>,
        val mediaItems: List<MediaItem>,
    )
}
