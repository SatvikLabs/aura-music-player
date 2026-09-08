package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import com.example.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

object PlaylistCoverGenerator {

    private const val COVER_SIZE = 512
    private const val CACHE_DIR = "playlist_covers"

    suspend fun getPlaylistCover(context: Context, playlistId: Long, tracks: List<Track>): String? {
        if (tracks.isEmpty()) return null
        
        // Use first 4 tracks that might have art
        val coverTracks = tracks.take(4)
        val cacheKey = generateCacheKey(playlistId, coverTracks)
        val cacheFile = File(getCacheFolder(context), "$cacheKey.jpg")

        if (cacheFile.exists()) {
            return cacheFile.absolutePath
        }

        return withContext(Dispatchers.IO) {
            try {
                val bitmap = if (coverTracks.size >= 4) {
                    createCollage(context, coverTracks)
                } else {
                    // Just use first track art if less than 4
                    loadTrackBitmap(context, coverTracks[0])
                }

                if (bitmap != null) {
                    val out = FileOutputStream(cacheFile)
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    out.flush()
                    out.close()
                    cacheFile.absolutePath
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    private fun createCollage(context: Context, tracks: List<Track>): Bitmap? {
        val collage = Bitmap.createBitmap(COVER_SIZE, COVER_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(collage)
        val half = COVER_SIZE / 2

        val bit0 = loadTrackBitmap(context, tracks[0], half)
        val bit1 = loadTrackBitmap(context, tracks[1], half)
        val bit2 = loadTrackBitmap(context, tracks[2], half)
        val bit3 = loadTrackBitmap(context, tracks[3], half)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG)

        bit0?.let { canvas.drawBitmap(it, 0f, 0f, paint) }
        bit1?.let { canvas.drawBitmap(it, half.toFloat(), 0f, paint) }
        bit2?.let { canvas.drawBitmap(it, 0f, half.toFloat(), paint) }
        bit3?.let { canvas.drawBitmap(it, half.toFloat(), half.toFloat(), paint) }

        return collage
    }

    private fun loadTrackBitmap(context: Context, track: Track, size: Int = COVER_SIZE): Bitmap? {
        // Try cache first
        val cacheFile = File(context.cacheDir, "album_art_${track.id}.jpg")
        if (cacheFile.exists()) {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(cacheFile.absolutePath, options)
            options.inSampleSize = calculateInSampleSize(options, size, size)
            options.inJustDecodeBounds = false
            return BitmapFactory.decodeFile(cacheFile.absolutePath, options)
        }

        // Try MediaStore
        track.albumId?.let { albId ->
            val uri = Uri.parse("content://media/external/audio/albumart/$albId")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val options = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    // We can't really sample the stream twice easily without reset/reopen
                    // but for simplicity here we'll just decode
                    return BitmapFactory.decodeStream(input)
                }
            } catch (_: Exception) {}
        }

        return null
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

    private fun generateCacheKey(playlistId: Long, tracks: List<Track>): String {
        val input = playlistId.toString() + tracks.joinToString(",") { it.id.toString() }
        return try {
            val md = MessageDigest.getInstance("MD5")
            val digest = md.digest(input.toByteArray())
            digest.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            input.hashCode().toString()
        }
    }

    private fun getCacheFolder(context: Context): File {
        val folder = File(context.cacheDir, CACHE_DIR)
        if (!folder.exists()) folder.mkdirs()
        return folder
    }
}
