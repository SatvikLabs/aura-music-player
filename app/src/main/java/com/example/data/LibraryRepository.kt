package com.example.data

import kotlinx.coroutines.flow.Flow

class LibraryRepository(private val songDao: SongDao) {
    fun getAllSongs(): Flow<List<SongEntity>> = songDao.getAllSongs()
    suspend fun insertSongs(songs: List<SongEntity>) = songDao.insertSongs(songs)
    fun getSongsByArtistInFolder(folder: String, artist: String): Flow<List<SongEntity>> =
        songDao.getSongsByArtistInFolder(folder, artist)
    fun getSongsByAlbumInFolder(folder: String, album: String): Flow<List<SongEntity>> =
        songDao.getSongsByAlbumInFolder(folder, album)
    suspend fun syncScannedSongs(songs: List<SongEntity>) = songDao.syncScannedSongs(songs)
}
