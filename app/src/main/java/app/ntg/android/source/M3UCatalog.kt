package app.ntg.android.source

import app.ntg.android.data.Catalog
import app.ntg.android.data.Channel
import app.ntg.android.data.Episode
import app.ntg.android.data.Series
import app.ntg.android.data.VodItem

object M3UCatalog {
    private val VOD_GROUP = Regex(
        "filme|movie|vod|cinema|aventura|com[eé]dia|crime|document[áa]rio|drama|fam[íi]lia|faroeste|" +
            "fic[cç][ãa]o|terror|suspense|a[cç][ãa]o|anima[cç][ãa]o|romance|guerra|musical|fantasia|" +
            "mist[eé]rio|thriller|western|lan[cç]amento|nacional|internacional|dublagem|dublado|4k|uhd|natal|especial",
        RegexOption.IGNORE_CASE,
    )
    private val QUALITY_GROUP = Regex("""^[\W_]*(4k|uhd)""", RegexOption.IGNORE_CASE)
    private val LOOP24 = Regex("""\b24\s*(h|hrs|horas)\b""", RegexOption.IGNORE_CASE)
    private val LIVE_GROUP = Regex(
        "\\bppv\\b|\\bcanais?\\b|\\babertos?\\b|\\besportes?\\b|\\bsports\\b|\\bfutebol\\b|" +
            "\\bnfl\\b|\\bnba\\b|\\bufc\\b|\\bwwe\\b|\\bboxing\\b|\\bespn\\b",
        RegexOption.IGNORE_CASE,
    )
    private val EPISODE = listOf(
        Regex("""(.+?)[\s._-]*S(\d{1,2})\s*E(\d{1,3})\b.*""", RegexOption.IGNORE_CASE),
        Regex("""(.+?)[\s._-]*T(\d{1,2})\s*E(\d{1,3})\b.*""", RegexOption.IGNORE_CASE),
        Regex("""(.+?)[\s._-]*(\d{1,2})x(\d{1,3})\b.*""", RegexOption.IGNORE_CASE),
        Regex("""(.+?)[\s._-]*Temporada\s*(\d{1,2}).*?Epis[oó]dio\s*(\d{1,3}).*""", RegexOption.IGNORE_CASE),
    )
    private val CHAPTER = Regex("""(.+?)[\s._-]*Cap[ií]tulo\s*(\d{1,4}).*""", RegexOption.IGNORE_CASE)
    private val EP_ONLY = Regex("""(.+?)[\s._-]*E(\d{1,4})\b.*""", RegexOption.IGNORE_CASE)
    private val QUALITY = Regex("""\b(FHD|HD|SD|4K|UHD|HEVC|H\.?265)\b""", RegexOption.IGNORE_CASE)
    private val SERIES_GROUP = Regex(
        "novela|dorama|s[eé]rie|temporada|anime|legendado|turca|mexicana|" +
            "\\b(netflix|amazon|prime|disney|hbo|globoplay|paramount|discovery|crunchyroll|apple|star|funimation|max)\\b",
        RegexOption.IGNORE_CASE,
    )

    private enum class Kind { LIVE, MOVIE, SERIES }

    fun read(lines: Sequence<String>): Catalog {
        val pool = HashMap<String, String>()
        fun share(s: String): String = pool.getOrPut(s) { s }

        val channels = ArrayList<Channel>()
        val movies = ArrayList<VodItem>()
        val seriesByKey = LinkedHashMap<String, Series>()
        val episodesByKey = HashMap<String, ArrayList<Episode>>()
        var seriesCount = 0

        for (it in M3UParser.items(lines)) {
            val group = share(it.group)
            val logo = share(it.logo)
            val id = "m3u-${it.number}"
            when (kind(it)) {
                Kind.LIVE -> channels.add(
                    Channel(id, it.name, it.url, group, logo, share(it.tvgId), it.chno ?: it.number),
                )
                Kind.MOVIE -> movies.add(VodItem(id, it.name, it.url, logo, group = group))
                Kind.SERIES -> {
                    val (base, season, episode) = splitEpisode(it.name)
                    val key = group + "||" + base
                    val eps = episodesByKey.getOrPut(key) { ArrayList() }
                    if (!seriesByKey.containsKey(key)) {
                        seriesCount++
                        seriesByKey[key] = Series(
                            id = "m3u-s$seriesCount",
                            name = base,
                            cover = logo,
                            group = group,
                        )
                    } else if (seriesByKey.getValue(key).cover.isEmpty() && logo.isNotEmpty()) {
                        seriesByKey[key] = seriesByKey.getValue(key).copy(cover = logo)
                    }
                    eps.add(Episode(id, season, if (episode == 0) eps.size + 1 else episode, it.name, it.url))
                }
            }
        }
        val series = seriesByKey.map { (key, s) -> s.copy(episodes = episodesByKey.getValue(key)) }
        return Catalog(channels = channels, movies = movies, series = series, loadedAt = System.currentTimeMillis())
    }

    private fun kind(it: M3UParser.RawItem): Kind {
        val u = it.url.lowercase()
        if (u.contains("/series/")) return Kind.SERIES
        if (u.contains("/movie/") || u.contains("/movies/")) return Kind.MOVIE
        if (u.contains("/live/")) return Kind.LIVE
        val ext = u.substringAfterLast('.', "")
        if (ext == "ts" || ext == "m3u8") return Kind.LIVE
        if (LOOP24.containsMatchIn(it.name)) return Kind.LIVE
        if (LIVE_GROUP.containsMatchIn(it.group)) return Kind.LIVE
        if (hasEpisodeMarker(it.name)) return Kind.SERIES
        val seriesGroup = SERIES_GROUP.containsMatchIn(it.group)
        val vodGroup = VOD_GROUP.containsMatchIn(it.group)
        if (seriesGroup && !vodGroup) return Kind.SERIES
        if (it.tvgId.isNotBlank()) return Kind.LIVE
        if (QUALITY.containsMatchIn(it.name) && !QUALITY_GROUP.containsMatchIn(it.group)) return Kind.LIVE
        if (vodGroup) return Kind.MOVIE
        if (seriesGroup) return Kind.SERIES
        return Kind.LIVE
    }

    private fun hasEpisodeMarker(name: String): Boolean =
        EPISODE.any { it.containsMatchIn(name) } || CHAPTER.containsMatchIn(name) || EP_ONLY.containsMatchIn(name)

    private fun splitEpisode(name: String): Triple<String, Int, Int> {
        for (r in EPISODE) {
            val m = r.find(name) ?: continue
            val base = cleanBase(m.groupValues[1])
            return Triple(base.ifBlank { name }, m.groupValues[2].toInt(), m.groupValues[3].toInt())
        }
        CHAPTER.find(name)?.let {
            val base = cleanBase(it.groupValues[1])
            return Triple(base.ifBlank { name }, 1, it.groupValues[2].toInt())
        }
        EP_ONLY.find(name)?.let {
            val base = cleanBase(it.groupValues[1])
            return Triple(base.ifBlank { name }, 1, it.groupValues[2].toInt())
        }
        return Triple(name, 1, 0)
    }

    private fun cleanBase(s: String): String = s.trim().trimEnd('-', ':', '.', '_', ' ').trim()
}