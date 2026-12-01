package com.novaisland.pro.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.novaisland.pro.NovaNotificationListener

/** Live state of the media session currently playing, as the system reports it. */
data class MediaSnapshot(
    val packageName: String,
    val title: String,
    val artist: String,
    val albumArt: Bitmap?,
    val playing: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAtElapsed: Long,
    val speed: Float
) {
    fun currentPosition(): Long {
        if (!playing || durationMs <= 0L) return positionMs
        val delta = ((SystemClock.elapsedRealtime() - updatedAtElapsed) * speed).toLong()
        return (positionMs + delta).coerceIn(0L, durationMs)
    }

    fun progressFraction(): Float =
        if (durationMs <= 0L) 0f else (currentPosition().toFloat() / durationMs).coerceIn(0f, 1f)
}

/**
 * Bridges the system MediaSession into the island: album art, progress and transport controls
 * without re-implementing a player. The notification listener holds the required access.
 */
object MediaSessionBridge {
    var snapshot by mutableStateOf<MediaSnapshot?>(null)
        private set

    private var controller: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() {
            controller = null
            snapshot = null
        }
    }

    fun refresh(context: Context) {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        val component = ComponentName(context, NovaNotificationListener::class.java)
        val sessions = runCatching { manager.getActiveSessions(component) }.getOrNull() ?: return
        val active = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
            ?: return

        if (active.sessionToken != controller?.sessionToken) {
            runCatching { controller?.unregisterCallback(callback) }
            controller = active
            runCatching { active.registerCallback(callback) }
        }
        publish()
    }

    private fun publish() {
        val current = controller ?: run {
            snapshot = null
            return
        }
        val metadata = current.metadata
        val state = current.playbackState
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: run {
            snapshot = null
            return
        }
        snapshot = MediaSnapshot(
            packageName = current.packageName,
            title = title,
            artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM)
                ?: "",
            albumArt = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART),
            playing = state?.state == PlaybackState.STATE_PLAYING,
            positionMs = state?.position ?: 0L,
            durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION),
            updatedAtElapsed = SystemClock.elapsedRealtime(),
            speed = state?.playbackSpeed?.takeIf { it > 0f } ?: 1f
        )
    }

    fun togglePlayPause() {
        val current = controller ?: return
        val controls = current.transportControls ?: return
        if (current.playbackState?.state == PlaybackState.STATE_PLAYING) {
            runCatching { controls.pause() }
        } else {
            runCatching { controls.play() }
        }
        publish()
    }

    fun next() {
        runCatching { controller?.transportControls?.skipToNext() }
    }

    fun previous() {
        runCatching { controller?.transportControls?.skipToPrevious() }
    }
}
