package com.example.data

import kotlinx.coroutines.flow.Flow

class PlaylistRepository(private val songDao: SongDao) {
    fun getAllPlaylists(): Flow<List<PlaylistEntity>> = songDao.getAllPlaylists()
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long = songDao.insertPlaylist(playlist)
    suspend fun deletePlaylist(playlistId: Long) {
        songDao.clearPlaylistSongs(playlistId)
        songDao.deletePlaylist(playlistId)
    }
    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) = songDao.addSongToPlaylist(playlistId, songId)
    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) = songDao.addSongsToPlaylist(playlistId, songIds)
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) = songDao.removeSongFromPlaylist(playlistId, songId)
    suspend fun removeSongsFromPlaylist(playlistId: Long, songIds: List<Long>) = songDao.removeSongsFromPlaylist(playlistId, songIds)
    suspend fun clearPlaylistSongs(playlistId: Long) = songDao.clearPlaylistSongs(playlistId)
    fun getSongsForPlaylist(playlistId: Long): Flow<List<SongEntity>> = songDao.getSongsForPlaylist(playlistId)
    fun getDistinctGenres(): Flow<List<String>> = songDao.getDistinctGenres()
    suspend fun updateSongOrder(playlistId: Long, songId: Long, orderIndex: Int) = songDao.updateSongOrder(playlistId, songId, orderIndex)
    suspend fun updatePlaylistSongsOrder(playlistId: Long, songIds: List<Long>) = songDao.updatePlaylistSongsOrder(playlistId, songIds)
    suspend fun renamePlaylist(playlistId: Long, newName: String) = songDao.updatePlaylistName(playlistId, newName)
    suspend fun duplicatePlaylist(playlistId: Long, newName: String) = songDao.duplicatePlaylist(playlistId, newName)
}
