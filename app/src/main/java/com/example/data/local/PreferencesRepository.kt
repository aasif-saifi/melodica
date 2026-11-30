package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.SortOrder
import com.example.domain.model.ThemeMode
import com.example.domain.repository.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonoraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sonora_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.sonoraDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.DARK

        val sortOrder = prefs[Keys.SORT_ORDER]?.let { raw ->
            SortOrder.entries.firstOrNull { it.name == raw }
        } ?: SortOrder.TITLE

        val repeatMode = prefs[Keys.REPEAT_MODE]?.let { raw ->
            RepeatModeOption.entries.firstOrNull { it.name == raw }
        } ?: RepeatModeOption.OFF

        val lastSongId = prefs[Keys.LAST_SONG_ID]?.takeIf { it > 0L }

        UserPreferences(
            themeMode = theme,
            sortOrder = sortOrder,
            lastPlayedSongId = lastSongId,
            lastPlaybackPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = repeatMode
        )
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.sonoraDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun setSortOrder(sortOrder: SortOrder) {
        context.sonoraDataStore.edit { it[Keys.SORT_ORDER] = sortOrder.name }
    }

    suspend fun savePlaybackSnapshot(songId: Long?, positionMs: Long) {
        context.sonoraDataStore.edit { prefs ->
            if (songId != null && songId > 0L) {
                prefs[Keys.LAST_SONG_ID] = songId
                prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            }
        }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(repeatMode: RepeatModeOption) {
        context.sonoraDataStore.edit { it[Keys.REPEAT_MODE] = repeatMode.name }
    }
}
