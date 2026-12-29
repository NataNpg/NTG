package app.ntg.android

import app.ntg.android.source.EpgParser
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class EpgDeadlineTest {
    @Test
    fun parseHonorsDeadline() {
        val xml = """<tv><programme channel="a" start="20261212120000 +0000" stop="20261212130000 +0000"><title>X</title></programme></tv>"""
        try {
            EpgParser.parse(xml, deadlineMs = 0)
            fail("deveria estourar o prazo")
        } catch (e: Exception) {
            assertTrue(e.message!!.contains("Tempo esgotado"))
        }
    }
}