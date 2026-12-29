package app.ntg.android

import app.ntg.android.data.SourceType
import app.ntg.android.source.SourceDetect
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceDetectTest {
    @Test fun credenciaisImplicamXtream() {
        assertEquals(SourceType.XTREAM, SourceDetect.detect("http://h:80", "u", "p"))
    }

    @Test fun playerApiImplicaXtream() {
        assertEquals(SourceType.XTREAM, SourceDetect.detect("http://h:80/player_api.php?username=u&password=p", "", ""))
    }

    @Test fun extinfImplicaM3U() {
        assertEquals(SourceType.M3U, SourceDetect.detect("#EXTM3U\n#EXTINF:-1,A\nhttp://a/1", "", ""))
    }

    @Test fun extensaoM3uImplicaM3U() {
        assertEquals(SourceType.M3U, SourceDetect.detect("http://h/lista.m3u8?token=x", "", ""))
        assertEquals(SourceType.M3U, SourceDetect.detect("http://h/lista.m3u", "", ""))
    }

    @Test fun urlDesconhecidaCaiEmM3U() {
        assertEquals(SourceType.M3U, SourceDetect.detect("http://h/playlist", "", ""))
    }
}