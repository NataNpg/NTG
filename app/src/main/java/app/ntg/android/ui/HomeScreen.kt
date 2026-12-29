package app.ntg.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ntg.android.R
import app.ntg.android.data.Catalog
import app.ntg.android.data.ProfileData
import app.ntg.android.data.Source
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Library { TODOS, FAVORITOS, CONTINUAR }

private data class Section(val label: String, val feed: String, val title: String, val icon: ImageVector)

private val sections = listOf(
    Section("Destaques", "INÍCIO", "Destaques", Icons.Filled.Stars),
    Section("Ao Vivo", "CANAIS FEED", "Todos os canais", Icons.Filled.LiveTv),
    Section("Filmes", "FILMES FEED", "Filmes", Icons.Filled.Movie),
    Section("Séries", "SÉRIES FEED", "Séries", Icons.Filled.VideoLibrary),
    Section("Guia", "EPG", "Guia de programação", Icons.Filled.EventNote),
    Section("Listas", "FONTES", "Minhas listas", Icons.Filled.PlaylistPlay),
    Section("Configurações", "SISTEMA", "Configurações", Icons.Filled.Settings),
)

@Composable
fun HomeScreen(
    catalog: Catalog,
    profileName: String,
    profileData: ProfileData,
    sources: List<Source>,
    activeSource: Source?,
    onPlay: (String, String, String, List<String>, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenSetup: () -> Unit,
    onRetry: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenSource: (Source) -> Unit,
    onDeleteSource: (String) -> Unit,
    onSaveEpg: (Source, String) -> Unit,
) {
    var section by remember { mutableIntStateOf(0) }
    var library by remember { mutableStateOf(Library.TODOS) }
    var category by remember { mutableStateOf("Todos") }
    var query by remember { mutableStateOf("") }
    var grid by remember { mutableStateOf(true) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(30_000)
        }
    }
    fun go(i: Int) {
        section = i
        library = Library.TODOS
        category = "Todos"
        query = ""
        grid = i != 1
    }

    val items: List<Any> = when (section) {
        1 -> catalog.channels
        2 -> catalog.movies
        3 -> catalog.series
        else -> emptyList()
    }
    val ids = remember(items) {
        items.map {
            when (it) {
                is app.ntg.android.data.Channel -> listOf(it.id)
                is app.ntg.android.data.VodItem -> listOf(it.id)
                is app.ntg.android.data.Series -> listOf(it.id) + it.episodes.map { e -> e.id }
                else -> emptyList()
            }
        }.flatten().toSet()
    }
    val favCount = remember(items, profileData.favorites) {
        items.count {
            when (it) {
                is app.ntg.android.data.Channel -> it.id in profileData.favorites
                is app.ntg.android.data.VodItem -> it.id in profileData.favorites
                is app.ntg.android.data.Series -> it.id in profileData.favorites
                else -> false
            }
        }
    }
    val continueCount = remember(ids, profileData.progress) { profileData.progress.keys.count { it in ids } }
    val groups = remember(items) {
        items.mapNotNull {
            when (it) {
                is app.ntg.android.data.Channel -> it.group
                is app.ntg.android.data.VodItem -> it.group
                is app.ntg.android.data.Series -> it.group
                else -> null
            }
        }.filter { it.isNotEmpty() }.distinct()
    }
    val groupCounts = remember(items, groups) {
        groups.associateWith { g ->
            items.count {
                when (it) {
                    is app.ntg.android.data.Channel -> it.group == g
                    is app.ntg.android.data.VodItem -> it.group == g
                    is app.ntg.android.data.Series -> it.group == g
                    else -> false
                }
            }
        }
    }

    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier.width(212.dp).fillMaxHeight().background(NtgBackground).padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painter = painterResource(R.drawable.ntg_icon), contentDescription = "NTG", modifier = Modifier.size(30.dp))
                Column {
                    Text("NTG", style = MaterialTheme.typography.titleMedium, color = NtgOnBackground)
                    Text("TV PLAYER", style = MaterialTheme.typography.labelMedium, color = NtgCyan, letterSpacing = 2.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("NAVEGAÇÃO", style = MaterialTheme.typography.labelMedium, color = NtgMuted, letterSpacing = 2.sp)
            Spacer(Modifier.height(6.dp))
            sections.take(6).forEachIndexed { i, s ->
                NavRow(s.label, s.icon, selected = i == section) { go(i) }
            }
            Spacer(Modifier.weight(1f))
            ProfileChip(profileName, onOpenProfiles)
            Spacer(Modifier.height(6.dp))
            NavRow(sections[6].label, sections[6].icon, selected = section == 6) { go(6) }
        }

        Column(
            Modifier.width(248.dp).fillMaxHeight().background(NtgSurface).padding(12.dp),
        ) {
            Text("FONTE DA LISTA", style = MaterialTheme.typography.labelMedium, color = NtgMuted, letterSpacing = 2.sp)
            Spacer(Modifier.height(6.dp))
            var menu by remember { mutableStateOf(false) }
            Box {
                var focused by remember { mutableStateOf(false) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .focusable()
                        .clickable { menu = true }
                        .background(NtgSurfaceVariant, RoundedCornerShape(8.dp))
                        .border(if (focused) 2.dp else 1.dp, if (focused) NtgCyan else NtgOutline, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        activeSource?.name ?: "Nenhuma lista",
                        style = MaterialTheme.typography.titleSmall,
                        color = NtgOnBackground,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Filled.ExpandMore, contentDescription = "Trocar lista", tint = NtgMuted, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = NtgSurfaceVariant) {
                    sources.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s.name, color = if (s.id == activeSource?.id) NtgCyan else NtgOnBackground) },
                            onClick = { menu = false; onOpenSource(s) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Adicionar lista / QR", color = NtgCyan) },
                        onClick = { menu = false; onOpenSetup() },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "AO VIVO", 2 to "FILMES", 3 to "SÉRIES").forEach { (i, label) ->
                    QuickTab(sections[i].icon, label, active = section == i, modifier = Modifier.weight(1f)) { go(i) }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (section in 1..3) {
                Text("BIBLIOTECA", style = MaterialTheme.typography.labelMedium, color = NtgMuted, letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                NavRow("Todos os itens", Icons.Filled.GridView, selected = library == Library.TODOS, count = items.size) { library = Library.TODOS }
                NavRow("Favoritos", Icons.Filled.Favorite, selected = library == Library.FAVORITOS, count = favCount, tint = Color(0xFFEC4899)) { library = Library.FAVORITOS }
                NavRow("Continuar assistindo", Icons.Filled.History, selected = library == Library.CONTINUAR, count = continueCount, tint = Color(0xFFFFC53D)) { library = Library.CONTINUAR }
                Spacer(Modifier.height(14.dp))
                Text("CATEGORIAS", style = MaterialTheme.typography.labelMedium, color = NtgMuted, letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    item { PanelRow("Todas", items.size, category == "Todos") { category = "Todos" } }
                    items(groups, key = { it }) { g ->
                        PanelRow(g, groupCounts.getValue(g), category == g) { category = g }
                    }
                }
            } else {
                Text("NESTA LISTA", style = MaterialTheme.typography.labelMedium, color = NtgMuted, letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                NavRow("Canais", Icons.Filled.LiveTv, selected = false, count = catalog.channels.size) { go(1) }
                NavRow("Filmes", Icons.Filled.Movie, selected = false, count = catalog.movies.size) { go(2) }
                NavRow("Séries", Icons.Filled.VideoLibrary, selected = false, count = catalog.series.size) { go(3) }
                Spacer(Modifier.weight(1f))
            }
        }

        Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${activeSource?.name ?: "Lista"} › ${sections[section].feed}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NtgCyan,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                    )
                    Text(sections[section].title, style = MaterialTheme.typography.headlineMedium, color = NtgOnBackground, maxLines = 1)
                }
                if (section in 1..3) {
                    OutlinedTextField(
                        query, { query = it },
                        placeholder = { Text("Buscar…", color = NtgMuted) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NtgMuted, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NtgCyan,
                            unfocusedBorderColor = NtgOutline,
                            focusedContainerColor = NtgSurface,
                            unfocusedContainerColor = NtgSurface,
                            cursorColor = NtgCyan,
                        ),
                        modifier = Modifier.width(220.dp),
                    )
                    ViewToggle(grid) { grid = it }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)), style = MaterialTheme.typography.titleMedium, color = NtgOnBackground)
                    Text(
                        SimpleDateFormat("EEE, dd 'de' MMMM", Locale.forLanguageTag("pt-BR")).format(Date(now)).replace(".", ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = NtgMuted,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (section) {
                    0 -> HighlightsScreen(catalog, profileData, onPlay)
                    1 -> LiveScreen(catalog, profileData, onPlay, onToggleFavorite, category, query, library, grid)
                    2 -> VodScreen(catalog.movies, profileData, onPlay, onToggleFavorite, category, query, library, grid)
                    3 -> SeriesScreen(catalog.series, activeSource, profileData, onPlay, onToggleFavorite, category, query, library, grid)
                    4 -> GuideScreen(catalog.epg, catalog.channels)
                    5 -> ListsScreen(
                        sources = sources,
                        activeSourceId = activeSource?.id ?: "",
                        onOpenSetup = onOpenSetup,
                        onOpenSource = onOpenSource,
                        onDeleteSource = onDeleteSource,
                        onSaveEpg = onSaveEpg,
                    )
                    6 -> SettingsScreen(onOpenProfiles = onOpenProfiles)
                }
                if (catalog.error.isNotEmpty()) {
                    Row(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(12.dp)
                            .fillMaxWidth()
                            .background(NtgError.copy(alpha = 0.95f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Text(catalog.error, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f))
                        TvButton("Tentar de novo", onClick = onRetry)
                        TvButton("Reenviar lista", onClick = onOpenSetup)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    count: Int? = null,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || selected
    Row(
        Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .background(if (active) NtgSurfaceVariant else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(3.dp).height(16.dp).background(if (selected) NtgPrimary else Color.Transparent, RoundedCornerShape(2.dp)))
        Icon(icon, contentDescription = null, tint = tint ?: if (active) NtgCyan else NtgMuted, modifier = Modifier.size(17.dp))
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = if (active) NtgOnBackground else NtgMuted,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (count != null) Text("$count", style = MaterialTheme.typography.labelMedium, color = NtgMuted)
    }
}

@Composable
private fun QuickTab(icon: ImageVector, label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val on = focused || active
    Column(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .background(if (on) NtgPrimary else NtgSurfaceVariant, RoundedCornerShape(8.dp))
            .border(if (focused) 2.dp else 1.dp, if (focused) NtgCyan else NtgOutline, RoundedCornerShape(8.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (on) Color.White else NtgMuted, modifier = Modifier.size(17.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (on) Color.White else NtgMuted)
    }
}

@Composable
private fun PanelRow(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || selected
    Row(
        Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .background(if (active) NtgSurfaceVariant else Color.Transparent, RoundedCornerShape(8.dp))
            .border(1.dp, if (selected) NtgCyan else Color.Transparent, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (active) NtgOnBackground else NtgMuted,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text("$count", style = MaterialTheme.typography.labelMedium, color = NtgMuted)
    }
}

@Composable
private fun ViewToggle(grid: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.background(NtgSurface, RoundedCornerShape(8.dp)).border(1.dp, NtgOutline, RoundedCornerShape(8.dp)).padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf(true to Icons.Filled.GridView, false to Icons.Filled.ViewList).forEach { (g, icon) ->
            var focused by remember { mutableStateOf(false) }
            val on = grid == g
            Box(
                Modifier
                    .onFocusChanged { focused = it.isFocused }
                    .focusable()
                    .clickable { onChange(g) }
                    .background(if (on) NtgPrimary else Color.Transparent, RoundedCornerShape(6.dp))
                    .border(if (focused) 2.dp else 0.dp, if (focused) NtgCyan else Color.Transparent, RoundedCornerShape(6.dp))
                    .padding(6.dp),
            ) {
                Icon(icon, contentDescription = if (g) "Grade" else "Lista", tint = if (on) Color.White else NtgMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ProfileChip(name: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .background(NtgSurface, RoundedCornerShape(10.dp))
            .border(if (focused) 2.dp else 1.dp, if (focused) NtgCyan else NtgOutline, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(26.dp).background(NtgPrimary, CircleShape), contentAlignment = Alignment.Center) {
            Text(name.take(1).uppercase(), style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = NtgOnBackground, maxLines = 1)
            Text("PERFIL ATIVO", style = MaterialTheme.typography.labelMedium, color = NtgMuted)
        }
        Icon(Icons.Filled.ExpandMore, contentDescription = "Trocar perfil", tint = NtgMuted, modifier = Modifier.size(16.dp))
    }
}