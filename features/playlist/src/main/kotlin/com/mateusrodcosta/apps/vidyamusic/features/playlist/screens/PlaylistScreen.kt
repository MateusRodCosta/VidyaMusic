package com.mateusrodcosta.apps.vidyamusic.features.playlist.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.mateusrodcosta.apps.vidyamusic.domain.player.PlayerState
import com.mateusrodcosta.apps.vidyamusic.features.playlist.PlaylistViewModel
import com.mateusrodcosta.apps.vidyamusic.features.playlist.components.FullScreenError
import com.mateusrodcosta.apps.vidyamusic.features.playlist.components.FullScreenPlayer
import com.mateusrodcosta.apps.vidyamusic.features.playlist.components.MiniPlayer
import com.mateusrodcosta.apps.vidyamusic.features.playlist.components.PlaylistSelector
import com.mateusrodcosta.apps.vidyamusic.features.playlist.components.PlaylistSelectorItem
import com.mateusrodcosta.apps.vidyamusic.features.playlist.components.TrackItem
import com.mateusrodcosta.apps.vidyamusic.features.shared.components.utils.shouldShowLandscape
import kotlinx.coroutines.launch
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSettings
import com.mateusrodcosta.apps.vidyamusic.features.playlist.R as RPlaylist
import com.mateusrodcosta.apps.vidyamusic.features.shared.R as RShared

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    viewModel: PlaylistViewModel,
    onSettingsClick: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    windowSizeClass: WindowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
) {
    val useLandscapeLayout = shouldShowLandscape(windowSizeClass)
    val context = LocalContext.current
    val statusBarsPaddings = WindowInsets.statusBars.asPaddingValues()
    val navigationBarPaddings = WindowInsets.navigationBars.asPaddingValues()

    val coroutineScope = rememberCoroutineScope()

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showPlaylistSelector by remember { mutableStateOf(false) }

    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val isRepeatOneEnabled by viewModel.isRepeatOneEnabled.collectAsStateWithLifecycle()
    val currentPositionState = viewModel.currentPositionMs.collectAsStateWithLifecycle()
    val bufferedPositionState = viewModel.bufferedPositionMs.collectAsStateWithLifecycle()
    val durationState = viewModel.durationMs.collectAsStateWithLifecycle()

    val usePrimaryOnRoster by viewModel.usePrimaryOnRoster.collectAsStateWithLifecycle(initialValue = false)

    val bottomSheetScaffoldState = rememberBottomSheetScaffoldState(
        snackbarHostState = snackbarHostState,
    )
    val playlistSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    val navBarBottomPadding = navigationBarPaddings.calculateBottomPadding()
    val peekHeight = if (currentTrack != null) 80.dp + navBarBottomPadding else 0.dp

    val listState = rememberLazyListState()
    val tracks = state.selectedPlaylist?.tracks ?: emptyList()

    ReportDrawnWhen { tracks.isNotEmpty() }

    val indicatorLabels = remember(tracks) {
        if (tracks.isEmpty()) return@remember emptyList()

        val labels = ArrayList<String>(tracks.size)
        val seenFirst = mutableSetOf<Char>()
        val seenSecond = mutableSetOf<String>()

        fun normalize(name: String): String {
            var clean = name.trim()
            val lower = clean.lowercase()

            // Improve "The Legend of Zelda" handling plus similar cases
            if (lower.startsWith("the ")) clean = clean.substring(4)
            else if (lower.startsWith("an ")) clean = clean.substring(3)
            else if (lower.startsWith("a ")) clean = clean.substring(2)

            // Remove special characters
            clean = clean.filter { it.isLetterOrDigit() }

            return clean.ifEmpty { name.trim() }
        }

        for (i in tracks.indices) {
            if (i == 0) {
                labels.add("♪")
                val normUpper = normalize(tracks[i].game).uppercase()
                if (normUpper.isNotEmpty()) {
                    seenFirst.add(normUpper[0])
                    if (normUpper.length >= 2) seenSecond.add(normUpper.substring(0, 2))
                }
                continue
            }

            val rawGame = tracks[i].game
            val normUpper = normalize(rawGame).uppercase()

            if (normUpper.isEmpty()) {
                labels.add("#")
                continue
            }

            val c1 = normUpper[0]
            val prefix2 = if (normUpper.length >= 2) normUpper.substring(0, 2) else normUpper

            val labelText = if (!seenFirst.contains(c1)) {
                normUpper.substring(0, 1)
            } else if (normUpper.length >= 2 && !seenSecond.contains(prefix2)) {
                normUpper.substring(0, 2)
            } else {
                normUpper.substring(0, minOf(3, normUpper.length))
            }

            val formattedLabel = labelText.lowercase().replaceFirstChar { it.uppercase() }
            labels.add(formattedLabel)

            seenFirst.add(c1)
            if (normUpper.length >= 2) seenSecond.add(prefix2)
        }
        labels
    }

    val sheetState = bottomSheetScaffoldState.bottomSheetState
    val peekHeightPx = with(LocalDensity.current) { peekHeight.toPx() }
    val sheetHeightHolder = remember { FloatHolder() }
    val showFullPlayer by remember(sheetState, peekHeightPx) {
        computedStateOf {
            calculateExpansionFraction(
                sheetState = sheetState,
                sheetHeightPx = sheetHeightHolder.value,
                peekHeightPx = peekHeightPx,
            ) > 0.01f
        }
    }
    val showMiniPlayer by remember(sheetState, peekHeightPx) {
        computedStateOf {
            calculateExpansionFraction(
                sheetState = sheetState,
                sheetHeightPx = sheetHeightHolder.value,
                peekHeightPx = peekHeightPx,
            ) < 0.25f
        }
    }

    val isSheetExpanded =
        sheetState.currentValue == SheetValue.Expanded ||
            sheetState.targetValue == SheetValue.Expanded
    val sheetCornerRadius by animateDpAsState(
        targetValue = if (isSheetExpanded) 0.dp else 16.dp,
        label = "sheetCornerRadius",
    )
    val unknownPlaylistLabel = stringResource(RPlaylist.string.playlist_unknown)
    val shareTrackChooserTitle = stringResource(RPlaylist.string.playlist_share_track_chooser_title)
    BackHandler(enabled = currentTrack != null && isSheetExpanded) {
        coroutineScope.launch {
            sheetState.partialExpand()
        }
    }

    BottomSheetScaffold(
        sheetContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { size ->
                        sheetHeightHolder.value = size.height.toFloat()
                    },
            ) {
                val activeTrack = currentTrack
                if (activeTrack != null) {
                    if (showFullPlayer) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val fraction = calculateExpansionFraction(
                                        sheetState = sheetState,
                                        sheetHeightPx = sheetHeightHolder.value,
                                        peekHeightPx = peekHeight.toPx(),
                                    )
                                    alpha = ((fraction - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                },
                        ) {
                            FullScreenPlayer(
                                track = activeTrack,
                                playlistName = state.selectedPlaylist?.name ?: unknownPlaylistLabel,
                                state = playerState,
                                isRepeatOneEnabled = isRepeatOneEnabled,
                                currentPositionMs = { currentPositionState.value },
                                bufferedPositionMs = { bufferedPositionState.value },
                                durationMs = { durationState.value },
                                onSeek = { position -> viewModel.seekTo(position) },
                                onPlayPauseClick = { viewModel.togglePlayPause() },
                                onNextClick = { viewModel.skipToNext() },
                                onPreviousClick = { viewModel.skipToPrevious() },
                                onToggleRepeatMode = { viewModel.toggleRepeatMode() },
                                onShareClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_SUBJECT,
                                            "${activeTrack.title} — ${activeTrack.game}",
                                        )
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${activeTrack.title} (${activeTrack.game})\n${activeTrack.url}",
                                        )
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, shareTrackChooserTitle),
                                    )
                                },
                                onCollapseClick = {
                                    coroutineScope.launch {
                                        sheetState.partialExpand()
                                    }
                                },
                                statusBarPaddings = statusBarsPaddings,
                                navigationBarPaddings = navigationBarPaddings,
                                useLandscapeLayout = useLandscapeLayout,
                            )
                        }
                    }

                    if (showMiniPlayer) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(peekHeight)
                                .padding(bottom = navBarBottomPadding)
                                .graphicsLayer {
                                    val fraction = calculateExpansionFraction(
                                        sheetState = sheetState,
                                        sheetHeightPx = sheetHeightHolder.value,
                                        peekHeightPx = peekHeight.toPx(),
                                    )
                                    alpha = ((0.25f - fraction) / 0.25f).coerceIn(0f, 1f)
                                },
                        ) {
                            MiniPlayer(
                                track = activeTrack,
                                playerState = playerState,
                                currentPositionMs = { currentPositionState.value },
                                bufferedPositionMs = { bufferedPositionState.value },
                                durationMs = { durationState.value },
                                onPlayPauseClick = { viewModel.togglePlayPause() },
                                onNextClick = { viewModel.skipToNext() },
                                onSeek = { position -> viewModel.seekTo(position) },
                                onExpandClick = {
                                    coroutineScope.launch {
                                        sheetState.expand()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
        scaffoldState = bottomSheetScaffoldState,
        sheetPeekHeight = peekHeight,
        sheetDragHandle = null,
        sheetContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        sheetShape = RoundedCornerShape(
            topStart = sheetCornerRadius,
            topEnd = sheetCornerRadius,
        ),
        sheetSwipeEnabled = currentTrack != null,
        snackbarHost = { hostState ->
            val needsNavBarPadding =
                currentTrack == null || sheetState.currentValue != SheetValue.PartiallyExpanded
            SnackbarHost(
                hostState = hostState,
                modifier = if (needsNavBarPadding) Modifier.navigationBarsPadding() else Modifier,
            )
        },
        topBar = {
            TopAppBar(
                title =
                    {
                        PlaylistSelector(
                            state.selectedPlaylist,
                            onClick = { showPlaylistSelector = true }
                        )
                    },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(RShared.string.description_icon_settings)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent
                )
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = peekHeight
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 800.dp)
                    .fillMaxWidth()
            ) {
                if (state.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (state.error != null) {
                    FullScreenError(
                        errorMessage = stringResource(RPlaylist.string.playlist_no_connection_error),
                        onRetry = { viewModel.reload() }
                    )
                } else if (state.selectedPlaylist != null) {
                    LazyColumnScrollbar(
                        state = listState,
                        settings = ScrollbarSettings.Default.copy(
                            thumbUnselectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            thumbSelectedColor = MaterialTheme.colorScheme.primary,
                            alwaysShowScrollbar = true
                        ),
                        indicatorContent = { index, isThumbSelected ->
                            if (isThumbSelected) {
                                val label = indicatorLabels.getOrNull(index) ?: "#"

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(end = 16.dp)
                                        .size(56.dp)
                                        .testTag("scrollbar_indicator")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("scrollbar")
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                top = 0.dp,
                                start = innerPadding.calculateStartPadding(LayoutDirection.Ltr),
                                end = innerPadding.calculateEndPadding(LayoutDirection.Ltr),
                                bottom = 16.dp
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("roster")
                        ) {
                            itemsIndexed(
                                items = tracks,
                                key = { _, track -> track.id },
                                contentType = { _, _ -> "track" },
                            ) { index, track ->
                                val isThisTrackPlaying =
                                    currentTrack?.id == track.id && playerState == PlayerState.PLAYING

                                TrackItem(
                                    track = track,
                                    isPlaying = isThisTrackPlaying,
                                    usePrimaryOnRoster = usePrimaryOnRoster,
                                    onClick = {
                                        if (currentTrack?.id == track.id) {
                                            viewModel.togglePlayPause()
                                        } else {
                                            viewModel.playTrack(index)
                                        }
                                    },
                                )
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                } else {
                    FullScreenError(
                        errorMessage = stringResource(RPlaylist.string.playlist_no_connection_error),
                        onRetry = { viewModel.reload() }
                    )
                }
            }
        }
    }

    if (showPlaylistSelector) {
        ModalBottomSheet(
            onDismissRequest = { showPlaylistSelector = false },
            sheetState = playlistSheetState,
            dragHandle = null,
            contentWindowInsets = { WindowInsets(0) }
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 800.dp)
                        .fillMaxWidth()
                ) {


                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(RPlaylist.string.playlist_screen_playist_selector_header),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        items(
                            items = state.availablePlaylists,
                            key = { config -> config.id },
                            contentType = { "playlist_config" },
                        ) { config ->
                            val isSelected = config.id == state.selectedPlaylist?.id

                            PlaylistSelectorItem(
                                config = config,
                                isSelected = isSelected,
                                onClick = {
                                    viewModel.selectPlaylist(config.id)
                                    showPlaylistSelector = false
                                })
                        }

                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    LaunchedEffect(currentTrack) {
        if (currentTrack == null) {
            if (sheetState.currentValue == SheetValue.Expanded ||
                sheetState.targetValue == SheetValue.Expanded
            ) {
                sheetState.partialExpand()
            }
        } else if (tracks.isNotEmpty()) {
            val index = tracks.indexOfFirst { it.id == currentTrack?.id }

            if (index >= 0) {
                listState.animateScrollToItem(index)
            }
        }
    }
}

private class FloatHolder(var value: Float = 0f)

@OptIn(ExperimentalMaterial3Api::class)
private fun calculateExpansionFraction(
    sheetState: SheetState,
    sheetHeightPx: Float,
    peekHeightPx: Float,
): Float {
    val offset = try {
        sheetState.requireOffset()
    } catch (_: IllegalStateException) {
        Float.NaN
    }
    val fallback = if (
        sheetState.currentValue == SheetValue.Expanded ||
        sheetState.targetValue == SheetValue.Expanded
    ) {
        1f
    } else {
        0f
    }
    if (offset.isNaN() || sheetHeightPx <= peekHeightPx || sheetHeightPx <= 0f) {
        return fallback
    }
    val range = sheetHeightPx - peekHeightPx
    return (1f - (offset / range)).coerceIn(0f, 1f)
}