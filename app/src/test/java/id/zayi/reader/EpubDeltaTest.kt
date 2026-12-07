package id.zayi.reader

import id.zayi.reader.data.countEpubChapters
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

    private fun deltaZip(server: File, from: Int, to: Int): File {
        val replace = mutableListOf("OEBPS/content.opf", "OEBPS/nav.xhtml",
            "OEBPS/titlepage.xhtml", "OEBPS/cover.jpg")
        for (i in from + 1..to) replace += "OEBPS/text/ch%04d.xhtml".format(i)
        val prefix = epubPrefixSha256(server, replace.toSet())
        val json = """{"book_id":7,"from_chapters":$from,"to_chapters":$to,""" +
            """"new_chapters":${to - from},"prefix_sha256":"$prefix",""" +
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
    ): File {
        val hrefs = changed.keys.sorted().map {
            "OEBPS/text/ch%04d.xhtml".format(it)
        }
        val entryHashes = changed.entries.sortedBy { it.key }
            .joinToString(",") { (idx, text) ->
                val href = "OEBPS/text/ch%04d.xhtml".format(idx)
                val hash = if (badHash) "0".repeat(64)
                else sha256Hex(text.toByteArray())
                "\"$href\":\"$hash\""
            }
        val hrefByIdx = (changed.keys + manifest.keys.map {
            it.toInt()
        }).toSortedSet().joinToString(",") {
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
        for ((idx, text) in changed) {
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
