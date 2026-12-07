package id.zayi.reader.data

import java.io.File
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Incremental update for a downloaded ongoing book.
 *
 * The server sends a small delta zip: delta.json plus only the
 * entries that changed (new chapter files, contents, navigation,
 * cover). The app merges those entries into the local EPUB.
 * Progress and bookmarks live in the database, keyed by book and
 * chapter, so a file merge never touches them.
 *
 * Safety: delta.json carries a hash of every unchanged entry on
 * the server. The merge runs only when the local file matches
 * that hash exactly. Any difference (edited old chapters, a
 * renumbered book, a different edition) falls back to a full
 * download instead of producing a mixed book.
 */
data class DeltaMeta(
    val bookId: Long,
    val fromChapters: Long,
    val toChapters: Long,
    val newChapters: Long,
    val prefixSha256: String,
    val replace: List<String>,
)

/** Plain words for the notice. One chapter is never "1 chapters". */
fun newChaptersLabel(count: Long): String =
    if (count == 1L) "1 new chapter" else "$count new chapters"

private val STABLE_ENTRIES = setOf("mimetype", "META-INF/container.xml")

/**
 * Hash of the entries that must already match on the phone:
 * every entry except the stable pair and the replaced names,
 * as sorted "name:crc" lines. The server computes the same hash
 * over its own file, so equality means the unchanged part of
 * both books is byte-identical.
 */
fun epubPrefixSha256(file: File, excludeNames: Set<String>): String {
    val lines = mutableListOf<String>()
    ZipFile(file).use { zip ->
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            if (entry.isDirectory) continue
            if (entry.name in STABLE_ENTRIES) continue
            if (entry.name in excludeNames) continue
            lines += "%s:%08x".format(entry.name, entry.crc)
        }
    }
    lines.sort()
    val digest = MessageDigest.getInstance("SHA-256")
    for (line in lines) digest.update((line + "\n").toByteArray(Charsets.UTF_8))
    return digest.digest().joinToString("") { "%02x".format(it) }
}

/**
 * Chapter files held in a downloaded EPUB. Our books name them
 * text/chNNNN.xhtml. A count that is wrong for a foreign EPUB is
 * safe: the prefix hash then fails and the book re-downloads in
 * full instead of merging wrongly.
 */
fun countEpubChapters(file: File): Long = try {
    ZipFile(file).use { zip ->
        var count = 0L
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val name = entries.nextElement().name
            if (name.contains("/text/") && name.endsWith(".xhtml")) count++
        }
        count
    }
} catch (e: Exception) {
    0L
}

/** Read delta.json from a delta zip. Null when it is not a delta. */
fun readDeltaMeta(deltaZip: File): DeltaMeta? = try {
    ZipFile(deltaZip).use { zip ->
        val entry = zip.getEntry("delta.json") ?: return null
        val text = zip.getInputStream(entry).bufferedReader().readText()
        fun longField(name: String): Long? =
            Regex("\"$name\"\\s*:\\s*(-?\\d+)").find(text)
                ?.groupValues?.get(1)?.toLongOrNull()
        val prefix = Regex("\"prefix_sha256\"\\s*:\\s*\"([0-9a-f]+)\"")
            .find(text)?.groupValues?.get(1) ?: return null
        val replaceBlock = Regex("\"replace\"\\s*:\\s*\\[(.*?)]", RegexOption.DOT_MATCHES_ALL)
            .find(text)?.groupValues?.get(1) ?: return null
        val replace = Regex("\"([^\"]+)\"").findAll(replaceBlock)
            .map { it.groupValues[1] }.toList()
        DeltaMeta(
            bookId = longField("book_id") ?: return null,
            fromChapters = longField("from_chapters") ?: return null,
            toChapters = longField("to_chapters") ?: return null,
            newChapters = longField("new_chapters") ?: return null,
            prefixSha256 = prefix,
            replace = replace,
        )
    }
} catch (e: Exception) {
    null
}

/**
 * Merge a delta zip into [local], writing the result to [out].
 * Returns false, writing nothing usable, when the local book
 * does not match the delta's unchanged-part hash. The caller
 * then falls back to a full download.
 */
fun mergeEpubDelta(local: File, deltaZip: File, out: File): Boolean {
    val meta = readDeltaMeta(deltaZip) ?: return false
    val replace = meta.replace.toSet()
    if (epubPrefixSha256(local, replace) != meta.prefixSha256) return false

    val payload = mutableMapOf<String, ByteArray>()
    ZipFile(deltaZip).use { zip ->
        for (name in replace) {
            val entry = zip.getEntry(name) ?: return false
            payload[name] = zip.getInputStream(entry).readBytes()
        }
    }

    val written = mutableSetOf<String>()
    ZipFile(local).use { zip ->
        ZipOutputStream(out.outputStream().buffered()).use { zos ->
            // EPUB rule: mimetype first, stored without compression.
            val mime = zip.getEntry("mimetype")
            val mimeBytes = if (mime != null) {
                zip.getInputStream(mime).readBytes()
            } else {
                "application/epub+zip".toByteArray(Charsets.US_ASCII)
            }
            val mimeEntry = ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimeBytes.size.toLong()
                crc = CRC32().apply { update(mimeBytes) }.value
            }
            zos.putNextEntry(mimeEntry)
            zos.write(mimeBytes)
            zos.closeEntry()
            written += "mimetype"

            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || entry.name in written) continue
                val bytes = payload[entry.name]
                    ?: zip.getInputStream(entry).readBytes()
                zos.putNextEntry(ZipEntry(entry.name))
                zos.write(bytes)
                zos.closeEntry()
                written += entry.name
            }
            for ((name, bytes) in payload) {
                if (name in written) continue
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
                written += name
            }
        }
    }
    return isValidEpubFile(out)
}
