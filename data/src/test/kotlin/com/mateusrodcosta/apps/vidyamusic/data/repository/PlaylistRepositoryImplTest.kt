package com.mateusrodcosta.apps.vidyamusic.data.repository

import com.mateusrodcosta.apps.vidyamusic.data.dto.PlaylistDto
import com.mateusrodcosta.apps.vidyamusic.data.dto.TrackDto
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistConfigEntity
import com.mateusrodcosta.apps.vidyamusic.domain.entity.PlaylistSource
import com.mateusrodcosta.apps.vidyamusic.domain.repository.PlaylistComponent
import io.ktor.client.HttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.URI

class PlaylistRepositoryImplTest {

    private val vipUrl = URI("https://www.vipvgm.net/roster.min.json").toURL()
    private val mellowUrl = URI("https://www.vipvgm.net/roster-mellow.min.json").toURL()
    private val exiledUrl = URI("https://www.vipvgm.net/roster-exiled.min.json").toURL()

    private val components = listOf(
        PlaylistComponent(
            name = "VIP",
            source = PlaylistSource.Single(url = vipUrl),
        ),
        PlaylistComponent(
            name = "Source",
            source = PlaylistSource.Single(
                url = vipUrl,
                isSource = true,
                sourcePath = "source/",
            ),
        ),
        PlaylistComponent(
            name = "Mellow",
            source = PlaylistSource.Single(url = mellowUrl),
        ),
        PlaylistComponent(
            name = "Exiled",
            source = PlaylistSource.Single(url = exiledUrl),
        ),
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

    @Test
    fun `mergeComponentPlaylists merges in VIP-Source-Mellow-Exiled order and deduplicates by id`() {
        val repository = PlaylistRepositoryImpl(HttpClient())

        val vipDto = PlaylistDto(
            changelog = "https://www.vipvgm.net/changelog",
            url = "https://files.vipvgm.net/vip/",
            ext = "m4a",
            newId = 999,
            tracks = listOf(
                TrackDto(
                    id = 1,
                    game = "Chrono Trigger",
                    title = "Corridors of Time (Remix)",
                    comp = "Yasunori Mitsuda",
                    arr = "Some Arranger",
                    file = "ct_remix",
                    sId = 101,
                    sTitle = "Corridors of Time",
                    sFile = "ct_orig",
                ),
                TrackDto(
                    id = 2,
                    game = "Super Mario 64",
                    title = "Dire, Dire Docks",
                    comp = "Koji Kondo",
                    file = "sm64_ddd",
                ),
                TrackDto(
                    id = 3,
                    game = "",
                    title = "Incomplete Track",
                    comp = "Nobody",
                    file = "missing_game",
                ),
            ),
        )

        val mellowDto = PlaylistDto(
            changelog = "https://www.vipvgm.net/mellow-changelog",
            url = "https://files.vipvgm.net/mellow/",
            ext = ".m4a",
            tracks = listOf(
                TrackDto(
                    id = 2, // Duplicate of VIP track 2 -> should be skipped
                    game = "Duplicate Game",
                    title = "Duplicate Track",
                    comp = "Dup",
                    file = "dup",
                ),
                TrackDto(
                    id = 201,
                    game = "Donkey Kong Country",
                    title = "Aquatic Ambience",
                    comp = "David Wise",
                    file = "dkc_aquatic",
                ),
            ),
        )

        val exiledDto = PlaylistDto(
            changelog = "https://www.vipvgm.net/exiled-changelog",
            url = "https://files.vipvgm.net/exiled/",
            ext = "m4a",
            tracks = listOf(
                TrackDto(
                    id = 201, // Duplicate of Mellow track 201 -> should be skipped
                    game = "Duplicate Mellow",
                    title = "Duplicate Mellow Track",
                    comp = "Dup",
                    file = "dup_mellow",
                ),
                TrackDto(
                    id = 301,
                    game = "Sonic 3",
                    title = "Ice Cap Zone",
                    comp = "Brad Buxer",
                    file = "s3_icecap",
                ),
            ),
        )

        val merged = repository.mergeComponentPlaylists(
            playlistConfig = omniConfig,
            components = components,
            dtosByUrl = mapOf(
                vipUrl.toExternalForm() to vipDto,
                mellowUrl.toExternalForm() to mellowDto,
                exiledUrl.toExternalForm() to exiledDto,
            ),
        )

        assertEquals("omni", merged.id)
        assertEquals("Omni", merged.name)
        assertEquals("https://www.vipvgm.net/changelog", merged.changelog)
        assertEquals("https://files.vipvgm.net/vip/", merged.url)
        assertEquals("m4a", merged.ext)
        assertEquals(999, merged.newId)

        // Expected order: VIP (1, 2) -> Source (101) -> Mellow (201) -> Exiled (301)
        assertEquals(listOf(1, 2, 101, 201, 301), merged.tracks.map { it.id })

        val vipTrack = merged.tracks[0]
        assertEquals("Some Arranger", vipTrack.arr)
        assertEquals("https://files.vipvgm.net/vip/ct_remix.m4a", vipTrack.url)

        val sourceTrack = merged.tracks[2]
        assertEquals("Corridors of Time", sourceTrack.title)
        assertNull(sourceTrack.arr)
        assertEquals("https://files.vipvgm.net/vip/source/ct_orig.m4a", sourceTrack.url)

        val mellowTrack = merged.tracks[3]
        assertEquals("https://files.vipvgm.net/mellow/dkc_aquatic.m4a", mellowTrack.url)

        val exiledTrack = merged.tracks[4]
        assertEquals("https://files.vipvgm.net/exiled/s3_icecap.m4a", exiledTrack.url)
    }
}
