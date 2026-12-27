package com.mateusrodcosta.apps.vidyamusic.data.repository

import com.mateusrodcosta.apps.vidyamusic.core.helpers.PlaylistUrl
import com.mateusrodcosta.apps.vidyamusic.data.dto.PlaylistDto
import com.mateusrodcosta.apps.vidyamusic.data.exception.OmniFetchException
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistConfigEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistSource
import com.mateusrodcosta.apps.vidyamusic.domain.entity.TrackEntity
import com.mateusrodcosta.apps.vidyamusic.domain.repository.PlaylistComponent
import com.mateusrodcosta.apps.vidyamusic.domain.repository.PlaylistRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

@Single
internal class PlaylistRepositoryImpl(private val client: HttpClient) : PlaylistRepository {
    override suspend fun fetchPlaylist(
        playlistConfig: PlaylistConfigEntity,
        source: PlaylistSource.Single,
    ): Result<PlaylistEntity> {
        return withContext(Dispatchers.IO) {
            try {
                val response = client.get(source.url)
                val playlistDto: PlaylistDto = response.body()
                val trackEntities = mapTracks(playlistDto, source)

                val playlistEntity = PlaylistEntity(
                    id = playlistConfig.id,
                    name = playlistConfig.name,
                    description = playlistConfig.description,
                    changelog = playlistDto.changelog,
                    url = playlistDto.url,
                    ext = playlistDto.ext,
                    newId = playlistDto.newId,
                    tracks = trackEntities,
                )

                Result.success(playlistEntity)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun fetchCombinedPlaylist(
        playlistConfig: PlaylistConfigEntity,
        components: List<PlaylistComponent>,
    ): Result<PlaylistEntity> {
        return withContext(Dispatchers.IO) {
            try {
                if (components.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Combined playlist '${playlistConfig.id}' has no components"),
                    )
                }

                val uniqueUrlToComponent = LinkedHashMap<String, Pair<PlaylistUrl, String>>()
                for ((name, source) in components) {
                    uniqueUrlToComponent.putIfAbsent(
                        source.url.toExternalForm(),
                        source.url to name,
                    )
                }

                val fetchedDtos = coroutineScope {
                    uniqueUrlToComponent.entries.map { (urlKey, urlAndName) ->
                        val (url, componentName) = urlAndName
                        async {
                            try {
                                urlKey to client.get(url).body<PlaylistDto>()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                throw OmniFetchException(componentName, e)
                            }
                        }
                    }.awaitAll().toMap()
                }

                val mergedPlaylist = mergeComponentPlaylists(
                    playlistConfig = playlistConfig,
                    components = components,
                    dtosByUrl = fetchedDtos,
                )

                Result.success(mergedPlaylist)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    internal fun mapTracks(
        playlistDto: PlaylistDto,
        source: PlaylistSource.Single,
    ): List<TrackEntity> {
        val isSourcePlaylist = source.isSource
        val safeBaseUrl = playlistDto.url.removeSuffix("/")
        val safeExt = playlistDto.ext.removePrefix(".")

        return playlistDto.tracks.mapNotNull { dto ->
            val sourceFile = dto.sFile?.takeIf { it.isNotBlank() }
            val shouldUseSource = isSourcePlaylist && (sourceFile != null)

            val id = if (shouldUseSource) (dto.sId ?: dto.id) else dto.id
            val title = if (shouldUseSource) (dto.sTitle ?: dto.title) else dto.title
            val file = if (shouldUseSource) sourceFile else dto.file

            if (dto.game.isBlank() || title.isBlank() || file.isBlank()) {
                return@mapNotNull null
            }

            val fileName = "$file.$safeExt"
            val sourcePath = source.sourcePath?.takeIf { it.isNotEmpty() }
            val finalUrl =
                if (shouldUseSource && sourcePath != null) {
                    val safeSourcePath = sourcePath.removePrefix("/").removeSuffix("/")
                    "$safeBaseUrl/$safeSourcePath/$fileName"
                } else {
                    "$safeBaseUrl/$fileName"
                }

            TrackEntity(
                id = id,
                game = dto.game,
                title = title,
                comp = dto.comp,
                arr = if (!shouldUseSource) dto.arr else null,
                file = file,
                url = finalUrl,
            )
        }
    }

    internal fun mergeComponentPlaylists(
        playlistConfig: PlaylistConfigEntity,
        components: List<PlaylistComponent>,
        dtosByUrl: Map<String, PlaylistDto>,
    ): PlaylistEntity {
        val primaryDto = components.firstNotNullOfOrNull { component ->
            dtosByUrl[component.source.url.toExternalForm()]
        } ?: throw IllegalStateException("No component roster data found for '${playlistConfig.id}'")

        val seenIds = HashSet<Int>()
        val mergedTracks = mutableListOf<TrackEntity>()

        for (component in components) {
            val dto = dtosByUrl[component.source.url.toExternalForm()] ?: continue
            val componentTracks = mapTracks(dto, component.source)

            for (track in componentTracks) {
                if (seenIds.add(track.id)) {
                    mergedTracks.add(track)
                }
            }
        }

        return PlaylistEntity(
            id = playlistConfig.id,
            name = playlistConfig.name,
            description = playlistConfig.description,
            changelog = primaryDto.changelog,
            url = primaryDto.url,
            ext = primaryDto.ext,
            newId = primaryDto.newId,
            tracks = mergedTracks,
        )
    }
}