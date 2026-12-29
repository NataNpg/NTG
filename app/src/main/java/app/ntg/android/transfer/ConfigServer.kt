package app.ntg.android.transfer

import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import app.ntg.android.source.SourceDetect
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.UUID
import kotlin.concurrent.thread

class ConfigServer(private val uploadDir: File, private val onConfig: (Source) -> Unit) {
    private var serverSocket: ServerSocket? = null
    @Volatile private var running = false
    val port: Int get() = serverSocket?.localPort ?: -1

    fun start(): Int {
        val ss = (8080..8090).firstNotNullOfOrNull { p ->
            runCatching { ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress(p)) } }.getOrNull()
        } ?: ServerSocket(0)
        serverSocket = ss
        running = true
        thread(isDaemon = true, name = "ntg-config-server") {
            while (running) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                thread(isDaemon = true) { handle(client) }
            }
        }
        return ss.localPort
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handle(socket: Socket) = socket.use { s ->
        runCatching {
            s.soTimeout = 10_000
            val input = BufferedInputStream(s.getInputStream())
            val requestLine = readLine(input) ?: return@runCatching
            val parts = requestLine.split(" ")
            if (parts.size < 2) return@runCatching
            val method = parts[0]
            val path = parts[1].substringBefore('?')
            val headers = HashMap<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val i = line.indexOf(':')
                if (i > 0) headers[line.substring(0, i).trim().lowercase()] = line.substring(i + 1).trim()
            }
            val len = headers["content-length"]?.toIntOrNull() ?: 0
            val body = ByteArray(len)
            var off = 0
            while (off < len) {
                val n = input.read(body, off, len - off)
                if (n < 0) break
                off += n
            }
            val (code, type, payload) = when {
                method == "GET" && (path == "/" || path == "/index.html") ->
                    Triple(200, "text/html; charset=utf-8", WebPages.setupPage().toByteArray())
                method == "POST" && path == "/config" -> respondConfig(headers["content-type"] ?: "", body)
                else -> Triple(404, "text/html; charset=utf-8", WebPages.errorPage("Página não encontrada.").toByteArray())
            }
            val head = "HTTP/1.1 $code OK\r\nContent-Type: $type\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
            s.getOutputStream().write(head.toByteArray())
            s.getOutputStream().write(payload)
            s.getOutputStream().flush()
        }
    }

    private fun respondConfig(contentType: String, body: ByteArray): Triple<Int, String, ByteArray> {
        return try {
            val fields: Map<String, String>
            val fileBytes: ByteArray?
            if (contentType.startsWith("multipart/form-data")) {
                val boundary = contentType.substringAfter("boundary=", "").trim().trim('"')
                val parsed = parseMultipart(body, boundary)
                fields = parsed.first
                fileBytes = parsed.second
            } else {
                fields = parseUrlEncoded(String(body, Charsets.UTF_8))
                fileBytes = null
            }
            val mode = fields["mode"] ?: "m3u_url"
            val name = fields["name"]?.takeIf { it.isNotBlank() } ?: "Lista do celular"
            val epg = fields["epg"] ?: ""
            val id = "src-" + UUID.randomUUID().toString().substring(0, 8)
            val source = when (mode) {
                "m3u_file" -> {
                    val bytes = fileBytes ?: throw IllegalStateException("Nenhum arquivo recebido.")
                    if (bytes.size > 20 * 1024 * 1024) throw IllegalStateException("Arquivo maior que 20 MB.")
                    uploadDir.mkdirs()
                    val f = File(uploadDir, "$id.m3u")
                    f.writeBytes(bytes)
                    Source(id, name, SourceType.M3U, url = f.absolutePath, epgUrl = epg, createdAt = System.currentTimeMillis())
                }
                "xtream" -> {
                    val host = (fields["host"] ?: "").trim().trimEnd('/')
                    if (host.isBlank()) throw IllegalStateException("Informe o servidor Xtream.")
                    Source(id, name, SourceType.XTREAM, url = host, username = fields["user"] ?: "", password = fields["pass"] ?: "", epgUrl = epg, createdAt = System.currentTimeMillis())
                }
                else -> {
                    val url = SourceDetect.normalizeUrl(fields["url"] ?: "")
                    Source(id, name, SourceDetect.detect(url, "", ""), url = url, epgUrl = epg, createdAt = System.currentTimeMillis())
                }
            }
            onConfig(source)
            Triple(200, "text/html; charset=utf-8", WebPages.donePage(name).toByteArray())
        } catch (e: Exception) {
            Triple(200, "text/html; charset=utf-8", WebPages.errorPage(e.message ?: "Falha ao receber a lista.").toByteArray())
        }
    }

    private fun parseUrlEncoded(s: String): Map<String, String> =
        s.split("&").filter { it.isNotEmpty() }.associate {
            val i = it.indexOf('=')
            val k = if (i < 0) it else it.substring(0, i)
            val v = if (i < 0) "" else it.substring(i + 1)
            URLDecoder.decode(k, "UTF-8") to URLDecoder.decode(v, "UTF-8")
        }

    private fun parseMultipart(body: ByteArray, boundary: String): Pair<Map<String, String>, ByteArray?> {
        val sep = "--$boundary"
        val text = String(body, Charsets.ISO_8859_1)
        val fields = HashMap<String, String>()
        var file: ByteArray? = null
        for (part in text.split(sep)) {
            if (part.isBlank() || part.trim() == "--") continue
            val headEnd = part.indexOf("\r\n\r\n")
            if (headEnd < 0) continue
            val head = part.substring(0, headEnd)
            var content = part.substring(headEnd + 4)
            if (content.endsWith("\r\n")) content = content.dropLast(2)
            val name = Regex("""name="([^"]*)"""").find(head)?.groupValues?.get(1) ?: continue
            val isFile = head.contains("filename=")
            if (isFile) file = content.toByteArray(Charsets.ISO_8859_1)
            else fields[name] = String(content.toByteArray(Charsets.ISO_8859_1), Charsets.UTF_8)
        }
        return fields to file
    }

    private fun readLine(input: BufferedInputStream): String? {
        val buf = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b < 0) return if (buf.size() == 0) null else buf.toString("UTF-8")
            if (b == '\n'.code) break
            if (b != '\r'.code) buf.write(b)
        }
        return buf.toString("UTF-8")
    }
}