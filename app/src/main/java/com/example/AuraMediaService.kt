package com.example

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import com.example.viewmodel.AuraPlayerViewModel
import kotlinx.coroutines.*

class AuraMediaService : Service() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private var rotationJob: Job? = null

    companion object {
        const val CHANNEL_ID = "aura_playback_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "ACTION_START"
        const val ACTION_UPDATE = "ACTION_UPDATE"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_PLAY = "com.example.PLAY"
        const val ACTION_PAUSE = "com.example.PAUSE"
        const val ACTION_NEXT = "com.example.NEXT"
        const val ACTION_PREV = "com.example.PREV"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopRotationCoroutine()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PLAY -> {
                AuraPlayerViewModel.instance?.togglePlayPause()
                return START_STICKY
            }
            ACTION_PAUSE -> {
                AuraPlayerViewModel.instance?.togglePlayPause()
                return START_STICKY
            }
            ACTION_NEXT -> {
                WidgetRotationTracker.reset()
                AuraPlayerViewModel.instance?.skipNext()
                return START_STICKY
            }
            ACTION_PREV -> {
                WidgetRotationTracker.reset()
                AuraPlayerViewModel.instance?.skipPrevious()
                return START_STICKY
            }
        }

        val trackTitle = intent?.getStringExtra("track_title") ?: "AURA Player"
        val trackArtist = intent?.getStringExtra("track_artist") ?: ""
        val isPlaying = intent?.getBooleanExtra("is_playing", false) ?: false

        val notification = buildNotification(trackTitle, trackArtist, isPlaying)

        if (intent?.action == ACTION_START) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notification)
        }

        if (isPlaying) {
            startRotationCoroutine()
        } else {
            stopRotationCoroutine()
            // Make one final broadcast to ensure UI updates to correct paused state rotation
            broadcastWidgetUpdate(WidgetRotationTracker.angle.value)
        }

        return START_STICKY
    }

    private fun startRotationCoroutine() {
        if (rotationJob != null) return
        rotationJob = serviceScope.launch {
            while (isActive) {
                delay(100)
                val angle = WidgetRotationTracker.updateAngle(System.currentTimeMillis())
                broadcastWidgetUpdate(angle)
            }
        }
    }

    private fun stopRotationCoroutine() {
        rotationJob?.cancel()
        rotationJob = null
    }

    private fun broadcastWidgetUpdate(angle: Float) {
        val updateIntent = Intent("com.example.ACTION_UPDATE_WIDGET").apply {
            putExtra("angle", angle)
            setClass(this@AuraMediaService, AuraWidgetProvider::class.java)
        }
        sendBroadcast(updateIntent)
    }

    @Suppress("DEPRECATION")
    private fun buildNotification(title: String, artist: String, isPlaying: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseIntent = PendingIntent.getService(
            this, 1,
            Intent(this, AuraMediaService::class.java).apply {
                action = if (isPlaying) ACTION_PAUSE else ACTION_PLAY
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextIntent = PendingIntent.getService(
            this, 2,
            Intent(this, AuraMediaService::class.java).apply {
                action = ACTION_NEXT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = PendingIntent.getService(
            this, 3,
            Intent(this, AuraMediaService::class.java).apply {
                action = ACTION_PREV
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val track = AuraPlayerViewModel.currentTrack
        val bitmap = track?.let { t ->
            val cacheFile = java.io.File(cacheDir, "album_art_${t.id}.jpg")
            val rawBitmap = if (cacheFile.exists()) {
                try {
                    android.graphics.BitmapFactory.decodeFile(cacheFile.absolutePath)
                } catch (_: Exception) {
                    null
                }
            } else {
                t.albumId?.let { albId ->
                    try {
                        val uri = android.content.ContentUris.withAppendedId(
                            android.net.Uri.parse("content://media/external/audio/albumart"),
                            albId
                        )
                        contentResolver.openInputStream(uri).use { stream ->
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

        // Custom expanded RemoteViews
        val expandedViews = RemoteViews(packageName, R.layout.notification_aura_player).apply {
            setTextViewText(R.id.notification_track_title, title.uppercase())
            setTextViewText(R.id.notification_track_artist, artist.uppercase())
            
            // Set cover art
            if (bitmap != null) {
                setImageViewBitmap(R.id.notification_album_art, bitmap)
            } else {
                setImageViewResource(R.id.notification_album_art, R.drawable.ic_music_note)
            }

            // Set play/pause icon
            setImageViewResource(
                R.id.notification_play_pause,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )

            // Setup buttons intents
            setOnClickPendingIntent(R.id.notification_play_pause, playPauseIntent)
            setOnClickPendingIntent(R.id.notification_next, nextIntent)
            setOnClickPendingIntent(R.id.notification_prev, prevIntent)
        }

        val sessionToken = AuraPlayerViewModel.sessionToken

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openIntent)
            .setOngoing(isPlaying)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCustomBigContentView(expandedViews)
            .setCustomContentView(expandedViews) // collasped uses custom too for simplicity

        // Apply MediaStyle
        val mediaStyle = Notification.MediaStyle()
        if (sessionToken != null) {
            mediaStyle.setMediaSession(sessionToken)
        }
        builder.setStyle(mediaStyle)

        return builder.build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "AURA Playback",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "AURA Music Player playback controls"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopRotationCoroutine()
        serviceJob.cancel()
        super.onDestroy()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }
}
