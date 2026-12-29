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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.ntg.android.data.ProfileData
import app.ntg.android.data.VodItem
import coil.compose.AsyncImage

@Composable
fun VodScreen(
    movies: List<VodItem>,
    profileData: ProfileData,
    onPlay: (String, String, String, List<String>, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    category: String,
    query: String,
    library: Library,
    grid: Boolean,
) {
    var detail by remember { mutableStateOf<VodItem?>(null) }
    val filtered = remember(movies, query, category, library, profileData) {
        movies.filter {
            (category == "Todos" || it.group == category) &&
                (library != Library.FAVORITOS || it.id in profileData.favorites) &&
                (library != Library.CONTINUAR || it.id in profileData.progress) &&
                (query.isBlank() || it.name.contains(query, true))
        }
    }

    if (filtered.isEmpty()) {
        Text("Nenhum filme encontrado.", color = NtgMuted)
    } else if (grid) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(filtered, key = { it.id }) { m ->
                PosterCard(m.cover, m.name, m.rating, onClick = { detail = m })
            }
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(filtered, key = { it.id }) { m ->
                TvCard(onClick = { detail = m }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.width(38.dp).height(54.dp).clip(RoundedCornerShape(6.dp)).background(NtgSurfaceVariant)) {
                            AsyncImage(model = m.cover.ifEmpty { null }, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Column(Modifier.weight(1f)) {
                            Text(m.name, style = MaterialTheme.typography.titleSmall, color = NtgOnBackground, maxLines = 1)
                            Text(m.group, style = MaterialTheme.typography.bodySmall, color = NtgMuted, maxLines = 1)
                        }
                        if (m.rating.isNotEmpty()) {
                            Text(
                                m.rating,
                                style = MaterialTheme.typography.labelMedium,
                                color = NtgBackground,
                                modifier = Modifier.background(NtgCyan, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Icon(
                            if (m.id in profileData.favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            tint = if (m.id in profileData.favorites) Color(0xFFEC4899) else NtgMuted,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }

    val m = detail
    if (m != null) {
        AlertDialog(
            onDismissRequest = { detail = null },
            containerColor = NtgSurface,
            title = { Text(m.name, color = NtgOnBackground) },
            text = {
                Row {
                    if (m.cover.isNotEmpty()) {
                        AsyncImage(
                            model = m.cover,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.width(110.dp).height(160.dp).clip(RoundedCornerShape(8.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        if (m.rating.isNotEmpty()) Text("Nota ${m.rating}", color = NtgCyan)
                        Text(
                            m.plot.ifEmpty { "Sem sinopse." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = NtgMuted,
                            maxLines = 8,
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onToggleFavorite(m.id) }) {
                        Icon(
                            if (m.id in profileData.favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            tint = if (m.id in profileData.favorites) NtgError else NtgMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (m.id in profileData.favorites) "Favoritado" else "Favoritar", color = NtgOnBackground)
                    }
                    TextButton(onClick = {
                        detail = null
                        onPlay(m.url, m.name, m.id, listOf(m.url), 0)
                    }) { Text("Assistir", color = NtgCyan) }
                }
            },
            dismissButton = { TextButton({ detail = null }) { Text("Fechar", color = NtgMuted) } },
        )
    }
}

@Composable
internal fun PosterCard(cover: String, name: String, rating: String = "", onClick: () -> Unit) {
    TvCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().height(170.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(NtgSurfaceVariant)
                .border(1.dp, NtgOutline, RoundedCornerShape(8.dp))
        ) {
            AsyncImage(
                model = cover.ifEmpty { null },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxWidth().height(52.dp).align(Alignment.BottomCenter).background(
                    Brush.verticalGradient(listOf(NtgBackground.copy(alpha = 0f), NtgBackground.copy(alpha = 0.92f)))
                )
            )
            if (rating.isNotEmpty()) {
                Text(
                    rating,
                    style = MaterialTheme.typography.labelMedium,
                    color = NtgBackground,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .background(NtgCyan, RoundedCornerShape(5.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            Text(
                name,
                style = MaterialTheme.typography.labelMedium,
                color = NtgOnBackground,
                maxLines = 2,
                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 6.dp, vertical = 5.dp),
            )
        }
    }
}