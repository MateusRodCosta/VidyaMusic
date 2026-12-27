package com.mateusrodcosta.apps.vidyamusic.features.playlist.components

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mateusrodcosta.apps.vidyamusic.domain.entity.TrackEntity
import com.mateusrodcosta.apps.vidyamusic.domain.player.PlayerState
import com.mateusrodcosta.apps.vidyamusic.features.playlist.R as RPlaylist

@Composable
fun MiniPlayer(
    track: TrackEntity,
    playerState: PlayerState,
    currentPositionMs: () -> Long,
    bufferedPositionMs: () -> Long,
    durationMs: () -> Long,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeek: (Long) -> Unit,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPlaying = playerState == PlayerState.PLAYING
    val isBuffering = playerState == PlayerState.BUFFERING

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("miniplayer"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .clickable(
                    onClickLabel = stringResource(RPlaylist.string.description_expand_player),
                    onClick = onExpandClick,
                )
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                .testTag("miniplayer_content"),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                val marqueeIterations = if (isPlaying) Int.MAX_VALUE else 0
                Text(
                    modifier = Modifier.basicMarquee(iterations = marqueeIterations),
                    text = track.title,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    modifier = Modifier.basicMarquee(iterations = marqueeIterations),
                    text = track.game,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                )
            }

            IconButton(
                onClick = onPlayPauseClick,
                modifier = Modifier.testTag("miniplayer_playpause"),
            ) {
                if (isBuffering) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(RPlaylist.string.description_icon_pause),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) {
                            stringResource(RPlaylist.string.description_icon_pause)
                        } else {
                            stringResource(RPlaylist.string.description_icon_play)
                        },
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(
                onClick = onNextClick,
                modifier = Modifier.testTag("miniplayer_next"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(RPlaylist.string.description_icon_skip_next),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        MiniPlayerProgressBar(
            currentPositionMs = currentPositionMs,
            bufferedPositionMs = bufferedPositionMs,
            durationMs = durationMs,
            onSeek = onSeek,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
fun MiniPlayerProgressBar(
    currentPositionMs: () -> Long,
    bufferedPositionMs: () -> Long,
    durationMs: () -> Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragProgress by remember { mutableStateOf<Float?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .padding(horizontal = 12.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val duration = durationMs()
                        if (duration <= 0L || size.width <= 0) return@detectTapGestures

                        val percent = (offset.x / size.width).coerceIn(0f, 1f)
                        dragProgress = percent

                        try {
                            if (tryAwaitRelease()) {
                                onSeek((percent * duration).toLong().coerceIn(0L, duration))
                            }
                        } finally {
                            dragProgress = null
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (durationMs() > 0L && size.width > 0) {
                            dragProgress = (offset.x / size.width).coerceIn(0f, 1f)
                        }
                    },
                    onDragEnd = {
                        val duration = durationMs()
                        val progress = dragProgress
                        dragProgress = null
                        if (progress != null && duration > 0L) {
                            onSeek((progress * duration).toLong().coerceIn(0L, duration))
                        }
                    },
                    onDragCancel = { dragProgress = null },
                ) { change, _ ->
                    if (durationMs() > 0L && size.width > 0) {
                        change.consume()
                        dragProgress = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
            },
        contentAlignment = Alignment.TopStart,
    ) {
        PlayerProgressTrack(
            activeFraction = {
                (dragProgress ?: run {
                    val duration = durationMs()
                    if (duration > 0L) {
                        currentPositionMs().coerceIn(0L, duration).toFloat() / duration.toFloat()
                    } else {
                        0f
                    }
                }).coerceIn(0f, 1f)
            },
            bufferedFraction = {
                val duration = durationMs()
                if (duration > 0L) {
                    (bufferedPositionMs().coerceIn(0L, duration).toFloat() / duration.toFloat())
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }
            },
        )
    }
}
