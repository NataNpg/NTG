package app.ntg.android.source

import app.ntg.android.data.Catalog
import app.ntg.android.data.Json
import app.ntg.android.data.Source
import java.io.File

class CatalogRepository(private val dir: File, private val loader: (Source) -> Catalog) {
    private fun file(id: String) = File(dir, "catalog-$id.json")

    fun load(source: Source): Catalog = try {
        val c = loader(source)
        dir.mkdirs()
        file(source.id).bufferedWriter().use { Json.writeCatalog(c, it) }
        c
    } catch (e: Exception) {
        val old = cached(source.id)
        if (old != null) old.copy(error = "Sem conexão: mostrando catálogo salvo. ${e.message ?: ""}")
        else Catalog(error = e.message ?: "Falha ao carregar a lista.")
    }

    fun cached(sourceId: String): Catalog? {
        val f = file(sourceId)
        if (!f.exists()) return null
        return runCatching { f.bufferedReader().use { Json.readCatalog(it) } }.getOrNull()
    }
}