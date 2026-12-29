package app.ntg.android.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object Json {
    private val gson = Gson()

    fun catalogToJson(c: Catalog): String = gson.toJson(c)
    fun catalogFromJson(s: String): Catalog = gson.fromJson(s, Catalog::class.java) ?: Catalog()
    fun writeCatalog(c: Catalog, w: java.io.Writer) = gson.toJson(c, w)
    fun readCatalog(r: java.io.Reader): Catalog = gson.fromJson(r, Catalog::class.java) ?: Catalog()
    fun profileDataToJson(d: ProfileData): String = gson.toJson(d)
    fun profileDataFromJson(s: String): ProfileData = gson.fromJson(s, ProfileData::class.java) ?: ProfileData()
    fun sourcesToJson(l: List<Source>): String = gson.toJson(l)
    fun sourcesFromJson(s: String): List<Source> =
        gson.fromJson(s, object : TypeToken<List<Source>>() {}.type) ?: emptyList()
    fun profilesToJson(l: List<Profile>): String = gson.toJson(l)
    fun profilesFromJson(s: String): List<Profile> =
        gson.fromJson(s, object : TypeToken<List<Profile>>() {}.type) ?: emptyList()
}