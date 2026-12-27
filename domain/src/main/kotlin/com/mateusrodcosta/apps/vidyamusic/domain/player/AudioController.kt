package com.mateusrodcosta.apps.vidyamusic.domain.player

import com.mateusrodcosta.apps.vidyamusic.domain.entity.TrackEntity
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.Singleton

@Singleton
interface AudioController {
    val playerState: StateFlow<PlayerState>
    val currentTrack: StateFlow<TrackEntity?>
    val currentPositionMs: StateFlow<Long>
    val durationMs: StateFlow<Long>
    val bufferedPositionMs: StateFlow<Long>
    val isRepeatOneEnabled: StateFlow<Boolean>

    fun startPlaylist(
        tracks: List<TrackEntity>,
        startIndex: Int = 0,
        playlistId: String? = null,
    )

    fun playTrack(playlistId: String, trackId: Int): Boolean

    fun play()
    fun pause()
    fun stop()

    fun skipToNext()
    fun skipToPrevious()
    fun seekTo(positionMs: Long)
    fun toggleRepeatMode()
}