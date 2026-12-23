package com.spenreels

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.graphics.Path
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

class PenService : AccessibilityService() {
    companion object { var instance: PenService? = null }

    private var session: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())

    // Keeps us the "last app that played audio", so pen clicks come to us, not the reel app.
    private val reclaim = object : Runnable {
        override fun run() {
            playSilence()
            handler.postDelayed(this, 3000)
        }
    }

    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        stop()
        instance = null
        super.onDestroy()
    }

    fun toggle() {
        if (session == null) start() else stop()
        val state = if (session == null) "OFF" else "ON"
        Toast.makeText(this, "Pen remote $state", Toast.LENGTH_SHORT).show()
    }

    private fun start() {
        val s = MediaSession(this, "SPenReels")
        s.setCallback(object : MediaSession.Callback() {
            // Samsung sends play/pause for one click and "next" for a double click.
            override fun onPlay() = pressed("single", Action.NEXT)
            override fun onPause() = pressed("single", Action.NEXT)
            override fun onSkipToNext() = pressed("double", Action.PREVIOUS)
        })
        s.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT
                )
                .setState(PlaybackState.STATE_PLAYING, 0, 1f)
                .build()
        )
        s.isActive = true
        session = s

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("pen", "Pen remote", NotificationManager.IMPORTANCE_LOW)
        )
        val note = Notification.Builder(this, "pen")
            .setSmallIcon(android.R.drawable.ic_media_next)
            .setContentTitle("Pen remote is on")
            .setStyle(Notification.MediaStyle().setMediaSession(s.sessionToken))
            .setOngoing(true)
            .build()
        nm.notify(1, note)
        reclaim.run()
    }

    private fun stop() {
        handler.removeCallbacks(reclaim)
        session?.release()
        session = null
        getSystemService(NotificationManager::class.java).cancel(1)
    }

    private fun playSilence() {
        val data = ShortArray(4000) // half a second at 8 kHz
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(8000)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(data.size * 2)
            .build()
        track.write(data, 0, data.size)
        track.play()
        handler.postDelayed({ track.release() }, 700)
    }

    private fun pressed(key: String, fallback: Action) {
        val saved = getSharedPreferences("pen", MODE_PRIVATE).getString(key, fallback.name)
        run(Action.valueOf(saved ?: fallback.name))
        handler.postDelayed({ playSilence() }, 800)
    }

    private fun run(action: Action) {
        when (action) {
            Action.NEXT -> swipe(.5f, .72f, .5f, .28f)
            Action.PREVIOUS -> swipe(.5f, .28f, .5f, .72f)
            Action.SWIPE_LEFT -> swipe(.85f, .5f, .15f, .5f)
            Action.SWIPE_RIGHT -> swipe(.15f, .5f, .85f, .5f)
            Action.LIKE -> tap(2)
            Action.PAUSE -> tap(1)
            Action.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
            Action.HOME -> performGlobalAction(GLOBAL_ACTION_HOME)
            Action.SCREENSHOT -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            Action.NONE -> {}
        }
    }

    private fun screen() =
        getSystemService(WindowManager::class.java).currentWindowMetrics.bounds

    private fun swipe(x1: Float, y1: Float, x2: Float, y2: Float) {
        val b = screen()
        val path = Path().apply {
            moveTo(b.width() * x1, b.height() * y1)
            lineTo(b.width() * x2, b.height() * y2)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 220)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun tap(times: Int) {
        val b = screen()
        val path = Path().apply { moveTo(b.width() * .5f, b.height() * .45f) }
        val gesture = GestureDescription.Builder()
        repeat(times) {
            gesture.addStroke(GestureDescription.StrokeDescription(path, it * 120L, 40))
        }
        dispatchGesture(gesture.build(), null, null)
    }
}
