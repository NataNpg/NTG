package app.ntg.android.source

import app.ntg.android.data.SourceType
import java.io.File

object SourceDetect {
    private val SERVER_PATH = Regex("get\\.php|player_api\\.php|username=", RegexOption.IGNORE_CASE)
    private val INVISIBLE = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F\\u00A0\\u200B-\\u200F\\u2028\\u2029\\u202A-\\u202E\\u2060-\\u2064\\uFEFF]")
    private val SCHEME = Regex("https?://", RegexOption.IGNORE_CASE)

    fun detect(input: String, username: String, password: String): SourceType {
        if (username.isNotBlank() && password.isNotBlank()) return SourceType.XTREAM
        val s = input.trim()
        if (s.contains("player_api.php")) return SourceType.XTREAM
        if (M3UParser.isM3U(s)) return SourceType.M3U
        val path = s.substringBefore('?').lowercase()
        if (path.endsWith(".m3u") || path.endsWith(".m3u8")) return SourceType.M3U
        return SourceType.M3U
    }

    fun normalizeUrl(input: String): String {
        val s = INVISIBLE.replace(input, "").trim()
        if (s.isEmpty()) throw IllegalArgumentException("Cole a URL da lista M3U.")
        if (File(s).isFile) return s
        if (s.startsWith("content://") || s.startsWith("file://") ||
            s.startsWith("/storage/") || s.startsWith("/sdcard/") ||
            Regex("^[A-Za-z]:[\\\\/]").containsMatchIn(s)
        ) {
            throw IllegalArgumentException("Esse endereço é um arquivo do celular, não da TV. Na página do QR use a opção \"Arquivo .m3u do celular\" para enviar o arquivo.")
        }
        val scheme = SCHEME.find(s)
        if (scheme != null) return s.substring(scheme.range.first)
        if (s.startsWith("//")) return "http:$s"
        if (s.startsWith("/")) {
            if (SERVER_PATH.containsMatchIn(s)) {
                throw IllegalArgumentException("Endereço incompleto: falta o servidor antes de \"$s\". Reenvie a URL completa, ex.: http://servidor:porta/get.php?username=...")
            }
            throw IllegalArgumentException("Arquivo não encontrado na TV: $s")
        }
        if (s.contains("://")) return s
        return "http://$s"
    }
}