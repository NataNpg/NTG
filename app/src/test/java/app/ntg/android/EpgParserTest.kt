package app.ntg.android

import app.ntg.android.source.EpgParser
import org.junit.Assert.assertEquals
import org.junit.Test

class EpgParserTest {
    private val xml = """
        <?xml version="1.0" encoding="UTF-8"?>
        <tv>
          <channel id="globo.br"><display-name>Globo</display-name></channel>
          <programme start="20261212180000 +0000" stop="20261212190000 +0000" channel="globo.br">
            <title lang="pt">Jornal Nacional</title>
            <desc>Notícias</desc>
          </programme>
          <programme start="20261212190000 -0300" stop="20261212200000 -0300" channel="globo.br">
            <title>Novela</title>
          </programme>
        </tv>
    """.trimIndent()

    @Test fun parseProgramasComOffset() {
        val e = EpgParser.parse(xml)
        assertEquals(2, e.size)
        assertEquals("Jornal Nacional", e[0].title)
        assertEquals("globo.br", e[0].channelId)
        assertEquals(3600_000L, e[0].stop - e[0].start)
        // 19:00 -0300 == 22:00 UTC; primeiro começa 18:00 UTC => diferença de 4h
        assertEquals(4 * 3600_000L, e[1].start - e[0].start)
        assertEquals("Notícias", e[0].desc)
    }

    @Test fun xmlVazioNaoQuebra() {
        assertEquals(0, EpgParser.parse("<tv></tv>").size)
    }
}