package com.mateusrodcosta.apps.vidyamusic.data.repository

import com.mateusrodcosta.apps.vidyamusic.data.dto.ConfigFileDto
import com.mateusrodcosta.apps.vidyamusic.data.source.AssetFileReader
import com.mateusrodcosta.apps.vidyamusic.domain.entity.ConfigFileEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistConfigEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistSource
import com.mateusrodcosta.apps.vidyamusic.domain.repository.ConfigRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Property
import org.koin.core.annotation.PropertyValue
import org.koin.core.annotation.Single

@PropertyValue("config.filename")
internal val DEFAULT_CONFIG_FILENAME = "config.json"

@Single
internal class ConfigRepositoryImpl(
    private val fileReader: AssetFileReader,
    private val jsonParser: Json,
    @Property("config.filename") private val configFileName: String,
) : ConfigRepository {

    private var currentConfig: ConfigFileEntity? = null

    override suspend fun loadConfig(): Result<ConfigFileEntity> {
        return withContext(Dispatchers.IO) {
            try {
                val jsonString = fileReader.readJsonFile(configFileName)
                val configFileDto = jsonParser.decodeFromString<ConfigFileDto>(jsonString)

                val playlistConfigEntities = configFileDto.playlists.map { dto ->
                    val components = dto.extras?.componentPlaylists
                    val source = if (!components.isNullOrEmpty()) {
                        PlaylistSource.Composite(componentPlaylists = components)
                    } else {
                        val url = requireNotNull(dto.url) {
                            "Playlist '${dto.id}' must define either 'url' or 'extras.component_playlists'"
                        }
                        PlaylistSource.Single(
                            url = url,
                            isSource = dto.isSource,
                            sourcePath = dto.extras?.sourcePath,
                        )
                    }

                    PlaylistConfigEntity(
                        id = dto.id,
                        order = dto.order,
                        name = dto.name,
                        description = dto.description,
                        isDefault = (dto.id == configFileDto.defaultPlaylist),
                        source = source,
                    )
                }
                val configFileEntity = ConfigFileEntity(
                    defaultPlaylist = configFileDto.defaultPlaylist,
                    playlists = playlistConfigEntities
                )

                currentConfig = configFileEntity
                Result.success(configFileEntity)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun getAvailablePlaylists(): Result<List<PlaylistConfigEntity>> {
        val cachedConfig = currentConfig
        if (cachedConfig != null) {
            return Result.success(cachedConfig.playlists)
        }

        val newConfig = loadConfig()
        return newConfig.map { config -> config.playlists }
    }
}
