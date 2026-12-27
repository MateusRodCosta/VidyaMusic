package com.mateusrodcosta.apps.vidyamusic.features.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mateusrodcosta.apps.vidyamusic.domain.player.AudioController
import com.mateusrodcosta.apps.vidyamusic.domain.player.PlayerState
import com.mateusrodcosta.apps.vidyamusic.domain.repository.PreferencesRepository
import com.mateusrodcosta.apps.vidyamusic.domain.usecases.GetAvailablePlaylistsUseCase
import com.mateusrodcosta.apps.vidyamusic.domain.usecases.LoadPlaylistUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class PlaylistViewModel(
    private val loadPlaylistUseCase: LoadPlaylistUseCase,
    private val getAvailablePlaylistsUseCase: GetAvailablePlaylistsUseCase,
    private val audioController: AudioController,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlaylistUiState())
    val uiState: StateFlow<PlaylistUiState> = _uiState.asStateFlow()

    private var loadPlaylistJob: Job? = null
    private var playTrackJob: Job? = null
    private var lastRequestedPlaylistId: String? = null

    val playerState = audioController.playerState
    val currentTrack = audioController.currentTrack

    val currentPositionMs = audioController.currentPositionMs
    val bufferedPositionMs = audioController.bufferedPositionMs
    val durationMs = audioController.durationMs
    val isRepeatOneEnabled = audioController.isRepeatOneEnabled

    val usePrimaryOnRoster = preferencesRepository.usePrimaryOnRoster

    fun fetchInitialData(shouldPlay: Boolean = true) {
        if (_uiState.value.selectedPlaylist != null) return

        loadPlaylistJob?.cancel()
        lastRequestedPlaylistId = null
        loadPlaylistJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            getAvailablePlaylistsUseCase().onSuccess { playlists ->
                _uiState.update { it.copy(availablePlaylists = playlists) }
            }

            loadPlaylist(playlistId = null, shouldPlay = shouldPlay)
        }
    }

    fun selectPlaylist(playlistId: String) {
        loadPlaylistJob?.cancel()
        lastRequestedPlaylistId = playlistId
        loadPlaylistJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            loadPlaylist(playlistId, shouldPlay = true)
        }
    }

    private suspend fun loadPlaylist(playlistId: String?, shouldPlay: Boolean) {
        loadPlaylistUseCase(playlistId).onSuccess { playlist ->
            _uiState.update { it.copy(selectedPlaylist = playlist, isLoading = false) }

            if (shouldPlay && playlist.tracks.isNotEmpty()) {
                val skipIntro = preferencesRepository.skipPlaylistIntro.first()
                val applySkipIntro = skipIntro && playlist.tracks.size > 1

                val tracksToPlay = if (applySkipIntro)
                    playlist.tracks.drop(1)
                else
                    playlist.tracks

                val startIndex = if (tracksToPlay.isNotEmpty()) {
                    tracksToPlay.indices.random()
                } else {
                    0
                }

                audioController.startPlaylist(
                    tracks = tracksToPlay,
                    startIndex = startIndex,
                    playlistId = buildPlaylistQueueId(playlist.id, applySkipIntro),
                )
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    error = error.message ?: "Unknown connection error",
                    isLoading = false
                )
            }
        }
    }

    fun reload() {
        val targetPlaylistId = lastRequestedPlaylistId ?: _uiState.value.selectedPlaylist?.id

        if (targetPlaylistId != null) {
            selectPlaylist(targetPlaylistId)
        } else {
            _uiState.update { it.copy(selectedPlaylist = null, error = null) }
            fetchInitialData()
        }
    }

    fun playTrack(trackIndex: Int) {
        val playlist = _uiState.value.selectedPlaylist ?: return
        val track = playlist.tracks.getOrNull(trackIndex) ?: return

        playTrackJob?.cancel()
        playTrackJob = viewModelScope.launch {
            val skipIntro = preferencesRepository.skipPlaylistIntro.first()
            val applySkipIntro = skipIntro && playlist.tracks.size > 1 && trackIndex > 0
            val queueId = buildPlaylistQueueId(playlist.id, applySkipIntro)

            if (!audioController.playTrack(queueId, track.id)) {
                val tracksToPlay = if (applySkipIntro) {
                    playlist.tracks.drop(1)
                } else {
                    playlist.tracks
                }
                val queueStartIndex = if (applySkipIntro) trackIndex - 1 else trackIndex
                audioController.startPlaylist(
                    tracks = tracksToPlay,
                    startIndex = queueStartIndex,
                    playlistId = queueId,
                )
            }
        }
    }

    fun togglePlayPause() {
        val state = playerState.value
        if (state == PlayerState.PLAYING || state == PlayerState.BUFFERING) {
            audioController.pause()
        } else {
            audioController.play()
        }
    }

    private fun buildPlaylistQueueId(playlistId: String, skipIntroApplied: Boolean): String =
        "$playlistId:skipIntro=$skipIntroApplied"

    fun skipToNext() {
        audioController.skipToNext()
    }

    fun skipToPrevious() {
        audioController.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        audioController.seekTo(positionMs)
    }

    fun toggleRepeatMode() {
        audioController.toggleRepeatMode()
    }
}