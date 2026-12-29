package app.ntg.android

import app.ntg.android.source.M3UParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class M3UParserTest {
    private val sample = """
        #EXTM3U
        #EXTINF:-1 tvg-id="globo.br" tvg-logo="http://logo/globo.png" group-title="Abertos",Globo RJ
        http://cdn.example/globo.m3u8
        #EXTINF:-1 tvg-id="sbt.br" group-title="Abertos",SBT
        http://cdn.example/sbt.m3u8
        #EXTGRP:"Filmes"
        #EXTINF:-1 tvg-logo="http://logo/f1.png",Filme Um
        http://cdn.example/f1.mp4
        #EXTINF:-1,Canal Sem Group-Title
        http://cdn.example/x.m3u8
    """.trimIndent()

    @Test fun parseExtraiAtributosEGrupos() {
        val c = M3UParser.parse(sample)
        assertEquals(4, c.size)
        assertEquals("Globo RJ", c[0].name)
        assertEquals("Abertos", c[0].group)
        assertEquals("http://logo/globo.png", c[0].logo)
        assertEquals("globo.br", c[0].tvgId)
        assertEquals("http://cdn.example/globo.m3u8", c[0].url)
        assertEquals("Filmes", c[2].group)
        // #EXTGRP vale até o próximo #EXTGRP: sem group-title, herda "Filmes"
        assertEquals("Filmes", c[3].group)
    }

    @Test fun numerosSequenciaisEUnicos() {
        val c = M3UParser.parse(sample)
        assertEquals(listOf(1, 2, 3, 4), c.map { it.number })
        assertEquals(4, c.map { it.id }.toSet().size)
    }

    @Test fun isM3U() {
        assertTrue(M3UParser.isM3U(sample))
        assertTrue(M3UParser.isM3U("#EXTINF:-1,X\nhttp://a/b"))
        assertFalse(M3UParser.isM3U("{\"user_info\":{}}"))
        assertFalse(M3UParser.isM3U("http://host/player_api.php"))
    }

    @Test fun linhasLixoIgnoradas() {
        val c = M3UParser.parse("#EXTM3U\n#comentario\n\n#EXTINF:-1,A\nhttp://a/1\nurl-invalida-sem-esquema\n")
        assertEquals(1, c.size)
    }
}