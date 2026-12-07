package id.zayi.reader

import id.zayi.reader.data.BookCard
import id.zayi.reader.data.FontStore
import id.zayi.reader.data.chaptersPerDay
import id.zayi.reader.data.formatMinutes
import id.zayi.reader.data.sortContinueReading
import id.zayi.reader.data.streakDays
import id.zayi.reader.data.formatRemaining
import id.zayi.reader.data.isDaytime
import id.zayi.reader.data.api.HomeDto
import id.zayi.reader.data.api.LoginReplyDto
import id.zayi.reader.data.api.LoginRequestDto
import id.zayi.reader.reader.ReadiumGateway
import id.zayi.reader.data.sync.UpdateChecker
import id.zayi.reader.ui.common.formatChapterLabel
import id.zayi.reader.ui.common.formatChapterShort
import id.zayi.reader.ui.common.formatChapters
import id.zayi.reader.ui.common.formatChaptersShort
import id.zayi.reader.ui.common.formatPercent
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
    fun cardFactsStayShortAndWhole() {
        // Milestone 4 defect 6: numbers must fit a 132dp card.
        assertEquals("657 ch", formatChaptersShort(657))
        assertEquals("7,633 ch", formatChaptersShort(7633))
        assertEquals("Ch. unknown", formatChaptersShort(0))
    }

    @Test
    fun chapterLabelsAreOneBasedEverywhere() {
        // Milestone 4 defect 4: TOC index 373 is Chapter 374 on all screens.
        assertEquals("Chapter 374", formatChapterLabel(373))
        assertEquals("Ch. 374", formatChapterShort(373))
        assertEquals("Chapter 1", formatChapterLabel(0))
    }

    @Test
    fun percentRoundsTheSameEverywhere() {
        assertEquals("57% read", formatPercent(0.568))
        assertEquals("58% read", formatPercent(0.576))
        assertEquals("0% read", formatPercent(0.0))
        assertEquals("Under 1% read", formatPercent(0.0037))
        assertEquals("", formatPercent(null))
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

    @Test
    fun continueRowIsMostRecentFirst() {
        fun card(id: Long, readAt: Long) = BookCard(
            id = id, title = "Fake $id", author = null, status = "ongoing",
            chapters = 10, sizeBytes = 0, coverUrl = null, genres = emptyList(),
            updatedAt = null, isNew = false, newChapters = 0,
            progressPercent = 0.5, lastChapter = 5, finished = false,
            following = false, seriesTitle = null, lastReadAtMs = readAt,
        )
        val sorted = sortContinueReading(
            listOf(card(1, 100), card(2, 300), card(3, 0), card(4, 300)))
        // Newest first; ties and unknown times keep server order.
        assertEquals(listOf(2L, 4L, 1L, 3L), sorted.map { it.id })
    }

    @Test
    fun streakIsGentle() {
        val today = java.time.LocalDate.of(2026, 12, 7)
        assertEquals(3, streakDays(
            setOf(today, today.minusDays(1), today.minusDays(2)), today))
        // Not read today yet: streak still counts from yesterday.
        assertEquals(2, streakDays(
            setOf(today.minusDays(1), today.minusDays(2)), today))
        assertEquals(0, streakDays(setOf(today.minusDays(3)), today))
        assertEquals(0, streakDays(emptySet(), today))
    }

    @Test
    fun finishPlannerMath() {
        assertEquals(10L, chaptersPerDay(300, 30))
        assertEquals(1L, chaptersPerDay(5, 30))
        assertEquals(0L, chaptersPerDay(0, 30))
        assertEquals("25 min", formatMinutes(25.0))
        assertEquals("1 h 5 min", formatMinutes(65.0))
        assertEquals("12 hours", formatMinutes(720.0))
    }

    @Test
    fun scheduleWrapsPastMidnight() {
        assertTrue(isDaytime(8, 7, 19))
        assertFalse(isDaytime(20, 7, 19))
        assertFalse(isDaytime(3, 7, 19))
        // Night start before day start: day runs past midnight.
        assertTrue(isDaytime(23, 7, 1))
        assertFalse(isDaytime(3, 7, 1))
    }

    @Test
    fun remainingTimeSaysAbout() {
        assertEquals(
            "about 12 min left in chapter · about 9 h 20 min left in book",
            formatRemaining(12.4, 560.0),
        )
        assertEquals("about under 1 min left in chapter",
            formatRemaining(0.4, null))
        assertEquals("", formatRemaining(null, null))
        // Long books: whole hours, no false precision.
        assertEquals("about 180 hours left in book",
            formatRemaining(null, 10809.0))
    }

    @Test
    fun fontMagicBytesAreChecked() {
        assertEquals("ttf",
            FontStore.fontExtension(byteArrayOf(0, 1, 0, 0, 9, 9)))
        assertEquals("otf", FontStore.fontExtension("OTTOxxxx".toByteArray()))
        assertEquals("woff2", FontStore.fontExtension("wOF2xxxx".toByteArray()))
        assertEquals(null, FontStore.fontExtension("PK\u0003\u0004xxxx".toByteArray()))
        assertEquals(null, FontStore.fontExtension(byteArrayOf(1, 2)))
    }

    @Test
    fun wordCountStripsTags() {
        assertEquals(4L, ReadiumGateway.countWords(
            "<html><head><style>p{}</style></head>" +
                "<body><p>One two</p><p>three &amp; four</p></body></html>"))
    }


    @Test
    fun paragraphsExtractPlainText() {
        val html = "<html><body><p>First &amp; foremost.</p>" +
            "<p>Second <b>bold</b> line.</p><script>bad()</script></body></html>"
        assertEquals(
            listOf("First & foremost.", "Second bold line."),
            ReadiumGateway.extractParagraphs(html))
    }

    @Test
    fun speechChunksStayShort() {
        val long = ("Sentence one is here. ".repeat(60)).trim()
        val chunks = id.zayi.reader.reader.TtsController.splitForSpeech(long)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 500 })
        assertEquals(listOf("Short."), id.zayi.reader.reader.TtsController
            .splitForSpeech("Short."))
    }

    @Test
    fun namesAndArcsAreSpoilerSafe() {
        val chapters = listOf(listOf(
            "The road led to Kestrel Town, and Mara Vane smiled.",
            "Mara Vane opened the gate. The bell rang for Mara Vane.",
            "Later, Mara Vane left Kestrel Town behind.",
        ))
        val names = id.zayi.reader.data.extractNames(chapters)
        assertTrue(names.any { it.first == "Mara Vane" })
        assertFalse(names.any { it.first == "The" })
        val arcs = id.zayi.reader.data.arcGroups(listOf(
            "Chapter 1", "Arc 1: Beginnings", "Chapter 3",
            "Arc 2: The Fall", "Chapter 5"))
        assertEquals(3, arcs.size)
        assertEquals("Opening", arcs[0].label)
        assertTrue(arcs[1].label.startsWith("Arc 1"))
        val chunks = id.zayi.reader.data.arcGroups(
            (1..250).map { "Chapter $it" })
        assertEquals(3, chunks.size)
        assertEquals("Chapters 201 to 250", chunks[2].label)
    }

    @Test
    fun loginWireShapeIsSnakeCaseAndHidesPassword() {
        val req = LoginRequestDto("fake-id", "fake-pass", "Fake Phone")
        val wire = TestJson.encodeToString(req)
        assertTrue(wire.contains("\"username\":\"fake-id\""))
        assertTrue(wire.contains("\"device_name\":\"Fake Phone\""))
        // The password must never leak through a log line.
        assertFalse(req.toString().contains("fake-pass"))
        val reply = TestJson.decodeFromString<LoginReplyDto>(
            "{\"token\":\"fake-token\",\"username\":\"fake-id\",\"extra\":1}")
        assertEquals("fake-token", reply.token)
        assertEquals("fake-id", reply.username)
        assertFalse(reply.toString().contains("fake-token"))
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
        inline fun <reified T> encodeToString(value: T): String =
            json.encodeToString(kotlinx.serialization.serializer(), value)
    }

    private object FakeContext : android.content.ContextWrapper(null)
}
