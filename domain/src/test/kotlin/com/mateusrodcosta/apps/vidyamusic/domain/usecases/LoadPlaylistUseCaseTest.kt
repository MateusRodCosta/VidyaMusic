package com.mateusrodcosta.apps.vidyamusic.domain.usecases

import com.mateusrodcosta.apps.vidyamusic.domain.entity.ConfigFileEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistConfigEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistSource
import com.mateusrodcosta.apps.vidyamusic.domain.repository.ConfigRepository
import com.mateusrodcosta.apps.vidyamusic.domain.repository.PlaylistComponent
import com.mateusrodcosta.apps.vidyamusic.domain.repository.PlaylistRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class LoadPlaylistUseCaseTest {

    private val vipSource = PlaylistSource.Single(
        url = URI("https://www.vipvgm.net/roster.min.json").toURL(),
    )
    private val sourceSource = PlaylistSource.Single(
        url = URI("https://www.vipvgm.net/roster.min.json").toURL(),
        isSource = true,
        sourcePath = "source/",
    )
    private val mellowSource = PlaylistSource.Single(
        url = URI("https://www.vipvgm.net/roster-mellow.min.json").toURL(),
    )
    private val exiledSource = PlaylistSource.Single(
        url = URI("https://www.vipvgm.net/roster-exiled.min.json").toURL(),
    )

    private val vipConfig = PlaylistConfigEntity(
        id = "vip",
        order = 1,
        name = "VIP",
        description = "The big one",
        isDefault = true,
        source = vipSource,
    )
    private val sourceConfig = PlaylistConfigEntity(
        id = "source",
        order = 2,
        name = "Source",
        description = "VIP with the original tracks",
        source = sourceSource,
    )
    private val mellowConfig = PlaylistConfigEntity(
        id = "mellow",
        order = 3,
        name = "Mellow",
        description = "ResidentSleeper",
        source = mellowSource,
    )
    private val exiledConfig = PlaylistConfigEntity(
        id = "exiled",
        order = 4,
        name = "Exiled",
        description = "Here be dragons",
        source = exiledSource,
    )
    private val omniConfig = PlaylistConfigEntity(
        id = "omni",
        order = 5,
        name = "Omni",
        description = "All of the above",
        source = PlaylistSource.Composite(
            componentPlaylists = listOf("vip", "source", "mellow", "exiled"),
        ),
    )

    private val expectedPlaylist = PlaylistEntity(
        id = "omni",
        name = "Omni",
        description = "All of the above",
        changelog = "https://www.vipvgm.net/changelog",
        url = "https://files.vipvgm.net/",
        ext = "m4a",
        tracks = emptyList(),
    )

    @Test
    fun `invoke loads composite omni playlist with resolved components in order`() = runTest {
        val configRepository = mockk<ConfigRepository>()
        val playlistRepository = mockk<PlaylistRepository>()
        val configFile = ConfigFileEntity(
            defaultPlaylist = "vip",
            playlists = listOf(vipConfig, sourceConfig, mellowConfig, exiledConfig, omniConfig),
        )
        val expectedComponents = listOf(
            PlaylistComponent("VIP", vipSource),
            PlaylistComponent("Source", sourceSource),
            PlaylistComponent("Mellow", mellowSource),
            PlaylistComponent("Exiled", exiledSource),
        )

        coEvery { configRepository.loadConfig() } returns Result.success(configFile)
        coEvery {
            playlistRepository.fetchCombinedPlaylist(omniConfig, expectedComponents)
        } returns Result.success(expectedPlaylist)

        val useCase = LoadPlaylistUseCase(configRepository, playlistRepository)
        val result = useCase("omni")

        assertTrue(result.isSuccess)
        assertEquals(expectedPlaylist, result.getOrNull())
        coVerify(exactly = 1) {
            playlistRepository.fetchCombinedPlaylist(omniConfig, expectedComponents)
        }
        coVerify(exactly = 0) { playlistRepository.fetchPlaylist(any(), any()) }
    }

    @Test
    fun `invoke loads standard playlist via fetchPlaylist`() = runTest {
        val configRepository = mockk<ConfigRepository>()
        val playlistRepository = mockk<PlaylistRepository>()
        val configFile = ConfigFileEntity(
            defaultPlaylist = "vip",
            playlists = listOf(vipConfig, omniConfig),
        )

        coEvery { configRepository.loadConfig() } returns Result.success(configFile)
        coEvery { playlistRepository.fetchPlaylist(vipConfig, vipSource) } returns Result.success(
            expectedPlaylist.copy(id = "vip", name = "VIP"),
        )

        val useCase = LoadPlaylistUseCase(configRepository, playlistRepository)
        val result = useCase("vip")

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { playlistRepository.fetchPlaylist(vipConfig, vipSource) }
        coVerify(exactly = 0) { playlistRepository.fetchCombinedPlaylist(any(), any()) }
    }

    @Test
    fun `invoke fails when a composite component playlist is missing`() = runTest {
        val configRepository = mockk<ConfigRepository>()
        val playlistRepository = mockk<PlaylistRepository>()
        val brokenOmni = omniConfig.copy(
            source = PlaylistSource.Composite(listOf("vip", "missing")),
        )
        val configFile = ConfigFileEntity(
            defaultPlaylist = "vip",
            playlists = listOf(vipConfig, brokenOmni),
        )

        coEvery { configRepository.loadConfig() } returns Result.success(configFile)

        val useCase = LoadPlaylistUseCase(configRepository, playlistRepository)
        val result = useCase("omni")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `invoke fails when a composite playlist references another composite playlist`() = runTest {
        val configRepository = mockk<ConfigRepository>()
        val playlistRepository = mockk<PlaylistRepository>()
        val nestedOmni = omniConfig.copy(
            source = PlaylistSource.Composite(listOf("vip", "omni")),
        )
        val configFile = ConfigFileEntity(
            defaultPlaylist = "vip",
            playlists = listOf(vipConfig, nestedOmni),
        )

        coEvery { configRepository.loadConfig() } returns Result.success(configFile)

        val useCase = LoadPlaylistUseCase(configRepository, playlistRepository)
        val result = useCase("omni")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }
}
