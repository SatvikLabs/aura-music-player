package com.example.viewmodel

import android.app.Application
import com.example.WidgetRotationTracker
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SampleOfflineTracks
import com.example.data.Track
import com.example.util.AuraPalette
import com.example.util.ColorExtractor
import androidx.core.net.toUri
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

// Navigation Tabs Enum
enum class AuraTab {
    FOLDERS, DISCOGRAPHY, NOW_PLAYING, EQ, PLAYLISTS
}

// Session Journal log representation
data class DiaryEntry(
    val id: Int,
    val trackTitle: String,
    val artist: String,
    val headphoneUsed: String,
    val notes: String,
    val date: String,
)

// Simulated folder directory elements
data class FolderItem(
    val name: String,
    val isFolder: Boolean,
    val associatedTrackId: Int? = null,
    val size: String = "",
)

data class PlayerUiState(
    val currentTab: AuraTab = AuraTab.FOLDERS,
    val currentTrack: Track = SampleOfflineTracks[0],
    val isPlaying: Boolean = false,
    val currentProgSeconds: Int = 0,
    val isHighGain: Boolean = true,
    val eqEnabled: Boolean = true,
    val selectedEqPreset: String = "FLAC NEUTRAL",
    val eqSliders: List<Float> = List(11) { 0f },
    val activePalette: AuraPalette = ColorExtractor.extractPaletteFromGenerator(1),
    val queueList: List<Track> = emptyList(),
    
    // Playback loop configurations
    val isShuffle: Boolean = false,
    val isRepeat: Boolean = false,

    // Metadata Workbench tag editor state
    val tracksList: List<Track> = SampleOfflineTracks,
    val workbenchSelectedTrackId: Int = 1,
    val editTitle: String = "Cosmic Girl",
    val editArtist: String = "Jamiroquai",
    val editGenre: String = "Acid Jazz / Electronic",

    // Folder browsing (from Step 1)
    val foldersMap: Map<String, List<Track>> = emptyMap(),
    val selectedFolder: String? = null,
    val selectedFolderSongs: List<Track> = emptyList(),
    val selectedFolderArtistSongs: List<Track> = emptyList(),
    val selectedFolderAlbumSongs: List<Track> = emptyList(),

    // Playlists (from Step 3)
    val playlistsList: List<com.example.data.PlaylistEntity> = emptyList(),
    val activePlaylistId: Long? = null,
    val selectedGenre: String? = null,
    val distinctGenres: List<String> = emptyList(),
    val playlistSongs: List<Track> = emptyList(),
    val customPresetsList: List<com.example.data.CustomEqPreset> = emptyList(),

    // Session Diary states
    val diaryList: List<DiaryEntry> = listOf(
        DiaryEntry(1, "Cosmic Girl", "Jamiroquai", "Sennheiser HD600", "Exceptional instrument separation and stereo depth. Tube stage added perfect analog thickness.", "June 18, 2026"),
        DiaryEntry(2, "Behind Blue Eyes", "Limp Bizkit", "KZ ZSN Pro X IEMs", "Tight bass snap, slightly hot treble. Adjusted the 14KHz slider down by 3dB.", "June 17, 2026")
    ),
    val inputDiaryTrack: String = "",
    val inputDiaryHeadphone: String = "Moondrop Aria",
    val inputDiaryNotes: String = "",

    // Folder browser states
    val folderPath: String = "/storage/emulated/0/Music/IEM-FLAC",
    val folderList: List<FolderItem> = listOf(
        FolderItem(".. (parent directory)", isFolder = true),
        FolderItem("96kHz Masters", isFolder = true),
        FolderItem("Demos & Live Recordings", isFolder = true),
        FolderItem("Cosmic Girl.flac", isFolder = false, associatedTrackId = 1, size = "138.2 MB"),
        FolderItem("Behind Blue Eyes.flac", isFolder = false, associatedTrackId = 2, size = "91.4 MB"),
        FolderItem("Stan.flac", isFolder = false, associatedTrackId = 3, size = "282.6 MB"),
        FolderItem("Numb.flac", isFolder = false, associatedTrackId = 4, size = "31.3 MB")
    ),

    // Headphone pairing targets
    val selectedHeadphoneProfile: String = "Sennheiser HD600 Base",
    val autoEqProfileQuery: String = "",

    // Aura-Link state
    val isAuraLinkActive: Boolean = true,
    val auroraLinkLogs: List<String> = listOf(
        "[INFO] Aura-Link portal initiated successfully.",
        "[PORTAL] Access link ready: http://192.168.1.142:8080/",
        "[SYS] Listening on port 8080 for incoming FLAC drops...",
        "[RECEIVE] Connected laptop browser standard stream (Safari Mac)."
    ),

    // Karaoke synchronized lyrics provider
    val lyricsList: List<Pair<Int, String>> = listOf(
        0 to "[AURA Losless Lyrics Sync Mode]",
        3 to "I'm going nineteen-seventy-nine in my head",
        10 to "I've got a Cosmic Girl on the wind",
        16 to "She's just a Cosmic Girl from another galaxy",
        24 to "My heart's at zero gravity, send me up",
        30 to "Can you feel the high resolution vibes?",
        40 to "[Instrumental dynamic synthesizer solo]",
        55 to "Scanning through the space and frequencies",
        70 to "Sending lossless FLAC straight through the wire"
    )
)

class AuraPlayerViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        var currentTrack: Track? = null
        var isPlaying: Boolean = false
        var sessionToken: android.media.session.MediaSession.Token? = null
        var instance: AuraPlayerViewModel? = null
    }

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private var mediaSession: android.media.session.MediaSession? = null

    private var playbackJob: Job? = null
    private var visualizerJob: Job? = null

    // Real MediaPlayer & Equalizer references
    private var mediaPlayer: android.media.MediaPlayer? = null
    private var equalizer: android.media.audiofx.Equalizer? = null
    private var isPrepared = false
    private var playOnPrepared = true

    // 24 visualizer frequencies (levels 0.0 to 1.0)
    private val _visualizerBars = MutableStateFlow(List(24) { 0.1f })
    val visualizerBars: StateFlow<List<Float>> = _visualizerBars.asStateFlow()

    private val db = com.example.data.AppDatabase.getDatabase(application)
    private val songDao = db.songDao()

    init {
        instance = this
        startVisualizerAnimation()
        // Try scanning real tracks when viewmodel is started
        tryScanningEarly()
        observeDb()
        initMediaSession()
    }

    private fun initMediaSession() {
        val context = getApplication<Application>()
        mediaSession = android.media.session.MediaSession(context, "AuraMusicPlayer").apply {
            setCallback(object : android.media.session.MediaSession.Callback() {
                override fun onPlay() {
                    togglePlayPause()
                }
                override fun onPause() {
                    togglePlayPause()
                }
                override fun onSkipToNext() {
                    skipNext()
                }
                override fun onSkipToPrevious() {
                    skipPrevious()
                }
                override fun onSeekTo(pos: Long) {
                    seekTo((pos / 1000).toInt())
                }
            })
            isActive = true
        }
        sessionToken = mediaSession?.sessionToken
    }

    private fun updateMediaSession() {
        val track = _uiState.value.currentTrack
        val isPlaying = _uiState.value.isPlaying
        val currentProgSeconds = _uiState.value.currentProgSeconds

        Companion.currentTrack = track
        Companion.isPlaying = isPlaying

        val metadataBuilder = android.media.MediaMetadata.Builder()
            .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(android.media.MediaMetadata.METADATA_KEY_ARTIST, track.artist)
            .putString(android.media.MediaMetadata.METADATA_KEY_ALBUM, track.album)
            .putLong(android.media.MediaMetadata.METADATA_KEY_DURATION, track.durationSeconds * 1000L)

        val cacheFile = java.io.File(getApplication<Application>().cacheDir, "album_art_${track.id}.jpg")
        if (cacheFile.exists()) {
            try {
                val rawBitmap = android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath)
                if (rawBitmap != null) {
                    val scaled = android.graphics.Bitmap.createScaledBitmap(rawBitmap, 192, 192, true)
                    metadataBuilder.putBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART, scaled)
                    if (scaled != rawBitmap) {
                        rawBitmap.recycle()
                    }
                }
            } catch (e: java.lang.Exception) {
                e.printStackTrace()
            }
        }
        mediaSession?.setMetadata(metadataBuilder.build())

        val stateBuilder = android.media.session.PlaybackState.Builder()
            .setActions(
                android.media.session.PlaybackState.ACTION_PLAY or
                android.media.session.PlaybackState.ACTION_PAUSE or
                android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT or
                android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                android.media.session.PlaybackState.ACTION_SEEK_TO
            )
            .setState(
                if (isPlaying) android.media.session.PlaybackState.STATE_PLAYING else android.media.session.PlaybackState.STATE_PAUSED,
                currentProgSeconds * 1000L,
                if (isPlaying) 1.0f else 0.0f
            )
        mediaSession?.setPlaybackState(stateBuilder.build())

        val context = getApplication<Application>()
        val serviceIntent = android.content.Intent(context, com.example.AuraMediaService::class.java).apply {
            action = if (isPlaying) "ACTION_START" else "ACTION_UPDATE"
            putExtra("track_title", track.title)
            putExtra("track_artist", track.artist)
            putExtra("is_playing", isPlaying)
        }
        try {
            if (isPlaying) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }

        updateWidget()
    }

    fun updateWidget() {
        val context = getApplication<Application>()
        val intent = android.content.Intent(context, com.example.AuraWidgetProvider::class.java).apply {
            action = android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val ids = android.appwidget.AppWidgetManager.getInstance(context)
            .getAppWidgetIds(android.content.ComponentName(context, com.example.AuraWidgetProvider::class.java))
        intent.putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        context.sendBroadcast(intent)
    }

    private fun observeDb() {
        viewModelScope.launch {
            songDao.getAllSongs().collect { songEntities ->
                if (songEntities.isEmpty()) {
                    // Seed the database with SampleOfflineTracks so folders and songs are immediately interactive
                    val seedEntities = SampleOfflineTracks.map { track ->
                        val folder = when (track.id) {
                            1 -> "Acid Jazz"
                            2 -> "Alternative"
                            3 -> "Classic Rap"
                            4 -> "Alternative"
                            5 -> "Electronic"
                            else -> "Ambient"
                        }
                        com.example.data.SongEntity.fromTrack(track.copy(parentFolder = folder))
                    }
                    songDao.insertSongs(seedEntities)
                } else {
                    val tracks = songEntities.map { it.toTrack() }
                    val folders = tracks.groupBy { it.parentFolder }
                    _uiState.update { state ->
                        val updatedPlaylistSongs = if (state.selectedGenre != null) {
                            tracks.filter { it.genre.equals(state.selectedGenre, ignoreCase = true) }
                        } else state.playlistSongs
                        state.copy(
                            tracksList = tracks,
                            foldersMap = folders,
                            selectedFolderSongs = state.selectedFolder?.let { folders[it] } ?: emptyList(),
                            playlistSongs = updatedPlaylistSongs
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            songDao.getAllPlaylists().collect { playlists ->
                _uiState.update { state ->
                    state.copy(playlistsList = playlists)
                }
            }
        }

        viewModelScope.launch {
            songDao.getDistinctGenres().collect { genres ->
                _uiState.update { state ->
                    state.copy(distinctGenres = genres)
                }
            }
        }

        viewModelScope.launch {
            db.customEqPresetDao().getAllPresets().collect { presets ->
                _uiState.update { state ->
                    state.copy(customPresetsList = presets)
                }
            }
        }
    }

    private fun tryScanningEarly() {
        val context = getApplication<Application>()
        val hasPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_MEDIA_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (hasPermission) {
            scanDeviceTracks()
        }
    }

    fun playTrack(track: Track) {
        selectTrack(track)
    }

    // Folders Selection
    fun selectFolder(folderName: String) {
        _uiState.update { state ->
            val songs = state.foldersMap[folderName] ?: emptyList()
            state.copy(
                selectedFolder = folderName,
                selectedFolderSongs = songs
            )
        }
    }

    fun clearSelectedFolder() {
        _uiState.update { state ->
            state.copy(
                selectedFolder = null,
                selectedFolderSongs = emptyList()
            )
        }
    }

    // Playlists Selection & Mutation (Room)
    fun selectPlaylist(playlistId: Long) {
        _uiState.update { state ->
            state.copy(activePlaylistId = playlistId)
        }
        viewModelScope.launch {
            songDao.getSongsForPlaylist(playlistId).collect { songEntities ->
                val songs = songEntities.map { it.toTrack() }
                _uiState.update { state ->
                    if (state.activePlaylistId == playlistId) {
                        state.copy(playlistSongs = songs)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun clearSelectedPlaylist() {
        _uiState.update { state ->
            state.copy(
                activePlaylistId = null,
                selectedGenre = null,
                playlistSongs = emptyList()
            )
        }
    }

    fun selectGenre(genre: String?) {
        _uiState.update { state ->
            val songs = if (genre != null) {
                state.tracksList.filter { it.genre.equals(genre, ignoreCase = true) }
            } else {
                emptyList()
            }
            state.copy(
                selectedGenre = genre,
                activePlaylistId = null,
                playlistSongs = songs
            )
        }
    }

    fun createPlaylist(name: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val entity = com.example.data.PlaylistEntity(name = name)
            val resultId = songDao.insertPlaylist(entity)
            onResult(resultId > 0)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, songId: Long, onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            songDao.addSongToPlaylist(playlistId, songId)
            val playlistName = _uiState.value.playlistsList.find { it.id == playlistId }?.name ?: "Playlist"
            onResult(playlistName)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            songDao.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun addTracksToPlaylist(playlistId: Long, songIds: List<Long>, onResult: (String, Int) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            songIds.forEach { songId ->
                songDao.addSongToPlaylist(playlistId, songId)
            }
            val playlistName = _uiState.value.playlistsList.find { it.id == playlistId }?.name ?: "Playlist"
            onResult(playlistName, songIds.size)
        }
    }

    fun addToQueue(track: Track) {
        _queue.update { currentQueue ->
            val filtered = currentQueue.filterNot { it.id == track.id }
            filtered + track
        }
        _uiState.update { it.copy(queueList = _queue.value) }
        updateMediaSession()
    }

    fun playNext(track: Track) {
        _queue.update { currentQueue ->
            val filtered = currentQueue.filterNot { it.id == track.id }
            listOf(track) + filtered
        }
        _uiState.update { it.copy(queueList = _queue.value) }
        updateMediaSession()
    }

    fun removeFromQueue(trackId: Int) {
        _queue.update { currentQueue ->
            currentQueue.filterNot { it.id == trackId }
        }
        _uiState.update { it.copy(queueList = _queue.value) }
        updateMediaSession()
    }

    fun clearQueue() {
        _queue.update { emptyList() }
        _uiState.update { it.copy(queueList = emptyList()) }
        updateMediaSession()
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        _queue.update { currentQueue ->
            val list = currentQueue.toMutableList()
            if (fromIndex in list.indices && toIndex in list.indices) {
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
            }
            list
        }
        _uiState.update { it.copy(queueList = _queue.value) }
        updateMediaSession()
    }

    fun scanDeviceTracks() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val context = getApplication<Application>()
            val contentResolver = context.contentResolver
            val uri = android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val selection = "${android.provider.MediaStore.Audio.Media.IS_MUSIC} != 0"
            val projection = arrayOf(
                android.provider.MediaStore.Audio.Media._ID,
                android.provider.MediaStore.Audio.Media.TITLE,
                android.provider.MediaStore.Audio.Media.ARTIST,
                android.provider.MediaStore.Audio.Media.DURATION,
                android.provider.MediaStore.Audio.Media.SIZE,
                android.provider.MediaStore.Audio.Media.DATA,
                android.provider.MediaStore.Audio.Media.ALBUM_ID,
                android.provider.MediaStore.Audio.Media.ALBUM
            )

            val scannedTracks = mutableListOf<Track>()
            try {
                val cursor = contentResolver.query(uri, projection, selection, null, null)
                if (cursor != null) {
                    val idCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.ARTIST)
                    val durationCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.DURATION)
                    val sizeCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.SIZE)
                    val dataCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.DATA)
                    val albumIdCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.ALBUM_ID)
                    val albumCol = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.ALBUM)

                    var localId = 100 // separate ID space from sample tracks
                    while (cursor.moveToNext()) {
                        val mediaId = cursor.getLong(idCol)
                        val trackUri = android.content.ContentUris.withAppendedId(uri, mediaId).toString()

                        val title = cursor.getString(titleCol) ?: "Unknown Track"
                        val artist = cursor.getString(artistCol) ?: "Unknown Artist"
                        val durationMs = cursor.getLong(durationCol)
                        val durationSec = if (durationMs > 0) (durationMs / 1000).toInt() else 240

                        val sizeBytes = cursor.getLong(sizeCol)
                        val sizeMb = if (sizeBytes > 0) String.format(java.util.Locale.US, "%.1f MB", sizeBytes / (1024f * 1024f)) else "Unknown"

                        val filePath = cursor.getString(dataCol) ?: ""
                        val parentFolder = try {
                            val file = java.io.File(filePath)
                            file.parentFile?.name ?: "Unknown"
                        } catch (_: Exception) {
                            "Unknown"
                        }

                        val albumIdVal = if (!cursor.isNull(albumIdCol)) cursor.getLong(albumIdCol) else null
                        val albumRaw = cursor.getString(albumCol)
                        val album = if (albumRaw.isNullOrBlank()) "Unknown Album" else albumRaw

                        // If albumId query is null (or even if we want to fallback), cache embedded art
                        if (albumIdVal == null) {
                            val retriever = android.media.MediaMetadataRetriever()
                            try {
                                retriever.setDataSource(context, trackUri.toUri())
                                val artBytes = retriever.embeddedPicture
                                if (artBytes != null) {
                                    val cacheFile = java.io.File(context.cacheDir, "album_art_$localId.jpg")
                                    cacheFile.writeBytes(artBytes)
                                }
                            } catch (_: Exception) {
                                // ignore
                            } finally {
                                retriever.release()
                            }
                        }

                        scannedTracks.add(
                            Track(
                                id = localId,
                                title = title,
                                artist = artist,
                                durationSeconds = durationSec,
                                sampleRate = "44.1 kHz",
                                bitDepth = "16 bit",
                                bitrate = "1411 kbps",
                                fileSize = sizeMb,
                                genre = "Device Audio",
                                contentUri = trackUri,
                                albumId = albumIdVal,
                                parentFolder = parentFolder,
                                album = album
                            )
                        )
                        localId++
                    }
                    cursor.close()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            if (scannedTracks.isNotEmpty()) {
                // Save to DB
                val songEntities = scannedTracks.map { com.example.data.SongEntity.fromTrack(it) }
                songDao.insertSongs(songEntities)
            }
        }
    }

    fun selectTab(tab: AuraTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectTrack(track: Track) {
        WidgetRotationTracker.reset()
        val lyrics = getLyricsForTrack(track.id)

        _uiState.update { state ->
            state.copy(
                currentTrack = track,
                currentProgSeconds = 0,
                activePalette = ColorExtractor.getPaletteForTrack(getApplication(), track),
                lyricsList = lyrics,
                isPlaying = true // select triggers play automatically!
            )
        }
        playTrackReal(track)
    }

    private fun playTrackReal(track: Track) {
        playbackJob?.cancel()
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        equalizer?.release()
        equalizer = null
        isPrepared = false
        playOnPrepared = true

        if (track.contentUri.isNotBlank()) {
            val context = getApplication<Application>()
            try {
                val mp = android.media.MediaPlayer()
                mediaPlayer = mp
                mp.setDataSource(context, track.contentUri.toUri())
                mp.setOnPreparedListener { preparedMp ->
                    isPrepared = true
                    if (playOnPrepared) {
                        setupEqualizer(preparedMp.audioSessionId)
                        preparedMp.start()
                        _uiState.update { it.copy(isPlaying = true) }
                        startRealPlaybackProgressTracker()
                        updateMediaSession()
                    } else {
                        preparedMp.pause()
                        _uiState.update { it.copy(isPlaying = false) }
                        updateMediaSession()
                    }
                }
                mp.setOnCompletionListener {
                    skipNext()
                }
                mp.prepareAsync()
            } catch (e: Exception) {
                e.printStackTrace()
                // Fail-safe: fallback to simulated track playback
                startSimulationPlayback(track)
            }
        } else {
            // Simulated track playback
            startSimulationPlayback(track)
        }
    }

    fun togglePlayPause() {
        val playing = !_uiState.value.isPlaying
        _uiState.update { it.copy(isPlaying = playing) }

        val mp = mediaPlayer
        if (mp != null) {
            if (isPrepared) {
                if (playing) {
                    try {
                        mp.start()
                        startRealPlaybackProgressTracker()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                } else {
                    try {
                        mp.pause()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    playbackJob?.cancel()
                }
            } else {
                playOnPrepared = playing
            }
        } else {
            if (playing) {
                startSimulationPlayback(_uiState.value.currentTrack)
            } else {
                playbackJob?.cancel()
            }
        }
        updateMediaSession()
    }

    fun skipNext() {
        val state = _uiState.value
        if (state.isRepeat) {
            seekTo(0)
            val mp = mediaPlayer
            if (mp != null && isPrepared) {
                mp.start()
                _uiState.update { it.copy(isPlaying = true, currentProgSeconds = 0) }
            } else {
                startSimulationPlayback(state.currentTrack)
            }
            updateMediaSession()
            return
        }
        val upcomingQueue = _queue.value
        if (upcomingQueue.isNotEmpty()) {
            val nextTrack = upcomingQueue.first()
            _queue.update { it.drop(1) }
            _uiState.update { it.copy(queueList = _queue.value) }
            selectTrack(nextTrack)
        } else {
            val tracks = state.tracksList
            if (tracks.isEmpty()) return
            val currentIndex = tracks.indexOfFirst { it.id == state.currentTrack.id }
            val nextTrack = if (state.isShuffle) {
                tracks[Random.nextInt(tracks.size)]
            } else {
                val nextIdx = if (currentIndex != -1) (currentIndex + 1) % tracks.size else 0
                tracks[nextIdx]
            }
            selectTrack(nextTrack)
        }
    }

    fun skipPrevious() {
        val tracks = _uiState.value.tracksList
        if (tracks.isEmpty()) return
        val currentIndex = tracks.indexOfFirst { it.id == _uiState.value.currentTrack.id }
        val prevTrack = if (currentIndex > 0) {
            tracks[currentIndex - 1]
        } else {
            tracks[tracks.size - 1]
        }
        selectTrack(prevTrack)
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(isShuffle = !it.isShuffle) }
    }

    fun toggleRepeat() {
        _uiState.update { it.copy(isRepeat = !it.isRepeat) }
    }

    fun seekTo(seconds: Int) {
        val targetSeconds = seconds.coerceIn(0, _uiState.value.currentTrack.durationSeconds)
        _uiState.update { it.copy(currentProgSeconds = targetSeconds) }

        val mp = mediaPlayer
        if (mp != null) {
            try {
                mp.seekTo(targetSeconds * 1000)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun toggleHighGain() {
        _uiState.update { it.copy(isHighGain = !it.isHighGain) }
    }

    fun toggleEq() {
        val isEnabled = !_uiState.value.eqEnabled
        _uiState.update { it.copy(eqEnabled = isEnabled) }
        equalizer?.enabled = isEnabled

        val mp = mediaPlayer
        if ((mp != null) && isEnabled) {
            setupEqualizer(mp.audioSessionId)
        } else if (!isEnabled) {
            equalizer?.release()
            equalizer = null
        }
    }

    fun updateEqSlider(index: Int, valDb: Float) {
        _uiState.update { state ->
            val updated = state.eqSliders.toMutableList()
            updated[index] = valDb.coerceIn(-12f, 12f)
            state.copy(eqSliders = updated, selectedEqPreset = "CUSTOM")
        }

        val eq = equalizer
        if (eq != null) {
            try {
                if (index > 0) {
                    val bandIndex = index - 1
                    if (bandIndex < eq.numberOfBands) {
                        val milliBels = (valDb * 100).toInt().coerceIn(
                            eq.bandLevelRange[0].toInt(),
                            eq.bandLevelRange[1].toInt()
                        ).toShort()
                        eq.setBandLevel(bandIndex.toShort(), milliBels)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun selectEqPreset(presetName: String) {
        val targetSliders = when (presetName) {
            "FLAC NEUTRAL", "Flat" -> List(11) { 0f }
            "KZ Castor (Harman Target)" -> listOf(0f, 3.5f, 4f, 2.5f, 0.5f, -0.5f, 0f, 2f, 4.5f, 5f, 3f)
            "IEM BOOST" -> listOf(2f, 3f, 4f, 1.5f, -1f, 0.5f, 2f, 3.5f, 5f, 4f, 3f)
            "TUBE WARMTH" -> listOf(4f, 5f, 4f, 2.5f, 1f, 0f, -1f, -1.5f, -2f, -1f, 0f)
            "BASS MONSTER" -> listOf(6f, 10f, 9f, 6.5f, 3f, 0.5f, -1f, -2f, -1f, 1f, 2f)
            "VOCAL PRESENCE" -> listOf(-1f, -2f, -1.5f, 0f, 2.5f, 5f, 6f, 4.5f, 3f, 1f, 0f)
            else -> List(11) { 0f }
        }

        _uiState.update { state ->
            state.copy(
                selectedEqPreset = presetName,
                eqSliders = targetSliders
            )
        }

        // Apply all bands to real equalizer if initialized
        val eq = equalizer
        if (eq != null) {
            try {
                val numBands = eq.numberOfBands.toInt()
                for (i in 0 until numBands) {
                    val sliderIndex = i + 1
                    if (sliderIndex < targetSliders.size) {
                        val milliBels = (targetSliders[sliderIndex] * 100).toInt().coerceIn(
                            eq.bandLevelRange[0].toInt(),
                            eq.bandLevelRange[1].toInt()
                        ).toShort()
                        eq.setBandLevel(i.toShort(), milliBels)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun extractColorsFromArt(bitmap: android.graphics.Bitmap?, trackId: Int) {
        val palette = if (bitmap != null) {
            ColorExtractor.extractPaletteFromBitmap(bitmap)
        } else {
            ColorExtractor.extractPaletteFromGenerator(trackId)
        }
        _uiState.update { state ->
            state.copy(activePalette = palette)
        }
    }

    fun loadSongsByArtistInFolder(folder: String, artist: String) {
        viewModelScope.launch {
            songDao.getSongsByArtistInFolder(folder, artist).collect { entities ->
                _uiState.update { state ->
                    state.copy(selectedFolderArtistSongs = entities.map { it.toTrack() })
                }
            }
        }
    }

    fun loadSongsByAlbumInFolder(folder: String, album: String) {
        viewModelScope.launch {
            songDao.getSongsByAlbumInFolder(folder, album).collect { entities ->
                _uiState.update { state ->
                    state.copy(selectedFolderAlbumSongs = entities.map { it.toTrack() })
                }
            }
        }
    }

    fun saveCustomPreset(name: String, sliders: List<Float>) {
        if (sliders.size < 11) return
        viewModelScope.launch {
            val entity = com.example.data.CustomEqPreset(
                name = name,
                band0 = sliders[1],
                band1 = sliders[2],
                band2 = sliders[3],
                band3 = sliders[4],
                band4 = sliders[5],
                band5 = sliders[6],
                band6 = sliders[7],
                band7 = sliders[8],
                band8 = sliders[9],
                band9 = sliders[10]
            )
            db.customEqPresetDao().insertPreset(entity)
        }
    }

    fun deleteCustomPreset(id: Long) {
        viewModelScope.launch {
            db.customEqPresetDao().deletePreset(id)
        }
    }

    fun loadCustomPreset(preset: com.example.data.CustomEqPreset) {
        val sliders = listOf(
            0.0f,
            preset.band0,
            preset.band1,
            preset.band2,
            preset.band3,
            preset.band4,
            preset.band5,
            preset.band6,
            preset.band7,
            preset.band8,
            preset.band9
        )
        _uiState.update { state ->
            state.copy(
                eqSliders = sliders,
                selectedEqPreset = preset.name
            )
        }
        val eq = equalizer
        if (eq != null) {
            try {
                val numBands = eq.numberOfBands.toInt()
                val values = listOf(
                    preset.band0, preset.band1, preset.band2, preset.band3, preset.band4,
                    preset.band5, preset.band6, preset.band7, preset.band8, preset.band9
                )
                for (i in 0 until numBands) {
                    if (i < values.size) {
                        val dbVal = values[i]
                        val milliBels = (dbVal * 100).toInt().coerceIn(
                            eq.bandLevelRange[0].toInt(),
                            eq.bandLevelRange[1].toInt()
                        ).toShort()
                        eq.setBandLevel(i.toShort(), milliBels)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // AutoEQ profiling search
    fun updateAutoEqQuery(q: String) {
        _uiState.update { it.copy(autoEqProfileQuery = q) }
    }

    fun applyHeadphoneProfile(profile: String) {
        _uiState.update { it.copy(selectedHeadphoneProfile = profile) }
        val dynamicSliders = when {
            profile.contains("Sennheiser") -> listOf(1f, 1.5f, 1.2f, 0f, -0.5f, 1f, 2f, 2.5f, 1.8f, 1.2f, 0.5f)
            profile.contains("Moondrop") -> listOf(4f, 3f, 1.5f, 0f, 0.5f, 2f, 4f, 5f, 3.5f, 2.5f, 1.5f)
            profile.contains("Sony") -> listOf(7f, 6f, 4.5f, 2f, -0.5f, -1f, 1f, 2f, 3f, 2f, 1.5f)
            else -> List(11) { 0f }
        }
        _uiState.update { state ->
            state.copy(
                eqSliders = dynamicSliders,
                selectedEqPreset = "AUTOEQ_TARGET"
            )
        }

        // Apply all bands to real equalizer if initialized
        val eq = equalizer
        if (eq != null) {
            try {
                val numBands = eq.numberOfBands.toInt()
                for (i in 0 until numBands) {
                    if (i < dynamicSliders.size) {
                        val milliBels = (dynamicSliders[i] * 100).toInt().coerceIn(
                            eq.bandLevelRange[0].toInt(),
                            eq.bandLevelRange[1].toInt()
                        ).toShort()
                        eq.setBandLevel(i.toShort(), milliBels)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Simulated/Real toggles and tags
    fun selectWorkbenchTrack(trackId: Int) {}
    fun updateEditTitle(t: String) {}
    fun updateEditArtist(a: String) {}
    fun updateEditGenre(g: String) {}
    fun saveWorkbenchChanges() {}
    fun updateDiaryTrack(t: String) {}
    fun updateDiaryHeadphone(h: String) {}
    fun updateDiaryNotes(n: String) {}
    fun addDiaryEntry() {}
    fun deleteDiaryEntry(id: Int) {}

    // Folder traverse
    fun traverseFolder(item: FolderItem) {
        if (item.associatedTrackId != null) {
            val track = _uiState.value.tracksList.find { it.id == item.associatedTrackId }
            if (track != null) {
                selectTrack(track)
                _uiState.update { it.copy(currentTab = AuraTab.NOW_PLAYING) }
            }
        }
    }

    fun triggerSimulatedFlacDrop(fileName: String, sizeMb: Double) {}

    private fun setupEqualizer(audioSessionId: Int) {
        if (!_uiState.value.eqEnabled) return
        try {
            val eq = android.media.audiofx.Equalizer(0, audioSessionId)
            eq.enabled = true
            
            val numBands = eq.numberOfBands.toInt()
            val sliders = _uiState.value.eqSliders
            for (i in 0 until numBands) {
                if (i < sliders.size) {
                    val dbValue = sliders[i]
                    val milliBels = (dbValue * 100).toInt().coerceIn(
                        eq.bandLevelRange[0].toInt(),
                        eq.bandLevelRange[1].toInt()
                    ).toShort()
                    eq.setBandLevel(i.toShort(), milliBels)
                }
            }
            equalizer = eq
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startSimulationPlayback(track: Track) {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { state ->
                    val nextSec = state.currentProgSeconds + 1
                    if (nextSec >= state.currentTrack.durationSeconds) {
                        if (state.isRepeat) {
                            state.copy(currentProgSeconds = 0)
                        } else {
                            if (state.queueList.isNotEmpty()) {
                                val nextTrack = state.queueList.first()
                                val updatedQueue = state.queueList.drop(1)
                                viewModelScope.launch {
                                    _uiState.update { it.copy(queueList = updatedQueue) }
                                    selectTrack(nextTrack)
                                }
                                state
                            } else {
                                val currentIndex = state.tracksList.indexOfFirst { it.id == state.currentTrack.id }
                                val nextTrack = if (state.isShuffle) {
                                    state.tracksList[Random.nextInt(state.tracksList.size)]
                                } else {
                                    val nextIdx = if (currentIndex != -1) (currentIndex + 1) % state.tracksList.size else 0
                                    state.tracksList[nextIdx]
                                }
                                viewModelScope.launch {
                                    selectTrack(nextTrack)
                                }
                                state
                            }
                        }
                    } else {
                        state.copy(currentProgSeconds = nextSec)
                    }
                }
            }
        }
    }

    private fun startRealPlaybackProgressTracker() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (true) {
                delay(500)
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        if (mp.isPlaying) {
                            val currentSec = mp.currentPosition / 1000
                            _uiState.update { state ->
                                state.copy(currentProgSeconds = currentSec.coerceAtMost(state.currentTrack.durationSeconds))
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    private fun startVisualizerAnimation() {
        visualizerJob?.cancel()
        visualizerJob = viewModelScope.launch {
            while (true) {
                delay(75) // ~13 fps animation render
                val isPlaying = _uiState.value.isPlaying
                val eqEnabled = _uiState.value.eqEnabled
                val eqSliders = _uiState.value.eqSliders
                val isHighGain = _uiState.value.isHighGain

                _visualizerBars.update { current ->
                    List(current.size) { index ->
                        if (isPlaying) {
                            val eqMultiplier = if (eqEnabled) {
                                val relevantSliderIndex = when (index) {
                                    in 0..2 -> 1 // 60Hz
                                    in 3..5 -> 2 // 170Hz
                                    in 6..8 -> 3 // 310Hz
                                    in 9..11 -> 4 // 600Hz
                                    in 12..14 -> 5 // 1KHz
                                    in 15..17 -> 6 // 3KHz
                                    in 18..19 -> 7 // 6KHz
                                    in 20..21 -> 8 // 12KHz
                                    22 -> 9 // 14KHz
                                    else -> 10 // 16KHz
                                }
                                val eqDb = eqSliders[relevantSliderIndex]
                                1.0f + ((eqDb / 12f) * 0.8f)
                            } else {
                                1.0f
                            }

                            val gainFactor = if (isHighGain) 1.35f else 0.85f
                            val rnd = Random.nextFloat() * 0.4f + 0.2f
                            val osc = kotlin.math.sin((System.currentTimeMillis() / 150.0) + index).toFloat() * 0.2f + 0.5f
                            (rnd * osc * eqMultiplier * gainFactor).coerceIn(0.05f, 1.0f)
                        } else {
                            (current[index] * 0.8f).coerceAtLeast(0.05f)
                        }
                    }
                }
            }
        }
    }

    private fun getLyricsForTrack(trackId: Int): List<Pair<Int, String>> {
        return when (trackId) {
            1 -> listOf(
                0 to "[Lossless FLAC Master Ready]",
                4 to "I'm going nineteen eighty-one in my head",
                10 to "I've got a Cosmic Girl on my mind",
                16 to "She's just a Cosmic Girl from another galaxy",
                25 to "Sending high frequency bits through silver coils",
                35 to "My heart is floating in pure vacuum soundstage",
                45 to "Through the balanced 4.4mm jack, she sings to me"
            )
            2 -> listOf(
                0 to "[AURA Analogue Blue Tube Active]",
                5 to "No one knows what it's like to be the bad man",
                14 to "To be the sad man, behind blue eyes",
                24 to "No one knows what it's like to feel these feelings",
                32 to "But my dreams, they aren't as empty",
                44 to "As my conscience seems to be"
            )
            else -> listOf(
                0 to "[AURA Digital Audio High Fidelity]",
                10 to "[Real-time hardware EQ processing active]",
                25 to "Enjoy pristine local music straight from your device!"
            )
        }
    }

    override fun onCleared() {
        instance = null
        mediaSession?.release()
        mediaSession = null
        playbackJob?.cancel()
        visualizerJob?.cancel()
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaPlayer = null
        try {
            equalizer?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        equalizer = null
        super.onCleared()
    }
}
