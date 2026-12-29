package app.ntg.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.ntg.android.data.Channel
import app.ntg.android.data.EpgEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun epgNowNext(epg: List<EpgEvent>, channelId: String, now: Long): Pair<EpgEvent?, EpgEvent?> {
    if (channelId.isEmpty()) return null to null
    val events = epg.filter { it.channelId == channelId }.sortedBy { it.start }
    val current = events.lastOrNull { it.start <= now && it.stop > now }
    val next = events.firstOrNull { it.start > now }
    return current to next
}

internal fun fmtTime(ms: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

@Composable
fun GuideScreen(epg: List<EpgEvent>, channels: List<Channel>) {
    if (epg.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(32.dp)) {
            Text("Informe uma URL XMLTV em Listas para ver a programação.", color = NtgMuted)
        }
        return
    }
    val now = remember { System.currentTimeMillis() }
    val byChannel = remember(epg) { epg.groupBy { it.channelId } }
    val names = remember(channels) {
        channels.associate { it.tvgId to it.name } + channels.associate { it.id to it.name }
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(byChannel.entries.toList(), key = { it.key }) { (channelId, events) ->
            TvCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                Text(names[channelId] ?: channelId, style = MaterialTheme.typography.titleMedium, color = NtgCyan)
                Spacer(Modifier.height(6.dp))
                events.sortedBy { it.start }.take(12).forEach { e ->
                    val live = e.start <= now && e.stop > now
                    Text(
                        "${fmtTime(e.start)}–${fmtTime(e.stop)}  ${e.title}${if (live) "  · AO VIVO AGORA" else ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (live) NtgOnBackground else NtgMuted,
                    )
                }
            }
        }
    }
}