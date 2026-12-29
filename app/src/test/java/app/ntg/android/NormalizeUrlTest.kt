package app.ntg.android

import app.ntg.android.source.SourceDetect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class NormalizeUrlTest {

    @Test
    fun keepsHttpUrls() {
        assertEquals("http://x/y.m3u", SourceDetect.normalizeUrl("http://x/y.m3u"))
        assertEquals("https://x/y", SourceDetect.normalizeUrl("https://x/y"))
    }

    @Test
    fun prependsSchemeWhenMissing() {
        assertEquals("http://x.com/y.m3u", SourceDetect.normalizeUrl("x.com/y.m3u"))
    }

    @Test
    fun rejectsPhonePaths() {
        for (p in listOf("content://media/external/file/123", "/storage/emulated/0/Download/l.m3u", "/sdcard/l.m3u", "C:\\Users\\x\\l.m3u")) {
            try {
                SourceDetect.normalizeUrl(p)
                fail("deveria rejeitar $p")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message!!.contains("celular"))
            }
        }
    }

    @Test
    fun keepsExistingLocalFile() {
        val f = File.createTempFile("lista", ".m3u")
        f.deleteOnExit()
        assertEquals(f.absolutePath, SourceDetect.normalizeUrl(f.absolutePath))
    }

    @Test
    fun rejectsMissingLocalFile() {
        try {
            SourceDetect.normalizeUrl("/data/user/0/app.ntg.android/files/uploads/nao-existe.m3u")
            fail("deveria rejeitar arquivo inexistente")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("não encontrado"))
        }
    }

    @Test
    fun repairsProtocolRelativeUrl() {
        assertEquals(
            "http://x.com/get.php?username=1&password=2",
            SourceDetect.normalizeUrl("//x.com/get.php?username=1&password=2"),
        )
    }

    @Test
    fun serverPathWithoutHostGivesActionableError() {
        try {
            SourceDetect.normalizeUrl("/get.php?username=435045125&password=x&type=m3u_plus&output=mpegts")
            fail("deveria pedir o servidor")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("falta o servidor"))
        }
    }

    @Test
    fun stripsInvisibleCharsBeforeScheme() {
        assertEquals(
            "http://x.com/get.php?username=1&password=2",
            SourceDetect.normalizeUrl("​http://x.com/get.php?username=1&password=2"),
        )
        assertEquals("https://x.com/y.m3u", SourceDetect.normalizeUrl("﻿https://x.com/y.m3u"))
    }

    @Test
    fun cutsGarbagePrefixBeforeScheme() {
        assertEquals("http://x.com/y.m3u", SourceDetect.normalizeUrl("copie este link: http://x.com/y.m3u"))
    }
}