package app.ntg.android

import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import app.ntg.android.source.M3UParser
import app.ntg.android.source.PlaylistLoader
import java.net.ServerSocket
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistLoaderStreamTest {

    private fun serve(body: String): ServerSocket {
        val ss = ServerSocket(0)
        thread(isDaemon = true) {
            runCatching {
                ss.accept().use { s ->
                    val req = s.getInputStream().bufferedReader()
                    while (true) {
                        val l = req.readLine() ?: break
                        if (l.isEmpty()) break
                    }
                    val bytes = body.toByteArray()
                    val head = "HTTP/1.1 200 OK\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                    s.getOutputStream().write(head.toByteArray() + bytes)
                    s.getOutputStream().flush()
                }
            }
        }
        return ss
    }

    @Test
    fun invisiblePrefixUrlStillDownloads() {
        val ss = serve("#EXTM3U\n#EXTINF:-1,Canal Um\nhttp://127.0.0.1:1/um\n")
        val source = Source(
            "s1", "Lista", SourceType.M3U,
            url = "​http://127.0.0.1:${ss.localPort}/get.php?username=u&password=p",
        )
        val c = PlaylistLoader.load(source)
        ss.close()
        assertEquals(1, c.channels.size)
        assertEquals("", c.error)
    }

    @Test
    fun hugeListLoadsEveryItem() {
        val sb = StringBuilder("#EXTM3U\n")
        repeat(50_005) { i -> sb.append("#EXTINF:-1 group-title=\"G\",Canal $i\nhttp://127.0.0.1:1/c$i\n") }
        val ss = serve(sb.toString())
        val source = Source("s2", "Lista", SourceType.M3U, url = "http://127.0.0.1:${ss.localPort}/l.m3u")
        val c = PlaylistLoader.load(source)
        ss.close()
        assertEquals(50_005, c.channels.size)
        assertEquals("", c.error)
    }

    @Test
    fun streamingParseMatchesTextParse() {
        val text = "#EXTM3U\n#EXTINF:-1 tvg-id=\"a\" group-title=\"G\",Um\nhttp://x/1\n#EXTINF:-1,Dois\nhttp://x/2\n"
        assertEquals(M3UParser.parse(text), M3UParser.parse(java.io.StringReader(text).buffered()))
    }
}