package app.ntg.android

import app.ntg.android.data.Catalog
import app.ntg.android.data.Channel
import app.ntg.android.data.Json
import app.ntg.android.data.ProfileData
import app.ntg.android.data.Progress
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonTest {
    @Test fun catalogRoundTrip() {
        val c = Catalog(channels = listOf(Channel("1", "A", "http://a", "G", number = 1)), loadedAt = 42L)
        assertEquals(c, Json.catalogFromJson(Json.catalogToJson(c)))
    }

    @Test fun profileDataRoundTrip() {
        val d = ProfileData(favorites = setOf("1", "2"), progress = mapOf("1" to Progress("1", 1000, 9000, 7L)))
        assertEquals(d, Json.profileDataFromJson(Json.profileDataToJson(d)))
    }

    @Test fun catalogVazioRoundTrip() {
        assertEquals(Catalog(), Json.catalogFromJson(Json.catalogToJson(Catalog())))
    }
}