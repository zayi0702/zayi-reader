package id.zayi.reader

import id.zayi.reader.data.countEpubChapters
import id.zayi.reader.data.epubPrefixSha256
import id.zayi.reader.data.mergeEpubDelta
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
}
