package id.zayi.reader

import id.zayi.reader.data.countEpubChapters
import id.zayi.reader.data.heldManifestAfterChapterMerge
import id.zayi.reader.data.isStagedProofreadFile
import id.zayi.reader.data.db.ZayiDatabase
import id.zayi.reader.data.epubPrefixSha256
import id.zayi.reader.data.improvedChaptersLabel
import id.zayi.reader.data.mergeEpubDelta
import id.zayi.reader.data.mergeProofreadDelta
import id.zayi.reader.data.parseProofreadManifest
import id.zayi.reader.data.proofreadManifestJson
import id.zayi.reader.data.sha256Hex
import id.zayi.reader.data.newChaptersLabel
import id.zayi.reader.data.readDeltaMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class EpubDeltaTest {

    private fun epub(entries: Map<String, String>): File {
        val file = File.createTempFile("book", ".epub")
        ZipOutputStream(file.outputStream()).use { zos ->
            for ((name, text) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(text.toByteArray())
                zos.closeEntry()
            }
        }
        return file
    }

    private fun baseBook(chapters: Int): MutableMap<String, String> {
        val entries = mutableMapOf(
            "mimetype" to "application/epub+zip",
            "META-INF/container.xml" to "<container/>",
            "OEBPS/content.opf" to "opf-$chapters",
            "OEBPS/nav.xhtml" to "nav-$chapters",
            "OEBPS/titlepage.xhtml" to "title",
            "OEBPS/cover.jpg" to "cover",
        )
        for (i in 1..chapters) {
            entries["OEBPS/text/ch%04d.xhtml".format(i)] = "chapter $i"
        }
        return entries
    }

    private fun deltaZip(
        server: File, from: Int, to: Int,
        proofreadManifest: Map<Long, String> = emptyMap(),
    ): File {
        val replace = mutableListOf("OEBPS/content.opf", "OEBPS/nav.xhtml",
            "OEBPS/titlepage.xhtml", "OEBPS/cover.jpg")
        for (i in from + 1..to) replace += "OEBPS/text/ch%04d.xhtml".format(i)
        val prefix = epubPrefixSha256(server, replace.toSet())
        val json = """{"book_id":7,"from_chapters":$from,"to_chapters":$to,""" +
            """"new_chapters":${to - from},"prefix_sha256":"$prefix",""" +
            """"proofread_manifest":""" +
            proofreadManifestJson(proofreadManifest) + "," +
            """"replace":[${replace.joinToString(",") { "\"$it\"" }}]}"""
        val entries = mutableMapOf("delta.json" to json)
        ZipFile(server).use { zip ->
            for (name in replace) {
                entries[name] = zip.getInputStream(zip.getEntry(name))
                    .readBytes().decodeToString()
            }
        }
        return epub(entries)
    }

    @Test
    fun mergeAddsOnlyNewChapters() {
        val local = epub(baseBook(3))
        val server = epub(baseBook(5))
        val delta = deltaZip(server, 3, 5)
        val out = File.createTempFile("merged", ".epub")
        assertTrue(mergeEpubDelta(local, delta, out))
        assertEquals(5L, countEpubChapters(out))
        ZipFile(out).use { zip ->
            assertEquals("opf-5", zip.getInputStream(
                zip.getEntry("OEBPS/content.opf")).readBytes().decodeToString())
            assertEquals("chapter 1", zip.getInputStream(
                zip.getEntry("OEBPS/text/ch0001.xhtml")).readBytes().decodeToString())
            assertEquals("chapter 5", zip.getInputStream(
                zip.getEntry("OEBPS/text/ch0005.xhtml")).readBytes().decodeToString())
            // mimetype stays first and stored.
            val first = zip.entries().nextElement()
            assertEquals("mimetype", first.name)
            assertEquals(ZipEntry.STORED, first.method)
        }
        val meta = readDeltaMeta(delta)
        assertEquals(2L, meta?.newChapters)
    }

    @Test
    fun mergeRefusesWhenOldChaptersChanged() {
        val localEntries = baseBook(3)
        localEntries["OEBPS/text/ch0002.xhtml"] = "edited chapter 2"
        val local = epub(localEntries)
        val server = epub(baseBook(5))
        val delta = deltaZip(server, 3, 5)
        val out = File.createTempFile("merged", ".epub")
        assertFalse(mergeEpubDelta(local, delta, out))
    }

    @Test
    fun labelsReadPlain() {
        assertEquals("1 new chapter", newChaptersLabel(1))
        assertEquals("12 new chapters", newChaptersLabel(12))
    }

    private fun proofreadZip(
        changed: Map<Int, String>,
        manifest: Map<Long, String>,
        badHash: Boolean = false,
        omitPayload: Set<Int> = emptySet(),
        hrefIdxs: Set<Int>? = null,
    ): File {
        val sent = changed.filterKeys { it !in omitPayload }
        val hrefs = sent.keys.sorted().map {
            "OEBPS/text/ch%04d.xhtml".format(it)
        }
        val entryHashes = sent.entries.sortedBy { it.key }
            .joinToString(",") { (idx, text) ->
                val href = "OEBPS/text/ch%04d.xhtml".format(idx)
                val hash = if (badHash) "0".repeat(64)
                else sha256Hex(text.toByteArray())
                "\"$href\":\"$hash\""
            }
        val hrefByIdx = (hrefIdxs ?: (changed.keys +
            manifest.keys.map { it.toInt() })).toSortedSet()
            .joinToString(",") {
            "\"$it\":\"OEBPS/text/ch%04d.xhtml\"".format(it)
        }
        val json = """{"kind":"proofread","book_id":7,""" +
            """"from_chapters":0,"to_chapters":5,"new_chapters":0,""" +
            """"prefix_sha256":"","proofread_version":"v1",""" +
            """"changed":[${changed.keys.sorted().joinToString(",")}],""" +
            """"removed":[],"replace":[${hrefs.joinToString(",") {
                "\"$it\"" }}],""" +
            """"href_by_idx":{$hrefByIdx},""" +
            """"entry_sha256":{$entryHashes},""" +
            """"proofread_manifest":${proofreadManifestJson(manifest)}}"""
        val entries = mutableMapOf("delta.json" to json)
        for ((idx, text) in sent) {
            entries["OEBPS/text/ch%04d.xhtml".format(idx)] = text
        }
        return epub(entries)
    }

    @Test
    fun proofreadMergeChangesOnlyNamedChapters() {
        val local = epub(baseBook(3))
        val delta = proofreadZip(
            mapOf(2 to "improved chapter 2"),
            mapOf(2L to "hash2", 9L to "hash9"))
        val out = File.createTempFile("merged", ".epub")
        val result = mergeProofreadDelta(local, delta, out)
        assertEquals(1, result?.applied)
        // Chapter 9 is not held yet: not recorded as held.
        assertEquals(mapOf(2L to "hash2"), result?.manifest)
        ZipFile(out).use { zip ->
            assertEquals("chapter 1", zip.getInputStream(
                zip.getEntry("OEBPS/text/ch0001.xhtml"))
                .readBytes().decodeToString())
            assertEquals("improved chapter 2", zip.getInputStream(
                zip.getEntry("OEBPS/text/ch0002.xhtml"))
                .readBytes().decodeToString())
            assertEquals("chapter 3", zip.getInputStream(
                zip.getEntry("OEBPS/text/ch0003.xhtml"))
                .readBytes().decodeToString())
            val first = zip.entries().nextElement()
            assertEquals("mimetype", first.name)
            assertEquals(ZipEntry.STORED, first.method)
        }
        val meta = readDeltaMeta(delta)
        assertEquals("proofread", meta?.kind)
        assertEquals(listOf(2L), meta?.changedChapters)
    }

    @Test
    fun proofreadMergeRefusesBadPayloadHash() {
        val local = epub(baseBook(3))
        val delta = proofreadZip(
            mapOf(2 to "improved chapter 2"),
            mapOf(2L to "hash2"), badHash = true)
        val out = File.createTempFile("merged", ".epub")
        assertEquals(null, mergeProofreadDelta(local, delta, out))
    }


    @Test
    fun chapterMergeKeepsHeldManifestNotDeltaManifest() {
        // The poison: a chapters delta names the server
        // proofread manifest but carries no proofread text
        // for old chapters. It must never be stored as held.
        val local = epub(baseBook(3))
        val server = epub(baseBook(5))
        val delta = deltaZip(server, 3, 5,
            proofreadManifest = mapOf(2L to "serverhash2"))
        val out = File.createTempFile("merged", ".epub")
        assertTrue(mergeEpubDelta(local, delta, out))
        val meta = readDeltaMeta(delta)
        assertEquals(mapOf(2L to "serverhash2"),
            meta?.proofreadManifest)
        val held = proofreadManifestJson(mapOf(1L to "heldhash1"))
        assertEquals(held, heldManifestAfterChapterMerge(held))
        assertEquals("", heldManifestAfterChapterMerge(""))
    }

    @Test
    fun proofreadMergeRefusesMissingPayload() {
        // Changed chapter held locally, no payload in zip:
        // fail. Old text plus new hash is the poison.
        val local = epub(baseBook(3))
        val delta = proofreadZip(
            mapOf(2 to "improved chapter 2"),
            mapOf(2L to "hash2"), omitPayload = setOf(2))
        val out = File.createTempFile("merged", ".epub")
        assertEquals(null, mergeProofreadDelta(local, delta, out))
    }

    @Test
    fun proofreadManifestOnlyTrulyHeld() {
        val local = epub(baseBook(3))
        // 2 replaced here. 3 not sent, file held: kept.
        // 9 not held: dropped. 1 no href known: dropped,
        // so the next check fetches it again.
        val delta = proofreadZip(
            mapOf(2 to "improved chapter 2"),
            mapOf(1L to "hash1", 2L to "hash2",
                3L to "hash3", 9L to "hash9"),
            hrefIdxs = setOf(2, 3, 9))
        val out = File.createTempFile("merged", ".epub")
        val result = mergeProofreadDelta(local, delta, out)
        assertEquals(mapOf(2L to "hash2", 3L to "hash3"),
            result?.manifest)
    }

    @Test
    fun pendingMergeOrderChaptersThenProofread() {
        // Staged work merges chapters first, then proofread.
        // The proofread text lands, and only then is its
        // manifest stored.
        val local = epub(baseBook(3))
        val server = epub(baseBook(5))
        val chapterDelta = deltaZip(server, 3, 5,
            proofreadManifest = mapOf(2L to "hash2"))
        val afterChapters = File.createTempFile("merged", ".epub")
        assertTrue(mergeEpubDelta(local, chapterDelta,
            afterChapters))
        assertEquals("", heldManifestAfterChapterMerge(""))
        val proofreadDelta = proofreadZip(
            mapOf(2 to "improved chapter 2",
                5 to "improved chapter 5"),
            mapOf(2L to "hash2", 5L to "hash5"))
        val out = File.createTempFile("merged", ".epub")
        val result = mergeProofreadDelta(
            afterChapters, proofreadDelta, out)
        assertEquals(2, result?.applied)
        assertEquals(mapOf(2L to "hash2", 5L to "hash5"),
            result?.manifest)
        ZipFile(out).use { zip ->
            assertEquals("improved chapter 2", zip.getInputStream(
                zip.getEntry("OEBPS/text/ch0002.xhtml"))
                .readBytes().decodeToString())
            assertEquals("improved chapter 5", zip.getInputStream(
                zip.getEntry("OEBPS/text/ch0005.xhtml"))
                .readBytes().decodeToString())
        }
    }

    @Test
    fun healClearsManifestOnly() {
        // One-time heal: manifest column only. No delete,
        // no progress table. Downloads and place stay.
        val sql = ZayiDatabase.CLEAR_PROOFREAD_MANIFEST_SQL
        assertTrue(sql.startsWith("UPDATE `downloads`"))
        assertTrue(sql.contains("`proofreadManifest` = ''"))
        assertFalse(sql.contains("DELETE", ignoreCase = true))
        assertFalse(sql.contains("progress", ignoreCase = true))
        assertTrue(isStagedProofreadFile(
            "6468.pending.proofread.zip"))
        assertFalse(isStagedProofreadFile("6468.epub"))
        assertFalse(isStagedProofreadFile(
            "6468.pending.delta.zip"))
    }

    @Test
    fun proofreadManifestRoundTrips() {
        val manifest = mapOf(2L to "aa", 10L to "bb")
        assertEquals(manifest,
            parseProofreadManifest(proofreadManifestJson(manifest)))
        assertEquals(emptyMap<Long, String>(),
            parseProofreadManifest(""))
        assertEquals("1 improved chapter", improvedChaptersLabel(1))
        assertEquals("30 improved chapters", improvedChaptersLabel(30))
    }
}
