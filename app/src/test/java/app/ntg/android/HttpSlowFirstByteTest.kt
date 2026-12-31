package app.ntg.android

import app.ntg.android.source.Http
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicReference

class HttpSlowFirstByteTest {

    @Test
    fun panelStillGeneratingFirstByteDoesNotFailAsUnreachable() {
        val body = "#EXTM3U\n#EXTINF:-1,Canal\nhttp://x/1.ts\n"
        val server = ServerSocket(0)
        val port = server.localPort
        val srv = Thread {
            try {
                server.accept().use { s ->
                    val input = s.getInputStream().bufferedReader()
                    while (true) {
                        val line = input.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    Thread.sleep(20_000)
                    val out = s.getOutputStream()
                    out.write(
                        "HTTP/1.1 200 OK\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n"
                            .toByteArray(),
                    )
                    out.write(body.toByteArray())
                    out.flush()
                }
            } catch (_: Exception) {
            }
        }
        srv.isDaemon = true
        srv.start()

        val target = File.createTempFile("ntg-slow-", ".m3u")
        val error = AtomicReference<Exception?>(null)
        try {
            Http.download("http://127.0.0.1:$port/get.php?type=m3u_plus", target)
        } catch (e: Exception) {
            error.set(e)
        } finally {
            server.close()
        }
        val e = error.get()
        try {
            assertTrue("servidor vivo que demora a gerar a lista não pode parecer offline: ${e?.message}", e == null)
            assertTrue("lista não foi gravada", target.length() == body.toByteArray().size.toLong())
        } finally {
            target.delete()
        }
    }
}
