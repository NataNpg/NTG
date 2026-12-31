package app.ntg.android

import app.ntg.android.source.Http
import org.junit.Assert.assertFalse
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

    @Test
    fun unmappedFailureHidesTheRawTextAndThePanelCredentials() {
        // Foi assim que o "Trust anchor..." cru chegou à tela da TV: ramo genérico ecoando o Java.
        val e = Http.networkError(
            java.net.SocketException("Une connexion établie a été abandonnée par un logiciel de l'ordinateur hôte"),
            "https://suprema21.click/get.php?username=painel&password=segredo",
        ).message!!
        assertTrue("precisa dizer que falhou e em quem: $e", e.contains("Falha de rede em suprema21.click"))
        assertTrue("precisa orientar o plano B: $e", e.contains("http://"))
        assertFalse("sem texto cru do sistema: $e", e.contains("connexion") || e.contains("abandonnée"))
        assertFalse("sem credencial do painel: $e", e.contains("segredo") || e.contains("username="))
    }
}