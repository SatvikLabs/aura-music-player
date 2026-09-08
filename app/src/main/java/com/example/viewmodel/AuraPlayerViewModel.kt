package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.WidgetRotationTracker
import com.example.data.*
import com.example.util.AuraPalette
import com.example.util.ColorExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import java.util.Locale

// Navigation Tabs Enum - Preserving original design
enum class AuraTab {
    FOLDERS, DISCOGRAPHY, NOW_PLAYING, EQ, PLAYLISTS
}

/**
 * UI State for AURA. 
 * Now purely a projection of the PlaybackEngine state + UI-only states (tabs, navigation).
 */
data class PlayerUiState(
    val currentTab: AuraTab = AuraTab.FOLDERS,
    val currentTrack: Track = SampleOfflineTracks[0],
    val isPlaying: Boolean = false,
    val currentProgSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val isHighGain: Boolean = false,
    val eqEnabled: Boolean = false,
    val activeEqProfile: String = "Neutral",
    val eqSliders: List<Float> = List(11) { 0f },
    val activePalette: AuraPalette = ColorExtractor.extractPaletteFromGenerator(1),
    val queueList: List<Track> = emptyList(),
    val backlogList: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val autoEqEnabled: Boolean = true,

    val tracksList: List<Track> = emptyList(),

    // Folder browsing (Fixed reactive filtering)
    val foldersMap: Map<String, List<Track>> = emptyMap(),
    val selectedFolder: String? = null,
    val selectedFolderSongs: List<Track> = emptyList(),
    val selectedFolderArtistSongs: List<Track> = emptyList(),
    val selectedFolderAlbumSongs: List<Track> = emptyList(),

    // Playlists (Fixed metadata flow)
    val playlistsList: List<PlaylistEntity> = emptyList(),
    val activePlaylistId: Long? = null,
    val selectedGenre: String? = null,
    val distinctGenres: List<String> = emptyList(),
    val playlistSongs: List<Track> = emptyList(),
    val playlistCoverUri: String? = null,
    val selectedPlaylistSongIds: Set<Long> = emptySet(),
    val customPresetsList: List<CustomEqPreset> = emptyList(),

    // Headphone profiles infrastructure
    val selectedHeadphoneProfile: String = "Sennheiser HD600 Base",
    val autoEqProfileQuery: String = "",

    // UI State for Overlays
    val isQueueVisible: Boolean = false,

    // Lyrics (Y2K HUD mode)
    val lyricsList: List<Pair<Int, String>> = emptyList()
)

class AuraPlayerViewModel(
    application: Application,
    private val libraryRepository: LibraryRepository,
    private val playlistRepository: PlaylistRepository,
    private val equalizerRepository: EqualizerRepository,
    private val playbackEngine: PlaybackEngine
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    // Coroutine Job Trackers to prevent memory/CPU leaks
    private var playlistCollectorJob: kotlinx.coroutines.Job? = null
    private var folderArtistJob: kotlinx.coroutines.Job? = null
    private var folderAlbumJob: kotlinx.coroutines.Job? = null

    // Palette cache to avoid redundant extraction on progress ticks
    private val paletteCache = mutableMapOf<Int, AuraPalette>()

    val visualizerBars: StateFlow<List<Float>> = playbackEngine.visualizerBars

    init {
        playbackEngine.initMediaSession()
        observeDb()
        syncWithPlaybackEngine()
        tryScanningEarly()
    }

    private fun syncWithPlaybackEngine() {
        viewModelScope.launch {
            playbackEngine.playbackState.collectLatest { engineState ->
                _uiState.update { ui ->
                    ui.copy(
                        currentTrack = engineState.currentTrack ?: ui.currentTrack,
                        isPlaying = engineState.isPlaying,
                        currentProgSeconds = engineState.currentProgSeconds,
                        durationSeconds = engineState.durationSeconds,
                        isHighGain = engineState.isHighGain,
                        eqEnabled = engineState.eqEnabled,
                        activeEqProfile = engineState.activeEqProfile,
                        eqSliders = engineState.eqSliders,
                        queueList = engineState.upNextQueue,
                        backlogList = engineState.backlogQueue,
                        currentIndex = engineState.currentIndex,
                        isShuffle = engineState.isShuffle,
                        repeatMode = engineState.repeatMode,
                        autoEqEnabled = engineState.autoEqEnabled,
                        lyricsList = getLyricsForTrack(engineState.currentTrack?.id ?: 0),
                        activePalette = engineState.currentTrack?.let { track ->
                            paletteCache.getOrPut(track.id) {
                                ColorExtractor.getPaletteForTrack(getApplication(), track)
                            }
                        } ?: ui.activePalette
                    )
                }
            }
        }
    }

    private fun observeDb() {
        viewModelScope.launch {
            libraryRepository.getAllSongs().collect { songEntities ->
                val tracks = songEntities.map { it.toTrack() }
                val folders = tracks.groupBy { it.parentFolder }
                _uiState.update { state ->
                    state.copy(
                        tracksList = tracks, 
                        foldersMap = folders,
                        // Fix #2: Update current folder view if open
                        selectedFolderSongs = state.selectedFolder?.let { folders[it] } ?: emptyList()
                    )
                }
            }
        }

        viewModelScope.launch {
            playlistRepository.getAllPlaylists().collect { playlists ->
                _uiState.update { it.copy(playlistsList = playlists) }
            }
        }

        viewModelScope.launch {
            playlistRepository.getDistinctGenres().collect { genres ->
                _uiState.update { it.copy(distinctGenres = genres) }
            }
        }

        viewModelScope.launch {
            equalizerRepository.getAllPresets().collect { presets ->
                _uiState.update { it.copy(customPresetsList = presets) }
            }
        }
    }

    private fun tryScanningEarly() {
        scanDeviceTracks()
    }

    // --- PLAYBACK COMMANDS (Delegated to Engine) ---

    fun playTrack(track: Track) {
        val state = _uiState.value
        val context = when (state.currentTab) {
            AuraTab.PLAYLISTS -> state.playlistSongs
            AuraTab.FOLDERS -> state.selectedFolderSongs
            AuraTab.DISCOGRAPHY -> state.tracksList
            else -> state.tracksList
        }
        playbackEngine.playTrack(track, context)
    }

    fun playTrackFromAllSongs(track: Track) {
        playbackEngine.playTrack(track, _uiState.value.tracksList)
    }

    fun togglePlayPause() {
        playbackEngine.togglePlayPause()
    }

    fun skipNext() {
        WidgetRotationTracker.reset()
        playbackEngine.skipNext()
    }

    fun skipPrevious() {
        WidgetRotationTracker.reset()
        playbackEngine.skipPrevious()
    }

    fun seekTo(seconds: Int) {
        playbackEngine.seekTo(seconds)
    }

    fun toggleShuffle() {
        playbackEngine.toggleShuffle()
    }

    fun toggleRepeat() {
        playbackEngine.toggleRepeat()
    }

    // --- QUEUE COMMANDS ---

    fun addToQueue(track: Track) {
        playbackEngine.addToQueue(track)
    }

    fun addAllToQueue(tracks: List<Track>) {
        playbackEngine.addAllToQueue(tracks)
    }

    fun playNext(track: Track) {
        playbackEngine.playNext(track)
    }

    fun removeFromQueue(trackId: Int) {
        playbackEngine.removeFromQueue(trackId)
    }

    fun clearQueue() {
        playbackEngine.clearQueue()
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        playbackEngine.reorderQueue(fromIndex, toIndex)
    }

    // --- EQ & DSP COMMANDS ---

    fun toggleHighGain() {
        playbackEngine.setHighGain(!playbackEngine.playbackState.value.isHighGain)
    }

    fun toggleEq() {
        playbackEngine.setEqEnabled(!playbackEngine.playbackState.value.eqEnabled)
    }

    fun toggleAutoEq() {
        playbackEngine.setAutoEqEnabled(!playbackEngine.playbackState.value.autoEqEnabled)
    }

    fun updateEqSlider(index: Int, valDb: Float) {
        playbackEngine.setEqSlider(index, valDb)
    }

    fun selectEqPreset(presetName: String) {
        playbackEngine.selectEqPreset(presetName)
    }

    // --- REPOSITORY DELEGATION ---

    fun addTrackToPlaylist(playlistId: Long, songId: Long, onResult: (String) -> Unit) {
        viewModelScope.launch {
            playlistRepository.addSongToPlaylist(playlistId, songId)
            val name = _uiState.value.playlistsList.find { it.id == playlistId }?.name ?: "Playlist"
            onResult(name)
        }
    }

    fun addTracksToPlaylist(playlistId: Long, songIds: List<Long>, onResult: (String, Int) -> Unit) {
        viewModelScope.launch {
            songIds.forEach { playlistRepository.addSongToPlaylist(playlistId, it) }
            val name = _uiState.value.playlistsList.find { it.id == playlistId }?.name ?: "Playlist"
            onResult(name, songIds.size)
        }
    }

    fun loadSongsByArtistInFolder(folder: String, artist: String) {
        folderArtistJob?.cancel()
        folderArtistJob = viewModelScope.launch {
            libraryRepository.getSongsByArtistInFolder(folder, artist).collect { entities ->
                _uiState.update { it.copy(selectedFolderArtistSongs = entities.map { it.toTrack() }) }
            }
        }
    }

    fun loadSongsByAlbumInFolder(folder: String, album: String) {
        folderAlbumJob?.cancel()
        folderAlbumJob = viewModelScope.launch {
            libraryRepository.getSongsByAlbumInFolder(folder, album).collect { entities ->
                _uiState.update { it.copy(selectedFolderAlbumSongs = entities.map { it.toTrack() }) }
            }
        }
    }

    fun createPlaylistFromFolder(name: String, tracks: List<Track>, action: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val playlistId = when (action) {
                    "REPLACE" -> {
                        val existing = _uiState.value.playlistsList.find { it.name.equals(name, ignoreCase = true) }
                        if (existing != null) {
                            playlistRepository.clearPlaylistSongs(existing.id)
                            existing.id
                        } else {
                            playlistRepository.insertPlaylist(PlaylistEntity(name = name))
                        }
                    }
                    "NEW" -> {
                        // Check if exists first to avoid silent IGNORE returning -1
                        val existing = _uiState.value.playlistsList.find { it.name.equals(name, ignoreCase = true) }
                        if (existing != null) {
                            -1L // Indicate collision
                        } else {
                            playlistRepository.insertPlaylist(PlaylistEntity(name = name))
                        }
                    }
                    "COPY" -> {
                        var uniqueName = name
                        var counter = 1
                        while (_uiState.value.playlistsList.any { it.name.equals(uniqueName, ignoreCase = true) }) {
                            uniqueName = "$name ($counter)"
                            counter++
                        }
                        playlistRepository.insertPlaylist(PlaylistEntity(name = uniqueName))
                    }
                    else -> playlistRepository.insertPlaylist(PlaylistEntity(name = name))
                }

                if (playlistId > 0) {
                    val songIds = tracks.map { it.id.toLong() }
                    playlistRepository.addSongsToPlaylist(playlistId, songIds)
                    onResult("Playlist created: $name")
                } else if (playlistId == -1L) {
                    onResult("Playlist '$name' already exists.")
                } else {
                    onResult("Error creating playlist sequence.")
                }
            } catch (e: Exception) {
                onResult("System error: ${e.message}")
            }
        }
    }

    fun saveCustomPreset(name: String, sliders: List<Float>) {
        if (sliders.size < 11) return
        viewModelScope.launch {
            val entity = CustomEqPreset(
                name = name,
                band0 = sliders[1], band1 = sliders[2], band2 = sliders[3],
                band3 = sliders[4], band4 = sliders[5], band5 = sliders[6],
                band6 = sliders[7], band7 = sliders[8], band8 = sliders[9],
                band9 = sliders[10]
            )
            equalizerRepository.insertPreset(entity)
        }
    }

    fun deleteCustomPreset(id: Long) {
        viewModelScope.launch { equalizerRepository.deletePreset(id) }
    }

    fun loadCustomPreset(preset: CustomEqPreset) {
        val sliders = listOf(
            0f, // Pre-amp placeholder
            preset.band0, preset.band1, preset.band2, preset.band3, preset.band4,
            preset.band5, preset.band6, preset.band7, preset.band8, preset.band9
        )
        playbackEngine.loadCustomEq(preset.name, sliders)
    }

    fun clearPlaylist(playlistId: Long) {
        viewModelScope.launch { playlistRepository.clearPlaylistSongs(playlistId) }
    }

    fun removeTracksFromPlaylist(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch { playlistRepository.removeSongsFromPlaylist(playlistId, songIds) }
    }

    // --- NAVIGATION & UI ONLY ---

    fun selectTab(tab: AuraTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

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
        _uiState.update { it.copy(selectedFolder = null, selectedFolderSongs = emptyList()) }
    }

    fun selectPlaylist(playlistId: Long) {
        _uiState.update { it.copy(activePlaylistId = playlistId) }
        playlistCollectorJob?.cancel()
        playlistCollectorJob = viewModelScope.launch {
            playlistRepository.getSongsForPlaylist(playlistId).collect { songEntities ->
                val songs = songEntities.map { it.toTrack() }
                _uiState.update { it.copy(playlistSongs = songs) }
            }
        }
    }

    fun clearSelectedPlaylist() {
        _uiState.update { it.copy(activePlaylistId = null, selectedGenre = null, playlistSongs = emptyList()) }
    }

    fun selectGenre(genre: String?) {
        _uiState.update { ui ->
            val songs = if (genre != null) ui.tracksList.filter { it.genre.equals(genre, true) } else emptyList()
            ui.copy(selectedGenre = genre, activePlaylistId = null, playlistSongs = songs)
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch { playlistRepository.insertPlaylist(PlaylistEntity(name = name)) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { playlistRepository.deletePlaylist(playlistId) }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch { playlistRepository.renamePlaylist(playlistId, newName) }
    }

    fun duplicatePlaylist(playlistId: Long) {
        viewModelScope.launch {
            val p = _uiState.value.playlistsList.find { it.id == playlistId } ?: return@launch
            playlistRepository.duplicatePlaylist(playlistId, "${p.name} (Copy)")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { playlistRepository.removeSongFromPlaylist(playlistId, songId) }
    }

    fun updatePlaylistOrder(playlistId: Long, songIds: List<Long>) {
        viewModelScope.launch { playlistRepository.updatePlaylistSongsOrder(playlistId, songIds) }
    }

    fun togglePlaylistSongSelection(songId: Long) {
        _uiState.update { ui ->
            val current = ui.selectedPlaylistSongIds
            val updated = if (current.contains(songId)) current - songId else current + songId
            ui.copy(selectedPlaylistSongIds = updated)
        }
    }

    fun selectAllPlaylistSongs() {
        _uiState.update { ui ->
            ui.copy(selectedPlaylistSongIds = ui.playlistSongs.map { it.id.toLong() }.toSet())
        }
    }

    fun clearPlaylistSelection() {
        _uiState.update { it.copy(selectedPlaylistSongIds = emptySet()) }
    }

    fun toggleQueueHud() {
        _uiState.update { it.copy(isQueueVisible = !it.isQueueVisible) }
    }

    fun scanDeviceTracks() {
        viewModelScope.launch(Dispatchers.IO) {
            val audioList = mutableListOf<SongEntity>()
            val projection = mutableListOf(
                android.provider.MediaStore.Audio.Media._ID,
                android.provider.MediaStore.Audio.Media.TITLE,
                android.provider.MediaStore.Audio.Media.ARTIST,
                android.provider.MediaStore.Audio.Media.ALBUM,
                android.provider.MediaStore.Audio.Media.DURATION,
                @Suppress("DEPRECATION")
                android.provider.MediaStore.Audio.Media.DATA,
                android.provider.MediaStore.Audio.Media.ALBUM_ID,
                android.provider.MediaStore.Audio.Media.SIZE
            ).apply {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    add(android.provider.MediaStore.Audio.Media.RELATIVE_PATH)
                }
            }.toTypedArray()

            val selection = "${android.provider.MediaStore.Audio.Media.IS_MUSIC} != 0"
            val sortOrder = "${android.provider.MediaStore.Audio.Media.TITLE} ASC"

            getApplication<Application>().contentResolver.query(
                android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.DURATION)
                @Suppress("DEPRECATION")
                val dataColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.DATA)
                val albumIdColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.ALBUM_ID)
                val sizeColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.SIZE)
                
                val relativePathColumn = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Unknown"
                    val artist = cursor.getString(artistColumn) ?: "Unknown"
                    val album = cursor.getString(albumColumn) ?: "Unknown"
                    val duration = cursor.getInt(durationColumn) / 1000
                    val path = cursor.getString(dataColumn) ?: ""
                    val albumId = cursor.getLong(albumIdColumn)
                    val size = cursor.getLong(sizeColumn)

                    val parentFolder = if (relativePathColumn != -1) {
                        val relPath = cursor.getString(relativePathColumn)
                        relPath?.trimEnd('/')?.substringAfterLast('/') ?: "Unknown"
                    } else {
                        val file = java.io.File(path)
                        file.parentFile?.name ?: "Unknown"
                    }

                    // Extract real metadata
                    val contentUri = android.content.ContentUris.withAppendedId(
                        android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    var realSampleRate = "44.1 kHz"
                    var realBitrate = "320 kbps"
                    var realBitDepth = "16 bit"
                    var realGenre = "Music"
                    var realCodec = "PCM"
                    try {
                        val mmr = android.media.MediaMetadataRetriever()
                        mmr.setDataSource(getApplication<Application>(), contentUri)
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            val sr = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                            if (sr != null) {
                                val srKhz = sr.toFloatOrNull()?.let { it / 1000f }
                                if (srKhz != null) realSampleRate = "${String.format(Locale.US, "%.1f", srKhz)} kHz"
                            }
                        }
                        val br = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITRATE)
                        if (br != null) {
                            val brKbps = br.toIntOrNull()?.let { it / 1000 }
                            if (brKbps != null) realBitrate = "$brKbps kbps"
                        }
                        val mime = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                        realCodec = when {
                            mime?.contains("flac") == true -> "FLAC"
                            mime?.contains("mp4a") == true || mime?.contains("m4a") == true -> "AAC"
                            mime?.contains("mpeg") == true -> "MP3"
                            mime?.contains("ogg") == true || mime?.contains("opus") == true -> "OGG"
                            mime?.contains("wav") == true -> "WAV"
                            else -> "PCM"
                        }
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            val bits = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)
                            if (bits != null) realBitDepth = "$bits bit"
                        }
                        val g = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_GENRE)
                        if (!g.isNullOrBlank()) realGenre = g
                        mmr.release()
                    } catch (_: Exception) {}

                    audioList.add(
                        SongEntity(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            durationSeconds = duration,
                            sampleRate = realSampleRate,
                            bitDepth = realBitDepth,
                            bitrate = realBitrate,
                            fileSize = "${String.format(Locale.US, "%.1f", size / (1024f * 1024f))} MB",
                            genre = realGenre,
                            contentUri = contentUri.toString(),
                            albumId = albumId,
                            parentFolder = parentFolder
                        )
                    )
                }
            }
            libraryRepository.syncScannedSongs(audioList)
        }
    }

    private fun getLyricsForTrack(trackId: Int): List<Pair<Int, String>> {
        return when (trackId) {
            1 -> listOf(
                0 to "[Lossless FLAC Master Ready]",
                4 to "I'm going nineteen eighty-one in my head",
                10 to "I've got a Cosmic Girl on my mind",
                16 to "She's just a Cosmic Girl from another galaxy"
            )
            else -> listOf(
                0 to "[AURA Digital Audio High Fidelity]",
                10 to "[Real-time hardware EQ processing active]"
            )
        }
    }
}
