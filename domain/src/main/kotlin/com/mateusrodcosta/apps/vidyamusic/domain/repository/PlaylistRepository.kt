package com.mateusrodcosta.apps.vidyamusic.domain.repository

import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistConfigEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistSource
import org.koin.core.annotation.Singleton

data class PlaylistComponent(
    val name: String,
    val source: PlaylistSource.Single,
)

@Singleton
interface PlaylistRepository {
    suspend fun fetchPlaylist(
        playlistConfig: PlaylistConfigEntity,
        source: PlaylistSource.Single,
    ): Result<PlaylistEntity>

    suspend fun fetchCombinedPlaylist(
        playlistConfig: PlaylistConfigEntity,
        components: List<PlaylistComponent>,
    ): Result<PlaylistEntity>
}