package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FavoriteEntity
import com.example.data.local.MusicDatabase
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.RecentPlayEntity
import com.example.ui.components.formatAudioCodec
import com.example.ui.components.formatDuration
import com.example.ui.components.formatFileSize
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SonoraMusicTest {

    private lateinit var database: MusicDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, MusicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun playlist_crud_and_song_membership() = runTest {
        val dao = database.playlistDao()
        val playlistId = dao.insertPlaylist(PlaylistEntity(name = "Night Drive"))
        assertTrue(playlistId > 0)

        dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId = playlistId, songId = 101L))
        dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId = playlistId, songId = 202L))

        var playlists = dao.observePlaylistsWithEntries().first()
        assertEquals(1, playlists.size)
        assertEquals("Night Drive", playlists.first().playlist.name)
        assertEquals(2, playlists.first().entries.size)

        dao.renamePlaylist(playlistId, "Late Night Mix")
        dao.removeSongFromPlaylist(playlistId, 101L)

        playlists = dao.observePlaylistsWithEntries().first()
        assertEquals("Late Night Mix", playlists.first().playlist.name)
        assertEquals(listOf(202L), playlists.first().entries.map { it.songId })

        dao.deletePlaylist(playlistId)
        playlists = dao.observePlaylistsWithEntries().first()
        assertTrue(playlists.isEmpty())
    }

    @Test
    fun favorites_and_recent_plays_persist() = runTest {
        val favoriteDao = database.favoriteDao()
        val recentDao = database.recentPlayDao()

        assertFalse(favoriteDao.isFavorite(42L))
        favoriteDao.insertFavorite(FavoriteEntity(songId = 42L))
        assertTrue(favoriteDao.isFavorite(42L))

        recentDao.upsertRecentPlay(RecentPlayEntity(songId = 42L, playedAt = 1000L))
        recentDao.upsertRecentPlay(RecentPlayEntity(songId = 99L, playedAt = 2000L))

        val recents = recentDao.observeRecentSongIds().first()
        assertEquals(listOf(99L, 42L), recents)

        favoriteDao.deleteFavorite(42L)
        assertFalse(favoriteDao.isFavorite(42L))
    }

    @Test
    fun formatters_render_readable_metadata() {
        assertEquals("3:05", formatDuration(185_000L))
        assertEquals("1:01:05", formatDuration(3_665_000L))
        assertEquals("4.5 MB", formatFileSize((4.5 * 1024 * 1024).toLong()))
        assertEquals("FLAC", formatAudioCodec("audio/flac", "/storage/emulated/0/Music/track.flac"))
        assertEquals("M4A", formatAudioCodec("audio/mp4", "/storage/emulated/0/Music/track.m4a"))
    }
}
