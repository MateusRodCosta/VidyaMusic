package com.mateusrodcosta.apps.vidyamusic.data.repository

import com.mateusrodcosta.apps.vidyamusic.data.source.AssetFileReader
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistSource
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigRepositoryImplTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun `loadConfig parses single playlists and composite omni playlist sources`() = runTest {
        val rawConfig = """
            {
                "default_playlist": "vip",
                "playlists": [
                    {
                        "id": "vip",
                        "order": 1,
                        "name": "VIP",
                        "description": "The big one",
                        "url": "https://www.vipvgm.net/roster.min.json"
                    },
                    {
                        "id": "source",
                        "order": 2,
                        "name": "Source",
                        "description": "VIP with the original tracks",
                        "url": "https://www.vipvgm.net/roster.min.json",
                        "is_source": true,
                        "extras": {
                            "source_path": "source/"
                        }
                    },
                    {
                        "id": "mellow",
                        "order": 3,
                        "name": "Mellow",
                        "description": "ResidentSleeper",
                        "url": "https://www.vipvgm.net/roster-mellow.min.json"
                    },
                    {
                        "id": "exiled",
                        "order": 4,
                        "name": "Exiled",
                        "description": "Here be dragons",
                        "url": "https://www.vipvgm.net/roster-exiled.min.json"
                    },
                    {
                        "id": "omni",
                        "order": 5,
                        "name": "Omni",
                        "description": "All of the above",
                        "extras": {
                            "component_playlists": ["vip", "source", "mellow", "exiled"]
                        }
                    }
                ]
            }
        """.trimIndent()

        val reader = object : AssetFileReader {
            override fun readJsonFile(fileName: String): String = rawConfig
        }
        val repository = ConfigRepositoryImpl(reader, json, "config.json")

        val result = repository.loadConfig()
        assertTrue(result.isSuccess)

        val config = result.getOrThrow()
        assertEquals(5, config.playlists.size)

        val vip = config.playlists.first { it.id == "vip" }
        assertTrue(vip.isDefault)
        assertTrue(vip.source is PlaylistSource.Single)
        assertEquals(
            "https://www.vipvgm.net/roster.min.json",
            (vip.source as PlaylistSource.Single).url.toExternalForm(),
        )

        val omni = config.playlists.first { it.id == "omni" }
        assertTrue(omni.source is PlaylistSource.Composite)
        assertEquals(
            listOf("vip", "source", "mellow", "exiled"),
            (omni.source as PlaylistSource.Composite).componentPlaylists,
        )
    }

    @Test
    fun `loadConfig fails when a non-composite playlist is missing url`() = runTest {
        val rawConfig = """
            {
                "default_playlist": "broken",
                "playlists": [
                    {
                        "id": "broken",
                        "order": 1,
                        "name": "Broken",
                        "description": "Missing both url and components"
                    }
                ]
            }
        """.trimIndent()

        val reader = object : AssetFileReader {
            override fun readJsonFile(fileName: String): String = rawConfig
        }
        val repository = ConfigRepositoryImpl(reader, json, "config.json")

        val result = repository.loadConfig()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }
}
