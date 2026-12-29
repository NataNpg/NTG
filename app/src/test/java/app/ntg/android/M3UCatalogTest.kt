package app.ntg.android

import app.ntg.android.source.M3UCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class M3UCatalogTest {

    private fun item(name: String, url: String, group: String = "G", logo: String = "") =
        "#EXTINF:-1 tvg-logo=\"$logo\" group-title=\"$group\",$name\n$url\n"

    @Test
    fun canalAoVivoComGrupoDeFilmeContinuaCanal() {
        val text = "#EXTM3U\n" +
            item("A&E FHD", "http://h/u/p/424759.ts", "▶️ FILMES & SERIES") +
            item("A&E HD", "http://h/u/p/424760.ts", "▶️ FILMES & SERIES")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(2, c.channels.size)
        assertEquals(0, c.movies.size)
        assertEquals(0, c.series.size)
    }

    @Test
    fun urlDeMovieViraFilme() {
        val text = "#EXTM3U\n" + item("007 Contra GoldenEye (1995)", "http://h/movie/u/p/1486878.mp4", "▶️Acao")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(0, c.channels.size)
        assertEquals(1, c.movies.size)
        assertEquals("007 Contra GoldenEye (1995)", c.movies[0].name)
        assertEquals(0, c.series.size)
    }

    @Test
    fun urlDeSeriesAgrupaEpisodiosPorTemporada() {
        val text = "#EXTM3U\n" +
            item("A Candidata S01E01", "http://h/series/u/p/1.mp4", "▶️ Novelas", "http://logo/a.jpg") +
            item("A Candidata S01E02", "http://h/series/u/p/2.mp4", "▶️ Novelas", "http://logo/a.jpg") +
            item("A Candidata S02E01", "http://h/series/u/p/3.mp4", "▶️ Novelas", "http://logo/a.jpg") +
            item("(A)mar S01E01", "http://h/series/u/p/4.mp4", "▶️ Netflix", "http://logo/b.jpg")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(0, c.channels.size)
        assertEquals(0, c.movies.size)
        assertEquals(2, c.series.size)
        val a = c.series.first { it.name == "A Candidata" }
        assertEquals("▶️ Novelas", a.group)
        assertEquals("http://logo/a.jpg", a.cover)
        assertEquals(3, a.episodes.size)
        assertEquals(listOf(1, 1, 2), a.episodes.map { it.season })
        assertEquals(listOf(1, 2, 1), a.episodes.map { it.episode })
        assertEquals(3, a.episodes.map { it.id }.toSet().size)
    }

    @Test
    fun formatosAlternativosDeEpisodio() {
        val text = "#EXTM3U\n" +
            item("Show T02E05", "http://h/series/u/p/1.mp4") +
            item("Show 2x6", "http://h/series/u/p/2.mp4") +
            item("Novela Capítulo 120", "http://h/series/u/p/3.mp4") +
            item("Novela E121", "http://h/series/u/p/4.mp4") +
            item("Sem Marcador", "http://h/series/u/p/5.mp4")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(3, c.series.size)
        val show = c.series.first { it.name == "Show" }
        assertEquals(listOf(2 to 5, 2 to 6), show.episodes.map { it.season to it.episode })
        val novela = c.series.first { it.name == "Novela" }
        assertEquals(listOf(1 to 120, 1 to 121), novela.episodes.map { it.season to it.episode })
        val sem = c.series.first { it.name == "Sem Marcador" }
        assertEquals(1, sem.episodes.size)
        assertEquals(1 to 1, sem.episodes[0].season to sem.episodes[0].episode)
    }

    @Test
    fun semMarcadorNaUrlUsaGrupoComoFallback() {
        val text = "#EXTM3U\n" +
            item("Filme X", "http://h/vod/1.mp4", "Filmes") +
            item("Canal Y", "http://h/vod/2.m3u8", "Filmes")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.movies.size)
        assertEquals(1, c.channels.size)
    }

    @Test
    fun stringsRepetidasSaoCompartilhadas() {
        val text = "#EXTM3U\n" +
            item("A S01E01", "http://h/series/u/p/1.mp4", "▶️ Novelas", "http://logo/a.jpg") +
            item("A S01E02", "http://h/series/u/p/2.mp4", "▶️ Novelas", "http://logo/a.jpg") +
            item("B S01E01", "http://h/series/u/p/3.mp4", "▶️ Novelas", "http://logo/a.jpg")
        val c = M3UCatalog.read(text.lineSequence())
        assertSame(c.series[0].group, c.series[1].group)
        assertSame(c.series[0].cover, c.series[1].cover)
    }

    @Test
    fun listaVaziaNaoGeraCatalogo() {
        val c = M3UCatalog.read("#EXTM3U\n#comentario\n".lineSequence())
        assertTrue(c.channels.isEmpty() && c.movies.isEmpty() && c.series.isEmpty())
    }

    private fun itemFull(name: String, url: String, group: String, tvgId: String = "") =
        "#EXTINF:-1 tvg-id=\"$tvgId\" group-title=\"$group\",$name\n$url\n"

    @Test
    fun canalComTvgIdSemExtensaoNaoViraFilme() {
        val text = "#EXTM3U\n" + itemFull("A&E FHD¹", "http://h/u/p/424759", "▶️ FILMES & SERIES", "A&E FHD")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.channels.size)
        assertEquals(0, c.movies.size)
    }

    @Test
    fun canalComSufixoDeQualidadeSemTvgIdNaoViraFilme() {
        val text = "#EXTM3U\n" +
            itemFull("A&E FHD¹", "http://h/u/p/1", "▶️ FILMES & SERIES") +
            itemFull("AMC 4K", "http://h/u/p/2", "▶️ FILMES & SERIES") +
            itemFull("Globo SD", "http://h/u/p/3", "Filmes e Series")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(3, c.channels.size)
        assertEquals(0, c.movies.size)
        assertEquals(0, c.series.size)
    }

    @Test
    fun seriePorNomeMesmoSemMarcadorNaUrl() {
        val text = "#EXTM3U\n" +
            itemFull("A Candidata S01E01", "http://h/u/p/1.mp4", "▶️ Novelas") +
            itemFull("A Candidata S01E02", "http://h/u/p/2.mp4", "▶️ Novelas")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.series.size)
        assertEquals(2, c.series[0].episodes.size)
        assertEquals(0, c.movies.size)
    }

    @Test
    fun seriePorGrupoQuandoNomeNaoTemMarcador() {
        val text = "#EXTM3U\n" + itemFull("Novela Da Tarde", "http://h/u/p/1", "▶️ Novelas")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.series.size)
        assertEquals(0, c.movies.size)
    }

    @Test
    fun filmeEmGrupoMistoContinuaFilme() {
        val text = "#EXTM3U\n" + itemFull("Matrix (1999)", "http://h/u/p/1.mp4", "Filmes & Séries")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.movies.size)
        assertEquals(0, c.series.size)
        assertEquals(0, c.channels.size)
    }

    @Test
    fun grupoDeGeneroDeFilmeViraFilme() {
        val text = "#EXTM3U\n" +
            itemFull("Muito Além dos Limites", "http://h/u/p/9980", "Crime") +
            itemFull("Homens Perigosos", "http://h/u/p/9981", "Aventura") +
            itemFull("La Captura", "http://h/u/p/9982", "Drama") +
            itemFull("Risos Soltos", "http://h/u/p/9983", "Comedia") +
            itemFull("Planeta Azul", "http://h/u/p/9984", "Documentário") +
            itemFull("Os Pequenos", "http://h/u/p/9985", "Familia") +
            itemFull("Tiro Certo", "http://h/u/p/9986", "Faroeste") +
            itemFull("Galaxia Perdida", "http://h/u/p/9987", "Ficcao Cientifica") +
            itemFull("Vozes Dubladas", "http://h/u/p/9988", "Dublagem Nao")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(0, c.channels.size)
        assertEquals(9, c.movies.size)
        assertEquals(0, c.series.size)
    }

    @Test
    fun canal24hViraCanalNaoSerie() {
        val text = "#EXTM3U\n" +
            itemFull("[24H] A Grande Familia 13", "http://h/u/p/1", "Séries 24H") +
            itemFull("[24H] A Grande Familia 14", "http://h/u/p/2", "Séries 24H") +
            itemFull("Canal 24 Horas de Noticias", "http://h/u/p/3", "Noticias")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(3, c.channels.size)
        assertEquals(0, c.series.size)
        assertEquals(0, c.movies.size)
    }

    @Test
    fun grupoDeStreamingViraSerie() {
        val text = "#EXTM3U\n" +
            itemFull("Serie Da Casa", "http://h/u/p/1", "Netflix") +
            itemFull("Outra Serie", "http://h/u/p/2", "Max") +
            itemFull("Mais Uma", "http://h/u/p/3", "Star Plus")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(3, c.series.size)
        assertEquals(0, c.movies.size)
        assertEquals(0, c.channels.size)
        assertEquals(listOf("Netflix", "Max", "Star Plus"), c.series.map { it.group })
    }

    @Test
    fun grupoCinemaxContinuaFilme() {
        val text = "#EXTM3U\n" + itemFull("Filme Y", "http://h/u/p/2.mp4", "Cinemax")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.movies.size)
        assertEquals(0, c.series.size)
    }

    @Test
    fun grupoUhd4kSemSufixoNoNomeViraFilme() {
        val text = "#EXTM3U\n" + itemFull("La Captura (2026)", "http://h/u/p/3", "UHD| 4K ⭐")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.movies.size)
        assertEquals(0, c.channels.size)
    }

    @Test
    fun canal4kEmGrupoUhdContinuaCanal() {
        val text = "#EXTM3U\n" + itemFull("Globo 4K", "http://h/u/p/4", "UHD| 4K ⭐", "globo")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.channels.size)
        assertEquals(0, c.movies.size)
    }

    @Test
    fun filme4kSemTvgIdEmGrupoUhdViraFilme() {
        val text = "#EXTM3U\n" +
            itemFull("Dossiê Fauci 4K", "http://h/u/p/5", "UHD| 4K ⭐") +
            itemFull("Untold - Mr. T: Eu Tenho Pena do Tolo 4K [DV][HDR]", "http://h/u/p/6", "UHD| 4K ⭐")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(2, c.movies.size)
        assertEquals(0, c.channels.size)
    }

    @Test
    fun grupoEspecialDeNatalViraFilme() {
        val text = "#EXTM3U\n" +
            itemFull("Natal em Maple Valley", "http://h/u/p/7", "ESPECIAL DE NATAL ⭐") +
            itemFull("Um Natal no Rancho (2021)", "http://h/u/p/8", "ESPECIAL DE NATAL ⭐")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(2, c.movies.size)
        assertEquals(0, c.channels.size)
    }

    @Test
    fun serieComTvgIdEmGrupoDeSerieContinuaSerie() {
        val text = "#EXTM3U\n" +
            itemFull("Ted Lasso S01E01", "http://h/u/p/9", "SÉRIES | ♦ APPLE", "tt1") +
            itemFull("Ted Lasso", "http://h/u/p/10", "SÉRIES | ♦ APPLE", "tt2")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.series.size)
        assertEquals(2, c.series[0].episodes.size)
        assertEquals(0, c.channels.size)
    }

    @Test
    fun canalTsEmGrupoDeSerieContinuaCanal() {
        val text = "#EXTM3U\n" + item("Canal Loop", "http://h/1.ts", "SÉRIES | ♦ APPLE")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(1, c.channels.size)
        assertEquals(0, c.series.size)
    }

    @Test
    fun canalPpvEmGrupoDeStreamingContinuaCanal() {
        val text = "#EXTM3U\n" +
            itemFull("(00) |US| NFL Network", "http://h/u/p/1", "PPV | NFL", "nfl.us") +
            itemFull("(02) 15:00 Miami", "http://h/u/p/2", "PPV | AMAZON PRIME ⚽")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(2, c.channels.size)
        assertEquals(0, c.series.size)
        assertEquals(0, c.movies.size)
    }

    @Test
    fun canalEmGrupoCanaisComMarcaContinuaCanal() {
        val text = "#EXTM3U\n" +
            itemFull("Netflix Ao Vivo", "http://h/u/p/1", "CANAIS | NETFLIX") +
            itemFull("Globo SP", "http://h/u/p/2", "CANAIS | ABERTOS")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(2, c.channels.size)
        assertEquals(0, c.series.size)
    }

    @Test
    fun eventoEsportivoEmGrupoDeMarcaContinuaCanal() {
        val text = "#EXTM3U\n" +
            itemFull("UFC 300 Main Card", "http://h/u/p/1", "ESPN | UFC") +
            itemFull("Jogo do Flamengo", "http://h/u/p/2", "FUTEBOL | BRASILEIRÃO")
        val c = M3UCatalog.read(text.lineSequence())
        assertEquals(2, c.channels.size)
        assertEquals(0, c.series.size)
        assertEquals(0, c.movies.size)
    }
}