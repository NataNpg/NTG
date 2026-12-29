package app.ntg.android.data

class ProfileManager(private val store: Store) {
    fun ensureDefault(): Profile {
        val l = store.profiles()
        if (l.isNotEmpty()) return active()
        val p = Profile("p1", "Perfil 1", System.currentTimeMillis())
        store.saveProfile(p)
        store.setActiveProfile(p.id)
        return p
    }

    fun active(): Profile {
        val l = store.profiles()
        val id = store.activeProfileId()
        return l.firstOrNull { it.id == id } ?: l.firstOrNull() ?: ensureDefault()
    }
}