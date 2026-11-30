package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.example.ui.components.PermissionGateView
import com.example.ui.components.SongInfoDialog
import com.example.ui.components.SongListItem
import com.example.viewmodel.MusicUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumsScreen(
    uiState: MusicUiState,
    bottomContentPadding: PaddingValues,
    onRequestPermission: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onRescanLibrary: () -> Unit,
    onAlbumClick: (Album) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Albums", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${uiState.albums.size} albums",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

        if (uiState.albums.isEmpty()) {
            EmptyLibraryView(
                title = "No Albums Yet",
                message = "Your local audio albums will appear here once tracks are scanned.",
                onRescan = onRescanLibrary,
                modifier = Modifier.padding(bottomContentPadding)
            )
            return@Column
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(uiState.albums, key = { "${it.id}_${it.name}" }) { album ->
                Card(
                    onClick = { onAlbumClick(album) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.testTag("album_card_${album.id}")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        AlbumArtwork(
                            artUri = album.artUri,
                            contentDescription = "Cover for ${album.name}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = album.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${album.artist} • ${album.songCount} tracks",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    albumId: Long,
    albumName: String,
    uiState: MusicUiState,
    playbackState: PlaybackState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onCreatePlaylistAndAdd: (String, Long) -> Unit
) {
    val albumSongs = remember(uiState.songs, albumId, albumName) {
        uiState.songs.filter { it.albumId == albumId && it.album == albumName }
            .sortedBy { it.trackNumber }
    }
    val artUri = albumSongs.firstNotNullOfOrNull { it.albumArtUri }
    val artistName = albumSongs.firstOrNull()?.artist ?: "Unknown Artist"

    var songForPlaylistSheet by remember { mutableStateOf<Song?>(null) }
    var songForInfoDialog by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(albumName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtwork(
                        artUri = artUri,
                        contentDescription = "Album art for $albumName",
                        modifier = Modifier.size(116.dp),
                        shape = RoundedCornerShape(20.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = albumName,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${albumSongs.size} tracks",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlayAll(albumSongs, false) },
                        enabled = albumSongs.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play")
                    }
                    FilledTonalButton(
                        onClick = { onPlayAll(albumSongs, true) },
                        enabled = albumSongs.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
            }

            items(albumSongs, key = { it.id }) { song ->
                SongListItem(
                    song = song,
                    isCurrentSong = playbackState.currentSong?.id == song.id,
                    isPlaying = playbackState.isPlaying,
                    isFavorite = song.id in uiState.favoriteIds,
                    onClick = { onPlaySong(song, albumSongs) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onAddToPlaylist = { songForPlaylistSheet = song },
                    onShowInfo = { songForInfoDialog = song }
                )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistsScreen(
    uiState: MusicUiState,
    bottomContentPadding: PaddingValues,
    onRequestPermission: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onRescanLibrary: () -> Unit,
    onArtistClick: (Artist) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Artists", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${uiState.artists.size} artists",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

        if (uiState.artists.isEmpty()) {
            EmptyLibraryView(
                title = "No Artists Found",
                message = "Artists from your device audio library will appear here.",
                onRescan = onRescanLibrary,
                modifier = Modifier.padding(bottomContentPadding)
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(uiState.artists, key = { it.name }) { artist ->
                Card(
                    onClick = { onArtistClick(artist) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("artist_card_${artist.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (artist.artUri != null) {
                            AlbumArtwork(
                                artUri = artist.artUri,
                                contentDescription = "Artwork for ${artist.name}",
                                modifier = Modifier.size(56.dp),
                                shape = CircleShape
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${artist.albumCount} albums  •  ${artist.songCount} tracks",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(
    artistName: String,
    uiState: MusicUiState,
    playbackState: PlaybackState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onCreatePlaylistAndAdd: (String, Long) -> Unit
) {
    val artistSongs = remember(uiState.songs, artistName) {
        uiState.songs.filter { it.artist == artistName }
    }

    var songForPlaylistSheet by remember { mutableStateOf<Song?>(null) }
    var songForInfoDialog by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(artistName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onPlayAll(artistSongs, false) },
                enabled = artistSongs.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play All")
            }
            FilledTonalButton(
                onClick = { onPlayAll(artistSongs, true) },
                enabled = artistSongs.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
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
                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(artistSongs, key = { it.id }) { song ->
                SongListItem(
                    song = song,
                    isCurrentSong = playbackState.currentSong?.id == song.id,
                    isPlaying = playbackState.isPlaying,
                    isFavorite = song.id in uiState.favoriteIds,
                    onClick = { onPlaySong(song, artistSongs) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onAddToPlaylist = { songForPlaylistSheet = song },
                    onShowInfo = { songForInfoDialog = song }
                )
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
