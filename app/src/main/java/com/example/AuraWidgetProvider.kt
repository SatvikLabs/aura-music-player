package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.ContentUris
import android.widget.RemoteViews
import com.example.viewmodel.AuraPlayerViewModel

class AuraWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            "com.example.WIDGET_PLAY_PAUSE" -> {
                AuraPlayerViewModel.instance?.togglePlayPause()
            }
            "com.example.WIDGET_NEXT" -> {
                AuraPlayerViewModel.instance?.skipNext()
            }
            "com.example.WIDGET_PREV" -> {
                AuraPlayerViewModel.instance?.skipPrevious()
            }
            "com.example.ACTION_UPDATE_WIDGET" -> {
                // Rotation animation via partiallyUpdateAppWidget is not supported with setRotation on ImageView
            }
        }
    }

    companion object {
        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_aura_player)

            val track = AuraPlayerViewModel.currentTrack
            val isPlaying = AuraPlayerViewModel.isPlaying

            // Set text fields
            views.setTextViewText(R.id.widget_track_title, track?.title?.uppercase() ?: "AURA PLAYER")
            views.setTextViewText(R.id.widget_track_artist, track?.artist?.uppercase() ?: "NO TRACK LOADED")

            // Set album art by loading and downscaling to 192x192 to prevent TransactionTooLargeException
            val bitmap = track?.let { t ->
                val cacheFile = java.io.File(context.cacheDir, "album_art_${t.id}.jpg")
                val rawBitmap = if (cacheFile.exists()) {
                    try {
                        android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath)
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    t.albumId?.let { albId ->
                        try {
                            val uri = ContentUris.withAppendedId(
                                Uri.parse("content://media/external/audio/albumart"),
                                albId
                            )
                            context.contentResolver.openInputStream(uri).use { stream ->
                                android.graphics.BitmapFactory.decodeStream(stream)
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
                
                rawBitmap?.let { src ->
                    try {
                        val scaled = android.graphics.Bitmap.createScaledBitmap(src, 192, 192, true)
                        if (scaled != src) {
                            src.recycle()
                        }
                        scaled
                    } catch (_: Exception) {
                        src
                    }
                }
            }

            if (bitmap != null) {
                views.setImageViewBitmap(R.id.widget_album_art, bitmap)
            } else {
                views.setImageViewResource(R.id.widget_album_art, R.drawable.ic_music_note)
            }

            // Set play/pause icon
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )

            // Open app when clicking the widget body
            val openAppIntent = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)

            // Play/Pause button
            val playPauseIntent = PendingIntent.getBroadcast(
                context, 1,
                Intent(context, AuraWidgetProvider::class.java).apply {
                    action = "com.example.WIDGET_PLAY_PAUSE"
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_play_pause, playPauseIntent)

            // Next button
            val nextIntent = PendingIntent.getBroadcast(
                context, 2,
                Intent(context, AuraWidgetProvider::class.java).apply {
                    action = "com.example.WIDGET_NEXT"
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_next, nextIntent)

            // Previous button
            val prevIntent = PendingIntent.getBroadcast(
                context, 3,
                Intent(context, AuraWidgetProvider::class.java).apply {
                    action = "com.example.WIDGET_PREV"
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_prev, prevIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
