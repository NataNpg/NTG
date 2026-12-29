package app.ntg.android.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PlayerManager(private val context: Context) {
    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setRenderersFactory(DefaultRenderersFactory(context).setEnableDecoderFallback(true))
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true))
        )
        .build()

    init {
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                runCatching {
                    File(context.filesDir, "last_play.txt").writeText(buildString {
                        appendLine("NTG 1.0 · player · " + SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date()))
                        appendLine("url=" + (player.currentMediaItem?.localConfiguration?.uri ?: "-"))
                        appendLine("erro=" + error.errorCodeName + " · " + error.message)
                        val f = player.videoFormat
                        appendLine("video=" + if (f == null) "-" else "${f.sampleMimeType} ${f.width}x${f.height} codecs=${f.codecs}")
                        appendLine("causa=" + (error.cause?.message ?: "-"))
                    })
                }
            }
        })
    }

    fun play(url: String, positionMs: Long = 0L) {
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        if (positionMs > 0) player.seekTo(positionMs)
        player.playWhenReady = true
    }

    fun toggle() { player.playWhenReady = !player.playWhenReady }
    fun seekBy(deltaMs: Long) { player.seekTo((player.currentPosition + deltaMs).coerceAtLeast(0)) }
    fun positionMs(): Long = player.currentPosition
    fun durationMs(): Long = player.duration.coerceAtLeast(0)
    fun release() { player.release() }
}