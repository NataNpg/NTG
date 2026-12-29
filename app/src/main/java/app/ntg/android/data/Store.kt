package app.ntg.android.data

import android.content.SharedPreferences
import java.io.File

class Store(private val prefs: SharedPreferences, private val dir: File) {
    fun sources(): List<Source> = Json.sourcesFromJson(prefs.getString("sources", "[]") ?: "[]")

    fun saveSource(s: Source) {
        val l = sources().filter { it.id != s.id } + s
        prefs.edit().putString("sources", Json.sourcesToJson(l)).apply()
    }

    fun deleteSource(id: String) {
        prefs.edit().putString("sources", Json.sourcesToJson(sources().filter { it.id != id })).apply()
        File(dir, "catalog-$id.json").delete()
    }

    fun profiles(): List<Profile> = Json.profilesFromJson(prefs.getString("profiles", "[]") ?: "[]")

    fun saveProfile(p: Profile) {
        val l = profiles().filter { it.id != p.id } + p
        prefs.edit().putString("profiles", Json.profilesToJson(l)).apply()
    }

    fun deleteProfile(id: String) {
        prefs.edit().putString("profiles", Json.profilesToJson(profiles().filter { it.id != id })).apply()
        profileFile(id).delete()
        if (activeProfileId() == id) prefs.edit().remove("active_profile").apply()
    }

    fun activeProfileId(): String = prefs.getString("active_profile", "") ?: ""

    fun setActiveProfile(id: String) { prefs.edit().putString("active_profile", id).apply() }

    private fun profileFile(id: String) = File(dir, "profile-$id.json").apply { parentFile?.mkdirs() }

    fun profileData(id: String): ProfileData {
        val f = profileFile(id)
        if (!f.exists()) return ProfileData()
        return runCatching { Json.profileDataFromJson(f.readText()) }.getOrDefault(ProfileData())
    }

    fun saveProfileData(id: String, d: ProfileData) { profileFile(id).writeText(Json.profileDataToJson(d)) }
}