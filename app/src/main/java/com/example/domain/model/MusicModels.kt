package com.example.domain.model

/**
 * Core audio track representation scanned from the device's MediaStore.
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val dateAddedSec: Long,
    val contentUri: String,
    val albumArtUri: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val filePath: String,
    val trackNumber: Int = 0
)

/**
 * Aggregated album metadata derived from device audio tracks.
 */
data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val songCount: Int,
    val artUri: String?
)

/**
 * Aggregated artist metadata derived from device audio tracks.
 */
data class Artist(
    val name: String,
    val albumCount: Int,
    val songCount: Int,
    val artUri: String?
)

/**
 * User-created playlist persisted in Room with ordered song IDs.
 */
data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val songIds: List<Long>
)

enum class SortOrder(val label: String) {
    TITLE("Title (A-Z)"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DATE_ADDED("Date Added")
}

enum class RepeatModeOption(val label: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    DARK("Midnight Dark"),
    LIGHT("Daylight Alabaster")
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Off", 0),
    MIN_15("15 minutes", 15),
    MIN_30("30 minutes", 30),
    MIN_45("45 minutes", 45),
    MIN_60("60 minutes", 60),
    END_OF_TRACK("End of current track", -1)
}

/**
 * Immutable snapshot of active Media3 playback and timer state.
 */
data class PlaybackState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepAfterCurrentTrack: Boolean = false,
    val isConnected: Boolean = false
)
