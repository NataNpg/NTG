package app.ntg.android.source

import java.io.File
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

object Http {
    // Um painel Xtream gera o m3u_plus inteiro na hora: com centenas de milhares de entradas
    // ele fica parado antes do primeiro byte, e isso não pode ser lido como "servidor offline".
    private const val CONNECT_MS = 20_000
    private const val READ_MS = 90_000

    fun get(url: String, deadlineMs: Long = 60_000): String {
        val deadline = System.currentTimeMillis() + deadlineMs
        var current = url
        var hops = 0
        while (true) {
            if (System.currentTimeMillis() > deadline) throw IllegalStateException("Tempo esgotado ao baixar $url")
            val c = open(current, deadlineMs)
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location")
                        ?: throw IllegalStateException("HTTP $code sem Location em $current")
                    if (++hops > 5) throw IllegalStateException("Redirecionamentos demais em $url")
                    current = URL(URL(current), loc).toString()
                    continue
                }
                if (code !in 200..299) throw IllegalStateException("HTTP $code em $current")
                val reader = c.inputStream.bufferedReader(Charsets.UTF_8)
                val sb = StringBuilder()
                val chunk = CharArray(16 * 1024)
                while (true) {
                    if (System.currentTimeMillis() > deadline) throw IllegalStateException("Tempo esgotado ao baixar $url")
                    val n = reader.read(chunk)
                    if (n < 0) break
                    sb.append(chunk, 0, n)
                }
                return sb.toString()
            } catch (e: IllegalStateException) {
                throw e
            } catch (e: Exception) {
                throw networkError(e, current)
            } finally {
                c.disconnect()
            }
        }
    }

    fun download(url: String, target: File, deadlineMs: Long = 180_000) {
        val deadline = System.currentTimeMillis() + deadlineMs
        var current = url
        var hops = 0
        while (true) {
            if (System.currentTimeMillis() > deadline) throw IllegalStateException("Tempo esgotado ao baixar $url")
            val c = open(current, deadlineMs)
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location")
                        ?: throw IllegalStateException("HTTP $code sem Location em $current")
                    if (++hops > 5) throw IllegalStateException("Redirecionamentos demais em $url")
                    current = URL(URL(current), loc).toString()
                    continue
                }
                if (code !in 200..299) throw IllegalStateException("HTTP $code em $current")
                c.inputStream.use { input ->
                    target.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            if (System.currentTimeMillis() > deadline) throw IllegalStateException("Tempo esgotado ao baixar $url")
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                        }
                    }
                }
                return
            } catch (e: IllegalStateException) {
                throw e
            } catch (e: Exception) {
                throw networkError(e, current)
            } finally {
                c.disconnect()
            }
        }
    }

    private fun open(current: String, deadlineMs: Long): HttpURLConnection {
        val c = URL(current).openConnection() as HttpURLConnection
        c.connectTimeout = minOf(CONNECT_MS.toLong(), deadlineMs).toInt()
        c.readTimeout = minOf(READ_MS.toLong(), deadlineMs).toInt()
        // HttpURLConnection não segue redirect http->https; seguir manualmente
        c.instanceFollowRedirects = false
        c.setRequestProperty("User-Agent", "NTG/1.0")
        return c
    }

    internal fun networkError(e: Exception, current: String): IllegalStateException = when (e) {
        is SocketTimeoutException -> IllegalStateException(
            "Tempo esgotado: o servidor não respondeu em $current. Verifique a internet da TV e se o endereço/porta da lista estão corretos.", e,
        )
        is ConnectException -> IllegalStateException(
            "Não consegui conectar em $current. O servidor pode estar fora do ar ou usar outro endereço/porta.", e,
        )
        is UnknownHostException -> IllegalStateException(
            "Endereço não encontrado (DNS): $current. Confira o servidor da lista.", e,
        )
        // Cadeia sem âncora na TV ou certificado fora da validade: o texto cru do Java não diz o que fazer.
        is SSLException -> IllegalStateException(
            "A TV não confia no certificado de ${host(current)}. Ajuste a data e a hora da TV para automático "
                + "e tente de novo; se continuar, use o link http:// da lista.", e,
        )
        // Nada de exceção crua do Java na tela da TV, nem a URL com usuário e senha do painel.
        else -> IllegalStateException(
            "Falha de rede em ${host(current)} (${e.javaClass.simpleName}). Tente de novo; se continuar, use o link http:// da lista.", e,
        )
    }

    private fun host(url: String): String = URL(url).host
}