package com.example.data

import kotlinx.coroutines.flow.StateFlow

/**
 * Interface defining all playback control operations.
 * This is the authoritative command set for the PlaybackEngine.
 */
interface PlaybackController {
    val playbackState: StateFlow<PlaybackStateContract>
    
    fun playTrack(track: Track, context: List<Track> = emptyList())
    fun togglePlayPause()
    fun skipNext()
    fun skipPrevious()
    fun seekTo(seconds: Int)
    
    // Queue Actions
    fun addToQueue(track: Track)
    fun addAllToQueue(tracks: List<Track>)
    fun playNext(track: Track)
    fun removeFromQueue(trackId: Int)
    fun reorderQueue(fromIndex: Int, toIndex: Int)
    fun clearQueue()
    
    fun toggleShuffle()
    fun toggleRepeat()

    // EQ & DSP
    fun setHighGain(enabled: Boolean)
    fun setEqEnabled(enabled: Boolean)
    fun setAutoEqEnabled(enabled: Boolean)
    fun setEqSlider(index: Int, valDb: Float)
    fun selectEqPreset(presetName: String)
    fun loadCustomEq(name: String, sliders: List<Float>)
}
