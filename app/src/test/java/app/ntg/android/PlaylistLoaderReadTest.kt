package app.ntg.android

import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import app.ntg.android.source.PlaylistLoader
import java.net.ServerSocket
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistLoaderReadTest {

    private fun serveM3U(): ServerSocket {
        val ss = ServerSocket(0)
        thread(isDaemon = true) {
            runCatching {
                ss.accept().use { s ->
                    val req = s.getInputStream().bufferedReader()
                    while (true) {
                        val l = req.readLine() ?: break
                        if (l.isEmpty()) break
                    }
                    val body = "#EXTM3U\n#EXTINF:-1 tvg-id=\"c1\" group-title=\"Abertos\",Canal Um\nhttp://127.0.0.1:1/um\n".toByteArray()
                    val head = "HTTP/1.1 200 OK\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                    s.getOutputStream().write(head.toByteArray() + body)
                    s.getOutputStream().flush()
                }
            }
        }
        return ss
    }

    @Test
    fun schemelessSavedUrlStillDownloads() {
        val ss = serveM3U()
        val source = Source(
            "s1", "Lista", SourceType.M3U,
            url = "127.0.0.1:${ss.localPort}/get.php?username=u&password=p&type=m3u_plus&output=mpegts",
        )
        val c = PlaylistLoader.load(source)
        ss.close()
        assertEquals(1, c.channels.size)
        assertEquals("", c.error)
    }

    @Test
    fun missingLocalFileGivesFriendlyError() {
        val dir = java.nio.file.Files.createTempDirectory("ntg-read-test").toFile()
        val repo = app.ntg.android.source.CatalogRepository(dir) { PlaylistLoader.load(it) }
        val source = Source("s2", "Lista", SourceType.M3U, url = "/nao/existe/lista.m3u")
        val c = repo.load(source)
        dir.deleteRecursively()
        assertTrue(c.error.contains("Arquivo não encontrado na TV"))
    }
}