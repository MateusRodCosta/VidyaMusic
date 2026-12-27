package com.mateusrodcosta.apps.vidyamusic.features.playlist.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mateusrodcosta.apps.vidyamusic.domain.entity.TrackEntity
import com.mateusrodcosta.apps.vidyamusic.domain.player.PlayerState
import java.util.Locale
import com.mateusrodcosta.apps.vidyamusic.features.playlist.R as RPlaylist
import com.mateusrodcosta.apps.vidyamusic.features.shared.R as RShared

@Composable
fun FullScreenPlayerHeader(
    playlistName: String,
    onCollapseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("full_player_header"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onCollapseClick,
            modifier = Modifier.testTag("full_player_collapse"),
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(RPlaylist.string.description_icon_collapse_player),
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(RPlaylist.string.playlist_fullscreen_player_playing_from).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.5.sp,
            )
            Text(
                text = playlistName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.size(48.dp))
    }
}

@Composable
fun FullScreenPlayerCoverArt(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.aspectRatio(1f),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 8.dp,
    ) {
        Image(
            painter = painterResource(id = RShared.drawable.ic_launcher_monochrome),
            contentDescription = stringResource(RPlaylist.string.description_image_cover_art),
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimaryContainer),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun FullScreenPlayerTrackInfo(
    track: TrackEntity,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val marqueeIterations = if (isPlaying) Int.MAX_VALUE else 0

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.basicMarquee(iterations = marqueeIterations),
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = track.game,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.basicMarquee(iterations = marqueeIterations),
        )

        val composer = track.comp.trim()
        val arranger = track.arr?.trim().orEmpty()
        if (composer.isNotEmpty() || arranger.isNotEmpty()) {
            val creditText = when {
                composer.isNotEmpty() && arranger.isNotEmpty() -> {
                    "${stringResource(RPlaylist.string.playlist_fullscreen_player_composed_by, composer)} " +
                        stringResource(RPlaylist.string.playlist_fullscreen_player_arranged_by, arranger)
                }
                composer.isNotEmpty() -> {
                    stringResource(RPlaylist.string.playlist_fullscreen_player_composed_by, composer)
                }
                else -> {
                    stringResource(RPlaylist.string.playlist_fullscreen_player_arranged_by, arranger)
                        .removePrefix("•")
                        .trimStart()
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = creditText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun FullScreenPlayerSeekBar(
    currentPositionMs: () -> Long,
    bufferedPositionMs: () -> Long,
    durationMs: () -> Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        var dragPosition by remember { mutableStateOf<Long?>(null) }
        val currentDurationMs = durationMs().coerceAtLeast(0L)
        val rawDisplayPosition = (dragPosition ?: currentPositionMs()).coerceAtLeast(0L)
        val displayPosition = if (currentDurationMs > 0L) {
            rawDisplayPosition.coerceIn(0L, currentDurationMs)
        } else {
            rawDisplayPosition
        }

        val endRange = if (currentDurationMs > 0L) currentDurationMs.toFloat() else 1f
        val sliderValue = if (currentDurationMs > 0L) {
            displayPosition.toFloat().coerceIn(0f, endRange)
        } else {
            0f
        }
        val sliderState = remember(currentDurationMs) {
            SliderState(
                value = sliderValue,
                trackRange = 0f..endRange,
            )
        }
        sliderState.value = sliderValue

        val displaySeconds = displayPosition / 1000L
        val totalSeconds = currentDurationMs / 1000L
        val elapsedText = remember(displaySeconds) { formatDurationSeconds(displaySeconds) }
        val durationText = remember(totalSeconds) { formatDurationSeconds(totalSeconds) }
        val seekbarContentDescription = stringResource(RPlaylist.string.description_seekbar)
        val seekbarStateDescription = stringResource(
            RPlaylist.string.playlist_seekbar_state_description,
            elapsedText,
            durationText,
        )

        Slider(
            state = sliderState,
            enabled = currentDurationMs > 0L,
            onValueChange = { value ->
                dragPosition = if (currentDurationMs > 0L) {
                    value.toLong().coerceIn(0L, currentDurationMs)
                } else {
                    0L
                }
            },
            onValueChangeFinished = {
                val target = dragPosition
                dragPosition = null
                if ((target != null) && (currentDurationMs > 0L)) {
                    onSeek(target.coerceIn(0L, currentDurationMs))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = seekbarContentDescription
                    stateDescription = seekbarStateDescription
                }
                .testTag("full_player_seekbar"),
            thumb = {
                Spacer(
                    modifier = Modifier
                        .size(16.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            },
            track = { _ ->
                PlayerProgressTrack(
                    activeFraction = {
                        val duration = durationMs()
                        val position = dragPosition ?: currentPositionMs()
                        if (duration > 0L) {
                            (position.coerceIn(0L, duration).toFloat() / duration.toFloat())
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        }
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
            },
        )

        val timestampStyle = MaterialTheme.typography.labelMedium.copy(
            fontFeatureSettings = "tnum",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = elapsedText,
                style = timestampStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = durationText,
                style = timestampStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun FullScreenPlayerControls(
    playerState: PlayerState,
    isRepeatOneEnabled: Boolean,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onToggleRepeatMode: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    useLandscapeLayout: Boolean = false,
) {
    val isPlaying = playerState == PlayerState.PLAYING
    val isBuffering = playerState == PlayerState.BUFFERING
    val secondaryButtonSize = if (useLandscapeLayout) 44.dp else 48.dp
    val secondaryIconSize = if (useLandscapeLayout) 22.dp else 24.dp
    val skipButtonSize = if (useLandscapeLayout) 48.dp else 56.dp
    val skipIconSize = if (useLandscapeLayout) 24.dp else 32.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("full_player_controls"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleRepeatMode,
            modifier = Modifier
                .size(secondaryButtonSize)
                .testTag("full_player_repeat"),
        ) {
            Icon(
                imageVector = if (isRepeatOneEnabled) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = if (isRepeatOneEnabled) {
                    stringResource(RPlaylist.string.description_icon_repeat_one)
                } else {
                    stringResource(RPlaylist.string.description_icon_repeat_all)
                },
                modifier = Modifier.size(secondaryIconSize),
                tint = if (isRepeatOneEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        IconButton(
            onClick = onPreviousClick,
            modifier = Modifier.size(skipButtonSize),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(RPlaylist.string.description_icon_skip_previous),
                modifier = Modifier.size(skipIconSize),
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        FilledIconButton(
            onClick = onPlayPauseClick,
            modifier = Modifier
                .size(if (useLandscapeLayout) 64.dp else 80.dp)
                .testTag("full_player_playpause"),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            if (isBuffering) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(if (useLandscapeLayout) 46.dp else 58.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(RPlaylist.string.description_icon_pause),
                        modifier = Modifier.size(if (useLandscapeLayout) 24.dp else 30.dp),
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
                    modifier = Modifier.size(if (useLandscapeLayout) 32.dp else 40.dp),
                )
            }
        }

        IconButton(
            onClick = onNextClick,
            modifier = Modifier.size(skipButtonSize),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(RPlaylist.string.description_icon_skip_next),
                modifier = Modifier.size(skipIconSize),
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        IconButton(
            onClick = onShareClick,
            modifier = Modifier
                .size(secondaryButtonSize)
                .testTag("full_player_share"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = stringResource(RPlaylist.string.description_icon_share_track),
                modifier = Modifier.size(secondaryIconSize),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun formatDurationSeconds(totalSeconds: Long): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0L)
    val hours = safeSeconds / 3600L
    val minutes = (safeSeconds % 3600L) / 60L
    val seconds = safeSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}
