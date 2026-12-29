package app.ntg.android.data

enum class SourceType { M3U, XTREAM }

data class Source(
    val id: String,
    val name: String,
    val type: SourceType,
    val url: String = "",
    val username: String = "",
    val password: String = "",
    val epgUrl: String = "",
    val createdAt: Long = 0L,
)

data class Channel(
    val id: String,
    val name: String,
    val url: String,
    val group: String,
    val logo: String = "",
    val tvgId: String = "",
    val number: Int = 0,
)

data class VodItem(
    val id: String,
    val name: String,
    val url: String,
    val cover: String = "",
    val plot: String = "",
    val group: String = "",
    val rating: String = "",
)

data class Episode(
    val id: String,
    val season: Int,
    val episode: Int,
    val title: String,
    val url: String,
    val plot: String = "",
)

data class Series(
    val id: String,
    val name: String,
    val cover: String = "",
    val plot: String = "",
    val group: String = "",
    val episodes: List<Episode> = emptyList(),
)

data class EpgEvent(val channelId: String, val title: String, val start: Long, val stop: Long, val desc: String = "")

data class Progress(val itemId: String, val positionMs: Long, val durationMs: Long, val updatedAt: Long)

data class Catalog(
    val channels: List<Channel> = emptyList(),
    val movies: List<VodItem> = emptyList(),
    val series: List<Series> = emptyList(),
    val epg: List<EpgEvent> = emptyList(),
    val loadedAt: Long = 0L,
    val error: String = "",
)

data class Profile(val id: String, val name: String, val createdAt: Long = 0L)

data class ProfileData(
    val favorites: Set<String> = emptySet(),
    val progress: Map<String, Progress> = emptyMap(),
)