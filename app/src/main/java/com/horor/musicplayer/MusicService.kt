package com.horror.musicplayer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class MusicService : Service() {

    private val binder = MusicBinder()
    var mediaPlayer: MediaPlayer? = null
    var songList: List<Pair<String, Uri>> = emptyList()
    var currentIndex: Int = 0
    var onSongChanged: ((String) -> Unit)? = null

    inner class MusicBinder : Binder() {
        fun getService(): MusicService = this@MusicService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    fun playSong(index: Int) {
        if (songList.isEmpty() || index !in songList.indices) return
        currentIndex = index
        val (title, uri) = songList[currentIndex]

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(applicationContext, uri)
            prepare()
            start()
            setOnCompletionListener {
                playNext()
            }
        }

        onSongChanged?.invoke(title)
        startForeground(1, buildNotification(title))
    }

    fun togglePlayPause(): Boolean {
        val mp = mediaPlayer ?: return false
        return if (mp.isPlaying) {
            mp.pause()
            stopForeground(STOP_FOREGROUND_DETACH)
            false
        } else {
            mp.start()
            val title = songList.getOrNull(currentIndex)?.first ?: "Cursed Audio"
            startForeground(1, buildNotification(title))
            true
        }
    }

    fun playNext() {
        if (songList.isEmpty()) return
        val nextIndex = (currentIndex + 1) % songList.size
        playSong(nextIndex)
    }

    fun playPrev() {
        if (songList.isEmpty()) return
        val prevIndex = if (currentIndex - 1 < 0) songList.size - 1 else currentIndex - 1
        playSong(prevIndex)
    }

    private fun buildNotification(songTitle: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, "HORROR_MUSIC_CHANNEL")
            .setContentTitle("Cursed Sound Berjalan")
            .setContentText(songTitle)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "HORROR_MUSIC_CHANNEL",
                "Pemutar Musik Latar Belakang",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        mediaPlayer?.release()
        super.onDestroy()
    }
}
