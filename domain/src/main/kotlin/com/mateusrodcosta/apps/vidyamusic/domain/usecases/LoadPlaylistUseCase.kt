package com.mateusrodcosta.apps.vidyamusic.domain.usecases

import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistSource
import com.mateusrodcosta.apps.vidyamusic.domain.repository.ConfigRepository
import com.mateusrodcosta.apps.vidyamusic.domain.repository.PlaylistComponent
import com.mateusrodcosta.apps.vidyamusic.domain.repository.PlaylistRepository
import org.koin.core.annotation.Factory

@Factory
class LoadPlaylistUseCase(
    private val configRepository: ConfigRepository,
    private val playlistRepository: PlaylistRepository,
) {
    suspend operator fun invoke(playlistId: String? = null): Result<PlaylistEntity> {
        val configResult = configRepository.loadConfig()

        return configResult.fold(
            onSuccess = { config ->
                val targetPlaylist =
                    if (playlistId != null) {
                        config.playlists.find { it.id == playlistId }
                            ?: return Result.failure(IllegalArgumentException("Playlist $playlistId not found"))
                    } else {
                        config.playlists.firstOrNull { it.isDefault } ?: config.playlists.first()
                    }

                when (val source = targetPlaylist.source) {
                    is PlaylistSource.Single -> playlistRepository.fetchPlaylist(targetPlaylist, source)
                    is PlaylistSource.Composite -> {
                        val components = source.componentPlaylists.map { componentId ->
                            val component = config.playlists.find { it.id == componentId }
                                ?: return Result.failure(
                                    IllegalArgumentException("Component playlist $componentId not found"),
                                )
                            when (val componentSource = component.source) {
                                is PlaylistSource.Single -> PlaylistComponent(component.name, componentSource)
                                is PlaylistSource.Composite -> return Result.failure(
                                    IllegalArgumentException("Component playlist '$componentId' cannot be composite"),
                                )
                            }
                        }
                        playlistRepository.fetchCombinedPlaylist(targetPlaylist, components)
                    }
                }
            },
            onFailure = { error ->
                Result.failure(error)
            },
        )
    }
}