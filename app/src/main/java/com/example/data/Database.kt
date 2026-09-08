package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val sampleRate: String,
    val bitDepth: String,
    val bitrate: String,
    val fileSize: String,
    val genre: String,
    val contentUri: String,
    val albumId: Long?,
    val parentFolder: String,
    val album: String = "Unknown Album"
) {
    fun toTrack(): Track {
        val derivedCodec = when {
            contentUri.endsWith(".flac", true) -> "FLAC"
            contentUri.endsWith(".mp3", true) -> "MP3"
            contentUri.endsWith(".m4a", true) || contentUri.endsWith(".aac", true) -> "AAC"
            contentUri.endsWith(".ogg", true) || contentUri.endsWith(".opus", true) -> "OGG"
            contentUri.endsWith(".wav", true) -> "WAV"
            contentUri.endsWith(".wma", true) -> "WMA"
            bitrate.contains("1411") -> "CDDA"
            sampleRate.contains("96") || sampleRate.contains("192") -> "HI-RES"
            else -> "PCM"
        }
        return Track(
            id = id.toInt(),
            title = title,
            artist = artist,
            durationSeconds = durationSeconds,
            sampleRate = sampleRate,
            bitDepth = bitDepth,
            bitrate = bitrate,
            fileSize = fileSize,
            genre = genre,
            codec = derivedCodec,
            contentUri = contentUri,
            albumId = albumId,
            parentFolder = parentFolder,
            album = album
        )
    }

    companion object {
        fun fromTrack(track: Track): SongEntity {
            return SongEntity(
                id = track.id.toLong(),
                title = track.title,
                artist = track.artist,
                durationSeconds = track.durationSeconds,
                sampleRate = track.sampleRate,
                bitDepth = track.bitDepth,
                bitrate = track.bitrate,
                fileSize = track.fileSize,
                genre = track.genre,
                contentUri = track.contentUri,
                albumId = track.albumId,
                parentFolder = track.parentFolder,
                album = track.album
            )
        }
    }
}

@Entity(
    tableName = "playlists",
    indices = [Index(value = ["name"], unique = true)]
)
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_song_cross_ref",
    primaryKeys = ["playlistId", "songId"]
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val orderIndex: Int = 0
)

@Dao
interface SongDao {
    // Songs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<SongEntity>)

    @Query("SELECT * FROM songs ORDER BY title ASC")
    fun getAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :songId")
    suspend fun getSongById(songId: Long): SongEntity?

    // Playlists
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSongCrossRef(crossRef: PlaylistSongCrossRef)

    @Query("SELECT COALESCE(MAX(orderIndex), -1) + 1 FROM playlist_song_cross_ref WHERE playlistId = :playlistId")
    suspend fun getNextOrderIndex(playlistId: Long): Int

    @Transaction
    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val nextIndex = getNextOrderIndex(playlistId)
        insertPlaylistSongCrossRef(PlaylistSongCrossRef(playlistId, songId, nextIndex))
    }

    @Query("UPDATE playlist_song_cross_ref SET orderIndex = :orderIndex WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun updateSongOrder(playlistId: Long, songId: Long, orderIndex: Int)

    @Query("""
        SELECT songs.* FROM songs
        INNER JOIN playlist_song_cross_ref ON songs.id = playlist_song_cross_ref.songId
        WHERE playlist_song_cross_ref.playlistId = :playlistId
        ORDER BY playlist_song_cross_ref.orderIndex ASC
    """)
    fun getSongsForPlaylist(playlistId: Long): Flow<List<SongEntity>>

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongs(playlistId: Long)

    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
    suspend fun updatePlaylistName(playlistId: Long, newName: String)

    @Query("SELECT * FROM playlist_song_cross_ref WHERE playlistId = :playlistId ORDER BY orderIndex ASC")
    suspend fun getPlaylistSongCrossRefs(playlistId: Long): List<PlaylistSongCrossRef>

    @Transaction
    suspend fun duplicatePlaylist(playlistId: Long, newName: String): Long {
        val newPlaylistId = insertPlaylist(PlaylistEntity(name = newName))
        if (newPlaylistId > 0) {
            val crossRefs = getPlaylistSongCrossRefs(playlistId)
            crossRefs.forEach { ref ->
                insertPlaylistSongCrossRef(ref.copy(playlistId = newPlaylistId))
            }
        }
        return newPlaylistId
    }

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId AND songId IN (:songIds)")
    suspend fun removeSongsFromPlaylist(playlistId: Long, songIds: List<Long>)

    @Transaction
    suspend fun updatePlaylistSongsOrder(playlistId: Long, songIds: List<Long>) {
        songIds.forEachIndexed { index, songId ->
            updateSongOrder(playlistId, songId, index)
        }
    }

    @Query("SELECT * FROM songs WHERE parentFolder = :folder AND artist = :artist ORDER BY title ASC")
    fun getSongsByArtistInFolder(folder: String, artist: String): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE parentFolder = :folder AND album = :album ORDER BY title ASC")
    fun getSongsByAlbumInFolder(folder: String, album: String): Flow<List<SongEntity>>

    @Query("SELECT DISTINCT genre FROM songs WHERE genre IS NOT NULL AND genre != '' ORDER BY genre ASC")
    fun getDistinctGenres(): Flow<List<String>>

    @Transaction
    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        var nextIndex = getNextOrderIndex(playlistId)
        songIds.forEach { songId ->
            insertPlaylistSongCrossRef(PlaylistSongCrossRef(playlistId, songId, nextIndex++))
        }
    }

    @Query("DELETE FROM songs WHERE contentUri != '' AND contentUri NOT IN (:scannedUris)")
    suspend fun deleteStaleSongs(scannedUris: List<String>)

    @Query("DELETE FROM songs WHERE contentUri != ''")
    suspend fun deleteAllScannedSongs()

    @Query("DELETE FROM playlist_song_cross_ref WHERE songId NOT IN (SELECT id FROM songs)")
    suspend fun deleteOrphanedPlaylistSongs()

    // Deletes the seed/sample tracks (those with empty contentUri) once real music is scanned
    @Query("DELETE FROM songs WHERE contentUri = '' OR contentUri IS NULL")
    suspend fun deleteSeedSongs()

    @Transaction
    suspend fun syncScannedSongs(scannedSongs: List<SongEntity>) {
        insertSongs(scannedSongs)
        if (scannedSongs.isEmpty()) {
            deleteAllScannedSongs()
        } else {
            val scannedUris = scannedSongs.map { it.contentUri }
            deleteStaleSongs(scannedUris)
            // Remove sample/seed tracks now that real music exists
            deleteSeedSongs()
        }
        deleteOrphanedPlaylistSongs()
    }
}

@Database(entities = [SongEntity::class, PlaylistEntity::class, PlaylistSongCrossRef::class, CustomEqPreset::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun customEqPresetDao(): CustomEqPresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aura_database"
                )
                .fallbackToDestructiveMigration(true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
