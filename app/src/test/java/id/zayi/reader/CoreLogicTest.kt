package id.zayi.reader

import id.zayi.reader.data.api.HomeDto
import id.zayi.reader.data.sync.UpdateChecker
import id.zayi.reader.ui.common.formatChapters
import id.zayi.reader.ui.common.formatSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fake data only. No real titles, servers, or tokens in this repo. */
class CoreLogicTest {

    @Test
    fun versionCompareIsNumeric() {
        // UpdateChecker needs a Context only for install actions, not compare.
        val checker = UpdateChecker(FakeContext)
        assertTrue(checker.isNewer("0.10.0", "0.9.9"))
        assertTrue(checker.isNewer("1.0.0", "0.9.9"))
        assertFalse(checker.isNewer("0.1.0", "0.1.0"))
        assertFalse(checker.isNewer("0.0.9", "0.1.0"))
    }

    @Test
    fun plainFactsFormat() {
        assertEquals("1,240 chapters", formatChapters(1240))
        assertEquals("Chapters unknown", formatChapters(0))
        assertEquals("8.4 MB", formatSize(8_808_038))
        assertEquals("Size unknown", formatSize(0))
    }

    @Test
    fun homeJsonParsesRealServerShape() {
        // library-server 0.10.0 shape: rows nest, progress is an object,
        // status and size may be null, numbers may arrive as strings.
        val json = """
            {"generated_at":1796575737,"row_order":["continue","updated","recommended","random"],
             "rows":{"continue":[{"id":"7","title":"Fake Novel","status":null,
               "chapters":"120","size_bytes":null,"new_badge":true,"follow":true,
               "updated_at":1796498006,"unknown_field":true,
               "progress":{"book_id":7,"chapter_index":60,"position":0.5,
                 "percent":0.5,"updated_at":1796498006}}],
              "updated":[],"recommended":[],"random":[]}}
        """.trimIndent()
        val parsed = TestJson.decodeFromString<HomeDto>(json)
        val card = parsed.continueReading[0]
        assertEquals(7L, card.id)
        assertEquals(120L, card.chapters)
        assertEquals(0L, card.sizeBytes)
        assertEquals("unknown", card.status)
        assertTrue(card.isNew)
        assertTrue(card.following)
        assertEquals(0.5, card.progressPercent!!, 0.001)
        assertEquals(60L, card.lastChapter)
        assertEquals(1796498006000L, card.progress!!.updatedAtMs)
    }

    private object TestJson {
        @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
        private val json = kotlinx.serialization.json.Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
            namingStrategy = kotlinx.serialization.json.JsonNamingStrategy.SnakeCase
        }
        fun <T> decodeFromString(
            deserializer: kotlinx.serialization.DeserializationStrategy<T>, text: String,
        ): T = json.decodeFromString(deserializer, text)
        inline fun <reified T> decodeFromString(text: String): T =
            json.decodeFromString(kotlinx.serialization.serializer(), text)
    }

    private object FakeContext : android.content.ContextWrapper(null)
}
