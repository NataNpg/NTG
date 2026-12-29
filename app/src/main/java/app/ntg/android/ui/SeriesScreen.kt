package app.ntg.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.ntg.android.data.ProfileData
import app.ntg.android.data.Series
import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import app.ntg.android.source.XtreamClient
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SeriesScreen(
    series: List<Series>,
    activeSource: Source?,
    profileData: ProfileData,
    onPlay: (String, String, String, List<String>, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    category: String,
    query: String,
    library: Library,
    grid: Boolean,
) {
    var open by remember { mutableStateOf<Series?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val filtered = remember(series, query, category, library, profileData) {
        series.filter {
            (category == "Todos" || it.group == category) &&
                (library != Library.FAVORITOS || it.id in profileData.favorites) &&
                (library != Library.CONTINUAR || it.episodes.any { e -> e.id in profileData.progress }) &&
                (query.isBlank() || it.name.contains(query, true))
        }
    }

    val s = open
    if (s != null && s.episodes.isEmpty() && activeSource?.type == SourceType.XTREAM) {
        LaunchedEffect(s.id) {
            loading = true
            error = ""
            try {
                val full = withContext(Dispatchers.IO) {
                    XtreamClient(activeSource.url, activeSource.username, activeSource.password).seriesInfo(s.id)
                }
                open = full.copy(name = full.name.ifEmpty { s.name }, cover = full.cover.ifEmpty { s.cover })
            } catch (e: Exception) {
                error = "Não foi possível carregar os episódios: ${e.message}"
            }
            loading = false
        }
    }

    if (s == null) {
        if (filtered.isEmpty()) {
            Text(if (series.isEmpty()) "Nenhuma série nesta lista." else "Nenhuma série encontrada.", color = NtgMuted)
            return
        }
        if (grid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(120.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(filtered, key = { it.id }) { sr ->
                    PosterCard(sr.cover, sr.name, onClick = { open = sr })
                }
            }
            return
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(filtered, key = { it.id }) { sr ->
                TvCard(onClick = { open = sr }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.width(38.dp).height(54.dp).clip(RoundedCornerShape(6.dp)).background(NtgSurfaceVariant)) {
                            AsyncImage(model = sr.cover.ifEmpty { null }, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Column(Modifier.weight(1f)) {
                            Text(sr.name, style = MaterialTheme.typography.titleSmall, color = NtgOnBackground, maxLines = 1)
                            Text(sr.group, style = MaterialTheme.typography.bodySmall, color = NtgMuted, maxLines = 1)
                        }
                        Text("${sr.episodes.size} eps", style = MaterialTheme.typography.labelMedium, color = NtgMuted)
                    }
                }
            }
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvButton("Voltar") { open = null }
            Text(s.name, style = MaterialTheme.typography.titleLarge, color = NtgOnBackground, modifier = Modifier.weight(1f), maxLines = 1)
            TvButton(if (s.id in profileData.favorites) "Favoritado" else "Favoritar") { onToggleFavorite(s.id) }
        }
        Spacer(Modifier.height(10.dp))
        when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = NtgCyan, modifier = Modifier.height(24.dp).width(24.dp))
                Spacer(Modifier.width(10.dp))
                Text("Carregando episódios…", color = NtgMuted)
            }
            error.isNotEmpty() -> Text(error, color = NtgError)
            s.episodes.isEmpty() -> Text("Nenhum episódio disponível.", color = NtgMuted)
            else -> {
                val seasons = remember(s.episodes) { s.episodes.groupBy { it.season }.toSortedMap() }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    seasons.forEach { (season, eps) ->
                        item(key = "h$season") {
                            Text("Temporada $season", style = MaterialTheme.typography.titleMedium, color = NtgCyan)
                        }
                        itemsIndexed(eps, key = { _, e -> e.id }) { i, e ->
                            val urls = eps.map { it.url }
                            TvCard(onClick = {
                                onPlay(e.url, "${s.name} · T${e.season}E${e.episode} · ${e.title}", e.id, urls, i)
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "E${e.episode} · ${e.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NtgOnBackground,
                                    maxLines = 1,
                                )
                                if (e.plot.isNotEmpty()) {
                                    Text(e.plot, style = MaterialTheme.typography.bodySmall, color = NtgMuted, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}