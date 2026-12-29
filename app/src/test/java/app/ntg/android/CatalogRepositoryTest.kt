package app.ntg.android

import app.ntg.android.data.Catalog
import app.ntg.android.data.Channel
import app.ntg.android.data.Source
import app.ntg.android.data.SourceType
import app.ntg.android.source.CatalogRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CatalogRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()
    private val source = Source("s1", "Lista", SourceType.M3U, url = "http://h/l.m3u")

    @Test fun loadGravaSnapshot() {
        val repo = CatalogRepository(tmp.root) { Catalog(channels = listOf(Channel("1", "A", "http://a", "G")), loadedAt = 1L) }
        val c = repo.load(source)
        assertEquals(1, c.channels.size)
        assertNotNull(repo.cached("s1"))
        assertEquals(1, repo.cached("s1")!!.channels.size)
    }

    @Test fun falhaDeRedeDevolveCacheComAviso() {
        val dir = tmp.newFolder()
        CatalogRepository(dir) { Catalog(channels = listOf(Channel("1", "A", "http://a", "G")), loadedAt = 1L) }.load(source)
        val repo = CatalogRepository(dir) { throw IllegalStateException("sem internet") }
        val c = repo.load(source)
        assertEquals(1, c.channels.size)
        assertTrue(c.error.contains("Sem conexão"))
    }

    @Test fun falhaSemCacheDevolveErro() {
        val repo = CatalogRepository(tmp.newFolder()) { throw IllegalStateException("lista vazia") }
        val c = repo.load(source)
        assertTrue(c.channels.isEmpty())
        assertTrue(c.error.contains("lista vazia"))
    }
}