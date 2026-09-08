package com.example.data

import android.content.Context

class AppContainer(private val context: Context) {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(context) }
    val libraryRepository: LibraryRepository by lazy { LibraryRepository(database.songDao()) }
    val playlistRepository: PlaylistRepository by lazy { PlaylistRepository(database.songDao()) }
    val equalizerRepository: EqualizerRepository by lazy { EqualizerRepository(database.customEqPresetDao()) }
    val playbackEngine: PlaybackEngine by lazy { PlaybackEngine(context) }
}
