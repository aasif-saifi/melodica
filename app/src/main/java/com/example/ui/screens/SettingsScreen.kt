package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.PlaybackState
import com.example.domain.model.SleepTimerOption
import com.example.domain.model.SortOrder
import com.example.domain.model.ThemeMode
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.SortOrderSheet
import com.example.ui.components.formatDuration
import com.example.viewmodel.MusicUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MusicUiState,
    playbackState: PlaybackState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetSortOrder: (SortOrder) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onRescanLibrary: () -> Unit
) {
    var showSortSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Settings", style = MaterialTheme.typography.headlineMedium) },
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
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Choose dark, light, or follow device theme",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = uiState.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = {
                                        Text(
                                            when (mode) {
                                                ThemeMode.SYSTEM -> "System"
                                                ThemeMode.DARK -> "Dark"
                                                ThemeMode.LIGHT -> "Light"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("theme_chip_${mode.name}")
                                )
                            }
                        }
                    }
                }
            }

            // Playback & Library Controls
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column {
                        val timerLabel = when {
                            playbackState.sleepTimerRemainingMs > 0L ->
                                "Active: ${formatDuration(playbackState.sleepTimerRemainingMs)} remaining"
                            playbackState.sleepAfterCurrentTrack ->
                                "Active: Pauses after current track"
                            else -> "Off"
                        }
                        ListItem(
                            headlineContent = { Text("Sleep Timer") },
                            supportingContent = { Text(timerLabel) },
                            leadingContent = {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            },
                            modifier = Modifier
                                .clickable { showSleepTimerSheet = true }
                                .testTag("settings_sleep_timer")
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                        ListItem(
                            headlineContent = { Text("Default Song Sort") },
                            supportingContent = { Text(uiState.sortOrder.label) },
                            leadingContent = {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            modifier = Modifier
                                .clickable { showSortSheet = true }
                                .testTag("settings_sort_order")
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                        ListItem(
                            headlineContent = { Text("Rescan Device Audio") },
                            supportingContent = {
                                Text(
                                    if (uiState.isScanning) "Scanning..." else "${uiState.songs.size} tracks indexed"
                                )
                            },
                            leadingContent = {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            },
                            modifier = Modifier
                                .clickable(onClick = onRescanLibrary)
                                .testTag("settings_rescan")
                        )
                    }
                }
            }

            // Formats & App Info
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column {
                        ListItem(
                            headlineContent = { Text("Supported Formats") },
                            supportingContent = { Text("MP3, WAV, AAC, M4A, FLAC, OGG, OPUS") },
                            leadingContent = {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Sonora Audio Engine") },
                            supportingContent = { Text("Media3 ExoPlayer • 100% Offline • v1.0") },
                            leadingContent = {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        SortOrderSheet(
            currentOrder = uiState.sortOrder,
            onSelectOrder = onSetSortOrder,
            onDismiss = { showSortSheet = false }
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            playbackState = playbackState,
            onSelectOption = onSetSleepTimer,
            onDismiss = { showSleepTimerSheet = false }
        )
    }
}
