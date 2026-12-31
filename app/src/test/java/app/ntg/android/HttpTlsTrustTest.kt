package app.ntg.android

import app.ntg.android.source.Http
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.net.ssl.SSLHandshakeException

class HttpTlsTrustTest {

    private val panelUrl = "https://suprema21.click/get.php?username=painel&password=segredo"

    @Test
    fun missingTrustAnchorBecomesActionableTextAndNeverLeaksThePanelPassword() {
        // Texto exato que apareceu cru na tela da TV.
        val raw = SSLHandshakeException(
            "java.security.cert.CertPathValidatorException: Trust anchor for certification path not found.",
        )
        val message = Http.networkError(raw, panelUrl).message!!
        assertTrue("precisa dizer que a TV não confia no certificado: $message",
            message.contains("não confia no certificado"))
        assertTrue("precisa apontar o host: $message", message.contains("suprema21.click"))
        assertTrue("precisa orientar a data e hora da TV: $message", message.contains("data e a hora"))
        assertFalse("sem exceção Java crua na tela: $message", message.contains("Exception"))
        assertFalse("sem credencial do painel na tela: $message",
            message.contains("segredo") || message.contains("username="))
    }

    @Test
    fun expiredCertificateUsesTheSameTlsGuidance() {
        val message = Http.networkError(SSLHandshakeException("Chain validation failed"), panelUrl).message!!
        assertTrue("falha de validade do certificado também precisa de orientação: $message",
            message.contains("não confia no certificado"))
        assertFalse("sem detalhe cru do Java: $message", message.contains("Chain validation"))
    }
}
