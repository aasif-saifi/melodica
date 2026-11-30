package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.domain.model.PlaybackState
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.SleepTimerOption
import com.example.domain.model.Song
import com.example.domain.repository.MusicRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates Media3 MediaController connection, queue management, playback state updates,
 * sleep timer countdowns, and persisting the last played track and position.
 */
class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var activeQueue: List<Song> = emptyList()
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var hasRestoredSession = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromPlayer()
            if (isPlaying) {
                startProgressUpdates()
            } else {
                stopProgressUpdates()
                persistSnapshot()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (_playbackState.value.sleepAfterCurrentTrack &&
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            ) {
                mediaController?.pause()
                _playbackState.update { it.copy(sleepAfterCurrentTrack = false) }
            }
            syncFromPlayer()
            currentSongFromPlayer()?.let { song ->
                scope.launch { repository.recordRecentPlay(song.id) }
            }
            persistSnapshot()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && _playbackState.value.sleepAfterCurrentTrack) {
                _playbackState.update { it.copy(sleepAfterCurrentTrack = false) }
            }
            syncFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromPlayer()
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    _playbackState.update { it.copy(isConnected = true) }
                    syncFromPlayer()
                    if (controller.isPlaying) {
                        startProgressUpdates()
                    }
                } catch (_: Exception) {
                    _playbackState.update { it.copy(isConnected = false) }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun restoreLastSessionIfNeeded(
        librarySongs: List<Song>,
        lastSongId: Long?,
        lastPositionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: RepeatModeOption
    ) {
        val controller = mediaController ?: return
        if (hasRestoredSession || controller.mediaItemCount > 0 || librarySongs.isEmpty()) {
            return
        }
        hasRestoredSession = true

        controller.shuffleModeEnabled = shuffleEnabled
        controller.repeatMode = repeatMode.toMedia3Mode()

        if (lastSongId != null) {
            val index = librarySongs.indexOfFirst { it.id == lastSongId }
            if (index >= 0) {
                activeQueue = librarySongs
                val mediaItems = librarySongs.map { it.toMediaItem() }
                controller.setMediaItems(mediaItems, index, lastPositionMs.coerceAtLeast(0L))
                controller.prepare()
                controller.playWhenReady = false
                syncFromPlayer()
            }
        }
    }

    fun playSong(song: Song, queue: List<Song> = listOf(song)) {
        val controller = mediaController ?: return
        val targetQueue = if (queue.any { it.id == song.id }) queue else listOf(song) + queue
        activeQueue = targetQueue
        val startIndex = targetQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)

        controller.setMediaItems(targetQueue.map { it.toMediaItem() }, startIndex, 0L)
        controller.prepare()
        controller.play()

        scope.launch { repository.recordRecentPlay(song.id) }
        syncFromPlayer()
    }

    fun playQueue(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        val controller = mediaController ?: return
        if (songs.isEmpty()) return
        activeQueue = songs
        controller.shuffleModeEnabled = shuffle
        scope.launch { repository.setShuffleEnabled(shuffle) }

        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        controller.setMediaItems(songs.map { it.toMediaItem() }, safeIndex, 0L)
        controller.prepare()
        controller.play()

        scope.launch { repository.recordRecentPlay(songs[safeIndex].id) }
        syncFromPlayer()
    }

    fun playFromQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(0)
        }
        controller.play()
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _playbackState.update { it.copy(currentPositionMs = positionMs.coerceAtLeast(0L)) }
        persistSnapshot()
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val newValue = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = newValue
        scope.launch { repository.setShuffleEnabled(newValue) }
        syncFromPlayer()
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val next = when (_playbackState.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        controller.repeatMode = next.toMedia3Mode()
        scope.launch { repository.setRepeatMode(next) }
        syncFromPlayer()
    }

    fun addToQueue(song: Song) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            playSong(song, listOf(song))
            return
        }
        activeQueue = activeQueue + song
        controller.addMediaItem(song.toMediaItem())
        syncFromPlayer()
    }

    fun playNext(song: Song) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            playSong(song, listOf(song))
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(activeQueue.size)
        val mutableQueue = activeQueue.toMutableList()
        mutableQueue.add(insertIndex, song)
        activeQueue = mutableQueue
        controller.addMediaItem(insertIndex, song.toMediaItem())
        syncFromPlayer()
    }

    fun startSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        when (option) {
            SleepTimerOption.OFF -> {
                _playbackState.update {
                    it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = false)
                }
            }
            SleepTimerOption.END_OF_TRACK -> {
                _playbackState.update {
                    it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = true)
                }
            }
            else -> {
                val totalMs = option.minutes * 60_000L
                _playbackState.update {
                    it.copy(sleepTimerRemainingMs = totalMs, sleepAfterCurrentTrack = false)
                }
                sleepTimerJob = scope.launch {
                    var remaining = totalMs
                    while (remaining > 0L) {
                        delay(1000L)
                        remaining = (remaining - 1000L).coerceAtLeast(0L)
                        _playbackState.update { it.copy(sleepTimerRemainingMs = remaining) }
                    }
                    mediaController?.pause()
                    _playbackState.update {
                        it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = false)
                    }
                }
            }
        }
    }

    fun updateLibrarySongs(songs: List<Song>) {
        // Keep queue references fresh if songs rescan
        if (activeQueue.isEmpty() && songs.isNotEmpty()) {
            val currentMediaId = mediaController?.currentMediaItem?.mediaId?.toLongOrNull()
            if (currentMediaId != null) {
                activeQueue = songs
                syncFromPlayer()
            }
        }
    }

    fun release() {
        persistSnapshot()
        stopProgressUpdates()
        sleepTimerJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var ticks = 0
            while (true) {
                val controller = mediaController ?: break
                val position = controller.currentPosition.coerceAtLeast(0L)
                val duration = controller.duration.takeIf { it > 0L }
                    ?: currentSongFromPlayer()?.durationMs
                    ?: 0L
                _playbackState.update {
                    it.copy(
                        currentPositionMs = position,
                        durationMs = duration,
                        isPlaying = controller.isPlaying
                    )
                }
                ticks++
                if (ticks % 10 == 0) {
                    persistSnapshot()
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun persistSnapshot() {
        val controller = mediaController ?: return
        val currentSong = currentSongFromPlayer() ?: return
        val position = controller.currentPosition.coerceAtLeast(0L)
        scope.launch {
            repository.savePlaybackSnapshot(currentSong.id, position)
        }
    }

    private fun currentSongFromPlayer(): Song? {
        val controller = mediaController ?: return null
        val mediaId = controller.currentMediaItem?.mediaId?.toLongOrNull() ?: return null
        return activeQueue.firstOrNull { it.id == mediaId }
    }

    private fun syncFromPlayer() {
        val controller = mediaController ?: return
        val index = controller.currentMediaItemIndex
        val currentMediaId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val currentSong = currentMediaId?.let { id -> activeQueue.firstOrNull { it.id == id } }
        val duration = controller.duration.takeIf { it > 0L } ?: currentSong?.durationMs ?: 0L

        _playbackState.update { state ->
            state.copy(
                currentSong = currentSong,
                queue = activeQueue,
                currentIndex = index,
                isPlaying = controller.isPlaying,
                currentPositionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode.toRepeatOption(),
                isConnected = true
            )
        }
    }

    private fun Song.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .apply {
                albumArtUri?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun RepeatModeOption.toMedia3Mode(): Int = when (this) {
        RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toRepeatOption(): RepeatModeOption = when (this) {
        Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
        Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
        else -> RepeatModeOption.OFF
    }
}
