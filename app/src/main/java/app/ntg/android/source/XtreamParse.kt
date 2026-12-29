package app.ntg.android.source

import app.ntg.android.data.Channel
import app.ntg.android.data.Episode
import app.ntg.android.data.Series
import app.ntg.android.data.VodItem
import com.google.gson.JsonParser

object XtreamParse {
    fun authOk(json: String): Boolean = runCatching {
        JsonParser.parseString(json).asJsonObject
            .getAsJsonObject("user_info").get("auth").asInt == 1
    }.getOrDefault(false)

    fun channels(json: String, base: String, user: String, pass: String): List<Channel> =
        JsonParser.parseString(json).asJsonArray.map { e ->
            val o = e.asJsonObject
            val id = o.get("stream_id").asString
            Channel(
                id = "xt-$id",
                name = o.get("name").asString,
                url = "$base/live/$user/$pass/$id.ts",
                group = o.get("category_id")?.asString ?: "",
                logo = o.get("stream_icon")?.asString ?: "",
                tvgId = o.get("epg_channel_id")?.asString ?: "",
                number = o.get("num")?.asInt ?: 0,
            )
        }

    fun movies(json: String, base: String, user: String, pass: String): List<VodItem> =
        JsonParser.parseString(json).asJsonArray.map { e ->
            val o = e.asJsonObject
            val id = o.get("stream_id").asString
            val ext = o.get("container_extension")?.asString ?: "mp4"
            VodItem(
                id = "xtv-$id",
                name = o.get("name").asString,
                url = "$base/movie/$user/$pass/$id.$ext",
                cover = o.get("stream_icon")?.asString ?: "",
                plot = o.get("plot")?.asString ?: "",
                group = o.get("category_id")?.asString ?: "",
                rating = o.get("rating")?.asString ?: "",
            )
        }

    fun series(json: String): List<Series> =
        JsonParser.parseString(json).asJsonArray.map { e ->
            val o = e.asJsonObject
            Series(
                id = o.get("series_id").asString,
                name = o.get("name").asString,
                cover = o.get("cover")?.asString ?: "",
                plot = o.get("plot")?.asString ?: "",
                group = o.get("genre")?.asString ?: "",
            )
        }

    fun seriesInfo(json: String, seriesId: String, base: String, user: String, pass: String): Series {
        val root = JsonParser.parseString(json).asJsonObject
        val info = root.getAsJsonObject("info")
        val episodes = ArrayList<Episode>()
        root.getAsJsonObject("episodes").entrySet().forEach { (season, arr) ->
            arr.asJsonArray.forEach { e ->
                val o = e.asJsonObject
                val id = o.get("id").asString
                val ext = o.get("container_extension")?.asString ?: "mp4"
                episodes.add(
                    Episode(
                        id = "xte-$id",
                        season = season.toIntOrNull() ?: 1,
                        episode = o.get("episode_num")?.asInt ?: 0,
                        title = o.get("title")?.asString ?: "Episódio ${o.get("episode_num")?.asInt ?: 0}",
                        url = "$base/series/$user/$pass/$id.$ext",
                        plot = o.getAsJsonObject("info")?.get("plot")?.asString ?: "",
                    )
                )
            }
        }
        return Series(
            id = seriesId,
            name = info?.get("name")?.asString ?: "",
            cover = info?.get("cover")?.asString ?: "",
            plot = info?.get("plot")?.asString ?: "",
            group = info?.get("genre")?.asString ?: "",
            episodes = episodes.sortedWith(compareBy({ it.season }, { it.episode })),
        )
    }
}