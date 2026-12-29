package app.ntg.android

import app.ntg.android.source.Http
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class HttpFriendlyErrorTest {

    @Test
    fun refusedConnectionGivesActionableMessage() {
        try {
            Http.get("http://127.0.0.1:1/", deadlineMs = 5_000)
            fail("deveria falhar a conexão")
        } catch (e: Exception) {
            assertTrue(e.message!!.contains("conectar"))
        }
    }

    @Test
    fun unknownHostGivesDnsMessage() {
        try {
            Http.get("http://servidor-que-nao-existe.invalid/", deadlineMs = 5_000)
            fail("deveria falhar o DNS")
        } catch (e: Exception) {
            assertTrue(e.message!!.contains("DNS"))
        }
    }
}