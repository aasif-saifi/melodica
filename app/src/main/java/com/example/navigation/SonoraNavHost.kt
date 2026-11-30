package com.example.navigation

import android.annotation.SuppressLint
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.model.PlaybackState
import com.example.ui.components.MiniPlayer
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.ArtistsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SongsScreen
import com.example.ui.screens.SplashScreen
import com.example.viewmodel.MusicUiState
import com.example.viewmodel.MusicViewModel

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(HomeRoute, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelDestination(SongsRoute, "Songs", Icons.Rounded.MusicNote, Icons.Outlined.MusicNote, "nav_songs"),
    TopLevelDestination(AlbumsRoute, "Albums", Icons.Rounded.Album, Icons.Outlined.Album, "nav_albums"),
    TopLevelDestination(
        PlaylistsRoute,
        "Playlists",
        Icons.AutoMirrored.Rounded.QueueMusic,
        Icons.AutoMirrored.Outlined.QueueMusic,
        "nav_playlists"
    ),
    TopLevelDestination(FavoritesRoute, "Favorites", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_favorites")
)

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun SonoraAppShell(
    viewModel: MusicViewModel,
    uiState: MusicUiState,
    playbackState: PlaybackState,
    onRequestPermission: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isFullScreen = currentDestination?.hasRoute<SplashRoute>() == true ||
        currentDestination?.hasRoute<NowPlayingRoute>() == true

    val showMiniPlayer = !isFullScreen && playbackState.currentSong != null

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && !isFullScreen) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.hasRoute(dest.route::class)
                        } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!isFullScreen) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { mod ->
                                    if (useNavigationRail) mod.navigationBarsPadding() else mod
                                }
                        ) {
                            MiniPlayer(
                                playbackState = playbackState,
                                onOpenNowPlaying = { navController.navigate(NowPlayingRoute) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext
                            )
                            if (!useNavigationRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    topLevelDestinations.forEach { dest ->
                                        val selected = currentDestination?.hierarchy?.any {
                                            it.hasRoute(dest.route::class)
                                        } == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label) },
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                val contentBottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                val screenModifier = if (isFullScreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                }

                Box(modifier = screenModifier) {
                    NavHost(
                        navController = navController,
                        startDestination = SplashRoute,
                        enterTransition = { fadeIn() },
                        exitTransition = { fadeOut() }
                    ) {
                        composable<SplashRoute> {
                            SplashScreen(
                                onSplashFinished = {
                                    navController.navigate(HomeRoute) {
                                        popUpTo<SplashRoute> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<HomeRoute> {
                            HomeScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                bottomContentPadding = contentBottomPadding,
                                onRequestPermission = onRequestPermission,
                                onOpenPermissionSettings = onOpenPermissionSettings,
                                onRescanLibrary = viewModel::scanLibrary,
                                onNavigateToSongs = { navigateTopLevel(SongsRoute) },
                                onNavigateToAlbums = { navigateTopLevel(AlbumsRoute) },
                                onNavigateToArtists = { navController.navigate(ArtistsRoute) },
                                onNavigateToPlaylists = { navigateTopLevel(PlaylistsRoute) },
                                onNavigateToFavorites = { navigateTopLevel(FavoritesRoute) },
                                onNavigateToSearch = { navController.navigate(SearchRoute) },
                                onNavigateToSettings = { navController.navigate(SettingsRoute) },
                                onPlaySong = viewModel::playSong,
                                onShuffleAll = { viewModel.playAll(uiState.songs, shuffle = true) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onCreatePlaylistAndAdd = viewModel::createPlaylist
                            )
                        }

                        composable<SongsRoute> {
                            SongsScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                bottomContentPadding = contentBottomPadding,
                                onRequestPermission = onRequestPermission,
                                onOpenPermissionSettings = onOpenPermissionSettings,
                                onRescanLibrary = viewModel::scanLibrary,
                                onNavigateToSearch = { navController.navigate(SearchRoute) },
                                onSetSortOrder = viewModel::setSortOrder,
                                onPlaySong = viewModel::playSong,
                                onPlayAll = viewModel::playAll,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onCreatePlaylistAndAdd = viewModel::createPlaylist
                            )
                        }

                        composable<AlbumsRoute> {
                            AlbumsScreen(
                                uiState = uiState,
                                bottomContentPadding = contentBottomPadding,
                                onRequestPermission = onRequestPermission,
                                onOpenPermissionSettings = onOpenPermissionSettings,
                                onRescanLibrary = viewModel::scanLibrary,
                                onAlbumClick = { album ->
                                    navController.navigate(AlbumDetailRoute(album.id, album.name))
                                }
                            )
                        }

                        composable<AlbumDetailRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<AlbumDetailRoute>()
                            AlbumDetailScreen(
                                albumId = route.albumId,
                                albumName = route.albumName,
                                uiState = uiState,
                                playbackState = playbackState,
                                bottomContentPadding = contentBottomPadding,
                                onBack = { navController.popBackStack() },
                                onPlaySong = viewModel::playSong,
                                onPlayAll = viewModel::playAll,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onCreatePlaylistAndAdd = viewModel::createPlaylist
                            )
                        }

                        composable<ArtistsRoute> {
                            ArtistsScreen(
                                uiState = uiState,
                                bottomContentPadding = contentBottomPadding,
                                onRequestPermission = onRequestPermission,
                                onOpenPermissionSettings = onOpenPermissionSettings,
                                onRescanLibrary = viewModel::scanLibrary,
                                onArtistClick = { artist ->
                                    navController.navigate(ArtistDetailRoute(artist.name))
                                }
                            )
                        }

                        composable<ArtistDetailRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<ArtistDetailRoute>()
                            ArtistDetailScreen(
                                artistName = route.artistName,
                                uiState = uiState,
                                playbackState = playbackState,
                                bottomContentPadding = contentBottomPadding,
                                onBack = { navController.popBackStack() },
                                onPlaySong = viewModel::playSong,
                                onPlayAll = viewModel::playAll,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onCreatePlaylistAndAdd = viewModel::createPlaylist
                            )
                        }

                        composable<PlaylistsRoute> {
                            PlaylistsScreen(
                                uiState = uiState,
                                bottomContentPadding = contentBottomPadding,
                                onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onPlaylistClick = { playlist ->
                                    navController.navigate(PlaylistDetailRoute(playlist.id))
                                }
                            )
                        }

                        composable<PlaylistDetailRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<PlaylistDetailRoute>()
                            PlaylistDetailScreen(
                                playlistId = route.playlistId,
                                uiState = uiState,
                                playbackState = playbackState,
                                bottomContentPadding = contentBottomPadding,
                                onBack = { navController.popBackStack() },
                                onPlaySong = viewModel::playSong,
                                onPlayAll = viewModel::playAll,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onRemoveSongFromPlaylist = viewModel::removeSongFromPlaylist,
                                onCreatePlaylistAndAdd = viewModel::createPlaylist
                            )
                        }

                        composable<FavoritesRoute> {
                            FavoritesScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                bottomContentPadding = contentBottomPadding,
                                onPlaySong = viewModel::playSong,
                                onPlayAll = viewModel::playAll,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onCreatePlaylistAndAdd = viewModel::createPlaylist
                            )
                        }

                        composable<SearchRoute> {
                            SearchScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                bottomContentPadding = contentBottomPadding,
                                onBack = { navController.popBackStack() },
                                onQueryChange = viewModel::updateSearchQuery,
                                onPlaySong = viewModel::playSong,
                                onAlbumClick = { album ->
                                    navController.navigate(AlbumDetailRoute(album.id, album.name))
                                },
                                onArtistClick = { artist ->
                                    navController.navigate(ArtistDetailRoute(artist.name))
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onPlayNext = viewModel::playNext,
                                onAddToQueue = viewModel::addToQueue,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onCreatePlaylistAndAdd = viewModel::createPlaylist
                            )
                        }

                        composable<NowPlayingRoute>(
                            enterTransition = { slideInVertically { it } + fadeIn() },
                            exitTransition = { slideOutVertically { it } + fadeOut() }
                        ) {
                            NowPlayingScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                onBack = { navController.popBackStack() },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext,
                                onSkipPrevious = viewModel::skipPrevious,
                                onSeekTo = viewModel::seekTo,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onCycleRepeat = viewModel::cycleRepeatMode,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSelectQueueIndex = viewModel::playFromQueueIndex,
                                onSetSleepTimer = viewModel::setSleepTimer,
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onCreatePlaylistAndAdd = viewModel::createPlaylist
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                uiState = uiState,
                                playbackState = playbackState,
                                bottomContentPadding = contentBottomPadding,
                                onBack = { navController.popBackStack() },
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetSortOrder = viewModel::setSortOrder,
                                onSetSleepTimer = viewModel::setSleepTimer,
                                onRescanLibrary = viewModel::scanLibrary
                            )
                        }
                    }
                }
            }
        }
    }
}
