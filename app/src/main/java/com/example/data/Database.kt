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
    val songId: Long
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

    @Transaction
    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        insertPlaylistSongCrossRef(PlaylistSongCrossRef(playlistId, songId))
    }

    @Query("""
        SELECT songs.* FROM songs
        INNER JOIN playlist_song_cross_ref ON songs.id = playlist_song_cross_ref.songId
        WHERE playlist_song_cross_ref.playlistId = :playlistId
    """)
    fun getSongsForPlaylist(playlistId: Long): Flow<List<SongEntity>>

    @Query("DELETE FROM playlist_song_cross_ref WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("SELECT * FROM songs WHERE parentFolder = :folder AND artist = :artist ORDER BY title ASC")
    fun getSongsByArtistInFolder(folder: String, artist: String): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE parentFolder = :folder AND album = :album ORDER BY title ASC")
    fun getSongsByAlbumInFolder(folder: String, album: String): Flow<List<SongEntity>>

    @Query("SELECT DISTINCT genre FROM songs WHERE genre IS NOT NULL AND genre != '' ORDER BY genre ASC")
    fun getDistinctGenres(): Flow<List<String>>
}

@Database(entities = [SongEntity::class, PlaylistEntity::class, PlaylistSongCrossRef::class, CustomEqPreset::class], version = 3, exportSchema = false)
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
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
