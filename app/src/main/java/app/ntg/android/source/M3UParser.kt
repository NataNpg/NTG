package app.ntg.android.source

import app.ntg.android.data.Channel
import java.io.BufferedReader

object M3UParser {
    private val ATTR = Regex("""([a-zA-Z0-9-]+)="([^"]*)"""")
    private val URL_SCHEMES = listOf("http://", "https://", "rtmp://", "rtsp://", "udp://", "rtp://")

    data class RawItem(
        val number: Int,
        val name: String,
        val url: String,
        val group: String,
        val logo: String,
        val tvgId: String,
        val chno: Int?,
    )

    fun isM3U(text: String): Boolean =
        text.trimStart().startsWith("#EXTM3U") || text.contains("#EXTINF:")

    fun parse(text: String): List<Channel> = parseLines(text.lineSequence())

    fun parse(reader: BufferedReader): List<Channel> = parseLines(reader.lineSequence())

    fun parseLines(lines: Sequence<String>): List<Channel> =
        items(lines).map {
            Channel(
                id = "m3u-${it.number}",
                name = it.name,
                url = it.url,
                group = it.group,
                logo = it.logo,
                tvgId = it.tvgId,
                number = it.chno ?: it.number,
            )
        }.toList()

    fun items(lines: Sequence<String>): Sequence<RawItem> = sequence {
        var pending: RawItem? = null
        var number = 0
        var group = ""
        for (raw in lines) {
            val line = raw.trim()
            when {
                line.isEmpty() || line.startsWith("#EXTM3U") -> Unit
                line.startsWith("#EXTINF:") -> {
                    number++
                    val attrs = ATTR.findAll(line).associate { it.groupValues[1] to it.groupValues[2] }
                    val name = line.substringAfterLast(',').trim()
                    pending = RawItem(
                        number = number,
                        name = name.ifBlank { "Canal $number" },
                        url = "",
                        group = attrs["group-title"]?.takeIf { it.isNotBlank() } ?: group,
                        logo = attrs["tvg-logo"] ?: "",
                        tvgId = attrs["tvg-id"] ?: "",
                        chno = attrs["tvg-chno"]?.toIntOrNull(),
                    )
                }
                line.startsWith("#EXTGRP:") -> group = line.removePrefix("#EXTGRP:").trim().trim('"')
                line.startsWith("#") -> Unit
                else -> {
                    val p = pending
                    if (p != null) {
                        yield(p.copy(url = line))
                        pending = null
                    } else if (URL_SCHEMES.any { line.startsWith(it) }) {
                        number++
                        yield(RawItem(number, "Canal $number", line, group, "", "", null))
                    }
                }
            }
        }
    }
}