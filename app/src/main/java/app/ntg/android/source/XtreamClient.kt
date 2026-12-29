package app.ntg.android.source

import app.ntg.android.data.Channel
import app.ntg.android.data.Series
import app.ntg.android.data.VodItem
import java.net.URLEncoder

class XtreamClient(base: String, val user: String, val pass: String) {
    val base: String = base.trimEnd('/')

    private fun api(action: String, vararg params: Pair<String, String>): String {
        val q = StringBuilder("player_api.php?username=${enc(user)}&password=${enc(pass)}")
        if (action.isNotEmpty()) q.append("&action=$action")
        params.forEach { (k, v) -> q.append("&$k=${enc(v)}") }
        return Http.get("$base/$q")
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    fun login(): Boolean = XtreamParse.authOk(api(""))

    fun channels(): List<Channel> = XtreamParse.channels(api("get_live_streams"), base, user, pass)

    fun movies(): List<VodItem> = XtreamParse.movies(api("get_vod_streams"), base, user, pass)

    fun series(): List<Series> = XtreamParse.series(api("get_series"))

    fun seriesInfo(id: String): Series =
        XtreamParse.seriesInfo(api("get_series_info", "series_id" to id), id, base, user, pass)
}