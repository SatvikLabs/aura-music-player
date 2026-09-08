package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.content.ContentUris
import android.os.Handler
import android.os.Looper
import androidx.core.net.toUri
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.coroutines.resume
import kotlin.random.Random
import kotlin.math.pow

class PlaybackEngine(private val context: Context) : PlaybackController {

    private val engineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val playbackLock = Any()
    private var playbackJob: Job? = null
    private var fadeJob: Job? = null

    private var mediaPlayer: MediaPlayer? = null
    private var nextMediaPlayer: MediaPlayer? = null
    private var isPrepared = false
    private var visualizerJob: Job? = null

    // AUTHORITATIVE STATE
    private val _playbackState = MutableStateFlow(PlaybackStateContract())
    override val playbackState: StateFlow<PlaybackStateContract> = _playbackState.asStateFlow()

    // Artist memory for Auto EQ fallback
    private val artistEqMemory = mutableMapOf<String, String>()

    private var equalizer: android.media.audiofx.Equalizer? = null
    private val _visualizerBars = MutableStateFlow(List(24) { 0.1f })
    val visualizerBars: StateFlow<List<Float>> = _visualizerBars.asStateFlow()

    init {
        startVisualizerAnimation()
    }

    // --- AUTHORITATIVE COMMANDS ---

    override fun playTrack(track: Track, context: List<Track>) {
        synchronized(playbackLock) {
            val index = context.indexOfFirst { it.id == track.id }
            _playbackState.update { it.copy(
                currentTrack = track,
                backlogQueue = context,
                currentIndex = index,
                upNextQueue = emptyList(),
                currentProgSeconds = 0,
                durationSeconds = track.durationSeconds,
                isPlaying = true
            ) }
            
            applyAutoEq(track)
            playTrackReal(track)
        }
    }

    override fun togglePlayPause() {
        val currentState = _playbackState.value
        if (currentState.currentTrack == null) return

        if (currentState.isPlaying) {
            pauseWithFade()
        } else {
            resumeWithFade()
        }
    }

    override fun skipNext() {
        synchronized(playbackLock) {
            val state = _playbackState.value
            
            // Priority 1: Up Next
            if (state.upNextQueue.isNotEmpty()) {
                val nextTrack = state.upNextQueue.first()
                _playbackState.update { it.copy(upNextQueue = it.upNextQueue.drop(1)) }
                playTrackInternal(nextTrack, state.currentIndex) // Keep same index if just inserting from queue
                return
            }

            // Priority 2: Backlog (Context-aware ordering)
            if (state.backlogQueue.isNotEmpty()) {
                val nextIndex = if (state.isShuffle) {
                    val currentIdx = state.currentIndex
                    var newIdx = Random.nextInt(state.backlogQueue.size)
                    if (state.backlogQueue.size > 1 && newIdx == currentIdx) {
                        newIdx = (newIdx + 1) % state.backlogQueue.size
                    }
                    newIdx
                } else {
                    val nextIdx = state.currentIndex + 1
                    if (nextIdx < state.backlogQueue.size) {
                        nextIdx
                    } else if (state.repeatMode == RepeatMode.ALL) {
                        0 // Wrap to start
                    } else {
                        -1 // No more tracks, don't wrap
                    }
                }

                if (nextIndex != -1) {
                    val nextTrack = state.backlogQueue[nextIndex]
                    playTrackInternal(nextTrack, nextIndex)
                } else {
                    // Manual skip at the end with repeat OFF/ONE should stay on current track or stop
                    // Re-sending same track but making it stop? 
                    // Usually manual 'next' at end of list does nothing if repeat is OFF.
                }
            }
        }
    }

    override fun skipPrevious() {
        synchronized(playbackLock) {
            val state = _playbackState.value
            if (state.backlogQueue.isEmpty()) return

            val prevIndex = if (state.isShuffle) {
                Random.nextInt(state.backlogQueue.size)
            } else {
                val prevIdx = state.currentIndex - 1
                if (prevIdx >= 0) {
                    prevIdx
                } else if (state.repeatMode == RepeatMode.ALL) {
                    state.backlogQueue.size - 1 // Wrap to end
                } else {
                    -1 // No more tracks, don't wrap
                }
            }

            if (prevIndex != -1) {
                val prevTrack = state.backlogQueue[prevIndex]
                playTrackInternal(prevTrack, prevIndex)
            }
        }
    }

    override fun seekTo(seconds: Int) {
        val duration = _playbackState.value.durationSeconds
        val targetSeconds = seconds.coerceIn(0, duration)
        
        _playbackState.update { it.copy(currentProgSeconds = targetSeconds) }

        mediaPlayer?.let {
            try {
                it.seekTo(targetSeconds * 1000)
            } catch (e: Exception) { e.printStackTrace() }
        }
        updateMediaSessionState()
    }

    override fun addToQueue(track: Track) {
        _playbackState.update { it.copy(
            upNextQueue = it.upNextQueue + track
        ) }
    }

    override fun addAllToQueue(tracks: List<Track>) {
        _playbackState.update { it.copy(
            upNextQueue = it.upNextQueue + tracks
        ) }
    }

    override fun playNext(track: Track) {
        // Insert immediately after current track in priority queue
        _playbackState.update { it.copy(
            upNextQueue = listOf(track) + it.upNextQueue.filter { t -> t.id != track.id }
        ) }
    }

    override fun removeFromQueue(trackId: Int) {
        _playbackState.update { it.copy(
            upNextQueue = it.upNextQueue.filter { t -> t.id != trackId }
        ) }
    }

    override fun reorderQueue(fromIndex: Int, toIndex: Int) {
        _playbackState.update { state ->
            val list = state.upNextQueue.toMutableList()
            if (fromIndex in list.indices && toIndex in list.indices) {
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
            }
            state.copy(upNextQueue = list)
        }
    }

    override fun clearQueue() {
        _playbackState.update { it.copy(upNextQueue = emptyList()) }
    }

    override fun toggleShuffle() {
        _playbackState.update { it.copy(isShuffle = !it.isShuffle) }
    }

    override fun toggleRepeat() {
        synchronized(playbackLock) {
            val nextMode = when (_playbackState.value.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.OFF
            }
            _playbackState.update { it.copy(repeatMode = nextMode) }
            mediaPlayer?.isLooping = (nextMode == RepeatMode.ONE)
            updateMediaSessionState()
        }
    }

    // --- EQ & DSP ---

    override fun setHighGain(enabled: Boolean) {
        _playbackState.update { it.copy(isHighGain = enabled) }
    }

    override fun setEqEnabled(enabled: Boolean) {
        _playbackState.update { it.copy(eqEnabled = enabled) }
        equalizer?.enabled = enabled
        if (enabled) {
            mediaPlayer?.audioSessionId?.let { setupEqualizer(it) }
        } else {
            releaseEqualizer()
        }
    }

    override fun setAutoEqEnabled(enabled: Boolean) {
        _playbackState.update { it.copy(autoEqEnabled = enabled) }
        if (enabled) {
            _playbackState.value.currentTrack?.let { applyAutoEq(it) }
        }
    }

    override fun setEqSlider(index: Int, valDb: Float) {
        val sliders = _playbackState.value.eqSliders.toMutableList()
        if (index in sliders.indices) {
            sliders[index] = valDb
        }
        _playbackState.update { it.copy(autoEqEnabled = false, eqSliders = sliders, activeEqProfile = "Manual") }
        
        if (index == 0) {
            applyPreamp(valDb)
        } else {
            val eq = equalizer
            if (eq != null) {
                val bandIndex = index - 1
                if (bandIndex < eq.numberOfBands) {
                    val milliBels = (valDb * 100).toInt().toShort()
                    eq.setBandLevel(bandIndex.toShort(), milliBels)
                }
            }
        }
    }

    private fun applyPreamp(valDb: Float) {
        // Map -12dB..12dB to a linear gain factor
        val gain = 10f.pow(valDb / 20f)
        try {
            mediaPlayer?.setVolume(gain, gain)
            nextMediaPlayer?.setVolume(gain, gain)
        } catch (_: Exception) {}
    }

    override fun selectEqPreset(presetName: String) {
        val sliders = getSlidersForPreset(presetName)
        _playbackState.update { it.copy(activeEqProfile = presetName, eqSliders = sliders) }
        applySlidersToEqualizer(sliders)
        
        // Remember this artist's choice
        _playbackState.value.currentTrack?.let {
            artistEqMemory[it.artist] = presetName
        }
    }

    override fun loadCustomEq(name: String, sliders: List<Float>) {
        _playbackState.update { it.copy(activeEqProfile = name, eqSliders = sliders) }
        applySlidersToEqualizer(sliders)
        
        _playbackState.value.currentTrack?.let {
            artistEqMemory[it.artist] = name
        }
    }

    // --- INTERNAL PLAYBACK LOGIC ---

    private fun playTrackInternal(track: Track, index: Int) {
        synchronized(playbackLock) {
            _playbackState.update { it.copy(
                currentTrack = track,
                currentIndex = index,
                currentProgSeconds = 0,
                durationSeconds = track.durationSeconds,
                isPlaying = true
            ) }
            applyAutoEq(track)
            playTrackReal(track)
        }
    }

    private fun playTrackReal(track: Track) {
        playbackJob?.cancel()
        releaseAllPlayers()
        isPrepared = false

        if (track.contentUri.isNotBlank()) {
            try {
                val mp = MediaPlayer()
                mediaPlayer = mp
                mp.setDataSource(context, track.contentUri.toUri())
                mp.setOnPreparedListener { preparedMp ->
                    synchronized(playbackLock) {
                        if (mp != mediaPlayer) {
                            try { preparedMp.release() } catch (_: Exception) {}
                            return@synchronized
                        }
                        isPrepared = true
                        if (_playbackState.value.eqEnabled) {
                            setupEqualizer(preparedMp.audioSessionId)
                        }
                        // Re-apply preamp when the new player is ready
                        applyPreamp(_playbackState.value.eqSliders.firstOrNull() ?: 0f)
                        mp.isLooping = (_playbackState.value.repeatMode == RepeatMode.ONE)
                        resumeWithFade()
                        prepareNextTrack()
                    }
                }
                setupCompletionListener(mp)
                mp.prepareAsync()
            } catch (e: Exception) {
                e.printStackTrace()
                startSimulationPlayback(track)
            }
        } else {
            startSimulationPlayback(track)
        }
        
        updateMediaSessionState()
        
        engineScope.launch(Dispatchers.IO) {
            updateTrackArt(track)
            withContext(Dispatchers.Main) {
                updateMediaSessionState()
            }
        }
    }

    private fun setupCompletionListener(mp: MediaPlayer) {
        mp.setOnCompletionListener { compMp ->
            synchronized(playbackLock) {
                if (mp != mediaPlayer) return@synchronized
                
                val state = _playbackState.value
                if (state.repeatMode == RepeatMode.ONE) {
                    return@synchronized // Native isLooping handles this
                }

                val hasNext = state.upNextQueue.isNotEmpty() || (state.backlogQueue.isNotEmpty() && (state.currentIndex < state.backlogQueue.size - 1 || state.repeatMode == RepeatMode.ALL))
                
                if (!hasNext) {
                    _playbackState.update { it.copy(isPlaying = false) }
                    updateMediaSessionState()
                    return@synchronized
                }

                val nextTrack: Track
                if (state.upNextQueue.isNotEmpty()) {
                    nextTrack = state.upNextQueue.first()
                    _playbackState.update { 
                        it.copy(
                            upNextQueue = it.upNextQueue.drop(1),
                            currentTrack = nextTrack,
                            currentProgSeconds = 0,
                            durationSeconds = nextTrack.durationSeconds,
                            isPlaying = true
                        ) 
                    }
                } else {
                    val nextIndex = if (state.isShuffle) {
                        var newIdx = Random.nextInt(state.backlogQueue.size)
                        if (state.backlogQueue.size > 1 && newIdx == state.currentIndex) {
                            newIdx = (newIdx + 1) % state.backlogQueue.size
                        }
                        newIdx
                    } else {
                        (state.currentIndex + 1) % state.backlogQueue.size
                    }
                    nextTrack = state.backlogQueue[nextIndex]
                    _playbackState.update { 
                        it.copy(
                            currentTrack = nextTrack,
                            currentIndex = nextIndex,
                            currentProgSeconds = 0,
                            durationSeconds = nextTrack.durationSeconds,
                            isPlaying = true
                        ) 
                    }
                }

                applyAutoEq(nextTrack)

                if (nextMediaPlayer != null) {
                    // Seamless gapless handoff
                    mediaPlayer = nextMediaPlayer
                    nextMediaPlayer = null
                    
                    val newMp = mediaPlayer!!
                    isPrepared = true
                    newMp.isLooping = (_playbackState.value.repeatMode == RepeatMode.ONE)
                    if (_playbackState.value.eqEnabled) {
                        setupEqualizer(newMp.audioSessionId)
                    }
                    
                    setupCompletionListener(newMp)
                    resumeWithFade()
                    prepareNextTrack()
                    
                    updateMediaSessionState()
                    engineScope.launch(Dispatchers.IO) {
                        updateTrackArt(nextTrack)
                        withContext(Dispatchers.Main) {
                            updateMediaSessionState()
                        }
                    }
                } else {
                    playTrackReal(nextTrack)
                }
            }
        }
    }

    private fun releaseAllPlayers() {
        synchronized(playbackLock) {
            fadeJob?.cancel()
            releaseEqualizer()
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {}
            mediaPlayer = null
            try {
                nextMediaPlayer?.stop()
                nextMediaPlayer?.release()
            } catch (_: Exception) {}
            nextMediaPlayer = null
        }
    }

    private fun prepareNextTrack() {
        val state = _playbackState.value
        val nextTrack = state.upNextQueue.firstOrNull() 
            ?: run {
                val backlog = state.backlogQueue
                if (backlog.isNotEmpty() && state.currentIndex != -1) {
                    val nextIndex = (state.currentIndex + 1)
                    if (nextIndex < backlog.size) {
                        backlog.getOrNull(nextIndex)
                    } else if (state.repeatMode == RepeatMode.ALL) {
                        backlog.getOrNull(0)
                    } else null
                } else null
            }
        
        if (nextTrack != null && nextTrack.contentUri.isNotBlank()) {
            try {
                val nmp = MediaPlayer()
                nmp.setDataSource(context, nextTrack.contentUri.toUri())
                nmp.setOnPreparedListener { 
                    mediaPlayer?.setNextMediaPlayer(it)
                    nextMediaPlayer = it
                }
                nmp.prepareAsync()
            } catch (_: Exception) {}
        }
    }

    private fun resumeWithFade() {
        _playbackState.update { it.copy(isPlaying = true) }
        mediaPlayer?.let { mp ->
            mp.start()
            startProgressTracker(_playbackState.value.durationSeconds)
            fadeVolume(mp, 0f, 1f, 500)
        }
        updateMediaSessionState()
    }

    private fun pauseWithFade() {
        mediaPlayer?.let { mp ->
            fadeVolume(mp, 1f, 0f, 500) {
                mp.pause()
                _playbackState.update { it.copy(isPlaying = false) }
                playbackJob?.cancel()
                updateMediaSessionState()
            }
        }
    }

    private fun fadeVolume(mp: MediaPlayer, from: Float, to: Float, duration: Long, onEnd: (() -> Unit)? = null) {
        fadeJob?.cancel()
        fadeJob = engineScope.launch {
            val steps = 20
            val interval = duration / steps
            for (i in 0..steps) {
                val vol = from + (to - from) * (i.toFloat() / steps)
                try { mp.setVolume(vol, vol) } catch (_: Exception) {}
                delay(interval)
            }
            onEnd?.invoke()
        }
    }

    private fun applyAutoEq(track: Track) {
        if (!_playbackState.value.autoEqEnabled) return

        val genre = track.genre.lowercase()
        val targetPreset = when {
            genre.contains("rock") -> "Rock"
            genre.contains("metal") -> "Metal"
            genre.contains("hip") || genre.contains("rap") -> "Hip-Hop"
            genre.contains("jazz") -> "Jazz"
            genre.contains("classical") -> "Classical"
            genre.contains("pop") -> "Pop"
            genre.contains("electronic") || genre.contains("edm") -> "Electronic"
            artistEqMemory.containsKey(track.artist) -> artistEqMemory[track.artist]!!
            else -> "Neutral"
        }

        _playbackState.update { it.copy(activeEqProfile = targetPreset) }
        applySlidersToEqualizer(getSlidersForPreset(targetPreset))
    }

    private fun getSlidersForPreset(name: String): List<Float> {
        return when (name) {
            "Neutral" -> listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
            "Studio" -> listOf(0f, 2f, 1f, 0f, -1f, 1f, 2f, 1f, 2f, 3f, 2f)
            "Warm" -> listOf(0f, 3f, 3f, 2f, 0f, -1f, 0f, -1f, -1f, -2f, -2f)
            "Bass Boost" -> listOf(0f, 6f, 5f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)
            "Rock" -> listOf(0f, 3f, 2f, 0f, -1f, 1f, 2f, 3f, 3f, 2f, 1f)
            "Metal" -> listOf(0f, 4f, 2f, -2f, -1f, 0f, 2f, 4f, 4f, 2f, 1f)
            "Hip-Hop" -> listOf(0f, 5f, 4f, 1f, 0f, -1f, 0f, 1f, 2f, 3f, 4f)
            "Jazz" -> listOf(0f, 2f, 1f, 0f, 1f, 2f, 1f, 0f, 1f, 2f, 3f)
            "Pop" -> listOf(0f, -1f, 0f, 2f, 3f, 1f, 0f, -1f, -1f, 0f, 0f)
            "Electronic" -> listOf(0f, 5f, 4f, 0f, -2f, -1f, 2f, 4f, 5f, 5f, 4f)
            else -> List(11) { 0f }
        }
    }

    private fun setupEqualizer(audioSessionId: Int) {
        try {
            releaseEqualizer()
            val eq = android.media.audiofx.Equalizer(0, audioSessionId)
            eq.enabled = true
            equalizer = eq
            applySlidersToEqualizer(_playbackState.value.eqSliders)
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun applySlidersToEqualizer(sliders: List<Float>) {
        if (sliders.isNotEmpty()) {
            applyPreamp(sliders[0])
        }
        val eq = equalizer ?: return
        try {
            val numBands = eq.numberOfBands.toInt()
            for (i in 0 until numBands) {
                val sliderIndex = i + 1
                if (sliderIndex < sliders.size) {
                    val milliBels = (sliders[sliderIndex] * 100).toInt().toShort()
                    eq.setBandLevel(i.toShort(), milliBels)
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun releaseEqualizer() {
        try { equalizer?.release() } catch (_: Exception) {}
        equalizer = null
    }

    // Spectrum Analysis for Visualizer
    private fun startVisualizerAnimation() {
        visualizerJob?.cancel()
        visualizerJob = engineScope.launch {
            while (true) {
                delay(75)
                val state = _playbackState.value
                _visualizerBars.update { current ->
                    List(current.size) { index ->
                        if (state.isPlaying) {
                            val gainFactor = if (state.isHighGain) 1.35f else 0.85f
                            val rnd = Random.nextFloat() * 0.4f + 0.2f
                            val osc = kotlin.math.sin((System.currentTimeMillis() / 150.0) + index).toFloat() * 0.2f + 0.5f
                            (rnd * osc * gainFactor).coerceIn(0.05f, 1.0f)
                        } else {
                            (current[index] * 0.8f).coerceAtLeast(0.05f)
                        }
                    }
                }
            }
        }
    }

    // --- MEDIASESSION & SYSTEM ---

    private var mediaSession: MediaSession? = null
    val sessionToken: MediaSession.Token? get() = mediaSession?.sessionToken
    var currentTrackArt: Bitmap? = null
        private set

    fun initMediaSession() {
        if (mediaSession != null) return
        mediaSession = MediaSession(context, "AuraMusicPlayer").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { togglePlayPause() }
                override fun onPause() { togglePlayPause() }
                override fun onSkipToNext() { skipNext() }
                override fun onSkipToPrevious() { skipPrevious() }
                override fun onSeekTo(pos: Long) { seekTo((pos / 1000).toInt()) }
            })
            isActive = true
        }
    }

    private fun updateTrackArt(track: Track) {
        currentTrackArt?.recycle()
        currentTrackArt = null
        val cacheFile = java.io.File(context.cacheDir, "album_art_${track.id}.jpg")
        val rawBitmap = if (cacheFile.exists()) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(cacheFile.absolutePath, options)
            options.inSampleSize = calculateInSampleSize(options, 512, 512)
            options.inJustDecodeBounds = false
            BitmapFactory.decodeFile(cacheFile.absolutePath, options)
        } else {
            track.albumId?.let { albId ->
                try {
                    val uri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albId)
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                    options.inSampleSize = calculateInSampleSize(options, 512, 512)
                    options.inJustDecodeBounds = false
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                } catch (_: Exception) { null }
            }
        }
        currentTrackArt = rawBitmap?.let { src ->
            val scaled = Bitmap.createScaledBitmap(src, 192, 192, true)
            if (scaled != src) src.recycle()
            scaled
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun updateMediaSessionState() {
        val state = _playbackState.value
        val track = state.currentTrack ?: return

        val metadataBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, track.durationSeconds * 1000L)

        currentTrackArt?.let { metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it) }
        mediaSession?.setMetadata(metadataBuilder.build())

        val stateBuilder = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or 
                PlaybackState.ACTION_PAUSE or 
                PlaybackState.ACTION_SKIP_TO_NEXT or 
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or 
                PlaybackState.ACTION_SEEK_TO
            )
            .setState(
                if (state.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, 
                state.currentProgSeconds * 1000L, 
                if (state.isPlaying) 1.0f else 0.0f
            )
        
        // Add custom repeat/shuffle actions if needed, or rely on bundle
        // For standard MediaSession, repeat/shuffle are often handled via setExtras or custom actions

        mediaSession?.setPlaybackState(stateBuilder.build())

        // Sync to foreground service
        val intent = android.content.Intent(context, com.example.AuraMediaService::class.java).apply {
            action = if (state.isPlaying) "ACTION_START" else "ACTION_UPDATE"
            putExtra("track_title", track.title)
            putExtra("track_artist", track.artist)
            putExtra("is_playing", state.isPlaying)
        }
        try {
            if (state.isPlaying) context.startForegroundService(intent) else context.startService(intent)
        } catch (_: Exception) {}
        
        updateWidget()
    }

    private fun updateWidget() {
        val intent = android.content.Intent(context, com.example.AuraWidgetProvider::class.java).apply {
            action = "android.appwidget.action.APPWIDGET_UPDATE"
        }
        val ids = android.appwidget.AppWidgetManager.getInstance(context)
            .getAppWidgetIds(android.content.ComponentName(context, com.example.AuraWidgetProvider::class.java))
        intent.putExtra("appWidgetIds", ids)
        context.sendBroadcast(intent)
    }

    private fun startProgressTracker(durationSeconds: Int) {
        playbackJob?.cancel()
        playbackJob = engineScope.launch {
            while (true) {
                delay(250) // High frequency polling for smooth UI
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        val currentSec = mp.currentPosition / 1000
                        val newSec = currentSec.coerceAtMost(durationSeconds)
                        _playbackState.update { state ->
                            if (state.currentProgSeconds != newSec) state.copy(currentProgSeconds = newSec)
                            else state
                        }
                    }
                }
            }
        }
    }

    private fun startSimulationPlayback(track: Track) {
        playbackJob?.cancel()
        playbackJob = engineScope.launch {
            while (true) {
                delay(1000)
                val nextSec = _playbackState.value.currentProgSeconds + 1
                if (nextSec >= track.durationSeconds) {
                    _playbackState.update { it.copy(isPlaying = false, currentProgSeconds = 0) }
                    skipNext()
                    break
                } else {
                    _playbackState.update { state -> 
                        if (state.currentProgSeconds != nextSec) state.copy(currentProgSeconds = nextSec)
                        else state
                    }
                }
            }
        }
    }

    fun release() {
        playbackJob?.cancel()
        visualizerJob?.cancel()
        releaseAllPlayers()
        mediaSession?.release()
    }
}
