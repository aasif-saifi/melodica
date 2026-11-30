package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.PlaybackState
import com.example.domain.model.Song
import com.example.domain.model.SortOrder
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.PermissionGateView
import com.example.ui.components.ScanningLibraryView
import com.example.ui.components.SongInfoDialog
import com.example.ui.components.SongListItem
import com.example.ui.components.SortOrderSheet
import com.example.viewmodel.MusicUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsScreen(
    uiState: MusicUiState,
    playbackState: PlaybackState,
    bottomContentPadding: PaddingValues,
    onRequestPermission: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onRescanLibrary: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onSetSortOrder: (SortOrder) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onCreatePlaylistAndAdd: (String, Long) -> Unit
) {
    var showSortSheet by remember { mutableStateOf(false) }
    var songForPlaylistSheet by remember { mutableStateOf<Song?>(null) }
    var songForInfoDialog by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("All Songs", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${uiState.songs.size} tracks • Sorted by ${uiState.sortOrder.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = onNavigateToSearch,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("songs_search_btn")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search songs")
                }
                IconButton(
                    onClick = { showSortSheet = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("songs_sort_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort songs")
                }
                IconButton(
                    onClick = onRescanLibrary,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("songs_rescan_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan library")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        if (!uiState.hasAudioPermission) {
            PermissionGateView(
                onRequestPermission = onRequestPermission,
                onOpenSettings = onOpenPermissionSettings,
                modifier = Modifier.padding(bottomContentPadding)
            )
            return@Column
        }

        if (uiState.isScanning && uiState.songs.isEmpty()) {
            ScanningLibraryView(modifier = Modifier.padding(bottomContentPadding))
            return@Column
        }

        if (uiState.songs.isEmpty()) {
            EmptyLibraryView(
                onRescan = onRescanLibrary,
                modifier = Modifier.padding(bottomContentPadding)
            )
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onPlayAll(uiState.songs, false) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("songs_play_all_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play All")
            }
            FilledTonalButton(
                onClick = { onPlayAll(uiState.songs, true) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("songs_shuffle_button")
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Shuffle")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(uiState.songs, key = { it.id }) { song ->
                SongListItem(
                    song = song,
                    isCurrentSong = playbackState.currentSong?.id == song.id,
                    isPlaying = playbackState.isPlaying,
                    isFavorite = song.id in uiState.favoriteIds,
                    onClick = { onPlaySong(song, uiState.songs) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onAddToPlaylist = { songForPlaylistSheet = song },
                    onShowInfo = { songForInfoDialog = song }
                )
            }
        }
    }

    if (showSortSheet) {
        SortOrderSheet(
            currentOrder = uiState.sortOrder,
            onSelectOrder = onSetSortOrder,
            onDismiss = { showSortSheet = false }
        )
    }

    songForPlaylistSheet?.let { song ->
        AddToPlaylistSheet(
            playlists = uiState.playlists,
            onSelectPlaylist = { playlist -> onAddSongToPlaylist(playlist.id, song.id) },
            onCreateNewPlaylist = { name -> onCreatePlaylistAndAdd(name, song.id) },
            onDismiss = { songForPlaylistSheet = null }
        )
    }

    songForInfoDialog?.let { song ->
        SongInfoDialog(
            song = song,
            onDismiss = { songForInfoDialog = null }
        )
    }
}
