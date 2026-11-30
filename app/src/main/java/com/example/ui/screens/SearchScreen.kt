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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.PlaybackState
import com.example.domain.model.Song
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.SongInfoDialog
import com.example.ui.components.SongListItem
import com.example.viewmodel.MusicUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    uiState: MusicUiState,
    playbackState: PlaybackState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onCreatePlaylistAndAdd: (String, Long) -> Unit
) {
    var songForPlaylistSheet by remember { mutableStateOf<Song?>(null) }
    var songForInfoDialog by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Search Library") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Song, artist, or album...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("search_input_field")
        )

        val queryBlank = uiState.searchQuery.isBlank()
        val noMatches = !queryBlank &&
            uiState.searchSongs.isEmpty() &&
            uiState.searchAlbums.isEmpty() &&
            uiState.searchArtists.isEmpty()

        when {
            queryBlank -> {
                EmptyLibraryView(
                    title = "Find Any Track Fast",
                    message = "Type a song title, artist name, or album to search your offline collection.",
                    modifier = Modifier.padding(bottomContentPadding)
                )
            }
            noMatches -> {
                EmptyLibraryView(
                    title = "No Matches Found",
                    message = "No songs, albums, or artists matched \"${uiState.searchQuery}\".",
                    modifier = Modifier.padding(bottomContentPadding)
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.searchArtists.isNotEmpty()) {
                        item {
                            Text("Artists", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.searchArtists, key = { "search_artist_${it.name}" }) { artist ->
                                    AssistChip(
                                        onClick = { onArtistClick(artist) },
                                        label = { Text("${artist.name} (${artist.songCount})") }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.searchAlbums.isNotEmpty()) {
                        item {
                            Text("Albums", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(uiState.searchAlbums, key = { "search_album_${it.id}_${it.name}" }) { album ->
                                    Card(
                                        onClick = { onAlbumClick(album) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                                        ),
                                        modifier = Modifier.width(136.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            AlbumArtwork(
                                                artUri = album.artUri,
                                                contentDescription = album.name,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(112.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = album.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = album.artist,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.searchSongs.isNotEmpty()) {
                        item {
                            Text("Songs (${uiState.searchSongs.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(uiState.searchSongs, key = { "search_song_${it.id}" }) { song ->
                            SongListItem(
                                song = song,
                                isCurrentSong = playbackState.currentSong?.id == song.id,
                                isPlaying = playbackState.isPlaying,
                                isFavorite = song.id in uiState.favoriteIds,
                                onClick = { onPlaySong(song, uiState.searchSongs) },
                                onToggleFavorite = { onToggleFavorite(song.id) },
                                onPlayNext = { onPlayNext(song) },
                                onAddToQueue = { onAddToQueue(song) },
                                onAddToPlaylist = { songForPlaylistSheet = song },
                                onShowInfo = { songForInfoDialog = song }
                            )
                        }
                    }
                }
            }
        }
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
        SongInfoDialog(song = song, onDismiss = { songForInfoDialog = null })
    }
}
