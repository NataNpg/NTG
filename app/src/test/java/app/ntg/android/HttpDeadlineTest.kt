package app.ntg.android

import app.ntg.android.source.Http
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicReference

class HttpDeadlineTest {

    @Test
    fun tricklingServerHitsDeadline() {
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
                    val out = s.getOutputStream()
                    out.write("HTTP/1.1 200 OK\r\nContent-Length: 1000000\r\nConnection: close\r\n\r\n".toByteArray())
                    out.flush()
                    while (true) {
                        out.write('x'.code)
                        out.flush()
                        Thread.sleep(300)
                    }
                }
            } catch (_: Exception) {
            }
        }
        srv.isDaemon = true
        srv.start()

        val error = AtomicReference<Exception?>(null)
        val done = AtomicReference(false)
        val t = Thread {
            try {
                Http.get("http://127.0.0.1:$port/lista.m3u", deadlineMs = 2000)
            } catch (e: Exception) {
                error.set(e)
            }
            done.set(true)
        }
        t.isDaemon = true
        t.start()
        t.join(20_000)
        server.close()

        assertFalse("Http.get travou sem prazo total", t.isAlive)
        assertTrue("deveria terminar com erro", done.get())
        val e = error.get()
        assertNotNull("esperava erro de tempo esgotado", e)
        assertTrue("mensagem inesperada: ${e!!.message}", e.message!!.contains("Tempo esgotado"))
    }
}