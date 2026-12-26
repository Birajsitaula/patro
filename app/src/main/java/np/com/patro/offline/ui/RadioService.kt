package np.com.patro.offline.ui

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import np.com.patro.offline.data.AppPreferences
import np.com.patro.offline.data.Radio
import np.com.patro.offline.data.Station

class RadioService : MediaSessionService() {
    private lateinit var session: MediaSession
    private val stations by lazy { Radio.directory(this).associateBy { it.id } }
    private val handler = Handler(Looper.getMainLooper())

    private fun item(station: Station, index: Int): MediaItem {
        val title = if (AppPreferences(this).isNepaliLanguage) station.local else station.name
        return MediaItem.Builder().setMediaId(station.id).setUri(station.streams[index])
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(station.subtitle)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION).build())
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, true)
            setHandleAudioBecomingNoisy(true)
            setWakeMode(C.WAKE_MODE_LOCAL)
        }
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val current = player.currentMediaItem ?: return
                val station = stations[current.mediaId] ?: return
                val uri = current.localConfiguration?.uri?.toString() ?: return
                val next = station.streams.indexOf(uri) + 1
                if (next !in 1 until station.streams.size) return
                // Player enters IDLE after the error callback. Never restart after a stop or switch.
                handler.post {
                    if (player.playerError === error && player.currentMediaItem == current && player.playWhenReady) {
                        player.setMediaItem(item(station, next))
                        player.prepare()
                    }
                }
            }
        })
        val activity = PendingIntent.getActivity(this, 0, Intent(this, RadioActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE)
        session = MediaSession.Builder(this, player).setSessionActivity(activity)
            .setCallback(object : MediaSession.Callback {
                override fun onAddMediaItems(session: MediaSession, controller: MediaSession.ControllerInfo,
                    mediaItems: List<MediaItem>): ListenableFuture<List<MediaItem>> {
                    // Only bundled station IDs are accepted, never a controller-provided URI.
                    return Futures.immediateFuture(mediaItems.mapNotNull { requested ->
                        stations[requested.mediaId]?.let { item(it, 0) }
                    })
                }
            }).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        session.player.release()
        session.release()
        super.onDestroy()
    }
}
