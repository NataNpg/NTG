package app.ntg.android.source

import app.ntg.android.data.EpgEvent
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.StringReader
import java.util.GregorianCalendar
import java.util.TimeZone
import javax.xml.parsers.SAXParserFactory

object EpgParser {
    private val TS = Regex("""^(\d{4})(\d{2})(\d{2})(\d{2})(\d{2})(\d{2})?\s*([+-]\d{4})?""")

    fun parse(xml: String, deadlineMs: Long = 120_000): List<EpgEvent> =
        parseSource(InputSource(StringReader(xml)), deadlineMs)

    fun parse(input: java.io.InputStream, deadlineMs: Long = 120_000): List<EpgEvent> =
        parseSource(InputSource(input), deadlineMs)

    private fun parseSource(src: InputSource, deadlineMs: Long): List<EpgEvent> {
        val deadline = System.currentTimeMillis() + deadlineMs
        val out = ArrayList<EpgEvent>()
        val reader = SAXParserFactory.newInstance().apply { isNamespaceAware = false }
            .newSAXParser().xmlReader
        reader.setContentHandler(object : DefaultHandler() {
            var channel = ""
            var start = 0L
            var stop = 0L
            val title = StringBuilder()
            val desc = StringBuilder()
            var inTitle = false
            var inDesc = false

            override fun startElement(uri: String, local: String, q: String, a: Attributes) {
                if (System.currentTimeMillis() > deadline) throw org.xml.sax.SAXException("Tempo esgotado ao ler o EPG")
                when (q) {
                    "programme" -> {
                        channel = a.getValue("channel") ?: ""
                        start = ts(a.getValue("start"))
                        stop = ts(a.getValue("stop"))
                        title.setLength(0)
                        desc.setLength(0)
                    }
                    "title" -> inTitle = true
                    "desc" -> inDesc = true
                }
            }

            override fun characters(ch: CharArray, s: Int, l: Int) {
                if (inTitle) title.append(ch, s, l) else if (inDesc) desc.append(ch, s, l)
            }

            override fun endElement(uri: String, local: String, q: String) {
                when (q) {
                    "title" -> inTitle = false
                    "desc" -> inDesc = false
                    "programme" -> out.add(EpgEvent(channel, title.toString().trim(), start, stop, desc.toString().trim()))
                }
            }
        })
        reader.parse(src)
        return out
    }

    fun ts(v: String?): Long {
        if (v.isNullOrBlank()) return 0L
        val m = TS.find(v.trim()) ?: return 0L
        val g = m.groupValues
        val cal = GregorianCalendar(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(g[1].toInt(), g[2].toInt() - 1, g[3].toInt(), g[4].toInt(), g[5].toInt(), g[6].toIntOrNull() ?: 0)
        var millis = cal.timeInMillis
        val off = g[7]
        if (off.isNotEmpty()) {
            val sign = if (off[0] == '-') -1 else 1
            val oh = off.substring(1, 3).toInt()
            val om = off.substring(3, 5).toInt()
            millis -= sign * (oh * 3600_000L + om * 60_000L)
        }
        return millis
    }
}