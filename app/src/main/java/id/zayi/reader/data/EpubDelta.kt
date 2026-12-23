package id.zayi.reader.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
    /** "chapters" for new chapters, "proofread" for edited text. */
    val kind: String = "chapters",
    /** Hash of every proofread chapter on the server. */
    val proofreadVersion: String = "",
    /** Chapter index to hash of its corrected text. */
    val proofreadManifest: Map<Long, String> = emptyMap(),
    val changedChapters: List<Long> = emptyList(),
    val removedChapters: List<Long> = emptyList(),
    val hrefByChapter: Map<Long, String> = emptyMap(),
    /** Entry name to hash of the payload bytes sent. */
    val entrySha256: Map<String, String> = emptyMap(),
)

/** Plain words for the notice. One chapter is never "1 chapters". */
fun newChaptersLabel(count: Long): String =
    if (count == 1L) "1 new chapter" else "$count new chapters"

/**
 * Manifest to store after a chapters delta merges: the held
 * manifest, unchanged. A chapters delta names the server
 * proofread manifest, but it carries no proofread text for
 * chapters already on the device. Storing that manifest as
 * held poisoned the check: the server then sent nothing and
 * old text stayed forever (Necromancer, 2026-12-12). Only a
 * proofread merge may store a new manifest.
 */
fun heldManifestAfterChapterMerge(heldManifest: String): String =
    heldManifest

/** A staged proofread file from before the manifest heal. */
fun isStagedProofreadFile(name: String): Boolean =
    name.endsWith(".pending.proofread.zip")

/** Plain words for proofread text arriving in a downloaded book. */
fun improvedChaptersLabel(count: Long): String =
    if (count == 1L) "1 improved chapter" else "$count improved chapters"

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
        val root = Json.parseToJsonElement(text).jsonObject
        fun longField(name: String): Long? =
            root[name]?.jsonPrimitive?.content?.toLongOrNull()
        fun stringField(name: String): String =
            root[name]?.jsonPrimitive?.content.orEmpty()
        fun stringList(name: String): List<String> =
            root[name]?.jsonArray?.map { it.jsonPrimitive.content }
                ?: emptyList()
        fun longList(name: String): List<Long> =
            root[name]?.jsonArray?.mapNotNull {
                it.jsonPrimitive.content.toLongOrNull()
            } ?: emptyList()
        fun longStringMap(name: String): Map<Long, String> =
            (root[name] as? JsonObject)?.entries?.mapNotNull { (k, v) ->
                k.toLongOrNull()?.let { it to v.jsonPrimitive.content }
            }?.toMap() ?: emptyMap()
        fun stringMap(name: String): Map<String, String> =
            (root[name] as? JsonObject)?.entries?.associate { (k, v) ->
                k to v.jsonPrimitive.content
            } ?: emptyMap()
        val kind = stringField("kind").ifEmpty { "chapters" }
        val prefix = stringField("prefix_sha256")
        // A chapters delta must carry its safety hash. A
        // proofread delta carries per-entry hashes instead.
        if (kind != "proofread" && prefix.isEmpty()) return null
        DeltaMeta(
            bookId = longField("book_id") ?: return null,
            fromChapters = longField("from_chapters") ?: 0,
            toChapters = longField("to_chapters") ?: 0,
            newChapters = longField("new_chapters") ?: 0,
            prefixSha256 = prefix,
            replace = stringList("replace"),
            kind = kind,
            proofreadVersion = stringField("proofread_version"),
            proofreadManifest = longStringMap("proofread_manifest"),
            changedChapters = longList("changed"),
            removedChapters = longList("removed"),
            hrefByChapter = longStringMap("href_by_idx"),
            entrySha256 = stringMap("entry_sha256"),
        )
    }
} catch (e: Exception) {
    null
}

fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }

/** Manifest JSON the app sends back as what it already holds. */
fun proofreadManifestJson(manifest: Map<Long, String>): String =
    manifest.entries.sortedBy { it.key }.joinToString(
        ",", prefix = "{", postfix = "}") {
        "\"${it.key}\":\"${it.value}\""
    }

fun parseProofreadManifest(text: String): Map<Long, String> = try {
    if (text.isBlank()) emptyMap() else
        Json.parseToJsonElement(text).jsonObject.entries
            .mapNotNull { (k, v) ->
                k.toLongOrNull()?.let { it to v.jsonPrimitive.content }
            }.toMap()
} catch (e: Exception) {
    emptyMap()
}

data class ProofreadMerge(
    /** Chapters whose text actually changed on this device. */
    val applied: Int,
    /** Manifest to store: only chapters held in the local file. */
    val manifest: Map<Long, String>,
)

/**
 * Merge proofread chapters into [local], writing [out].
 * Only chapter entries named by the delta change; every
 * other entry is copied byte for byte, so progress and
 * bookmarks (database rows keyed by chapter) stay exact.
 * Payload hashes must match delta.json. A chapter the
 * local copy does not hold yet is skipped and left out
 * of the stored manifest, so it arrives with its chapter.
 * Null on any mismatch: the caller keeps the old copy.
 */
fun mergeProofreadDelta(
    local: File, deltaZip: File, out: File,
): ProofreadMerge? {
    val meta = readDeltaMeta(deltaZip) ?: return null
    if (meta.kind != "proofread") return null
    val payload = mutableMapOf<String, ByteArray>()
    ZipFile(deltaZip).use { zip ->
        for (name in meta.replace) {
            val entry = zip.getEntry(name) ?: return null
            val bytes = zip.getInputStream(entry).readBytes()
            val want = meta.entrySha256[name]
            if (want != null && sha256Hex(bytes) != want) return null
            payload[name] = bytes
        }
    }
    val localNames = mutableSetOf<String>()
    ZipFile(local).use { zip ->
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            localNames += entries.nextElement().name
        }
    }
    // Chapters applied here: changed or restored, held locally.
    val heldChanged = (meta.changedChapters + meta.removedChapters)
        .filter { idx ->
            meta.hrefByChapter[idx]?.let { it in localNames } == true
        }
    // A held chapter named as changed must carry its new
    // text in this zip. Missing payload fails the whole
    // merge: keeping the old text and recording the new
    // hash is the poison this fix removes.
    if (heldChanged.any { idx ->
            meta.hrefByChapter[idx] !in payload
        }) return null
    val appliedIdx = heldChanged
    val appliedHrefs = appliedIdx
        .mapNotNull { meta.hrefByChapter[it] }.toSet()
    // Stored manifest: only chapters truly held. A chapter
    // replaced here counts. A chapter the server did not
    // send counts only when its file is held here, so its
    // held text already matches the hash sent as known.
    // No href, or no local file: not recorded, so the next
    // check fetches it again.
    val changedSet = (meta.changedChapters +
        meta.removedChapters).toSet()
    val manifest = meta.proofreadManifest.filter { (idx, _) ->
        val href = meta.hrefByChapter[idx]
        href != null && href in localNames &&
            (idx in appliedIdx || idx !in changedSet)
    }
    val written = mutableSetOf<String>()
    ZipFile(local).use { zip ->
        ZipOutputStream(out.outputStream().buffered()).use { zos ->
            // Fast level: a merge rewrites the whole book.
            // Default compression made big books crawl on
            // the open path. Size grows a little; time wins.
            zos.setLevel(1)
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
                val bytes = if (entry.name in appliedHrefs) {
                    // Checked above: payload is present.
                    payload.getValue(entry.name)
                } else {
                    zip.getInputStream(entry).readBytes()
                }
                zos.putNextEntry(ZipEntry(entry.name))
                zos.write(bytes)
                zos.closeEntry()
                written += entry.name
            }
        }
    }
    if (!isValidEpubFile(out)) return null
    return ProofreadMerge(appliedIdx.size, manifest)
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
            // Fast level: a merge rewrites the whole book.
            // Default compression made big books crawl on
            // the open path. Size grows a little; time wins.
            zos.setLevel(1)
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
