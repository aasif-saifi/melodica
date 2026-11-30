package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.PlaybackState
import com.example.domain.model.Playlist
import com.example.domain.model.SleepTimerOption
import com.example.domain.model.Song
import com.example.domain.model.SortOrder
import com.example.domain.model.ThemeMode
import com.example.domain.repository.MusicRepository
import com.example.domain.repository.UserPreferences
import com.example.player.PlaybackController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MusicUiState(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val favoriteSongs: List<Song> = emptyList(),
    val recentlyPlayed: List<Song> = emptyList(),
    val searchQuery: String = "",
    val searchSongs: List<Song> = emptyList(),
    val searchAlbums: List<Album> = emptyList(),
    val searchArtists: List<Artist> = emptyList(),
    val hasAudioPermission: Boolean = false,
    val isScanning: Boolean = false,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val themeMode: ThemeMode = ThemeMode.DARK
)

private data class LibraryRawState(
    val songs: List<Song>,
    val hasPermission: Boolean,
    val isScanning: Boolean,
    val searchQuery: String
)

class MusicViewModel(
    private val repository: MusicRepository,
    private val playbackController: PlaybackController
) : ViewModel() {

    private val rawSongs = MutableStateFlow<List<Song>>(emptyList())
    private val hasAudioPermission = MutableStateFlow(false)
    private val isScanning = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")

    val playbackState: StateFlow<PlaybackState> = playbackController.playbackState

    private val rawStateFlow = combine(
        rawSongs,
        hasAudioPermission,
        isScanning,
        searchQuery
    ) { songs, permission, scanning, query ->
        LibraryRawState(songs, permission, scanning, query)
    }

    val uiState: StateFlow<MusicUiState> = combine(
        rawStateFlow,
        repository.playlists,
        repository.favoriteSongIds,
        repository.recentSongIds,
        repository.userPreferences
    ) { raw, playlists, favoriteIds, recentIds, prefs ->
        buildUiState(raw, playlists, favoriteIds, recentIds, prefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MusicUiState()
    )

    init {
        playbackController.connect()
        viewModelScope.launch {
            combine(
                rawSongs,
                repository.userPreferences,
                playbackController.playbackState
            ) { songs, prefs, playback ->
                Triple(songs, prefs, playback.isConnected)
            }.collect { (songs, prefs, isConnected) ->
                if (isConnected && songs.isNotEmpty()) {
                    playbackController.restoreLastSessionIfNeeded(
                        librarySongs = sortSongs(songs, prefs.sortOrder),
                        lastSongId = prefs.lastPlayedSongId,
                        lastPositionMs = prefs.lastPlaybackPositionMs,
                        shuffleEnabled = prefs.shuffleEnabled,
                        repeatMode = prefs.repeatMode
                    )
                }
            }
        }
    }

    fun onPermissionStatusChanged(granted: Boolean) {
        val previous = hasAudioPermission.value
        hasAudioPermission.value = granted
        if (granted && (!previous || rawSongs.value.isEmpty())) {
            scanLibrary()
        }
    }

    fun scanLibrary() {
        if (!hasAudioPermission.value || isScanning.value) return
        viewModelScope.launch {
            isScanning.value = true
            val scanned = repository.scanDeviceAudio()
            rawSongs.value = scanned
            playbackController.updateLibrarySongs(scanned)
            isScanning.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch {
            repository.setSortOrder(order)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    // Playback actions
    fun playSong(song: Song, queue: List<Song> = uiState.value.songs) {
        playbackController.playSong(song, queue)
    }

    fun playAll(songs: List<Song>, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val startIndex = if (shuffle) songs.indices.random() else 0
        playbackController.playQueue(songs, startIndex = startIndex, shuffle = shuffle)
    }

    fun playFromQueueIndex(index: Int) = playbackController.playFromQueueIndex(index)
    fun togglePlayPause() = playbackController.togglePlayPause()
    fun skipNext() = playbackController.skipNext()
    fun skipPrevious() = playbackController.skipPrevious()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun addToQueue(song: Song) = playbackController.addToQueue(song)
    fun playNext(song: Song) = playbackController.playNext(song)
    fun setSleepTimer(option: SleepTimerOption) = playbackController.startSleepTimer(option)

    // Favorites & Playlists
    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            repository.toggleFavorite(songId)
        }
    }

    fun createPlaylist(name: String, initialSongId: Long? = null) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (id > 0L && initialSongId != null) {
                repository.addSongToPlaylist(id, initialSongId)
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, songId)
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    private fun buildUiState(
        raw: LibraryRawState,
        playlists: List<Playlist>,
        favoriteIds: Set<Long>,
        recentIds: List<Long>,
        prefs: UserPreferences
    ): MusicUiState {
        val sortedSongs = sortSongs(raw.songs, prefs.sortOrder)
        val songMap = raw.songs.associateBy { it.id }

        val albums = raw.songs
            .groupBy { it.albumId to it.album }
            .map { (key, group) ->
                val first = group.first()
                Album(
                    id = key.first,
                    name = key.second,
                    artist = first.artist,
                    songCount = group.size,
                    artUri = group.firstNotNullOfOrNull { it.albumArtUri }
                )
            }
            .sortedBy { it.name.lowercase() }

        val artists = raw.songs
            .groupBy { it.artist }
            .map { (artistName, group) ->
                Artist(
                    name = artistName,
                    albumCount = group.map { it.album }.distinct().size,
                    songCount = group.size,
                    artUri = group.firstNotNullOfOrNull { it.albumArtUri }
                )
            }
            .sortedBy { it.name.lowercase() }

        val favoriteSongs = sortedSongs.filter { it.id in favoriteIds }
        val recentlyPlayed = recentIds.mapNotNull { songMap[it] }

        val query = raw.searchQuery.trim()
        val matchingSongs = if (query.isEmpty()) {
            emptyList()
        } else {
            sortedSongs.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true)
            }
        }
        val matchingAlbums = if (query.isEmpty()) {
            emptyList()
        } else {
            albums.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true)
            }
        }
        val matchingArtists = if (query.isEmpty()) {
            emptyList()
        } else {
            artists.filter { it.name.contains(query, ignoreCase = true) }
        }

        return MusicUiState(
            songs = sortedSongs,
            albums = albums,
            artists = artists,
            playlists = playlists,
            favoriteIds = favoriteIds,
            favoriteSongs = favoriteSongs,
            recentlyPlayed = recentlyPlayed,
            searchQuery = raw.searchQuery,
            searchSongs = matchingSongs,
            searchAlbums = matchingAlbums,
            searchArtists = matchingArtists,
            hasAudioPermission = raw.hasPermission,
            isScanning = raw.isScanning,
            sortOrder = prefs.sortOrder,
            themeMode = prefs.themeMode
        )
    }

    private fun sortSongs(songs: List<Song>, order: SortOrder): List<Song> {
        return when (order) {
            SortOrder.TITLE -> songs.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> songs.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortOrder.ALBUM -> songs.sortedWith(compareBy({ it.album.lowercase() }, { it.trackNumber }, { it.title.lowercase() }))
            SortOrder.DATE_ADDED -> songs.sortedByDescending { it.dateAddedSec }
        }
    }

    class Factory(
        private val repository: MusicRepository,
        private val playbackController: PlaybackController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MusicViewModel(repository, playbackController) as T
        }
    }
}
