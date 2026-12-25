package id.zayi.reader

import id.zayi.reader.data.BookCard
import id.zayi.reader.ui.settings.noticeIsError
import id.zayi.reader.data.DEFAULT_SERVER_URL
import id.zayi.reader.data.advancedServerField
import id.zayi.reader.data.bookmarksAtPlace
import id.zayi.reader.data.isValidEpubFile
import id.zayi.reader.data.progressMergeAdopts
import id.zayi.reader.data.progressMergeStale
import id.zayi.reader.data.progressSaveUnchanged
import id.zayi.reader.data.parseChangelog
import id.zayi.reader.data.isEinkDevice
import id.zayi.reader.data.ReaderSettings
import id.zayi.reader.data.TapAction
import id.zayi.reader.data.PageColumns
import id.zayi.reader.ui.WindowClass
import id.zayi.reader.ui.windowClass
import id.zayi.reader.ui.pagePaddingDp
import id.zayi.reader.ui.homeCardWidthDp
import id.zayi.reader.ui.libraryColumnCount
import id.zayi.reader.ui.detailCoverWidthDp
import id.zayi.reader.ui.effectiveColumns
import id.zayi.reader.ui.readerPageMaxWidthDp
import id.zayi.reader.ui.chapterDrawerWidthDp
import id.zayi.reader.ui.readerSheetMaxWidthDp
import id.zayi.reader.data.forEink
import id.zayi.reader.data.isDoubleTap
import id.zayi.reader.data.batteryFillFraction
import id.zayi.reader.data.batteryIconText
import id.zayi.reader.data.batteryLabel
import id.zayi.reader.data.edgeTapTogglesBars
import id.zayi.reader.data.tapZone
import id.zayi.reader.data.stuckTurnChapterJump
import id.zayi.reader.data.fullRefreshDue
import id.zayi.reader.data.shouldReapplyReaderPreferences
import id.zayi.reader.data.readerLayoutKey
import id.zayi.reader.data.searchSnippets
import id.zayi.reader.data.offlineStatusText
import id.zayi.reader.data.finishEstimateDays
import id.zayi.reader.ui.ReaderTheme
import id.zayi.reader.ui.browse.browsePageTarget
import id.zayi.reader.ui.home.shouldRefreshOnResume
import id.zayi.reader.ui.home.syncStatusText
import id.zayi.reader.ui.common.displayPercent
import id.zayi.reader.data.cleanServerInput
import id.zayi.reader.data.resolveServerUrl
import id.zayi.reader.data.FontStore
import id.zayi.reader.data.chaptersPerDay
import id.zayi.reader.data.formatMinutes
import id.zayi.reader.data.mergeContinueReading
import id.zayi.reader.data.sortContinueReading
import id.zayi.reader.data.streakDays
import id.zayi.reader.data.formatRemaining
import id.zayi.reader.data.isDaytime
import id.zayi.reader.data.RANKING_KINDS
import id.zayi.reader.data.api.BookCardDto
import id.zayi.reader.data.api.BookDetailDto
import id.zayi.reader.data.api.HomeDto
import id.zayi.reader.data.api.RankingDto
import id.zayi.reader.data.rankingKindLabel
import id.zayi.reader.data.api.LoginReplyDto
import id.zayi.reader.data.api.LoginRequestDto
import id.zayi.reader.reader.ReadiumGateway
import id.zayi.reader.data.api.AUTH_ENDED_MESSAGE
import id.zayi.reader.data.api.ApiException
import id.zayi.reader.data.api.BOOK_NOT_FOUND_MESSAGE
import id.zayi.reader.data.api.LOAD_FAILED_MESSAGE
import id.zayi.reader.data.api.isAuthError
import id.zayi.reader.data.api.plainApiError
import id.zayi.reader.data.api.plainErrorMessage
import id.zayi.reader.data.db.AnnotationEntity
import id.zayi.reader.data.sync.UpdateChecker
import id.zayi.reader.data.sync.plainReleaseNotes
import id.zayi.reader.data.sync.parseGithubAssetDigest
import id.zayi.reader.data.sync.parseReleaseNotesSha256
import id.zayi.reader.data.sync.preferredUpdateSha256
import id.zayi.reader.data.sync.updateBadgeVersion
import id.zayi.reader.data.sync.updateButtonLabel
import id.zayi.reader.data.sync.updateCheckDue
import id.zayi.reader.data.sync.parseReleasesAtom
import id.zayi.reader.data.sync.releaseApkUrl
import id.zayi.reader.data.sync.updateHttpErrorMessage
import id.zayi.reader.data.sync.updateNetworkErrorMessage
import id.zayi.reader.data.sync.UPDATE_RATE_LIMITED_MESSAGE
import id.zayi.reader.data.sync.UPDATE_TIMEOUT_MESSAGE
import id.zayi.reader.data.sync.MirrorManifest
import id.zayi.reader.data.sync.mirrorUpdateInfo
import id.zayi.reader.data.findGlossaryInText
import id.zayi.reader.data.glossaryKindLabel
import id.zayi.reader.data.matchGlossary
import id.zayi.reader.data.api.GlossaryDto
import id.zayi.reader.data.api.GlossaryEntryDto
import id.zayi.reader.data.api.QuoteToBookmarksReplyDto
import id.zayi.reader.data.api.QuoteToBookmarksRequestDto
import id.zayi.reader.data.api.quoteLocator
import id.zayi.reader.ui.common.cleanParagraphText
import id.zayi.reader.ui.common.cleanParagraphs
import id.zayi.reader.ui.common.formatChapterLabel
import id.zayi.reader.ui.common.formatCompactCount
import id.zayi.reader.ui.common.formatCoverBadge
import id.zayi.reader.ui.common.formatChapterShort
import id.zayi.reader.ui.common.formatChapters
import id.zayi.reader.ui.common.formatChaptersShort
import id.zayi.reader.ui.common.clockLabel
import id.zayi.reader.ui.common.formatPercent
import id.zayi.reader.ui.common.readerProgressLabel
import id.zayi.reader.ui.common.proofreadArrivesNote
import id.zayi.reader.ui.common.proofreadBadge
import id.zayi.reader.ui.common.proofreadDetailLine
import id.zayi.reader.ui.common.translationDetailLine
import id.zayi.reader.ui.common.translationQualityKind
import id.zayi.reader.ui.common.formatSize
import androidx.compose.ui.input.pointer.PointerType
import id.zayi.reader.ui.browse.browseColumnCount
import id.zayi.reader.ui.home.railArrowsForPointer
import id.zayi.reader.ui.browse.activeFilterCount
import id.zayi.reader.ui.browse.chapterRangeShort
import id.zayi.reader.ui.browse.chapterRangeWords
import id.zayi.reader.ui.browse.genreDropdownLabel
import id.zayi.reader.ui.browse.genreWords
import id.zayi.reader.ui.browse.sortCategoryLabel
import id.zayi.reader.ui.browse.sortDropdownLabel
import id.zayi.reader.ui.browse.statusDropdownLabel
import id.zayi.reader.ui.browse.filterSearchResults
import id.zayi.reader.ui.browse.proofreadDropdownLabel
import id.zayi.reader.ui.browse.proofreadMatches
import id.zayi.reader.ui.browse.resultSummary
import id.zayi.reader.ui.browse.shouldLoadMore
import id.zayi.reader.data.BrowseSnapshot
import id.zayi.reader.data.CachedBookCard
import id.zayi.reader.data.browseCacheKey
import id.zayi.reader.data.toCached
import id.zayi.reader.data.toCard
import id.zayi.reader.data.trimBrowseSnapshots
import id.zayi.reader.data.normalizeSearchText
import id.zayi.reader.data.rankLocalSearch
import id.zayi.reader.data.api.BROWSE_PAGE_SIZE
import id.zayi.reader.ui.browse.browseRetryDelayMs
import id.zayi.reader.ui.browse.LOAD_MORE_TIMEOUT_MS
import id.zayi.reader.ui.browse.shouldRetryBrowse
import id.zayi.reader.ui.common.continueButtonVisible
import id.zayi.reader.data.AppSettings
import id.zayi.reader.data.RowArrowsMode
import id.zayi.reader.data.recapChapterPlan
import id.zayi.reader.ui.home.rowArrowsVisible
import id.zayi.reader.ui.reader.DrawerCloseMode
import id.zayi.reader.ui.reader.drawerCloseMode
import id.zayi.reader.ui.reader.pageBottomReserveDp
import id.zayi.reader.ui.reader.readerBands
import id.zayi.reader.ui.reader.pageGridRemainderDp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun updateDotShowsOnlyForNewerSavedVersion() {
        assertEquals("1.13.11",
            updateBadgeVersion("1.13.11", "1.13.10"))
        assertEquals("1.13.11",
            updateBadgeVersion("v1.13.11", "1.13.10"))
        // After the update installs, the same saved version
        // no longer lights the dot.
        assertNull(updateBadgeVersion("1.13.11", "1.13.11"))
        assertNull(updateBadgeVersion("1.13.10", "1.13.11"))
        assertNull(updateBadgeVersion("", "1.13.11"))
    }

    @Test
    fun updateButtonDownloadsWhenUpdateKnown() {
        assertEquals("Check for updates",
            updateButtonLabel(null, checking = false, downloading = false))
        assertEquals("Download update 1.13.15",
            updateButtonLabel("1.13.15", checking = false, downloading = false))
        assertEquals("Checking",
            updateButtonLabel("1.13.15", checking = true, downloading = false))
        assertEquals("Downloading update",
            updateButtonLabel("1.13.15", checking = false, downloading = true))
        // Downloaded but not installed: install, never re-download.
        assertEquals("Install update 1.13.15",
            updateButtonLabel("1.13.15", checking = false,
                downloading = false, downloadedVersion = "1.13.15"))
        // A newer version supersedes the downloaded copy.
        assertEquals("Download update 1.13.16",
            updateButtonLabel("1.13.16", checking = false,
                downloading = false, downloadedVersion = "1.13.15"))
    }

    @Test
    fun quietUpdateCheckRunsEverySixHours() {
        val hour = 60L * 60L * 1000L
        assertTrue(updateCheckDue(0L, 100L * hour))
        assertFalse(updateCheckDue(100L * hour, 105L * hour))
        assertTrue(updateCheckDue(100L * hour, 106L * hour))
        assertFalse(updateCheckDue(106L * hour, 100L * hour))
    }

    @Test
    fun serverAddressDefaultsAndKeepsCustom() {
        // No saved address: the usual one, so sign-in shows ID and
        // password only.
        assertEquals("https://books.zayi.my.id", DEFAULT_SERVER_URL)
        assertEquals(DEFAULT_SERVER_URL, resolveServerUrl(""))
        assertEquals(DEFAULT_SERVER_URL, resolveServerUrl(null))
        assertEquals(DEFAULT_SERVER_URL, resolveServerUrl("  "))
        assertEquals(DEFAULT_SERVER_URL, cleanServerInput(""))
        // A saved different address is kept as is.
        assertEquals("https://books.example.com",
            resolveServerUrl("https://books.example.com/"))
        assertEquals("https://books.example.com",
            cleanServerInput("books.example.com"))
        assertEquals("http://192.168.1.5:8077",
            cleanServerInput("http://192.168.1.5:8077/"))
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
            {"generated_at":1796575737,"row_order":["continue","recommended","ranking","updated","random"],
             "rows":{"continue":[{"id":"7","title":"Fake Novel","status":null,
               "chapters":"120","size_bytes":null,"new_badge":true,"follow":true,
               "updated_at":1796498006,"unknown_field":true,
               "progress":{"book_id":7,"chapter_index":60,"position":0.5,
                 "percent":0.5,"updated_at":1796498006}}],
              "recommended":[],"ranking":[{"id":9,"title":"Ranked Fake",
                "rank":1,"rank_label":"80M views"}],
              "updated":[],"random":[]},
             "ranking":{"kind":"views_all","label":"Views · All time",
               "note":"Most views first.","tracking_since":1796573623}}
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
        // Ranking row and meta parse from the same answer.
        assertEquals("views_all", parsed.ranking.kind)
        assertEquals(1L, parsed.rankingBooks[0].rank)
        assertEquals("80M views", parsed.rankingBooks[0].rankLabel)
    }

    @Test
    fun rankingSelectorLabelsArePlain() {
        // Zen, 2026-12-07: Views or Rating, All time or
        // This month. Same words in app, web, and server.
        assertEquals(
            listOf(
                "views_all" to "Views · All time",
                "views_month" to "Views · This month",
                "rating_all" to "Rating · All time",
                "rating_month" to "Rating · This month",
            ),
            RANKING_KINDS,
        )
        assertEquals("Rating · This month",
            rankingKindLabel("rating_month"))
        assertEquals("Views · All time", rankingKindLabel("nope"))
        // A monthly answer with no books still carries its
        // honest note. Empty is a normal answer.
        val dto = TestJson.decodeFromString<RankingDto>(
            """{"kind":"views_month","label":"Views · This month",
                "note":"Not enough history yet.","items":[]}""")
        assertEquals("views_month", dto.kind)
        assertEquals("Not enough history yet.", dto.note)
        assertTrue(dto.items.isEmpty())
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
    fun continueRowPutsJustReadBookFirst() {
        fun card(id: Long, readAt: Long, percent: Double = 0.5) =
            BookCard(
                id = id, title = "Fake $id", author = null,
                status = "ongoing", chapters = 10, sizeBytes = 0,
                coverUrl = null, genres = emptyList(),
                updatedAt = null, isNew = false, newChapters = 0,
                progressPercent = percent, lastChapter = 5,
                finished = false, following = false,
                seriesTitle = null, lastReadAtMs = readAt,
            )
        // Zen, 2026-12-07: the book just read was not first
        // on Home. Local reading must win over the row the
        // server sent before the read.
        val merged = mergeContinueReading(
            current = listOf(card(1, 300), card(2, 100)),
            localCards = listOf(card(2, 900, percent = 0.6)),
        )
        assertEquals(listOf(2L, 1L), merged.map { it.id })
        assertEquals(0.6, merged[0].progressPercent!!, 0.001)
        // A just-read book the server row does not hold yet
        // goes in at the front. It does not wait for sync.
        val inserted = mergeContinueReading(
            current = listOf(card(1, 300), card(2, 100)),
            localCards = listOf(card(3, 900)),
        )
        assertEquals(listOf(3L, 1L, 2L), inserted.map { it.id })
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
            "12 min in chapter · 9 h 20 min in book",
            formatRemaining(12.4, 560.0),
        )
        assertEquals("under 1 min in chapter",
            formatRemaining(0.4, null))
        assertEquals("", formatRemaining(null, null))
        // Long books: whole hours, no false precision.
        assertEquals("180 h in book",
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
    fun entitiesDecodeInRecapAndSynopsisText() {
        // &#x27; showed raw in the Where-was-I recap (2026-12-07).
        assertEquals(
            listOf("Levi's blade — “ready”…"),
            ReadiumGateway.extractParagraphs(
                "<p>Levi&#x27;s blade &mdash; &ldquo;ready&rdquo;&hellip;</p>"))
        assertEquals(
            listOf("It's Levi's."),
            cleanParagraphs("It&#39;s Levi&#x27;s."))
        // No double-decode, unknown entities stay as written.
        assertEquals(
            listOf("Literal &#39; and &nosuch; stay."),
            cleanParagraphs("Literal &amp;#39; and &nosuch; stay."))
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


    @Test
    fun glossaryMatchesLongestPhraseVariantAndPossessive() {
        val entries = listOf(
            GlossaryEntryDto(term = "Dawn", locked = "Dawn", kind = "term",
                firstChapter = 2, mentions = 900),
            GlossaryEntryDto(term = "Sword of Dawn", locked = "Sword of Dawn",
                kind = "skill", variants = listOf("Dawn Sword"),
                firstChapter = 9, mentions = 40),
            GlossaryEntryDto(term = "Illyna", locked = "Illyna", kind = "name",
                variants = listOf("Illina", "Ilina"),
                firstChapter = 14, mentions = 4001,
                description = "Illyna stepped off the boat."),
        )
        // Longest phrase wins over the single word inside it.
        val phrase = matchGlossary(entries, "sword of dawn")!!
        assertEquals("Sword of Dawn", phrase.displayTerm)
        assertFalse(phrase.viaVariant)
        // Case and possessive do not matter.
        assertEquals("Illyna", matchGlossary(entries, "ILLYNA'S")!!.displayTerm)
        assertEquals("Illyna",
            matchGlossary(entries, "Illyna\u2019s sword")!!.displayTerm)
        // Another spelling shows the locked entry, with spellings listed.
        val variant = matchGlossary(entries, "illina")!!
        assertEquals("Illyna", variant.displayTerm)
        assertTrue(variant.viaVariant)
        assertEquals(listOf("Illina", "Ilina"), variant.alsoWritten)
        // No match and empty glossary are quiet, never an error.
        assertNull(matchGlossary(entries, "zebra"))
        assertNull(matchGlossary(emptyList(), "Illyna"))
        assertNull(matchGlossary(entries, "  "))
        // Long press finds the longest known phrase in a paragraph.
        val found = findGlossaryInText(entries,
            "She raised the Sword of Dawn and Illyna smiled.")!!
        assertEquals("Sword of Dawn", found.matchedText)
        assertNull(findGlossaryInText(entries, "Nothing known here."))
        assertEquals("A name in this book", glossaryKindLabel("name"))
        assertEquals("A skill in this book", glossaryKindLabel("skill"))
        assertEquals("A word used in this book", glossaryKindLabel("term"))
    }

    @Test
    fun glossaryJsonParsesServerShape() {
        val json = """
            {"book_id":6386,"up_to_chapter":350,"entries":[
              {"term":"Illyna","locked":"Illyna","kind":"name",
               "variants":["Illina","Ilina"],"first_chapter":14,
               "mentions":4001,"description":"First sentence."},
              {"term":"Dawn","locked":"Dawn","kind":"term","variants":[],
               "first_chapter":2,"mentions":900}]}
        """.trimIndent()
        val parsed = TestJson.decodeFromString<GlossaryDto>(json)
        assertEquals(6386L, parsed.bookId)
        assertEquals(350L, parsed.upToChapter)
        assertEquals(14L, parsed.entries[0].firstChapter)
        assertEquals(listOf("Illina", "Ilina"), parsed.entries[0].variants)
        assertNull(parsed.entries[1].description)
        val empty = TestJson.decodeFromString<GlossaryDto>(
            "{\"book_id\":1,\"up_to_chapter\":0,\"entries\":[]}")
        assertTrue(empty.entries.isEmpty())
    }

    @Test
    fun quoteToBookmarksWireShapeIsSnakeCaseAndComplete() {
        val req = QuoteToBookmarksRequestDto(
            bookId = 7, bookTitle = "Fake Novel", author = "Fake Author",
            chapter = "Chapter 12", locator = quoteLocator(11, 4),
            quote = "A fake line.", note = "", tags = listOf("quote"),
        )
        val wire = TestJson.encodeToString(req)
        // Every field must reach the server. The JSON writer omits
        // default values, so no field here may carry a default.
        assertTrue(wire.contains("\"book_id\":7"))
        assertTrue(wire.contains("\"book_title\":\"Fake Novel\""))
        assertTrue(wire.contains("\"author\":\"Fake Author\""))
        assertTrue(wire.contains("\"chapter\":\"Chapter 12\""))
        assertTrue(wire.contains(
            "\"locator\":\"chapter:11:paragraph:4\""))
        assertTrue(wire.contains("\"quote\":\"A fake line.\""))
        assertTrue(wire.contains("\"note\":\"\""))
        assertTrue(wire.contains("\"tags\":[\"quote\"]"))
        assertEquals("chapter:0:paragraph:0", quoteLocator(0, 0))
        // New quote and repeat quote replies. The id may be a
        // number or text; the app never shows it.
        val fresh = TestJson.decodeFromString<QuoteToBookmarksReplyDto>(
            "{\"duplicate\":false,\"id\":42}")
        assertFalse(fresh.duplicate)
        assertEquals("42", fresh.id)
        val repeat = TestJson.decodeFromString<QuoteToBookmarksReplyDto>(
            "{\"duplicate\":true,\"id\":\"42\"}")
        assertTrue(repeat.duplicate)
        assertEquals("42", repeat.id)
    }

    @Test
    fun updateDigestPrefersAssetRecordThenNotes() {
        val assetHex = "a".repeat(64)
        val notesHex = "b".repeat(64)
        assertEquals(assetHex, parseGithubAssetDigest("sha256:$assetHex"))
        assertEquals(assetHex, parseGithubAssetDigest("SHA256:${assetHex.uppercase()}"))
        assertNull(parseGithubAssetDigest(null))
        assertNull(parseGithubAssetDigest("sha256:short"))
        assertNull(parseGithubAssetDigest("md5:$assetHex"))
        assertEquals(notesHex,
            parseReleaseNotesSha256("Notes here.\nSHA-256: $notesHex\n"))
        assertNull(parseReleaseNotesSha256("No hash in these notes."))
        assertNull(parseReleaseNotesSha256(null))
        // Asset record wins; notes are the fallback for older releases.
        assertEquals(assetHex, preferredUpdateSha256(
            "sha256:$assetHex", "SHA-256: $notesHex"))
        assertEquals(notesHex, preferredUpdateSha256(null, "SHA-256: $notesHex"))
        assertEquals(notesHex, preferredUpdateSha256("bad", "SHA-256: $notesHex"))
        assertNull(preferredUpdateSha256(null, null))
    }

    @Test
    fun errorsArePlainAndNeverShowCodesOrBodies() {
        assertEquals(AUTH_ENDED_MESSAGE, plainApiError(401))
        assertEquals(AUTH_ENDED_MESSAGE, plainApiError(403, bookContext = true))
        assertEquals(BOOK_NOT_FOUND_MESSAGE,
            plainApiError(404, bookContext = true))
        // No book context: a plain load failure, never "book".
        assertEquals(LOAD_FAILED_MESSAGE, plainApiError(404))
        assertEquals(LOAD_FAILED_MESSAGE, plainApiError(500))
        assertEquals(LOAD_FAILED_MESSAGE, plainApiError(418))
        assertEquals(AUTH_ENDED_MESSAGE,
            plainErrorMessage(ApiException(401, "raw body secret")))
        assertEquals(LOAD_FAILED_MESSAGE,
            plainErrorMessage(java.io.IOException("host name here")))
        assertTrue(isAuthError(ApiException(403, "x")))
        assertFalse(isAuthError(ApiException(404, "x")))
        assertFalse(isAuthError(java.io.IOException("x")))
        // No digits from a status code in any plain message.
        listOf(AUTH_ENDED_MESSAGE, LOAD_FAILED_MESSAGE,
            BOOK_NOT_FOUND_MESSAGE).forEach {
            assertFalse(it.any(Char::isDigit))
        }
    }

    @Test
    fun advancedFieldEmptyForUsualAddress() {
        assertEquals("", advancedServerField(null))
        assertEquals("", advancedServerField(""))
        assertEquals("", advancedServerField(DEFAULT_SERVER_URL))
        assertEquals("", advancedServerField("$DEFAULT_SERVER_URL/"))
        assertEquals("https://books.example.com",
            advancedServerField("https://books.example.com/"))
    }

    @Test
    fun updateNotesStripMarkdownAndHashLine() {
        val hex = "a".repeat(64)
        val notes = plainReleaseNotes(
            "## 1.12.0 — 2026-12-07\n\n" +
                "Plain **words**. Safe *taps*.\n\n" +
                "- Errors are `plain` now.\n" +
                "- See [the notes](https://example.com/x).\n\n" +
                "SHA-256: $hex\n")
        assertFalse(notes.contains("#"))
        assertFalse(notes.contains("**"))
        assertFalse(notes.contains("`"))
        assertFalse(notes.contains(hex))
        assertFalse(notes.contains("SHA"))
        assertFalse(notes.contains("example.com"))
        assertTrue(notes.contains("Plain words. Safe taps."))
        assertTrue(notes.contains("• Errors are plain now."))
        assertTrue(notes.contains("• See the notes."))
        assertEquals("", plainReleaseNotes(null))
        assertEquals("", plainReleaseNotes("SHA-256: $hex"))
    }

    @Test
    fun updateCheckFallsBackToAtomFeedShape() {
        val hex = "c".repeat(64)
        val xml = "<feed><entry>" +
            "<link href=\"https://github.com/zayi0702/zayi-reader/releases/tag/v9.9.9\"/>" +
            "<content type=\"html\">&lt;p&gt;Plain &amp;amp; simple.&lt;/p&gt;" +
            "&lt;ul&gt;&lt;li&gt;One fix.&lt;/li&gt;&lt;/ul&gt;" +
            "&lt;p&gt;SHA-256: $hex&lt;/p&gt;</content>" +
            "</entry></feed>"
        val rel = parseReleasesAtom(xml)
        assertEquals("9.9.9", rel?.version)
        assertEquals(hex, rel?.sha256)
        assertTrue(rel!!.notes.contains("Plain & simple."))
        assertTrue(rel.notes.contains("• One fix."))
        assertFalse(rel.notes.contains(hex))
        assertNull(parseReleasesAtom("<feed></feed>"))
        assertEquals(
            "https://github.com/zayi0702/zayi-reader/releases/" +
                "download/v9.9.9/zayi-reader-9.9.9.apk",
            releaseApkUrl("zayi0702/zayi-reader", "9.9.9"))
        // Rate limit and timeout get their own plain words.
        assertEquals(UPDATE_RATE_LIMITED_MESSAGE,
            updateHttpErrorMessage(403, "0"))
        assertEquals(UPDATE_RATE_LIMITED_MESSAGE,
            updateHttpErrorMessage(429, null))
        assertNull(updateHttpErrorMessage(200, "59"))
        assertEquals(UPDATE_TIMEOUT_MESSAGE,
            updateNetworkErrorMessage(java.net.SocketTimeoutException()))
    }

    @Test
    fun mirrorManifestGivesUpdateWithGithubFallback() {
        val hex = "d".repeat(64)
        val info = mirrorUpdateInfo(
            MirrorManifest(
                version = "9.9.9", notes = "Plain notes.",
                sha256 = hex, size = 123,
                apk_file = "zayi-reader-9.9.9.apk",
                github_url = "https://github.com/x/y.apk",
            ),
            "https://books.zayi.my.id/", "1.13.13",
        )
        assertEquals("9.9.9", info?.version)
        assertEquals(
            "https://books.zayi.my.id/api/app-update/download",
            info?.apkUrl)
        assertEquals("https://github.com/x/y.apk", info?.fallbackUrl)
        assertEquals(hex, info?.sha256)
        // Current or older mirror version means no update.
        assertNull(mirrorUpdateInfo(
            MirrorManifest(version = "1.13.13"),
            "https://books.zayi.my.id", "1.13.13"))
        assertNull(mirrorUpdateInfo(
            MirrorManifest(version = ""),
            "https://books.zayi.my.id", "1.13.13"))
    }

    @Test
    fun bookmarkToggleFindsOnlyThisPlace() {
        fun note(id: Long, chapter: Long, text: String, locator: String?) =
            AnnotationEntity(id, 7, chapter, null, text, null, "copper",
                locator, 0)
        val notes = listOf(
            note(1, 5, "Bookmark", "loc-a"),
            note(2, 5, "Bookmark", "loc-b"),
            note(3, 6, "Bookmark", "loc-a"),
            note(4, 5, "A quote.", "loc-a"),
            note(5, 5, "Bookmark", "loc-a"),
        )
        // Both copies at this place, so a toggle-off clears them.
        assertEquals(listOf(1L, 5L),
            bookmarksAtPlace(notes, 5, "loc-a").map { it.id })
        assertTrue(bookmarksAtPlace(notes, 9, "loc-a").isEmpty())
        assertTrue(bookmarksAtPlace(emptyList(), 5, null).isEmpty())
    }

    @Test
    fun einkMakersAreKnownPhonesAreNot() {
        // The Bigme B6 as measured: maker Bigme, model HiBreak.
        assertTrue(isEinkDevice("Bigme", "Bigme", "HiBreak"))
        assertTrue(isEinkDevice("ONYX", "ONYX", "BOOX Note Air"))
        assertTrue(isEinkDevice("reMarkable", "reMarkable", "reMarkable 2"))
        assertTrue(isEinkDevice("Kobo", "Kobo", "Libra"))
        // Phones must never start in the e-ink theme. "Note" alone
        // is a phone word and must not match.
        assertFalse(isEinkDevice("samsung", "samsung", "SM-S928B"))
        assertFalse(isEinkDevice("Xiaomi", "Redmi", "Note 13"))
        assertFalse(isEinkDevice("Google", "google", "Pixel 8"))
        assertFalse(isEinkDevice(null, null, null))
    }

    @Test
    fun coverBadgeWordsAreShortAndHonest() {
        assertEquals("930", formatCompactCount(930))
        assertEquals("12k", formatCompactCount(12_400))
        assertEquals("62M", formatCompactCount(62_100_000))
        assertEquals("1.5M", formatCompactCount(1_500_000))
        assertEquals("1M", formatCompactCount(1_000_000))
        assertEquals("★4.6 · 62M reads",
            formatCoverBadge(4.6, 2914, 62_100_000))
        // No read count: votes carry the second fact.
        assertEquals("★4.5 · 930 votes", formatCoverBadge(4.5, 930, null))
        assertEquals("62M reads", formatCoverBadge(null, 0, 62_100_000))
        // No facts from the server means no badge. Never a guess.
        assertNull(formatCoverBadge(null, 0, null))
        assertNull(formatCoverBadge(0.0, 0, 0))
    }

    @Test
    fun coverBadgeStarNeedsTenVotes() {
        // Boundary: 10 votes shows the star, 9 does not.
        assertEquals("★4.5 · 10 votes", formatCoverBadge(4.5, 10, null))
        assertEquals("★4.5 · 62M reads",
            formatCoverBadge(4.5, 10, 62_100_000))
        assertNull(formatCoverBadge(4.5, 9, null))
        assertNull(formatCoverBadge(5.0, 1, null))
        assertNull(formatCoverBadge(4.5, 0, null))
        // Reads still show when the star does not qualify.
        assertEquals("62M reads", formatCoverBadge(4.5, 9, 62_100_000))
        assertEquals("62M reads", formatCoverBadge(5.0, 3, 62_100_000))
        assertEquals("62M reads", formatCoverBadge(4.5, 0, 62_100_000))
        // Neither qualifies: no badge, even with votes under 10.
        assertNull(formatCoverBadge(4.5, 9, 0))
        assertNull(formatCoverBadge(null, 9, null))
    }

    @Test
    fun browseGridIsThreePerRowOnAPhone() {
        // Zen, 2026-12-07: 3 books per row in Browse. Narrow
        // and wide phones alike. Wider screens add columns so
        // covers stay near the phone width.
        assertEquals(3, browseColumnCount(320))
        assertEquals(3, browseColumnCount(360))
        assertEquals(3, browseColumnCount(412))
        assertEquals(3, browseColumnCount(448))
        assertEquals(4, browseColumnCount(480))
        assertEquals(5, browseColumnCount(600))
        assertEquals(7, browseColumnCount(840))
        assertEquals(9, browseColumnCount(1024))
    }

    @Test
    fun adaptiveLayoutsCoverPhoneEinkTablet() {
        // Phone compact is unchanged.
        assertEquals(WindowClass.COMPACT, windowClass(360))
        assertEquals(16, pagePaddingDp(360))
        assertEquals(132, homeCardWidthDp(360, eink = false))
        assertEquals(1, libraryColumnCount(360))
        assertEquals(132, detailCoverWidthDp(360))
        assertEquals(320, chapterDrawerWidthDp(360))
        assertEquals(0, readerSheetMaxWidthDp(360))
        // Y700 / Tab portrait medium, landscape expanded.
        assertEquals(WindowClass.MEDIUM, windowClass(800))
        assertEquals(WindowClass.EXPANDED, windowClass(1280))
        assertEquals(24, pagePaddingDp(800))
        assertEquals(32, pagePaddingDp(1280))
        assertEquals(148, homeCardWidthDp(800, eink = false))
        assertEquals(164, homeCardWidthDp(1280, eink = false))
        assertEquals(2, libraryColumnCount(800))
        assertEquals(3, libraryColumnCount(1280))
        assertEquals(220, detailCoverWidthDp(1280))
        assertEquals(400, chapterDrawerWidthDp(1280))
        assertEquals(720, readerSheetMaxWidthDp(1280))
        // E-ink keeps phone card size at any width.
        assertEquals(132, homeCardWidthDp(800, eink = true))
        assertEquals(132, homeCardWidthDp(1280, eink = true))
        // Reader columns: AUTO two only wide landscape.
        assertEquals(1, effectiveColumns(
            PageColumns.AUTO, 800, 1280))
        assertEquals(2, effectiveColumns(
            PageColumns.AUTO, 1280, 800))
        assertEquals(1, effectiveColumns(
            PageColumns.ONE, 1280, 800))
        assertEquals(1, effectiveColumns(
            PageColumns.TWO, 600, 900))
        assertEquals(2, effectiveColumns(
            PageColumns.TWO, 800, 1280))
        // One column caps measure; two columns full width.
        assertEquals(760, readerPageMaxWidthDp(
            PageColumns.AUTO, 800, 1280))
        assertEquals(0, readerPageMaxWidthDp(
            PageColumns.AUTO, 1280, 800))
    }

    @Test
    fun compactCoverBadgeKeepsStarGateAndFitsNarrowCover() {
        // 3-per-row covers are about 90-105dp. The unit word
        // drops beside a star so 12sp text does not clip.
        assertEquals("★4.6 · 62M",
            formatCoverBadge(4.6, 2914, 62_100_000, compact = true))
        assertEquals("★4.5 · 930",
            formatCoverBadge(4.5, 930, null, compact = true))
        assertEquals("★4.5 · 10",
            formatCoverBadge(4.5, 10, null, compact = true))
        // Reads alone keep the word. A bare number means nothing.
        assertEquals("62M reads",
            formatCoverBadge(null, 0, 62_100_000, compact = true))
        // The 10-vote star gate holds in compact form too.
        assertNull(formatCoverBadge(4.5, 9, null, compact = true))
        assertEquals("62M reads",
            formatCoverBadge(4.5, 9, 62_100_000, compact = true))
        assertNull(formatCoverBadge(null, 0, null, compact = true))
        // Full form is unchanged for wide covers and text lines.
        assertEquals("★4.6 · 62M reads",
            formatCoverBadge(4.6, 2914, 62_100_000))
    }

    @Test
    fun longTextCleansIntoEvenParagraphs() {
        // Server entities and blank lines split paragraphs.
        assertEquals(
            listOf("First part.", "Second part."),
            cleanParagraphs("First part.&#10;&#10;Second part."))
        assertEquals(
            listOf("One.", "Two."),
            cleanParagraphs("One.\r\n\r\nTwo."))
        // A break after a full stop is a new paragraph, the
        // usual synopsis shape.
        assertEquals(
            listOf("He left the city.", "Years passed."),
            cleanParagraphs("He left the city.\nYears passed."))
        // A hard break inside a sentence joins with one space.
        assertEquals(
            listOf("He walked through the dark forest and kept going."),
            cleanParagraphs(
                "He walked through the dark\nforest and kept going."))
        // Uneven spaces collapse. Empty text stays empty.
        assertEquals(listOf("A B"),
            cleanParagraphs("  A \t B  "))
        assertEquals(emptyList<String>(), cleanParagraphs(null))
        assertEquals(emptyList<String>(), cleanParagraphs("  \n  "))
        assertEquals("One. Two.",
            cleanParagraphText("One.\n\nTwo."))
    }

    @Test
    fun railArrowsShowOnlyForHoverInput() {
        // Zen, 2026-12-07: no rail arrows on touch. They cover
        // books and block taps. Mouse and stylus hover keep them.
        assertTrue(railArrowsForPointer(PointerType.Mouse))
        assertTrue(railArrowsForPointer(PointerType.Stylus))
        assertFalse(railArrowsForPointer(PointerType.Touch))
        assertFalse(railArrowsForPointer(PointerType.Eraser))
        assertFalse(railArrowsForPointer(PointerType.Unknown))
        // Pointer leaves the window: arrows hide again.
        assertFalse(railArrowsForPointer(PointerType.Mouse, exited = true))
    }

    @Test
    fun cardChoiceParsesFromServerShape() {
        // Card choice object as measured on the server (2026-12-06).
        val json = """
            {"generated_at":1,"rows":{"continue":[
              {"id":7,"title":"Fake Novel","chapters":120,
               "choice":{"rating":4.6,"rating_votes":2914,
                 "review_count":2914,"read_count":62100000}}],
              "recommended":[],"ranking":[{"id":9,"title":"Ranked Fake",
                "rank":1,"rank_label":"80M views"}],
              "updated":[],"random":[]},
             "ranking":{"kind":"views_all","label":"Views · All time",
               "note":"Most views first.","tracking_since":1796573623}}
        """.trimIndent()
        val card = TestJson.decodeFromString<HomeDto>(json).continueReading[0]
        assertEquals(4.6, card.choice!!.rating!!, 0.001)
        assertEquals(2914L, card.choice!!.ratingVotes)
        assertEquals(62_100_000L, card.choice!!.readCount)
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

    @Test
    fun dropdownPickCountIsAccurate() {
        // Zen correction, 2026-12-07: Genre, Status, and Sort
        // are dropdowns in one row, always visible. The pick
        // count only decides if Clear filters shows. Defaults
        // count as off: Any status, Updated sort, no limits.
        assertEquals(0, activeFilterCount(
            emptySet(), null, "", "", "updated"))
        // Each picked genre counts.
        assertEquals(2, activeFilterCount(
            setOf("Fantasy", "Romance"), null, "", "", "updated"))
        // Status, sort, and each chapter limit count.
        assertEquals(1, activeFilterCount(
            emptySet(), "completed", "", "", "updated"))
        assertEquals(1, activeFilterCount(
            emptySet(), null, "", "", "chapters"))
        assertEquals(1, activeFilterCount(
            emptySet(), null, "100", "", "updated"))
        assertEquals(2, activeFilterCount(
            emptySet(), null, "100", "500", "updated"))
        // All on at once: 2 genres + status + sort + 2 limits.
        assertEquals(6, activeFilterCount(
            setOf("Fantasy", "Romance"), "ongoing",
            "100", "500", "title"))
    }

    @Test
    fun dropdownLabelsArePlainAndShort() {
        // Each dropdown shows its category and the picked
        // value in one third of a phone row. The words stay
        // plain and short. Full words go to a screen reader.
        assertEquals("All", genreDropdownLabel(emptySet()))
        assertEquals("Fantasy",
            genreDropdownLabel(setOf("Fantasy")))
        // First name in letter order, plus how many more.
        assertEquals("Fantasy +1",
            genreDropdownLabel(setOf("Romance", "Fantasy")))
        assertEquals("Action +2", genreDropdownLabel(
            setOf("Romance", "Fantasy", "Action")))
        assertEquals("all genres", genreWords(emptySet()))
        assertEquals("Fantasy and Romance",
            genreWords(setOf("Romance", "Fantasy")))
        assertEquals("Any", statusDropdownLabel(null))
        assertEquals("Ongoing", statusDropdownLabel("ongoing"))
        assertEquals("Completed",
            statusDropdownLabel("completed"))
        assertEquals("Not known", statusDropdownLabel("unknown"))
        assertEquals("Updated", sortDropdownLabel("updated"))
        assertEquals("Chapters", sortDropdownLabel("chapters"))
        assertEquals("Title A–Z", sortDropdownLabel("title"))
        // The chapter range rides on the Sort category line,
        // so it stays visible with the menu closed.
        assertEquals("Sort", sortCategoryLabel("", ""))
        assertEquals("Sort · 100–500 ch.",
            sortCategoryLabel("100", "500"))
        assertEquals("Sort · 100+ ch.", sortCategoryLabel("100", ""))
        assertEquals("Sort · up to 500 ch.",
            sortCategoryLabel("", "500"))
        assertEquals("", chapterRangeShort("", ""))
        assertEquals("any number", chapterRangeWords("", ""))
        assertEquals("100 to 500", chapterRangeWords("100", "500"))
        assertEquals("at least 100", chapterRangeWords("100", ""))
        assertEquals("at most 500", chapterRangeWords("", "500"))
    }

    @Test
    fun resultSummaryWordsStayPlain() {
        // The count has no row in the two-row header. A
        // screen reader hears these words on the dropdown
        // row. The words stay the same in every case.
        fun card(id: Long, title: String) = BookCard(
            id = id, title = title, author = null, status = "ongoing",
            chapters = 10, sizeBytes = 0, coverUrl = null,
            genres = emptyList(), updatedAt = null, isNew = false,
            newChapters = 0, progressPercent = null, lastChapter = null,
            finished = false, following = false, seriesTitle = null,
        )
        assertEquals("No books", resultSummary("", emptyList(), 0))
        assertEquals("1 book",
            resultSummary("", listOf(card(1, "Alpha")), 1))
        assertEquals("Showing 1 of 234 books",
            resultSummary("", listOf(card(1, "Alpha")), 234))
        // Gibberish search: say the books are only closest.
        assertEquals("No exact matches. Closest books below.",
            resultSummary("zxqw", listOf(card(1, "Alpha")), 1))
        // A real title word match keeps the plain count.
        assertEquals("1 book",
            resultSummary("alpha", listOf(card(1, "Alpha")), 1))
    }


    @Test
    fun browseAutoLoadsNearTheBottom() {
        // Zen, 2026-12-07: smooth infinite scroll. The next
        // page loads on its own three rows from the end.
        fun check(
            last: Int, count: Int = 60, page: Int = 1,
            pages: Long = 41, loading: Boolean = false,
            more: Boolean = false, searching: Boolean = false,
            error: Boolean = false,
        ) = shouldLoadMore(
            autoLoad = true, lastVisibleIndex = last,
            itemCount = count, page = page, totalPages = pages,
            loading = loading, loadingMore = more,
            searching = searching, hasError = error)
        assertFalse(check(last = 20))
        assertFalse(check(last = 50))
        assertTrue(check(last = 51))
        assertTrue(check(last = 59))
        // Never twice at once, never past the end, never
        // during search, never auto-retry after a failure.
        assertFalse(check(last = 59, more = true))
        assertFalse(check(last = 59, loading = true))
        assertFalse(check(last = 59, page = 41))
        assertFalse(check(last = 59, searching = true))
        assertFalse(check(last = 59, error = true))
        assertFalse(check(last = -1, count = 0))
    }

    @Test
    fun searchResultsKeepBrowseFilters() {
        fun card(id: Long, title: String, status: String,
                 chapters: Long, genres: List<String>) = BookCard(
            id = id, title = title, author = null, status = status,
            chapters = chapters, sizeBytes = 0, coverUrl = null,
            genres = genres, updatedAt = null, isNew = false,
            newChapters = 0, progressPercent = null, lastChapter = null,
            finished = false, following = false, seriesTitle = null,
        )
        val books = listOf(
            card(1, "Alpha", "ongoing", 500, listOf("Fantasy")),
            card(2, "Beta", "completed", 50, listOf("Fantasy")),
            card(3, "Gamma", "ongoing", 900, listOf("Romance")),
        )
        // Genre, status, and chapter range all narrow search.
        assertEquals(listOf(1L), filterSearchResults(
            books, setOf("Fantasy"), "ongoing", 100, null, "updated")
            .map { it.id })
        assertEquals(listOf(2L), filterSearchResults(
            books, emptySet(), null, null, 100, "updated").map { it.id })
        // Sort matches Browse.
        assertEquals(listOf(3L, 1L, 2L), filterSearchResults(
            books, emptySet(), null, null, null, "chapters").map { it.id })
        assertEquals(listOf(1L, 2L, 3L), filterSearchResults(
            books, emptySet(), null, null, null, "title").map { it.id })
        // No filters: search order is kept.
        assertEquals(listOf(1L, 2L, 3L), filterSearchResults(
            books, emptySet(), null, null, null, "updated").map { it.id })
    }

    @Test
    fun badDownloadedBookIsNotValid() {
        val dir = java.nio.file.Files.createTempDirectory("zr-test").toFile()
        val empty = java.io.File(dir, "empty.epub").apply { writeBytes(ByteArray(0)) }
        val junk = java.io.File(dir, "junk.epub").apply { writeText("not a book at all") }
        val good = java.io.File(dir, "good.epub").apply {
            writeBytes(byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 3, 4) + ByteArray(100))
        }
        // Empty and junk bodies never count as a finished download.
        assertEquals(false, isValidEpubFile(empty))
        assertEquals(false, isValidEpubFile(junk))
        assertEquals(true, isValidEpubFile(good))
        // A short copy fails against the expected size.
        assertEquals(false, isValidEpubFile(good, expectedBytes = 9999))
        assertEquals(true, isValidEpubFile(good, expectedBytes = good.length()))
    }

    @Test
    fun changelogParsesRecentReleases() {
        val md = """
            # Changelog

            ## 1.13.9 — 2026-12-07

            See what changed, inside the app.

            - Settings has a small Changelog button
              under Check for updates.
            - The notes come with the app.

            ## 1.13.8 — 2026-12-07

            A bad download now heals itself.

            - Empty files are thrown away.
        """.trimIndent()
        val releases = parseChangelog(md)
        assertEquals(2, releases.size)
        assertEquals("1.13.9", releases[0].version)
        assertEquals("2026-12-07", releases[0].date)
        assertEquals("See what changed, inside the app.", releases[0].blocks[0])
        // Wrapped bullet lines join into one block.
        assertEquals(
            "• Settings has a small Changelog button under Check for updates.",
            releases[0].blocks[1])
        assertEquals("1.13.8", releases[1].version)
        // Limit keeps only the newest releases.
        assertEquals(1, parseChangelog(md, limit = 1).size)
    }

    @Test
    fun recapPlanNeverReadsAtOrAfterCurrentChapter() {
        // Chapter 1 of a long book: nothing before it.
        val first = recapChapterPlan(0L, 4851)
        assertNull(first.previousIndex)
        assertEquals(emptyList<Long>(), first.nameIndexes)
        // Chapter 2 reads chapter 1 only.
        val second = recapChapterPlan(1L, 4851)
        assertEquals(0L, second.previousIndex)
        assertEquals(listOf(0L), second.nameIndexes)
        // Names cover at most the last 30 chapters before here.
        val later = recapChapterPlan(100L, 4851)
        assertEquals(99L, later.previousIndex)
        assertEquals((70L..99L).toList(), later.nameIndexes)
        // Empty book and stale place past the end stay safe.
        val empty = recapChapterPlan(0L, 0)
        assertNull(empty.previousIndex)
        assertEquals(emptyList<Long>(), empty.nameIndexes)
        val stale = recapChapterPlan(9999L, 4851)
        assertEquals(4850L, stale.previousIndex)
        assertEquals((4821L..4850L).toList(), stale.nameIndexes)
    }

    @Test
    fun drawerCloseModeNeverRecurses() {
        // Regression: colour mode called closeDrawer() again and
        // force-closed the app from the recap button.
        assertEquals(DrawerCloseMode.SNAP, drawerCloseMode(eink = true))
        assertEquals(DrawerCloseMode.SLIDE, drawerCloseMode(eink = false))
    }

    @Test
    fun visualToggleDefaultsKeepCurrentLook() {
        val settings = AppSettings()
        assertTrue(settings.showCoverBadges)
        assertEquals(RowArrowsMode.AUTO, settings.rowArrowsMode)
        assertTrue(settings.autoLoadMore)
        assertTrue(settings.showContinueButton)
        assertTrue(ReaderSettings().keepOneLine)
    }

    @Test
    fun continueButtonShowsExceptInReader() {
        assertTrue(continueButtonVisible(
            enabled = true, loggedIn = true,
            inReader = false, hasLatestBook = true))
        // Hidden in the reader, signed out, switched off,
        // and before any book was read.
        assertFalse(continueButtonVisible(true, true, true, true))
        assertFalse(continueButtonVisible(true, false, false, true))
        assertFalse(continueButtonVisible(false, true, false, true))
        assertFalse(continueButtonVisible(true, true, false, false))
    }

    @Test
    fun browseCacheKeyIgnoresCaseAndGenreOrder() {
        val a = browseCacheKey(
            "  Alpha ", setOf("Fantasy", "Action"),
            "ongoing", "10", "", "updated")
        val b = browseCacheKey(
            "alpha", setOf("Action", "Fantasy"),
            "ongoing", "10", "", "updated")
        assertEquals(a, b)
        val c = browseCacheKey(
            "alpha", setOf("Action"),
            "ongoing", "10", "", "updated")
        assertFalse(a == c)
        // Punctuation, accents, extra spaces, and leading
        // zeros do not make a new saved result.
        assertEquals(
            browseCacheKey(
                "Café  Alpha!", emptySet(), null, "010", "",
                "updated"),
            browseCacheKey(
                "cafe alpha", emptySet(), null, "10", "",
                "updated"))
        // A zero chapter cap is not the same as no cap.
        assertFalse(
            browseCacheKey("", emptySet(), null, "", "0",
                "updated") ==
                browseCacheKey("", emptySet(), null, "", "",
                    "updated"))
    }

    @Test
    fun localSearchFindsTyposOffLine() {
        fun card(
            id: Long, title: String, author: String? = null,
        ) = BookCard(
            id, title, author, "ongoing", 100, 0, null,
            emptyList(), null, false, 0, null, null,
            false, false, null)
        val books = listOf(
            card(1, "Tree of Aeons", "Alpha Writer"),
            card(2, "Café of Stars", "Beta Writer"),
            card(3, "Iron Garden", "Gamma Writer"),
        )
        fun ids(query: String) =
            rankLocalSearch(books, query).map { it.id }
        // Exact, swapped letters, missing letter, wrong
        // letter, and extra spaces with punctuation.
        assertEquals(listOf(1L), ids("Tree of Aeons"))
        assertEquals(listOf(1L), ids("tree of aeosn"))
        assertEquals(listOf(1L), ids("tre of aeons"))
        assertEquals(listOf(1L), ids("tree of aeons!"))
        assertEquals(listOf(1L), ids("  TREE   OF  AEONS "))
        // Accents do not matter. Author words match too.
        assertEquals(listOf(2L), ids("cafe stars"))
        assertEquals(listOf(3L), ids("gama writer"))
        // Every word must match. Gibberish finds nothing.
        assertEquals(emptyList<Long>(), ids("tree zzzqq"))
        assertEquals(emptyList<Long>(), ids("zzzqq"))
        assertEquals(emptyList<Long>(), ids(""))
        assertEquals("cafe alpha",
            normalizeSearchText("  Café,  Alpha! "))
    }

    @Test
    fun localSearchRanksExactTitleFirst() {
        fun card(id: Long, title: String) = BookCard(
            id, title, null, "ongoing", 100, 0, null,
            emptyList(), null, false, 0, null, null,
            false, false, null)
        val books = listOf(
            card(2, "Aeons of the Tree"),
            card(1, "Tree of Aeons"),
            card(3, "Tree of Aeon"),
        )
        // Exact phrase first. Exact loose words next.
        // A near word last.
        assertEquals(
            listOf(1L, 2L, 3L),
            rankLocalSearch(books, "tree of aeons")
                .map { it.id })
    }

    @Test
    fun browseCacheKeepsNewestFewPerPick() {
        fun snap(key: String, books: Int = 1) = BrowseSnapshot(
            key = key,
            books = List(books) { CachedBookCard(it.toLong(), "T$it") },
        )
        val many = (1..12).map { snap("k$it") }
        val trimmed = trimBrowseSnapshots(many)
        assertEquals(8, trimmed.size)
        assertEquals("k1", trimmed.first().key)
        // One snapshot per pick, newest first wins.
        val dup = trimBrowseSnapshots(
            listOf(snap("a", 2), snap("b"), snap("a", 1)))
        assertEquals(listOf("a", "b"), dup.map { it.key })
        assertEquals(2, dup.first().books.size)
        // Books per snapshot stay capped.
        val big = trimBrowseSnapshots(listOf(snap("big", 500)))
        assertEquals(120, big.first().books.size)
    }

    @Test
    fun browseRetryBackoffAndRules() {
        assertEquals(1000L, browseRetryDelayMs(0))
        assertEquals(3000L, browseRetryDelayMs(1))
        assertEquals(3000L, browseRetryDelayMs(9))
        assertTrue(shouldRetryBrowse(
            java.io.IOException("slow")))
        assertTrue(shouldRetryBrowse(ApiException(503, "x")))
        assertTrue(shouldRetryBrowse(ApiException(0, "x")))
        assertFalse(shouldRetryBrowse(ApiException(401, "x")))
        assertFalse(shouldRetryBrowse(ApiException(404, "x")))
        // First page stays small for a slow connection.
        assertTrue(BROWSE_PAGE_SIZE in 12..36)
        // Next page is bounded, never an endless spinner.
        assertTrue(LOAD_MORE_TIMEOUT_MS in 5_000L..30_000L)
    }

    @Test
    fun rowArrowsModeControlsArrows() {
        assertTrue(rowArrowsVisible(RowArrowsMode.AUTO, true))
        assertFalse(rowArrowsVisible(RowArrowsMode.AUTO, false))
        assertTrue(rowArrowsVisible(RowArrowsMode.ALWAYS, false))
        assertFalse(rowArrowsVisible(RowArrowsMode.NEVER, true))
    }

    @Test
    fun pageGridSnapsToWholeLines() {
        // 700dp page, 28.56dp lines (font 19, spacing 1.5):
        // 24 whole lines, remainder under one line, split
        // between the margins instead of blanking the bottom.
        val line = 1.19f * 16 * 1.5f
        val remainder = pageGridRemainderDp(700f, line)
        assertTrue(remainder >= 0f && remainder < line)
        assertEquals(700f, 24 * line + remainder, 0.01f)
        // Exact fit and nonsense inputs leave no remainder.
        assertEquals(0f, pageGridRemainderDp(280f, 28f), 0.001f)
        assertEquals(0f, pageGridRemainderDp(0f, 28f), 0.001f)
        assertEquals(0f, pageGridRemainderDp(700f, 0f), 0.001f)
    }

    @Test
    fun einkPageIsFullHeightNoBarsBand() {
        // Zen 2026-12-23: Bars button wasted 72dp and sat
        // in the right tap zone. Reserve is 4dp now.
        assertEquals(4f, pageBottomReserveDp(eink = true), 0.001f)
        assertEquals(8f, pageBottomReserveDp(eink = false), 0.001f)
    }

    @Test
    fun barsNeverCoverPageText() {
        // Zen screenshot 2026-12-23: footer clipped the
        // last line, header sat under the camera.
        for (eink in listOf(false, true)) {
            for (remaining in listOf(false, true)) {
                for (topSafe in listOf(0f, 24f, 32f)) {
                    val open = readerBands(
                        chrome = true, eink = eink,
                        showRemainingTime = remaining,
                        topSafeDp = topSafe, bottomSafeDp = 0f)
                    assertEquals(open.topBand,
                        open.pageTopReserve, 0.001f)
                    assertEquals(open.bottomBand,
                        open.pageBottomReserve, 0.001f)
                    assertTrue(open.infoRowHeight >= 24f)
                    assertTrue(open.infoRowHeight >= topSafe)
                    val closed = readerBands(
                        chrome = false, eink = eink,
                        showRemainingTime = remaining,
                        topSafeDp = topSafe, bottomSafeDp = 0f)
                    // Full page closed: info row only on top.
                    assertEquals(closed.infoRowHeight,
                        closed.pageTopReserve, 0.001f)
                    assertEquals(
                        pageBottomReserveDp(eink),
                        closed.pageBottomReserve, 0.001f)
                }
            }
        }
        // No chapter button row (Zen, 2026-12-25):
        // bottom band is progress/position only.
        assertEquals(44f, readerBands(
            chrome = true, eink = false,
            showRemainingTime = false,
            topSafeDp = 0f, bottomSafeDp = 0f).bottomBand,
            0.001f)
        assertEquals(62f, readerBands(
            chrome = true, eink = false,
            showRemainingTime = true,
            topSafeDp = 0f, bottomSafeDp = 0f).bottomBand,
            0.001f)
        // Edge toggle is centre only: bottom-right turns.
        assertTrue(edgeTapTogglesBars(0.98f, false, 0.5f))
        assertFalse(edgeTapTogglesBars(0.98f, false, 0.9f))
        assertFalse(edgeTapTogglesBars(0.02f, false, 0.1f))
        // Footer line fits: short form, no estimate tail.
        assertEquals("3 min in chapter · 250 h in book",
            formatRemaining(3.0, 15000.0))
    }

    @Test
    fun nonLayoutSettingsDoNotReflowPage() {
        // Zen page shake 2026-12-23: brightness, ruler
        // and warm changes sent Readium preferences and
        // reflowed the page. Layout key must ignore
        // them and still catch real layout changes.
        val base = ReaderSettings()
        assertEquals(readerLayoutKey(base), readerLayoutKey(
            base.copy(brightness = 0.5f, rulerPos = 0.9f,
                blueLight = true, blueLightOpacity = 0.8f,
                autoTurnSeconds = 30, ttsRate = 1.5f)))
        assertTrue(readerLayoutKey(base) != readerLayoutKey(
            base.copy(fontScale = 1.4)))
        assertTrue(readerLayoutKey(base) != readerLayoutKey(
            base.copy(scroll = true)))
        assertTrue(readerLayoutKey(base) != readerLayoutKey(
            base.copy(theme = ReaderTheme.LIGHT)))
    }

    @Test
    fun einkRightTapTurnsPageEvenAtEdges() {
        val eink = ReaderSettings(theme = ReaderTheme.EINK).forEink()
        // Right 45% is next page, centre stays bars.
        assertEquals(TapAction.FORWARD, tapZone(0.6f, eink).action)
        assertEquals(TapAction.BACK, tapZone(0.1f, eink).action)
        assertEquals(TapAction.BARS, tapZone(0.5f, eink).action)
        // Edge taps never steal a page turn in e-ink.
        assertFalse(edgeTapTogglesBars(0.02f, eink = true))
        assertFalse(edgeTapTogglesBars(0.98f, eink = true))
        assertTrue(edgeTapTogglesBars(0.02f, eink = false))
        assertFalse(edgeTapTogglesBars(0.5f, eink = false))
        // Battery icon in the info row: percent inside
        // the icon, fill matches, nonsense hidden.
        assertEquals("31%", batteryIconText(31))
        assertEquals("100%", batteryIconText(100))
        assertEquals("", batteryIconText(-1))
        assertEquals("", batteryIconText(101))
        assertEquals(0.31f, batteryFillFraction(31), 0.001f)
        assertEquals(1f, batteryFillFraction(100), 0.001f)
        assertEquals(0f, batteryFillFraction(-1), 0.001f)
        assertEquals("Battery 31%", batteryLabel(31))
        assertEquals("Battery 31%, charging",
            batteryLabel(31, charging = true))
        assertEquals("", batteryLabel(-1))
    }

    @Test
    fun einkInfoRowShowsClockAndProgress() {
        // Zen 2026-12-23: one row info. Battery, time,
        // progress. Clock follows the device choice.
        assertEquals("03:46", clockLabel(3, 46, true))
        assertEquals("23:05", clockLabel(23, 5, true))
        assertEquals("3:46 AM", clockLabel(3, 46, false))
        assertEquals("12:00 PM", clockLabel(12, 0, false))
        assertEquals("12:05 AM", clockLabel(0, 5, false))
        assertEquals("", clockLabel(24, 0, true))
        assertEquals("", clockLabel(3, 60, true))
        // Progress is chapter plus percent read, from
        // the live position. No position, no invention.
        assertEquals("Ch. 374 · 58% read",
            readerProgressLabel(373, 0.576))
        assertEquals("Ch. 1 · Under 1% read",
            readerProgressLabel(0, 0.0037))
        assertEquals("", readerProgressLabel(null, null))
    }

    @Test
    fun einkFullPageCapsMarginsAndStrip() {
        val saved = ReaderSettings(
            theme = ReaderTheme.EINK, pageMargins = 1.0,
            paragraphSpacing = 0.6, lineHeight = 1.5,
            keepOneLine = true)
        val effective = saved.forEink()
        assertEquals(0.5, effective.pageMargins, 0.001)
        assertEquals(0.35, effective.paragraphSpacing, 0.001)
        assertEquals(1.4, effective.lineHeight, 0.001)
        assertFalse(effective.keepOneLine)
        // Narrower saved choices stay untouched.
        val narrow = saved.copy(pageMargins = 0.5, lineHeight = 1.3)
            .forEink()
        assertEquals(0.5, narrow.pageMargins, 0.001)
        assertEquals(1.3, narrow.lineHeight, 0.001)
    }

    @Test
    fun browseAutoLoadCanBeTurnedOff() {
        assertTrue(shouldLoadMore(
            autoLoad = true, lastVisibleIndex = 95, itemCount = 100,
            page = 1, totalPages = 3, loading = false,
            loadingMore = false, searching = false))
        assertFalse(shouldLoadMore(
            autoLoad = false, lastVisibleIndex = 95, itemCount = 100,
            page = 1, totalPages = 3, loading = false,
            loadingMore = false, searching = false))
    }

    @Test
    fun noticeColourMatchesMeaning() {
        assertTrue(noticeIsError("Could not check for updates. Try again."))
        assertTrue(noticeIsError("Add your font first."))
        assertFalse(noticeIsError("Connected. Settings saved."))
        assertFalse(noticeIsError("This is the latest version."))
    }

    @Test
    fun einkForcesPagesAndLargeForwardZone() {
        val saved = ReaderSettings(
            theme = ReaderTheme.EINK, scroll = true, einkZones = false)
        val effective = saved.forEink()
        assertFalse(effective.scroll)
        assertTrue(effective.einkZones)
        // Colour themes keep the saved choices untouched.
        val colour = ReaderSettings(
            theme = ReaderTheme.DARK, scroll = true, einkZones = false)
        assertEquals(colour, colour.forEink())
    }

    @Test
    fun einkCentreTapReachesBarsNotNextPage() {
        // Zen 2026-12-11: in e-ink mode a double tap in the
        // middle could not reach reading mode. The old forward
        // zone started at 40% and covered the centre.
        val eink = ReaderSettings(
            theme = ReaderTheme.EINK).forEink()
        val middle = tapZone(0.5f, eink)
        assertEquals(TapAction.BARS, middle.action)
        assertTrue(middle.centre)
        assertEquals(TapAction.BACK, tapZone(0.1f, eink).action)
        assertEquals(TapAction.FORWARD, tapZone(0.9f, eink).action)
        assertFalse(tapZone(0.9f, eink).centre)
        // Colour zones keep the remappable actions.
        val colour = ReaderSettings()
        assertEquals(TapAction.BARS, tapZone(0.5f, colour).action)
        assertTrue(tapZone(0.5f, colour).centre)
        assertEquals(TapAction.BACK, tapZone(0.1f, colour).action)
        assertEquals(TapAction.FORWARD, tapZone(0.9f, colour).action)
    }

    @Test
    fun einkDoubleTapWindowIsLonger() {
        // Slow e-ink panels report the second tap late.
        assertTrue(isDoubleTap(1_000L, 1_700L, eink = true))
        assertFalse(isDoubleTap(1_000L, 1_700L, eink = false))
        assertTrue(isDoubleTap(1_000L, 1_300L, eink = false))
        assertFalse(isDoubleTap(0L, 1_300L, eink = true))
        assertFalse(isDoubleTap(1_000L, 2_500L, eink = true))
    }

    @Test
    fun scrollModePreferencesReapplyOnChapterChange() {
        // Zen 2026-12-18: scroll mode on, next chapter came
        // back as pages. Preferences must resend on every
        // chapter change, forward, back, or list jump.
        assertTrue(shouldReapplyReaderPreferences(10L, 11L))
        assertTrue(shouldReapplyReaderPreferences(11L, 10L))
        assertTrue(shouldReapplyReaderPreferences(10L, 400L))
        // Same chapter: no resend. Scrolling inside one
        // chapter must not reflow under the reader.
        assertFalse(shouldReapplyReaderPreferences(10L, 10L))
        // First position after open: initial preferences
        // already carry the saved scroll choice.
        assertFalse(shouldReapplyReaderPreferences(null, 10L))
        // The saved choice itself survives: scroll stays on
        // in settings until the reader toggles it off, and
        // only e-ink colours force pages.
        val scroll = ReaderSettings(scroll = true)
        assertTrue(scroll.scroll)
        assertFalse(scroll.copy(
            theme = ReaderTheme.EINK).forEink().scroll)
    }

    @Test
    fun scrollModeSideTapsDoNotTurnPages() {
        // Zen 2026-12-18: while scrolling, left/right taps
        // still turned pages. Default off: swipe only.
        val scroll = ReaderSettings(scroll = true)
        assertEquals(TapAction.OFF, tapZone(0.1f, scroll).action)
        assertEquals(TapAction.OFF, tapZone(0.9f, scroll).action)
        // Centre still reaches the bars / reading mode.
        assertEquals(TapAction.BARS, tapZone(0.5f, scroll).action)
        assertTrue(tapZone(0.5f, scroll).centre)
        // Toggle on restores side-tap page turns.
        val tapTurn = scroll.copy(scrollSideTapTurn = true)
        assertEquals(TapAction.BACK, tapZone(0.1f, tapTurn).action)
        assertEquals(TapAction.FORWARD, tapZone(0.9f, tapTurn).action)
        // Page mode zones unchanged.
        val page = ReaderSettings(scroll = false)
        assertEquals(TapAction.BACK, tapZone(0.1f, page).action)
        assertEquals(TapAction.FORWARD, tapZone(0.9f, page).action)
    }

    @Test
    fun searchInBookFindsSnippetsAndPlace() {
        val text = "Lin Moyu raised the Wight General. " +
            "Later, the wight general held the gate."
        val hits = searchSnippets(text, "Wight General")
        assertEquals(2, hits.size)
        assertTrue(hits[0].first.contains("Wight General"))
        assertTrue(hits[0].second < hits[1].second)
        assertTrue(searchSnippets(text, "  ").isEmpty())
        assertTrue(searchSnippets(text, "Dragon King").isEmpty())
        assertEquals(1, searchSnippets(text, "wight", maxHits = 1).size)
    }

    @Test
    fun offlineStatusPlainWords() {
        assertTrue(offlineStatusText(4851, 4851, 0)
            .startsWith("All 4,851 chapters"))
        assertTrue(offlineStatusText(4800, 4851, 51)
            .contains("51 new chapters waiting"))
        assertEquals("Downloaded copy on this device.",
            offlineStatusText(0, 4851, 0))
    }

    @Test
    fun finishEstimateRoundsUp() {
        assertEquals(10, finishEstimateDays(100, 10.0))
        assertEquals(11, finishEstimateDays(101, 10.0))
        assertEquals(0, finishEstimateDays(0, 10.0))
        assertEquals(null, finishEstimateDays(100, 0.0))
    }

    @Test
    fun ghostingRefreshDueAtIntervalOnly() {
        assertFalse(fullRefreshDue(5, 6))
        assertTrue(fullRefreshDue(6, 6))
        assertTrue(fullRefreshDue(3, 3))
        assertFalse(fullRefreshDue(100, 0))
    }

    @Test
    fun browsePageJumpSkipsNothingAndStopsAtEnds() {
        assertEquals(12, browsePageTarget(0, 12, 100, forward = true))
        assertEquals(24, browsePageTarget(12, 12, 100, forward = true))
        assertEquals(0, browsePageTarget(12, 12, 100, forward = false))
        assertEquals(0, browsePageTarget(5, 12, 100, forward = false))
        assertEquals(99, browsePageTarget(95, 12, 100, forward = true))
        assertEquals(0, browsePageTarget(0, 12, 0, forward = true))
    }

    @Test
    fun einkPercentMovesInFivePercentSteps() {
        assertEquals(0, displayPercent(0.04f, eink = true))
        assertEquals(35, displayPercent(0.37f, eink = true))
        assertEquals(95, displayPercent(0.99f, eink = true))
        assertEquals(100, displayPercent(1f, eink = true))
        assertEquals(37, displayPercent(0.37f, eink = false))
    }

    @Test
    fun navigationSurvivesSaveAndRestore() {
        assertEquals(Destination.Tabs,
            decodeDestination(encodeDestination(Destination.Tabs)))
        assertEquals(Destination.Detail(42),
            decodeDestination(encodeDestination(Destination.Detail(42))))
        assertEquals(Destination.Reader(7, true),
            decodeDestination(
                encodeDestination(Destination.Reader(7, true))))
        assertEquals(Destination.Reader(7, false),
            decodeDestination(
                encodeDestination(Destination.Reader(7, false))))
        assertEquals(Destination.Tabs, decodeDestination("junk"))
    }

    @Test
    fun proofreadBadgePriorityIsFullThenPercentThenMtl() {
        // Full wins, even over a rough MTL word.
        assertEquals("✓ Proofread",
            proofreadBadge(4857, 4857, 100, "rough MTL"))
        // Percent wins over MTL once proofread has started.
        assertEquals("Proofread 3%",
            proofreadBadge(150, 4857, 3, "rough MTL"))
        // No server percent: the counts give it, rounded down.
        assertEquals("Proofread 3%",
            proofreadBadge(150, 4857, null, null))
        // Not full never shows 100, even if the server rounds up.
        assertEquals("Proofread 99%",
            proofreadBadge(4850, 4857, 100, null))
        // Under one percent stays honest, short on narrow covers.
        assertEquals("Proofread under 1%",
            proofreadBadge(1, 4857, 0, null))
        assertEquals("Proofread <1%",
            proofreadBadge(1, 4857, 0, null, compact = true))
        // Started with no total and no percent.
        assertEquals("Proofreading",
            proofreadBadge(12, null, null, null))
        // Rough MTL with no proofread yet.
        assertEquals("MTL", proofreadBadge(0, 4857, 0, "rough MTL"))
        assertEquals("MTL", proofreadBadge(null, null, null, "rough"))
        // Clean, mixed, and unknown get no badge.
        assertNull(proofreadBadge(0, 4857, 0, "clean"))
        assertNull(proofreadBadge(0, 4857, 0, "mixed"))
        assertNull(proofreadBadge(null, null, null, null))
        assertNull(proofreadBadge(0, 4857, 0, null))
    }

    @Test
    fun translationAndProofreadDetailWordsArePlain() {
        assertEquals("rough", translationQualityKind("rough MTL"))
        assertEquals("rough", translationQualityKind("MTL"))
        assertEquals("clean", translationQualityKind("clean"))
        assertEquals("mixed", translationQualityKind("Mixed"))
        assertNull(translationQualityKind(null))
        assertNull(translationQualityKind("unknown word"))
        assertEquals("Translation: Rough machine translation (MTL)",
            translationDetailLine("rough MTL"))
        assertEquals("Translation: Clean translation",
            translationDetailLine("clean"))
        assertEquals("Translation: Mixed translation",
            translationDetailLine("mixed"))
        assertEquals("Translation quality not checked yet",
            translationDetailLine(null))
        assertEquals("Proofread: 150 of 4,857 chapters (3%)",
            proofreadDetailLine(150, 4857, 3))
        assertEquals("Fully proofread",
            proofreadDetailLine(4857, 4857, 100))
        assertEquals("Not proofread yet",
            proofreadDetailLine(0, 4857, 0))
        // No facts from an old server: no row, no claim.
        assertNull(proofreadDetailLine(null, null, null))
        assertEquals("Improved chapters arrive automatically.",
            proofreadArrivesNote(150, 4857))
        assertNull(proofreadArrivesNote(4857, 4857))
        assertNull(proofreadArrivesNote(0, 4857))
        assertNull(proofreadArrivesNote(null, null))
    }

    @Test
    fun proofreadFilterWordsAndMatching() {
        assertEquals("All", proofreadDropdownLabel(null))
        assertEquals("Proofread started",
            proofreadDropdownLabel("started"))
        assertEquals("Fully proofread", proofreadDropdownLabel("full"))
        assertEquals("Not proofread yet",
            proofreadDropdownLabel("none"))
        fun card(id: Long, done: Long?, total: Long?) = BookCard(
            id = id, title = "T$id", author = null, status = "ongoing",
            chapters = 10, sizeBytes = 0, coverUrl = null,
            genres = emptyList(), updatedAt = null, isNew = false,
            newChapters = 0, progressPercent = null, lastChapter = null,
            finished = false, following = false, seriesTitle = null,
            proofreadChapters = done, proofreadTotal = total,
        )
        val started = card(1, 150, 4857)
        val full = card(2, 4857, 4857)
        val none = card(3, 0, 4857)
        val unknown = card(4, null, null)
        val all = listOf(started, full, none, unknown)
        assertEquals(listOf(1L), filterSearchResults(
            all, emptySet(), null, null, null, "updated", "started")
            .map { it.id })
        assertEquals(listOf(2L), filterSearchResults(
            all, emptySet(), null, null, null, "updated", "full")
            .map { it.id })
        assertEquals(listOf(3L), filterSearchResults(
            all, emptySet(), null, null, null, "updated", "none")
            .map { it.id })
        assertEquals(listOf(1L, 2L, 3L, 4L), filterSearchResults(
            all, emptySet(), null, null, null, "updated", null)
            .map { it.id })
        assertTrue(proofreadMatches(unknown, null))
        // The pick counts as an active filter.
        assertEquals(1, activeFilterCount(
            emptySet(), null, "", "", "updated", "started"))
        // The cache key changes with the pick.
        assertTrue(browseCacheKey("", emptySet(), null, "", "",
            "updated", "started") != browseCacheKey(
            "", emptySet(), null, "", "", "updated", null))
    }

    @Test
    fun proofreadFactsParseAndMissingFactsStayUnknown() {
        val card = TestJson.decodeFromString<BookCardDto>(
            """{"id":7,"title":"T","proofread_chapters":150,""" +
            """"proofread_total":4857,"proofread_percent":3,""" +
            """"translation_quality":"rough MTL"}""")
        assertEquals(150L, card.proofreadChapters)
        assertEquals(4857L, card.proofreadTotal)
        assertEquals(3L, card.proofreadPercent)
        assertEquals("rough MTL", card.effectiveTranslationQuality)
        // Quality may ride in the choice object.
        val choiceCard = TestJson.decodeFromString<BookCardDto>(
            """{"id":8,"choice":{"translation_quality":"clean"}}""")
        assertEquals("clean", choiceCard.effectiveTranslationQuality)
        // Old server: fields missing or null stay unknown.
        val old = TestJson.decodeFromString<BookCardDto>(
            """{"id":9,"title":"Old"}""")
        assertNull(old.proofreadChapters)
        assertNull(old.effectiveTranslationQuality)
        val nulled = TestJson.decodeFromString<BookCardDto>(
            """{"id":10,"proofread_chapters":null,""" +
            """"translation_quality":null}""")
        assertNull(nulled.proofreadChapters)
        assertNull(nulled.effectiveTranslationQuality)
        val detail = TestJson.decodeFromString<BookDetailDto>(
            """{"id":7,"proofread_chapters":4857,""" +
            """"proofread_total":4857,"proofread_percent":100,""" +
            """"translation_quality":"mixed"}""")
        assertEquals(4857L, detail.toCard().proofreadChapters)
        assertEquals("mixed",
            detail.toCard().effectiveTranslationQuality)
    }

    @Test
    fun savedBrowseCardsKeepProofreadFacts() {
        val card = BookCard(
            id = 5, title = "T", author = null, status = "ongoing",
            chapters = 10, sizeBytes = 0, coverUrl = null,
            genres = emptyList(), updatedAt = null, isNew = false,
            newChapters = 0, progressPercent = null, lastChapter = null,
            finished = false, following = false, seriesTitle = null,
            proofreadChapters = 150, proofreadTotal = 4857,
            proofreadPercent = 3, translationQuality = "rough MTL",
        )
        val back = card.toCached().toCard()
        assertEquals(150L, back.proofreadChapters)
        assertEquals(4857L, back.proofreadTotal)
        assertEquals(3L, back.proofreadPercent)
        assertEquals("rough MTL", back.translationQuality)
        // An old saved file has no proofread fields. It still
        // reads, as not known. No wipe, no badge.
        val oldJson = kotlinx.serialization.json.Json {
            ignoreUnknownKeys = true
        }
        val old = oldJson.decodeFromString<CachedBookCard>(
            """{"id":6,"title":"Old"}""")
        assertNull(old.proofreadChapters)
        assertNull(old.translationQuality)
        val oldSnap = oldJson.decodeFromString<BrowseSnapshot>(
            """{"key":"k","books":[]}""")
        assertNull(oldSnap.proofread)
    }

    @org.junit.Test fun resumeRefreshThrottle() {
        org.junit.Assert.assertTrue(shouldRefreshOnResume(0, 1000))
        org.junit.Assert.assertFalse(shouldRefreshOnResume(1000, 5000))
        org.junit.Assert.assertTrue(shouldRefreshOnResume(1000, 16000))
        assertEquals("Reading place synced", syncStatusText(0))
        assertEquals("1 reading place waiting to sync", syncStatusText(1))
        assertEquals("3 reading places waiting to sync", syncStatusText(3))
    }

    @Test
    fun openPathWaitsAreBounded() {
        // Fresh merge at app start: open skips network wait.
        assertEquals(false, progressMergeStale(10_000, 20_000, 45_000))
        assertEquals(true, progressMergeStale(10_000, 60_000, 45_000))
        assertEquals(true, progressMergeStale(0, 20_000, 45_000))
        // Chapter head decides patch; no whole-book scan.
        assertEquals(true, ReadiumGateway.chapterHeadNeedsPatch(
            "<html><head><title>x</title>"))
        assertEquals(false, ReadiumGateway.chapterHeadNeedsPatch(
            "<html xmlns:epub=\"http://www.idpf.org/2007/ops\">"))
    }

    @Test
    fun syncNeverLosesPlace() {
        // Opening emits the saved place: unchanged, no
        // fresh time claim by a stale tablet.
        assertEquals(true, progressSaveUnchanged(100, 0.5, 100, 0.5))
        assertEquals(false, progressSaveUnchanged(100, 0.5, 101, 0.0))
        // Phone read ahead, newer: adopt.
        assertEquals(true, progressMergeAdopts(100, 1000, 130, 2000, false))
        // Older server row never rewinds local.
        assertEquals(false, progressMergeAdopts(130, 2000, 100, 1000, false))
        // Explicit jump back on phone, newer: adopt.
        assertEquals(true, progressMergeAdopts(130, 1000, 40, 2000, true))
        // Non-explicit big rewind claiming newest: refuse.
        assertEquals(false, progressMergeAdopts(130, 1000, 40, 2000, false))
        // Same chapter keeps local exact locator.
        assertEquals(false, progressMergeAdopts(100, 1000, 100, 2000, false))
        // One chapter back, newer, non-explicit: adopt.
        assertEquals(true, progressMergeAdopts(100, 1000, 99, 2000, false))
    }

    @Test
    fun stuckTapAtChapterEndJumpsNextChapter() {
        // Zen 2026-12-25: right tap stuck at end of
        // Chapter 36 (index 35), list jump worked.
        assertEquals(36L, stuckTurnChapterJump(
            forward = true, beforeChapter = 35,
            beforePosition = 0.95, afterChapter = 35,
            afterPosition = 0.95, chapterCount = 1200))
        // Normal page turn moved: no jump.
        assertEquals(null, stuckTurnChapterJump(
            forward = true, beforeChapter = 35,
            beforePosition = 0.95, afterChapter = 36,
            afterPosition = 0.0, chapterCount = 1200))
        // Stuck mid-chapter: no silent skip.
        assertEquals(null, stuckTurnChapterJump(
            forward = true, beforeChapter = 35,
            beforePosition = 0.40, afterChapter = 35,
            afterPosition = 0.40, chapterCount = 1200))
        // Back at chapter start: previous chapter.
        assertEquals(34L, stuckTurnChapterJump(
            forward = false, beforeChapter = 35,
            beforePosition = 0.0, afterChapter = 35,
            afterPosition = 0.0, chapterCount = 1200))
        // Last chapter end: nowhere to jump.
        assertEquals(null, stuckTurnChapterJump(
            forward = true, beforeChapter = 1199,
            beforePosition = 0.99, afterChapter = 1199,
            afterPosition = 0.99, chapterCount = 1200))
    }

    @Test
    fun longUrlWrapsInsidePage() {
        val html = "<html><head><title>x</title></head>" +
            "<body><p>https://www.patreon.com/carefreepath</p></body></html>"
        val out = ReadiumGateway.injectReaderCss(html)
        assertTrue(out.contains("zayi-wrap-css"))
        assertTrue(out.contains("overflow-wrap:anywhere"))
        assertTrue(out.contains("word-break:break-all"))
        // Idempotent: second pass adds nothing.
        assertEquals(out, ReadiumGateway.injectReaderCss(out))
    }
}
