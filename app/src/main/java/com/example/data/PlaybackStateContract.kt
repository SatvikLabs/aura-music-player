package com.example.data

enum class RepeatMode {
    OFF,
    ONE,
    ALL
}

/**
 * Single authoritative source of truth for the entire playback system.
 */
data class PlaybackStateContract(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val currentProgSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val isHighGain: Boolean = false,
    val eqEnabled: Boolean = false,
    val activeEqProfile: String = "Neutral",
    val upNextQueue: List<Track> = emptyList(),
    val backlogQueue: List<Track> = emptyList(), // Context-based tracks (album, playlist, etc.)
    val currentIndex: Int = -1,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val autoEqEnabled: Boolean = true,
    val eqSliders: List<Float> = List(11) { 0f }
)
