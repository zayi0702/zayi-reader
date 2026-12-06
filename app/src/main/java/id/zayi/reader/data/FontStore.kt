package id.zayi.reader.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/**
 * Custom font import. The user picks a font file; it is checked, then
 * copied into app-private storage. Nothing is uploaded anywhere.
 * A bad file fails with a plain message and changes nothing.
 */
object FontStore {
    const val MAX_FONT_BYTES = 16L * 1024 * 1024

    fun fontsDir(context: Context): File =
        File(context.filesDir, "fonts").apply { mkdirs() }

    fun fontFile(context: Context, fileName: String): File? {
        if (fileName.isBlank()) return null
        val file = File(fontsDir(context), fileName)
        return if (file.exists() && file.length() > 0) file else null
    }

    data class Imported(val displayName: String, val fileName: String)

    /**
     * Copy [uri] into app-private storage after checking it is a font.
     * Returns the stored file, or throws with a user-facing message.
     */
    fun importFont(context: Context, uri: Uri): Imported {
        val resolver = context.contentResolver
        var displayName = "Custom font"
        var size = -1L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        if (size > MAX_FONT_BYTES) {
            throw IllegalArgumentException("That font file is too large. Pick one under 16 MB.")
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Could not read that file. Pick the font again.")
        if (bytes.isEmpty()) {
            throw IllegalArgumentException("That file is empty. Pick a font file.")
        }
        if (bytes.size > MAX_FONT_BYTES) {
            throw IllegalArgumentException("That font file is too large. Pick one under 16 MB.")
        }
        val ext = fontExtension(bytes)
            ?: throw IllegalArgumentException(
                "That file is not a font. Pick a TTF, OTF, WOFF, or WOFF2 file.")
        val fileName = "custom-font.$ext"
        val target = File(fontsDir(context), fileName)
        val tmp = File(fontsDir(context), "$fileName.part")
        tmp.writeBytes(bytes)
        if (!isLoadableFont(tmp)) {
            tmp.delete()
            throw IllegalArgumentException(
                "That font file is damaged or not supported. Pick another font.")
        }
        if (target.exists()) target.delete()
        check(tmp.renameTo(target)) { "Could not save the font. Try again." }
        // Drop other stored variants so one custom font exists at a time.
        fontsDir(context).listFiles()?.forEach {
            if (it.name.startsWith("custom-font.") && it.name != fileName) it.delete()
        }
        return Imported(displayName.removeSuffix(".$ext"), fileName)
    }

    /** Font magic bytes. Returns the file extension, or null if not a font. */
    internal fun fontExtension(bytes: ByteArray): String? {
        if (bytes.size < 4) return null
        val magic = bytes.copyOfRange(0, 4)
        return when {
            // TrueType outlines: 0x00010000, or the 'true' / 'typ1' tags.
            magic.contentEquals(byteArrayOf(0, 1, 0, 0)) -> "ttf"
            magic.decodeToString() == "true" -> "ttf"
            magic.decodeToString() == "typ1" -> "ttf"
            magic.decodeToString() == "OTTO" -> "otf"
            magic.decodeToString() == "ttcf" -> "ttc"
            magic.decodeToString() == "wOFF" -> "woff"
            magic.decodeToString() == "wOF2" -> "woff2"
            else -> null
        }
    }

    private fun isLoadableFont(file: File): Boolean {
        // WOFF/WOFF2 are web fonts; Android cannot load them directly, but
        // the reader WebView can. Magic bytes already checked those.
        if (file.name.endsWith(".woff") || file.name.endsWith(".woff2")) return true
        return try {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                android.graphics.fonts.Font.Builder(file).build()
                true
            } else {
                android.graphics.Typeface.createFromFile(file) != null
            }
        } catch (e: Exception) {
            false
        }
    }
}
