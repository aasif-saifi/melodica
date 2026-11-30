package com.example.data.repository

import com.example.data.local.FavoriteDao
import com.example.data.local.FavoriteEntity
import com.example.data.local.PlaylistDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.PreferencesRepository
import com.example.data.local.RecentPlayDao
import com.example.data.local.RecentPlayEntity
import com.example.data.scanner.MediaStoreAudioScanner
import com.example.domain.model.Playlist
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.Song
import com.example.domain.model.SortOrder
import com.example.domain.model.ThemeMode
import com.example.domain.repository.MusicRepository
import com.example.domain.repository.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MusicRepositoryImpl(
    private val scanner: MediaStoreAudioScanner,
    private val playlistDao: PlaylistDao,
    private val favoriteDao: FavoriteDao,
    private val recentPlayDao: RecentPlayDao,
    private val preferencesRepository: PreferencesRepository
) : MusicRepository {

    override val playlists: Flow<List<Playlist>> =
        playlistDao.observePlaylistsWithEntries().map { rows ->
            rows.map { row ->
                Playlist(
                    id = row.playlist.id,
                    name = row.playlist.name,
                    createdAt = row.playlist.createdAt,
                    songIds = row.entries.sortedBy { it.addedAt }.map { it.songId }
                )
            }
        }

    override val favoriteSongIds: Flow<Set<Long>> =
        favoriteDao.observeFavoriteSongIds().map { it.toSet() }

    override val recentSongIds: Flow<List<Long>> =
        recentPlayDao.observeRecentSongIds()

    override val userPreferences: Flow<UserPreferences> =
        preferencesRepository.preferencesFlow

    override suspend fun scanDeviceAudio(): List<Song> = scanner.scanAudioFiles()

    override suspend fun createPlaylist(name: String): Long {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return -1L
        return playlistDao.insertPlaylist(PlaylistEntity(name = cleanName))
    }

    override suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isNotEmpty()) {
            playlistDao.renamePlaylist(playlistId, cleanName)
        }
    }

    override suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylist(playlistId)
    }

    override suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        playlistDao.addSongToPlaylist(
            PlaylistSongCrossRef(playlistId = playlistId, songId = songId)
        )
    }

    override suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }

    override suspend fun toggleFavorite(songId: Long) {
        if (favoriteDao.isFavorite(songId)) {
            favoriteDao.deleteFavorite(songId)
        } else {
            favoriteDao.insertFavorite(FavoriteEntity(songId = songId))
        }
    }

    override suspend fun recordRecentPlay(songId: Long) {
        recentPlayDao.upsertRecentPlay(RecentPlayEntity(songId = songId))
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        preferencesRepository.setThemeMode(themeMode)
    }

    override suspend fun setSortOrder(sortOrder: SortOrder) {
        preferencesRepository.setSortOrder(sortOrder)
    }

    override suspend fun savePlaybackSnapshot(songId: Long?, positionMs: Long) {
        preferencesRepository.savePlaybackSnapshot(songId, positionMs)
    }

    override suspend fun setShuffleEnabled(enabled: Boolean) {
        preferencesRepository.setShuffleEnabled(enabled)
    }

    override suspend fun setRepeatMode(repeatMode: RepeatModeOption) {
        preferencesRepository.setRepeatMode(repeatMode)
    }
}
