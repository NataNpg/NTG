package app.ntg.android

import app.ntg.android.source.XtreamParse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XtreamParseTest {
    private val auth = """{"user_info":{"auth":1,"status":"Active","username":"u"}}"""
    private val live = """[{"num":1,"name":"Globo RJ","stream_type":"live","stream_id":101,"stream_icon":"http://i/g.png","epg_channel_id":"globo.br","category_id":"5"}]"""
    private val vod = """[{"num":1,"name":"Filme Um","stream_type":"movie","stream_id":202,"stream_icon":"http://i/f.png","rating":"8.1","container_extension":"mp4","category_id":"9"}]"""
    private val ser = """[{"num":1,"name":"Serie Um","series_id":303,"cover":"http://i/s.png","plot":"Sinopse","genre":"Drama"}]"""
    private val info = """{"info":{"name":"Serie Um","cover":"http://i/s.png","plot":"Sinopse"},"episodes":{"1":[{"id":"404","episode_num":1,"title":"Piloto","container_extension":"mp4","info":{"plot":"Ep piloto"}}]}}"""

    @Test fun authOk() {
        assertTrue(XtreamParse.authOk(auth))
        assertFalse(XtreamParse.authOk("""{"user_info":{"auth":0}}"""))
        assertFalse(XtreamParse.authOk("{}"))
    }

    @Test fun channelsMontaUrlLive() {
        val c = XtreamParse.channels(live, "http://h:80", "u", "p")
        assertEquals(1, c.size)
        assertEquals("http://h:80/live/u/p/101.ts", c[0].url)
        assertEquals("Globo RJ", c[0].name)
        assertEquals("globo.br", c[0].tvgId)
        assertEquals(1, c[0].number)
    }

    @Test fun moviesUsaContainerExtension() {
        val m = XtreamParse.movies(vod, "http://h:80", "u", "p")
        assertEquals("http://h:80/movie/u/p/202.mp4", m[0].url)
        assertEquals("8.1", m[0].rating)
    }

    @Test fun seriesSemEpisodiosAteInfo() {
        val s = XtreamParse.series(ser)
        assertEquals("303", s[0].id)
        assertTrue(s[0].episodes.isEmpty())
    }

    @Test fun seriesInfoMontaEpisodios() {
        val s = XtreamParse.seriesInfo(info, "303", "http://h:80", "u", "p")
        assertEquals(1, s.episodes.size)
        assertEquals(1, s.episodes[0].season)
        assertEquals("http://h:80/series/u/p/404.mp4", s.episodes[0].url)
        assertEquals("Ep piloto", s.episodes[0].plot)
    }
}