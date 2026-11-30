package com.example.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose route definitions.
 */
@Serializable
object SplashRoute

@Serializable
object HomeRoute

@Serializable
object SongsRoute

@Serializable
object AlbumsRoute

@Serializable
data class AlbumDetailRoute(val albumId: Long, val albumName: String)

@Serializable
object ArtistsRoute

@Serializable
data class ArtistDetailRoute(val artistName: String)

@Serializable
object PlaylistsRoute

@Serializable
data class PlaylistDetailRoute(val playlistId: Long)

@Serializable
object FavoritesRoute

@Serializable
object SearchRoute

@Serializable
object NowPlayingRoute

@Serializable
object SettingsRoute
