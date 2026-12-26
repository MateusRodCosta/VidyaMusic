package com.mateusrodcosta.apps.vidyamusic.domain.entity

import com.mateusrodcosta.apps.vidyamusic.core.helpers.PlaylistUrl

sealed interface PlaylistSource {
    data class Single(
        val url: PlaylistUrl,
        val isSource: Boolean = false,
        val sourcePath: String? = null,
    ) : PlaylistSource

    data class Composite(
        val componentPlaylists: List<String>,
    ) : PlaylistSource
}

data class PlaylistConfigEntity(
    val id: String,
    val order: Int,
    val name: String,
    val description: String,
    val isDefault: Boolean = false,
    val source: PlaylistSource,
)
