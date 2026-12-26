package com.mateusrodcosta.apps.vidyamusic.features.playlist.components

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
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
import com.mateusrodcosta.apps.vidyamusic.features.playlist.R as RPlaylist

@Composable
fun MiniPlayer(
    track: TrackEntity,
    isPlaying: Boolean,
    currentPositionMs: () -> Long,
    bufferedPositionMs: () -> Long,
    durationMs: () -> Long,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("miniplayer"),
        ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(start = 16.dp, end = 24.dp, top = 8.dp, bottom = 8.dp)
                .testTag("miniplayer_content")
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                val marqueeIterations = if (isPlaying) Int.MAX_VALUE else 0
                Text(
                    modifier = Modifier.basicMarquee(iterations = marqueeIterations),
                    text = track.title,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    modifier = Modifier.basicMarquee(iterations = marqueeIterations),
                    text = track.game,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onPlayPauseClick,
                modifier = Modifier.testTag("miniplayer_playpause")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying)
                        stringResource(RPlaylist.string.description_icon_pause)
                    else
                        stringResource(RPlaylist.string.description_icon_play),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onNextClick,
                modifier = Modifier.testTag("miniplayer_next")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = stringResource(RPlaylist.string.description_icon_skip_next),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        MiniPlayerProgressBar(
            currentPositionMs = currentPositionMs,
            bufferedPositionMs = bufferedPositionMs,
            durationMs = durationMs,
            onSeek = onSeek,
            modifier = Modifier.align(Alignment.TopCenter)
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
    val currentDurationMs = durationMs()
    var dragProgress by remember { mutableStateOf<Float?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .padding(horizontal = 12.dp)
            .pointerInput(currentDurationMs) {
                detectTapGestures(
                    onPress = { offset ->
                        val percent = (offset.x / size.width).coerceIn(0f, 1f)
                        dragProgress = percent

                        tryAwaitRelease()

                        onSeek((percent * currentDurationMs).toLong())
                        dragProgress = null
                    }
                )
            }
            .pointerInput(currentDurationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragProgress = (offset.x / size.width).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragProgress?.let { onSeek((it * currentDurationMs).toLong()) }
                        dragProgress = null
                    },
                    onDragCancel = { dragProgress = null },
                ) { change, _ ->
                    dragProgress = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            },
        contentAlignment = Alignment.TopStart,
    ) {
        PlayerProgressTrack(
            activeFraction = {
                dragProgress ?: run {
                    val duration = durationMs()
                    if (duration > 0L) currentPositionMs().toFloat() / duration.toFloat() else 0f
                }
            },
            bufferedFraction = {
                val duration = durationMs()
                if (duration > 0L) bufferedPositionMs().toFloat() / duration.toFloat() else 0f
            },
        )
    }
}