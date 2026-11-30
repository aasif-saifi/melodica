package com.example

import android.app.Application
import com.example.data.local.MusicDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.MusicRepositoryImpl
import com.example.data.scanner.MediaStoreAudioScanner
import com.example.domain.repository.MusicRepository
import com.example.player.PlaybackController

class SonoraApplication : Application() {

    val database: MusicDatabase by lazy { MusicDatabase.getInstance(this) }

    val repository: MusicRepository by lazy {
        MusicRepositoryImpl(
            scanner = MediaStoreAudioScanner(this),
            playlistDao = database.playlistDao(),
            favoriteDao = database.favoriteDao(),
            recentPlayDao = database.recentPlayDao(),
            preferencesRepository = PreferencesRepository(this)
        )
    }

    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = this,
            repository = repository
        )
    }

    override fun onTerminate() {
        playbackController.release()
        super.onTerminate()
    }
}
