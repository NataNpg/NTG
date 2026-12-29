package app.ntg.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.ntg.android.data.Channel
import app.ntg.android.data.Catalog
import app.ntg.android.data.EpgEvent
import app.ntg.android.data.ProfileData
import coil.compose.AsyncImage

@Composable
fun LiveScreen(
    catalog: Catalog,
    profileData: ProfileData,
    onPlay: (String, String, String, List<String>, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    category: String,
    query: String,
    library: Library,
    grid: Boolean,
) {
    val filtered = remember(catalog.channels, category, query, library, profileData) {
        catalog.channels.filter { c ->
            (category == "Todos" || c.group == category) &&
                (library != Library.FAVORITOS || c.id in profileData.favorites) &&
                (library != Library.CONTINUAR || c.id in profileData.progress) &&
                (query.isBlank() || c.name.contains(query, true) || c.number.toString() == query.trim())
        }
    }
    val now = remember { System.currentTimeMillis() }
    val urls = remember(filtered) { filtered.map { it.url } }
    val play: (Channel, Int) -> Unit = { c, i -> onPlay(c.url, c.name, c.id, urls, i) }

    if (filtered.isEmpty()) {
        Text("Nenhum canal encontrado.", color = NtgMuted)
        return
    }
    if (grid) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(filtered, key = { it.id }) { c ->
                val i = urls.indexOf(c.url).coerceAtLeast(0)
                TvCard(onClick = { play(c, i) }, modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(44.dp).background(Color.White, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (c.logo.isNotEmpty()) {
                                AsyncImage(model = c.logo, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp))
                            } else {
                                Icon(Icons.Filled.LiveTv, contentDescription = null, tint = NtgMuted, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "%03d · ${c.name}".format(c.number),
                            style = MaterialTheme.typography.titleSmall,
                            color = NtgOnBackground,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(4.dp))
                        Badges(c.name)
                    }
                }
            }
        }
        return
    }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        itemsIndexed(filtered, key = { _, c -> c.id }) { i, c ->
            ChannelRow(
                c,
                epg = catalog.epg,
                now = now,
                fav = c.id in profileData.favorites,
                onClick = { play(c, i) },
                onFav = { onToggleFavorite(c.id) },
            )
        }
    }
}

@Composable
private fun Badges(name: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (name.contains("4K", true)) Badge("4K", Color(0xFFFFC53D), filled = true)
        if (name.contains("FHD", true)) Badge("FHD", NtgCyan, filled = false)
        if (name.contains("HD", true) && !name.contains("FHD", true)) Badge("HD", Color(0xFF3DD68C), filled = false)
        if (name.contains("ALT", true)) Badge("ALT", Color(0xFFFF9F43), filled = false)
    }
}

@Composable
private fun Badge(text: String, color: Color, filled: Boolean) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = if (filled) NtgBackground else color,
        modifier = Modifier
            .background(if (filled) color else Color.Transparent, RoundedCornerShape(4.dp))
            .border(1.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

@Composable
private fun ChannelRow(
    c: Channel,
    epg: List<EpgEvent>,
    now: Long,
    fav: Boolean,
    onClick: () -> Unit,
    onFav: () -> Unit,
) {
    val (current, _) = epgNowNext(epg, c.tvgId, now)
    TvCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("%03d".format(c.number), style = MaterialTheme.typography.labelMedium, color = NtgMuted, modifier = Modifier.width(28.dp))
            Box(
                Modifier.size(34.dp).background(Color.White, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (c.logo.isNotEmpty()) {
                    AsyncImage(model = c.logo, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(3.dp))
                } else {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, tint = NtgMuted, modifier = Modifier.size(16.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleSmall, color = NtgOnBackground, maxLines = 1)
                Text(current?.title ?: c.group, style = MaterialTheme.typography.bodySmall, color = NtgMuted, maxLines = 1)
            }
            Badges(c.name)
            IconButton(onClick = onFav, modifier = Modifier.size(28.dp)) {
                Icon(
                    if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = if (fav) Color(0xFFEC4899) else NtgMuted,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}