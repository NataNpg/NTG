package app.ntg.android

import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import app.ntg.android.transfer.ConfigServer
import app.ntg.android.transfer.QrEncoder
import app.ntg.android.transfer.WebPages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class TransferTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun qrMatrixQuadradaENaoVazia() {
        val m = QrEncoder.matrix("http://192.168.0.10:8080", 210)
        assertEquals(210 * 210, m.size)
        assertTrue(m.any { it })
    }

    @Test fun paginaTemTresModosECampoEpg() {
        val html = WebPages.setupPage()
        assertTrue(html.contains("m3u_url"))
        assertTrue(html.contains("m3u_file"))
        assertTrue(html.contains("xtream"))
        assertTrue(html.contains("epg"))
        assertTrue(html.contains("/config"))
    }

    @Test fun postUrlencodedEntregaSourceM3U() {
        val latch = CountDownLatch(1)
        var got: Source? = null
        val server = ConfigServer(tmp.newFolder()) { s -> got = s; latch.countDown() }
        val port = server.start()
        try {
            val c = URL("http://127.0.0.1:$port/config").openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            c.outputStream.use { it.write("mode=m3u_url&url=http%3A%2F%2Fh%2Fl.m3u&name=Minha+lista&epg=".toByteArray()) }
            assertEquals(200, c.responseCode)
            assertTrue(latch.await(5, TimeUnit.SECONDS))
            assertEquals(SourceType.M3U, got!!.type)
            assertEquals("http://h/l.m3u", got!!.url)
            assertEquals("Minha lista", got!!.name)
        } finally { server.stop() }
    }

    @Test fun postMultipartEntregaArquivoM3U() {
        val latch = CountDownLatch(1)
        var got: Source? = null
        val dir = tmp.newFolder()
        val server = ConfigServer(dir) { s -> got = s; latch.countDown() }
        val port = server.start()
        try {
            val boundary = "----ntgtest"
            val body = StringBuilder()
            body.append("--$boundary\r\nContent-Disposition: form-data; name=\"mode\"\r\n\r\nm3u_file\r\n")
            body.append("--$boundary\r\nContent-Disposition: form-data; name=\"name\"\r\n\r\nLista do celular\r\n")
            body.append("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"lista.m3u\"\r\nContent-Type: audio/x-mpegurl\r\n\r\n")
            body.append("#EXTM3U\n#EXTINF:-1,A\nhttp://a/1\n")
            body.append("--$boundary--\r\n")
            val c = URL("http://127.0.0.1:$port/config").openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            assertEquals(200, c.responseCode)
            assertTrue(latch.await(5, TimeUnit.SECONDS))
            assertEquals(SourceType.M3U, got!!.type)
            assertTrue(java.io.File(got!!.url).readText().contains("#EXTINF"))
        } finally { server.stop() }
    }

    @Test fun postXtreamEntregaCredenciais() {
        val latch = CountDownLatch(1)
        var got: Source? = null
        val server = ConfigServer(tmp.newFolder()) { s -> got = s; latch.countDown() }
        val port = server.start()
        try {
            val c = URL("http://127.0.0.1:$port/config").openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            c.outputStream.use { it.write("mode=xtream&host=http%3A%2F%2Fh%3A80&user=u&pass=p&name=X".toByteArray()) }
            assertEquals(200, c.responseCode)
            assertTrue(latch.await(5, TimeUnit.SECONDS))
            assertEquals(SourceType.XTREAM, got!!.type)
            assertEquals("u", got!!.username)
            assertEquals("p", got!!.password)
        } finally { server.stop() }
    }
}