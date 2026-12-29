package app.ntg.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.ntg.android.data.Catalog
import app.ntg.android.data.ProfileData
import app.ntg.android.data.VodItem

@Composable
fun HighlightsScreen(
    catalog: Catalog,
    profileData: ProfileData,
    onPlay: (String, String, String, List<String>, Int) -> Unit,
) {
    val movies = remember(catalog.movies) {
        catalog.movies
            .sortedWith(
                compareByDescending<VodItem> {
                    it.name.contains("4K", true) || it.name.contains("UHD", true)
                }.thenByDescending { it.rating },
            )
            .take(24)
    }
    val series = remember(catalog.series) {
        catalog.series.sortedByDescending { it.cover.isNotEmpty() }.take(24)
    }
    val continueItems = remember(catalog, profileData.progress) {
        val episodes = catalog.series.flatMap { it.episodes }
        profileData.progress.values.sortedByDescending { it.updatedAt }.take(12).mapNotNull { p ->
            val ch = catalog.channels.firstOrNull { it.id == p.itemId }
            val mv = catalog.movies.firstOrNull { it.id == p.itemId }
            val ep = episodes.firstOrNull { it.id == p.itemId }
            when {
                ch != null -> Triple(p, ch.name, ch.url)
                mv != null -> Triple(p, mv.name, mv.url)
                ep != null -> Triple(p, ep.title, ep.url)
                else -> null
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (continueItems.isNotEmpty()) {
            Text("Continuar assistindo", style = MaterialTheme.typography.titleMedium, color = NtgCyan)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(continueItems, key = { it.first.itemId }) { (p, name, url) ->
                    TvCard(onClick = { onPlay(url, name, p.itemId, listOf(url), 0) }, modifier = Modifier.width(200.dp)) {
                        Text(name, style = MaterialTheme.typography.titleSmall, color = NtgOnBackground, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (p.durationMs > 0) "Parou em ${fmtClock(p.positionMs)} de ${fmtClock(p.durationMs)}"
                            else "Parou em ${fmtClock(p.positionMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NtgMuted,
                        )
                        if (p.durationMs > 0) {
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (p.positionMs.toFloat() / p.durationMs).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(3.dp),
                                color = NtgCyan,
                                trackColor = NtgSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
        Text("Filmes em destaque", style = MaterialTheme.typography.titleMedium, color = NtgCyan)
        Spacer(Modifier.height(8.dp))
        if (movies.isEmpty()) {
            Text("Nenhum filme nesta lista.", color = NtgMuted)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(movies, key = { it.id }) { m ->
                    Box(Modifier.width(120.dp)) {
                        PosterCard(m.cover, m.name, m.rating, onClick = { onPlay(m.url, m.name, m.id, listOf(m.url), 0) })
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Séries em destaque", style = MaterialTheme.typography.titleMedium, color = NtgCyan)
        Spacer(Modifier.height(8.dp))
        if (series.isEmpty()) {
            Text("Nenhuma série nesta lista.", color = NtgMuted)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(series, key = { it.id }) { s ->
                    val eps = s.episodes
                    Box(Modifier.width(120.dp)) {
                        PosterCard(
                            s.cover,
                            s.name,
                            onClick = {
                                eps.firstOrNull()?.let { e ->
                                    onPlay(e.url, "${s.name} · T${e.season}E${e.episode}", e.id, eps.map { it.url }, 0)
                                }
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

private fun fmtClock(ms: Long): String = "${ms / 60000}:" + "%02d".format(ms / 1000 % 60)