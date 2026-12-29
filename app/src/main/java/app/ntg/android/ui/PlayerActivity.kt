package app.ntg.android.ui

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import app.ntg.android.data.ProfileManager
import app.ntg.android.data.Progress
import app.ntg.android.data.Store
import app.ntg.android.player.PlayerManager

class PlayerActivity : ComponentActivity() {

    private lateinit var manager: PlayerManager
    private lateinit var store: Store
    private lateinit var profiles: ProfileManager

    private var playlist: List<String> = emptyList()
    private var index by mutableIntStateOf(0)
    private var title by mutableStateOf("")
    private var itemId = ""
    private var playError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(getSharedPreferences("ntg", MODE_PRIVATE), filesDir)
        profiles = ProfileManager(store)
        manager = PlayerManager(this)

        val url = intent.getStringExtra("url") ?: ""
        title = intent.getStringExtra("title") ?: ""
        itemId = intent.getStringExtra("item_id") ?: ""
        playlist = app.ntg.android.player.PlayerQueue.urls.ifEmpty { listOf(url) }
        index = intent.getIntExtra("index", app.ntg.android.player.PlayerQueue.index)
            .coerceIn(0, (playlist.size - 1).coerceAtLeast(0))

        val resume = if (itemId.isNotEmpty()) {
            store.profileData(profiles.active().id).progress[itemId]?.positionMs ?: 0L
        } else 0L
        manager.play(playlist.getOrElse(index) { url }, resume)
        manager.player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playError = error.errorCodeName + " · " + (error.cause?.message ?: error.message ?: "")
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) playError = null
            }
        })

        setContent {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = manager.player
                            useController = true
                            controllerShowTimeoutMs = 3000
                        }
                    },
                    update = { view -> view.useController = playError == null },
                    modifier = Modifier.fillMaxSize()
                )
                if (title.isNotEmpty()) {
                    Text(
                        title,
                        color = NtgOnBackground,
                        fontSize = 20.sp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .background(Color(0x99000000))
                            .padding(16.dp)
                    )
                }
                val err = playError
                if (err != null) {
                    Column(
                        Modifier.align(Alignment.Center).fillMaxWidth(0.6f).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Falha na reprodução", color = NtgOnBackground, fontSize = 22.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(err, color = NtgMuted, fontSize = 14.sp, maxLines = 4)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                playError = null
                                manager.play(playlist.getOrElse(index) { url })
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NtgPrimary, contentColor = Color.White),
                        ) { Text("Tentar novamente") }
                    }
                }
            }
        }
    }

    private fun zap(delta: Int) {
        if (playlist.size < 2) return
        saveProgress()
        index = (index + delta + playlist.size) % playlist.size
        title = "Canal ${index + 1}"
        itemId = ""
        manager.play(playlist[index])
    }

    private fun saveProgress() {
        if (itemId.isEmpty()) return
        val pos = manager.positionMs()
        if (pos <= 0) return
        val p = profiles.active()
        val data = store.profileData(p.id)
        store.saveProfileData(
            p.id,
            data.copy(progress = data.progress + (itemId to Progress(itemId, pos, manager.durationMs(), System.currentTimeMillis())))
        )
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    manager.toggle()
                    if (!manager.player.playWhenReady) saveProgress()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> { manager.seekBy(-10_000); return true }
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { manager.seekBy(10_000); return true }
                KeyEvent.KEYCODE_DPAD_UP -> { zap(-1); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { zap(1); return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() {
        super.onPause()
        saveProgress()
        manager.player.pause()
    }

    override fun onDestroy() {
        manager.release()
        super.onDestroy()
    }
}