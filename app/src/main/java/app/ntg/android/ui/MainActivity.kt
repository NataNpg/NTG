package app.ntg.android.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import app.ntg.android.data.Catalog
import app.ntg.android.data.Profile
import app.ntg.android.data.ProfileData
import app.ntg.android.data.ProfileManager
import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import app.ntg.android.data.Store
import app.ntg.android.source.CatalogRepository
import app.ntg.android.source.PlaylistLoader
import app.ntg.android.source.SourceDetect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Route { SETUP, PROFILES, HOME, CRASH }

class MainActivity : ComponentActivity() {

    private lateinit var store: Store
    private lateinit var repo: CatalogRepository
    private lateinit var profileManager: ProfileManager

    private var route by mutableStateOf(Route.SETUP)
    private var sources by mutableStateOf<List<Source>>(emptyList())
    private var profiles by mutableStateOf<List<Profile>>(emptyList())
    private var activeSource by mutableStateOf<Source?>(null)
    private var catalog by mutableStateOf(Catalog())
    private var profileData by mutableStateOf(ProfileData())
    private var loading by mutableStateOf(false)
    private var loadStage by mutableStateOf("")
    private var loadGen by mutableIntStateOf(0)
    private var loadStart by mutableLongStateOf(0L)
    private var elapsed by mutableIntStateOf(0)
    private var refreshTick by mutableIntStateOf(0)
    private var crashReport by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val crashFile = java.io.File(filesDir, "last_crash.txt")
        crashReport = if (crashFile.isFile) runCatching { crashFile.readText() }.getOrNull() else null
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, err ->
            runCatching {
                crashFile.writeText(
                    "NTG 1.0 · " + java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date()) +
                        "\nthread: ${thread.name}\n\n" + android.util.Log.getStackTraceString(err),
                )
            }
            previousHandler?.uncaughtException(thread, err)
        }
        store = Store(getSharedPreferences("ntg", MODE_PRIVATE), filesDir)
        repo = CatalogRepository(filesDir) { s -> PlaylistLoader.load(s, { stage -> loadStage = stage }, java.io.File(filesDir, "tmp")) }
        profileManager = ProfileManager(store)
        profileManager.ensureDefault()
        if (crashReport == null) refreshState() else route = Route.CRASH

        setContent {
            NtgTheme {
                Box(Modifier.fillMaxSize().background(NtgBackground)) {
                    when (route) {
                        Route.CRASH -> CrashScreen(
                            report = crashReport ?: "",
                            onContinue = {
                                runCatching { java.io.File(filesDir, "last_crash.txt").delete() }
                                crashReport = null
                                refreshState()
                            },
                            onSetup = {
                                runCatching { java.io.File(filesDir, "last_crash.txt").delete() }
                                crashReport = null
                                route = Route.SETUP
                            },
                        )
                        Route.SETUP -> SetupScreen(
                            sources = sources,
                            onSourceAdded = { s -> addSource(s) },
                            onOpen = { s -> openSource(s) },
                            onDelete = { id ->
                                store.deleteSource(id)
                                refreshState()
                            },
                        )
                        Route.PROFILES -> ProfileScreen(
                            profiles = profiles,
                            activeId = store.activeProfileId(),
                            onPick = { id ->
                                store.setActiveProfile(id)
                                refreshState()
                                val s = activeSource ?: sources.firstOrNull()
                                if (s != null) openSource(s) else route = Route.SETUP
                            },
                            onCreate = { name ->
                                store.saveProfile(Profile("p${System.currentTimeMillis()}", name, System.currentTimeMillis()))
                                refreshState()
                            },
                            onRename = { id, name ->
                                val p = profiles.firstOrNull { it.id == id } ?: return@ProfileScreen
                                store.saveProfile(p.copy(name = name))
                                refreshState()
                            },
                            onDelete = { id ->
                                store.deleteProfile(id)
                                refreshState()
                            },
                        )
                        Route.HOME -> HomeScreen(
                            catalog = catalog,
                            profileName = profileManager.active().name,
                            profileData = profileData,
                            sources = sources,
                            activeSource = activeSource,
                            onPlay = { url, title, itemId, playlist, index -> play(url, title, itemId, playlist, index) },
                            onToggleFavorite = { id -> toggleFavorite(id) },
                            onOpenSetup = { route = Route.SETUP },
                            onRetry = { activeSource?.let { openSource(it) } },
                            onOpenProfiles = { route = Route.PROFILES },
                            onOpenSource = { s -> openSource(s) },
                            onDeleteSource = { id ->
                                store.deleteSource(id)
                                if (activeSource?.id == id) activeSource = null
                                refreshState()
                            },
                            onSaveEpg = { s, epgUrl ->
                                val updated = s.copy(epgUrl = epgUrl)
                                store.saveSource(updated)
                                refreshState()
                                openSource(updated)
                            },
                        )
                    }
                    if (loading) {
                        Box(Modifier.fillMaxSize().background(NtgBackground.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = NtgCyan)
                                Spacer(Modifier.height(12.dp))
                                Text("Carregando catálogo… ${elapsed}s", color = NtgOnBackground)
                                if (loadStage.isNotEmpty()) {
                                    Text(loadStage, color = NtgMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        refreshTick++
        lifecycleScope.launch {
            val data = withContext(Dispatchers.IO) { store.profileData(profileManager.active().id) }
            profileData = data
        }
    }

    private fun refreshState() {
        val saved = store.sources()
        val fixed = saved.map { s ->
            if (s.type == SourceType.M3U) runCatching { s.copy(url = SourceDetect.normalizeUrl(s.url)) }.getOrDefault(s) else s
        }
        fixed.forEachIndexed { i, s -> if (s != saved[i]) store.saveSource(s) }
        sources = fixed
        profiles = store.profiles()
        route = when {
            sources.isEmpty() -> Route.SETUP
            profiles.size > 1 || store.activeProfileId().isEmpty() -> Route.PROFILES
            else -> Route.HOME
        }
        if (route == Route.HOME && activeSource == null) {
            openSource(sources.maxByOrNull { it.createdAt } ?: sources.first())
        }
    }

    private fun addSource(s: Source) {
        store.saveSource(s)
        profileManager.ensureDefault()
        refreshState()
        openSource(s)
    }

    private fun openSource(s: Source) {
        activeSource = s
        loading = true
        loadStage = "Preparando…"
        loadStart = System.currentTimeMillis()
        elapsed = 0
        loadGen++
        val gen = loadGen
        android.util.Log.i("NTG", "Carregando fonte ${s.type} url=${s.url} epg=${s.epgUrl}")
        lifecycleScope.launch {
            val c = withContext(Dispatchers.IO) {
                val loaded = repo.load(s)
                runCatching {
                    java.io.File(filesDir, "last_load.txt").writeText(
                        buildString {
                            appendLine("NTG 1.0 · classif-v3 · " + java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date()))
                            appendLine("fonte: ${s.type} ${s.url}")
                            appendLine("canais=${loaded.channels.size} filmes=${loaded.movies.size} series=${loaded.series.size} episodios=${loaded.series.sumOf { it.episodes.size }}")
                            appendLine("erro=${loaded.error.ifEmpty { "-" }}")
                            appendLine("ms=${System.currentTimeMillis() - loadStart}")
                            appendLine("exemplos canais:")
                            loaded.channels.take(3).forEach { appendLine("  ${it.name} | ${it.group} | ${it.url}") }
                            appendLine("exemplos filmes:")
                            loaded.movies.take(3).forEach { appendLine("  ${it.name} | ${it.group} | ${it.url}") }
                            appendLine("exemplos series:")
                            loaded.series.take(3).forEach { appendLine("  ${it.name} | ${it.group} | eps=${it.episodes.size}") }
                            appendLine("grupos ao vivo (top 12):")
                            loaded.channels.groupBy { it.group }.entries
                                .sortedByDescending { it.value.size }.take(12)
                                .forEach { (g, list) ->
                                    appendLine("  ${list.size} x $g")
                                    list.take(1).forEach { appendLine("    ex: ${it.name} | tvg=${it.tvgId} | ${it.url}") }
                                }
                        },
                    )
                }
                loaded
            }
            android.util.Log.i("NTG", "Catalogo: ${c.channels.size} canais, ${c.movies.size} filmes, ${c.series.size} series, erro=${c.error}")
            if (gen != loadGen) return@launch
            catalog = c
            loading = false
            route = Route.HOME
        }
        lifecycleScope.launch {
            while (loading && gen == loadGen) {
                elapsed = ((System.currentTimeMillis() - loadStart) / 1000).toInt()
                kotlinx.coroutines.delay(1000)
            }
        }
        lifecycleScope.launch {
            kotlinx.coroutines.delay(240_000)
            if (loading && gen == loadGen) {
                android.util.Log.w("NTG", "Watchdog: carga estourou 240 s na etapa $loadStage")
                loading = false
                catalog = catalog.copy(error = "Tempo esgotado (240 s) na etapa: $loadStage. Verifique a URL da lista e a rede.")
                route = Route.HOME
            }
        }
    }

    private fun play(url: String, title: String, itemId: String, playlist: List<String>, index: Int) {
        app.ntg.android.player.PlayerQueue.urls = playlist
        app.ntg.android.player.PlayerQueue.index = index
        val intent = android.content.Intent(this, PlayerActivity::class.java).apply {
            putExtra("url", url)
            putExtra("title", title)
            putExtra("item_id", itemId)
            putExtra("index", index)
        }
        startActivity(intent)
    }

    private fun toggleFavorite(id: String) {
        val p = profileManager.active()
        val data = store.profileData(p.id)
        val favs = if (id in data.favorites) data.favorites - id else data.favorites + id
        val updated = data.copy(favorites = favs)
        store.saveProfileData(p.id, updated)
        profileData = updated
    }
}