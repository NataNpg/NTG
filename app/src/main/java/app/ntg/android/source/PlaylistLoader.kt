package app.ntg.android.source

import app.ntg.android.data.Catalog
import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import java.io.File

object PlaylistLoader {
    fun load(
        source: Source,
        onStage: (String) -> Unit = {},
        tmpDir: File = File(System.getProperty("java.io.tmpdir") ?: "."),
    ): Catalog {
        val base = when (source.type) {
            SourceType.M3U -> loadM3U(source, onStage, tmpDir)
            SourceType.XTREAM -> loadXtream(source, onStage)
        }
        if (source.epgUrl.isBlank()) return base
        onStage("Baixando o EPG…")
        return runCatching {
            val u = SourceDetect.normalizeUrl(source.epgUrl)
            val remote = u.startsWith("http://") || u.startsWith("https://")
            val f = if (remote) {
                tmpDir.mkdirs()
                File.createTempFile("ntg-epg-", ".xml", tmpDir).also { Http.download(u, it) }
            } else {
                File(u).also { if (!it.isFile) throw IllegalArgumentException("Arquivo não encontrado na TV: $u") }
            }
            try {
                onStage("Lendo o EPG…")
                base.copy(epg = f.inputStream().use { EpgParser.parse(it, 60_000) })
            } finally {
                if (remote) f.delete()
            }
        }.getOrDefault(base.copy(error = "Catálogo carregado, mas o EPG falhou."))
    }

    private fun loadM3U(source: Source, onStage: (String) -> Unit, tmpDir: File): Catalog {
        onStage("Baixando a lista…")
        val u = SourceDetect.normalizeUrl(source.url)
        val remote = u.startsWith("http://") || u.startsWith("https://")
        val f = if (remote) {
            tmpDir.mkdirs()
            File.createTempFile("ntg-list-", ".m3u", tmpDir).also { Http.download(u, it) }
        } else {
            File(u).also { if (!it.isFile) throw IllegalArgumentException("Arquivo não encontrado na TV: $u") }
        }
        try {
            onStage("Lendo canais…")
            val c = f.bufferedReader().use { M3UCatalog.read(it.lineSequence()) }
            if (c.channels.isEmpty() && c.movies.isEmpty() && c.series.isEmpty()) {
                throw IllegalStateException("A lista não contém canais (#EXTINF).")
            }
            onStage("Montando catálogo… ${c.channels.size} canais, ${c.movies.size} filmes, ${c.series.size} séries")
            return c
        } finally {
            if (remote) f.delete()
        }
    }

    private fun loadXtream(source: Source, onStage: (String) -> Unit): Catalog {
        val client = XtreamClient(source.url, source.username, source.password)
        onStage("Entrando no Xtream…")
        if (!client.login()) throw IllegalStateException("Usuário ou senha do Xtream inválidos.")
        onStage("Baixando canais…")
        val channels = client.channels()
        onStage("Baixando filmes…")
        val movies = client.movies()
        onStage("Baixando séries…")
        val series = client.series()
        return Catalog(
            channels = channels,
            movies = movies,
            series = series,
            loadedAt = System.currentTimeMillis(),
        )
    }
}