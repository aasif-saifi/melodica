package com.example.domain.repository

import com.example.domain.model.Playlist
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.Song
import com.example.domain.model.SortOrder
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val lastPlayedSongId: Long? = null,
    val lastPlaybackPositionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF
)

interface MusicRepository {
    val playlists: Flow<List<Playlist>>
    val favoriteSongIds: Flow<Set<Long>>
    val recentSongIds: Flow<List<Long>>
    val userPreferences: Flow<UserPreferences>

    suspend fun scanDeviceAudio(): List<Song>

    suspend fun createPlaylist(name: String): Long
    suspend fun renamePlaylist(playlistId: Long, newName: String)
    suspend fun deletePlaylist(playlistId: Long)
    suspend fun addSongToPlaylist(playlistId: Long, songId: Long)
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    suspend fun toggleFavorite(songId: Long)
    suspend fun recordRecentPlay(songId: Long)

    suspend fun setThemeMode(themeMode: ThemeMode)
    suspend fun setSortOrder(sortOrder: SortOrder)
    suspend fun savePlaybackSnapshot(songId: Long?, positionMs: Long)
    suspend fun setShuffleEnabled(enabled: Boolean)
    suspend fun setRepeatMode(repeatMode: RepeatModeOption)
}
