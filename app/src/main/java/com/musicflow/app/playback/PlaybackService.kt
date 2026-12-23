package com.musicflow.app.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.musicflow.app.MainActivity
import com.musicflow.app.R

/** Reproduce en segundo plano, con notificación, pantalla de bloqueo y fundido entre canciones. */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private var player: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    // El fundido lo hace el servicio, así funciona con la pantalla apagada y por Bluetooth.
    private val fadeTick = object : Runnable {
        override fun run() {
            applyFade()
            handler.postDelayed(this, 150L)
        }
    }

    private fun applyFade() {
        val p = player ?: return
        val fade = getSharedPreferences("mf", MODE_PRIVATE).getLong("fade_ms", 0L)
        if (fade <= 0L) {
            if (p.volume != 1f) p.volume = 1f
            return
        }
        if (!p.isPlaying) return
        val pos = p.currentPosition
        val dur = p.duration
        var v = 1f
        if (pos < fade) v = minOf(v, pos.toFloat() / fade)
        if (dur != C.TIME_UNSET && dur > 0L && p.repeatMode != Player.REPEAT_MODE_ONE) {
            val remaining = dur - pos
            if (remaining < fade) v = minOf(v, remaining.toFloat() / fade)
        }
        p.volume = v.coerceIn(0f, 1f)
    }

    override fun onCreate() {
        super.onCreate()
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player = exo

        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        session = MediaSession.Builder(this, exo).setSessionActivity(openApp).build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(this).apply { setSmallIcon(R.drawable.ic_stat_music) }
        )
        handler.post(fadeTick)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(fadeTick)
        session?.run {
            player.release()
            release()
        }
        session = null
        this.player = null
        super.onDestroy()
    }
}
