package id.zayi.reader.reader

import android.content.Context
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentFactory
import id.zayi.reader.data.BookSearchHit
import id.zayi.reader.data.ReaderSettings
import id.zayi.reader.data.searchSnippets
import id.zayi.reader.ui.ReaderTheme
import id.zayi.reader.ui.readerColors
import kotlinx.coroutines.flow.StateFlow
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.preferences.FontFamily
import org.readium.r2.navigator.input.DragEvent
import org.readium.r2.navigator.input.InputListener
import org.readium.r2.navigator.input.KeyEvent
import org.readium.r2.navigator.input.TapEvent
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.AbsoluteUrl
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.shared.util.mediatype.MediaType
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * ALL Readium calls live in this file. The rest of the app never imports
 * Readium, so a toolkit API change is fixed in one place.
 *
 * Signatures verified against the Readium 3.1.2 AARs on first compile
 * (2026-12-06): PublicationOpener.open returns Try (getOrNull, not
 * getOrElse); Link.href is an Href (link.url() gives the Url a Locator
 * wants) and Link.mediaType is nullable; EpubNavigatorFragment.Listener
 * has no onTap — taps arrive via addInputListener(InputListener), and the
 * listener must implement onExternalLinkActivated.
 */

data class ChapterEntry(val title: String, val href: String, val index: Int)

data class ReaderPosition(
    val chapterIndex: Long,
    val positionInChapter: Double,
    val percent: Double,
    val locatorJson: String?,
    val chapterTitle: String?,
)

class OpenedBook(
    val publication: Publication,
    val title: String,
    val chapters: List<ChapterEntry>,
    internal val readingOrder: List<Link>,
) {
    fun close() { runCatching { publication.close() } }
}

object ReadiumGateway {

    /** One patched-copy rebuild at a time. Pre-warm and a
     *  tap to open used to rebuild the same copy together
     *  into the same .part file. */
    private val readableLock = Any()

    /**
     * True when a chapter head uses epub: without declaring
     * xmlns:epub, or declares nothing at all. The library
     * generator is consistent per book, so the first chapter
     * heads decide. The old scan read every chapter of a
     * clean book on every open.
     */
    internal fun chapterHeadNeedsPatch(head: String): Boolean =
        !head.contains("xmlns:epub")

    /** CSS family name for the user-imported font. */
    const val CUSTOM_FONT_FAMILY = "ZayiCustomFont"

    /**
     * Library EPUBs use epub:type without declaring xmlns:epub. Moon+
     * tolerates that; the Readium WebView XML parser does not and shows
     * an error page instead of the chapter. Patch a cached copy once:
     * declare the namespace on the html element of each XHTML entry.
     * The downloaded original is never modified.
     *
     * When the user imported a custom font, the same cached copy also
     * carries the font file and an @font-face rule in each chapter.
     * Readium only serves app assets for declared fonts, and an imported
     * font is not an asset, so embedding it in the book copy is the
     * reliable route. The copy name carries the font hash, so a new
     * font makes a new copy and the old one is removed.
     */
    /**
     * Wrap CSS for every chapter: long URLs and words
     * wrap inside the page, media never exceed the page
     * width. Without it one Patreon URL made the column
     * wider than the screen (Zen screenshot 2026-12-25).
     */
    internal fun injectReaderCss(html: String): String {
        if (html.contains("zayi-wrap-css")) return html
        val style = "<style id=\"zayi-wrap-css\">" +
            "html,body{max-width:100%!important;overflow-x:hidden!important}" +
            "p,div,span,li,td,th,a{overflow-wrap:anywhere!important;" +
            "word-break:break-word!important}" +
            "a{word-break:break-all!important}" +
            "img,video,table,pre{max-width:100%!important;height:auto!important}" +
            "pre{white-space:pre-wrap!important}</style>"
        return if (html.contains("</head>")) {
            html.replaceFirst("</head>", "$style</head>")
        } else html
    }

    internal fun ensureReadable(
        file: File, fontFile: File? = null,
        onPreparing: () -> Unit = {},
    ): File = synchronized(readableLock) {
        ensureReadableLocked(file, fontFile, onPreparing)
    }

    private fun ensureReadableLocked(
        file: File, fontFile: File? = null,
        onPreparing: () -> Unit = {},
    ): File {
        val fontTag = fontFile?.let {
            "-" + Integer.toHexString(
                (it.length() * 31 + it.lastModified()).hashCode())
        } ?: ""
        val patched = File(
            file.parentFile,
            file.nameWithoutExtension + ".fixed2$fontTag.epub",
        )
        if (patched.exists() && patched.length() > 0 &&
            patched.lastModified() >= file.lastModified() &&
            (fontFile == null || patched.lastModified() >= fontFile.lastModified())
        ) return patched
        // Always patch: the wrap CSS below must reach
        // every book. A long unbreakable URL widened the
        // page column past the screen and the right tap
        // could not leave the chapter (Zen, 2026-12-25).
        val needsPatch = true || fontFile != null || runCatching {
            ZipFile(file).use { zip ->
                zip.entries().asSequence()
                    .filter { it.name.endsWith(".xhtml") || it.name.endsWith(".html") }
                    .take(3)
                    .any { entry ->
                        val head = zip.getInputStream(entry).use { input ->
                            val buf = ByteArray(4096)
                            val read = input.read(buf)
                            if (read <= 0) "" else
                                String(buf, 0, read, Charsets.UTF_8)
                        }
                        chapterHeadNeedsPatch(head)
                    }
            }
        }.getOrDefault(false)
        if (!needsPatch) return file
        onPreparing()
        val fontEntryName = fontFile?.let { "zayi-custom-font." + it.extension }
        val tmp = File(file.parentFile, patched.name + ".part")
        ZipFile(file).use { zip ->
            ZipOutputStream(tmp.outputStream().buffered()).use { out ->
                // Fast level: rebuilding the readable copy
                // after a merge rewrites the whole book on
                // the open path. Time wins over size here.
                out.setLevel(1)
                val entries = zip.entries().toList()
                    .sortedBy { if (it.name == "mimetype") 0 else 1 }
                for (entry in entries) {
                    if (entry.name == fontEntryName) continue
                    val bytes = zip.getInputStream(entry).readBytes()
                    var fixed = bytes
                    if (entry.name.endsWith(".xhtml") ||
                        entry.name.endsWith(".html")) {
                        var text = bytes.toString(Charsets.UTF_8)
                        if (text.contains("epub:") &&
                            !text.contains("xmlns:epub")) {
                            text = text.replaceFirst(
                                Regex("<html(?=[\\s>])"),
                                "<html xmlns:epub=\"http://www.idpf.org/2007/ops\"",
                            )
                        }
                        text = injectReaderCss(text)
                        if (fontEntryName != null &&
                            !text.contains(CUSTOM_FONT_FAMILY)) {
                            val depth = entry.name.count { it == '/' }
                            val rel = "../".repeat(depth) + fontEntryName
                            val style = "<style>@font-face{font-family:'" +
                                CUSTOM_FONT_FAMILY + "';src:url('" + rel +
                                "');}</style>"
                            text = if (text.contains("</head>")) {
                                text.replaceFirst("</head>", "$style</head>")
                            } else text
                        }
                        fixed = text.toByteArray(Charsets.UTF_8)
                    } else if (fontEntryName != null &&
                        entry.name.endsWith(".opf")) {
                        // Register the font in the manifest so Readium
                        // serves it as a publication resource.
                        var text = bytes.toString(Charsets.UTF_8)
                        if (!text.contains("zayi-custom-font")) {
                            val depth = entry.name.count { it == '/' }
                            val href = "../".repeat(depth) + fontEntryName
                            val mediaType = when (fontFile.extension) {
                                "otf" -> "font/otf"
                                "woff" -> "font/woff"
                                "woff2" -> "font/woff2"
                                else -> "font/ttf"
                            }
                            val item = "<item id=\"zayi-custom-font\" href=\"" +
                                href + "\" media-type=\"" + mediaType + "\"/>"
                            text = text.replaceFirst("</manifest>", "$item</manifest>")
                            fixed = text.toByteArray(Charsets.UTF_8)
                        }
                    }
                    val outEntry = ZipEntry(entry.name)
                    if (entry.name == "mimetype") {
                        outEntry.method = ZipEntry.STORED
                        outEntry.size = fixed.size.toLong()
                        outEntry.crc = CRC32().apply { update(fixed) }.value
                    }
                    out.putNextEntry(outEntry)
                    out.write(fixed)
                    out.closeEntry()
                }
                if (fontFile != null && fontEntryName != null) {
                    out.putNextEntry(ZipEntry(fontEntryName))
                    out.write(fontFile.readBytes())
                    out.closeEntry()
                }
            }
        }
        if (patched.exists()) patched.delete()
        check(tmp.renameTo(patched)) { "Could not prepare this book file." }
        patched.setLastModified(
            maxOf(file.lastModified(), fontFile?.lastModified() ?: 0L))
        // One cached copy per book: drop copies for older fonts.
        file.parentFile?.listFiles()?.forEach { other ->
            if (other != patched &&
                other.name.startsWith(file.nameWithoutExtension + ".fixed") &&
                other.name.endsWith(".epub")) other.delete()
        }
        return patched
    }

    suspend fun open(
        context: Context, file: File, fontFile: File? = null,
        onPreparing: () -> Unit = {},
    ): OpenedBook {
        val readable = ensureReadable(file, fontFile, onPreparing)
        val httpClient = DefaultHttpClient()
        val assetRetriever = AssetRetriever(context.contentResolver, httpClient)
        val url = AbsoluteUrl(readable.toURI().toString())
            ?: error("Bad book file path.")
        val asset = assetRetriever.retrieve(url).getOrNull()
            ?: error("Could not open this book file.")
        val parser = DefaultPublicationParser(
            context = context,
            httpClient = httpClient,
            assetRetriever = assetRetriever,
            pdfFactory = null,
        )
        val opener = PublicationOpener(parser)
        // PublicationOpener.open returns Try<Publication, OpenError> in 3.1.2.
        val publication = opener.open(asset, allowUserInteraction = false).getOrNull()
            ?: error("Could not read this EPUB. The file may be damaged.")
        val toc = publication.tableOfContents
        val chapters = if (toc.isNotEmpty()) {
            flattenToc(toc)
        } else {
            publication.readingOrder.mapIndexed { i, link ->
                ChapterEntry(link.title ?: "Chapter ${i + 1}", link.href.toString(), i)
            }
        }
        return OpenedBook(
            publication = publication,
            title = publication.metadata.title ?: file.nameWithoutExtension,
            chapters = chapters,
            readingOrder = publication.readingOrder,
        )
    }

    private fun flattenToc(links: List<Link>): List<ChapterEntry> {
        val out = mutableListOf<ChapterEntry>()
        fun walk(list: List<Link>) {
            for (link in list) {
                out += ChapterEntry(
                    link.title ?: "Chapter ${out.size + 1}",
                    link.href.toString(), out.size,
                )
                walk(link.children)
            }
        }
        walk(links)
        return out
    }

    /**
     * Build the navigator fragment for [book]. [onTap] receives the tap point
     * in view pixels plus the view size; return true when the tap is handled
     * (page turn or chrome toggle) so Readium does not also act on it.
     */
    @OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)
    fun createNavigator(
        book: OpenedBook,
        settings: ReaderSettings,
        initialLocatorJson: String?,
        initialChapter: Long,
        initialPosition: Double,
        onTap: (x: Float, y: Float, width: Int, height: Int) -> Boolean,
    ): EpubNavigatorFragment {
        val factory = EpubNavigatorFactory(book.publication)
        val initialLocator = locatorFromJson(initialLocatorJson)
            ?: locatorForChapter(book, initialChapter, initialPosition)
        val fragmentFactory: FragmentFactory = factory.createFragmentFactory(
            initialLocator = initialLocator,
            initialPreferences = preferences(settings),
            listener = object : EpubNavigatorFragment.Listener {
                // External links do nothing in V1. The reader stays in the book.
                override fun onExternalLinkActivated(url: AbsoluteUrl) = Unit
            },
        )
        val fragment = fragmentFactory.instantiate(
            EpubNavigatorFragment::class.java.classLoader!!,
            EpubNavigatorFragment::class.java.name,
        ) as EpubNavigatorFragment
        fragment.addInputListener(object : InputListener {
            override fun onTap(event: TapEvent): Boolean =
                onTap(event.point.x, event.point.y,
                    fragment.view?.width ?: 0,
                    fragment.view?.height ?: 0)
            override fun onDrag(event: DragEvent): Boolean = false
            override fun onKey(event: KeyEvent): Boolean = false
        })
        return fragment
    }

    fun preferences(settings: ReaderSettings): org.readium.r2.navigator.epub.EpubPreferences {
        val colors = readerColors(settings.theme, settings.background)
        return org.readium.r2.navigator.epub.EpubPreferences(
            theme = when (settings.theme) {
                ReaderTheme.DARK -> Theme.DARK
                ReaderTheme.LIGHT -> Theme.LIGHT
                ReaderTheme.SEPIA -> Theme.SEPIA
                ReaderTheme.EINK -> Theme.LIGHT
            },
            // House colours on top of the base theme. E-ink stays pure B/W.
            backgroundColor = org.readium.r2.navigator.preferences.Color(
                android.graphics.Color.argb(
                    255,
                    (colors.bg.red * 255).toInt(),
                    (colors.bg.green * 255).toInt(),
                    (colors.bg.blue * 255).toInt(),
                )
            ),
            textColor = org.readium.r2.navigator.preferences.Color(
                android.graphics.Color.argb(
                    255,
                    (colors.text.red * 255).toInt(),
                    (colors.text.green * 255).toInt(),
                    (colors.text.blue * 255).toInt(),
                )
            ),
            fontFamily = when (settings.fontChoice) {
                id.zayi.reader.data.FontChoice.SERIF -> FontFamily.SERIF
                id.zayi.reader.data.FontChoice.SANS -> FontFamily.SANS_SERIF
                id.zayi.reader.data.FontChoice.CUSTOM ->
                    if (settings.customFontFile.isNotBlank()) {
                        FontFamily(CUSTOM_FONT_FAMILY)
                    } else FontFamily.SERIF
            },
            fontSize = settings.fontScale,
            lineHeight = settings.lineHeight,
            pageMargins = settings.pageMargins,
            scroll = settings.scroll,
            columnCount = when (settings.columns) {
                id.zayi.reader.data.PageColumns.AUTO ->
                    org.readium.r2.navigator.preferences.ColumnCount.AUTO
                id.zayi.reader.data.PageColumns.ONE ->
                    org.readium.r2.navigator.preferences.ColumnCount.ONE
                id.zayi.reader.data.PageColumns.TWO ->
                    org.readium.r2.navigator.preferences.ColumnCount.TWO
            },
            publisherStyles = false,
            paragraphSpacing = settings.paragraphSpacing,
            paragraphIndent = settings.paragraphIndent,
            textAlign = when (settings.alignment) {
                id.zayi.reader.data.ReaderAlignment.LEFT ->
                    org.readium.r2.navigator.preferences.TextAlign.LEFT
                id.zayi.reader.data.ReaderAlignment.JUSTIFY ->
                    org.readium.r2.navigator.preferences.TextAlign.JUSTIFY
                id.zayi.reader.data.ReaderAlignment.CENTER ->
                    org.readium.r2.navigator.preferences.TextAlign.CENTER
                id.zayi.reader.data.ReaderAlignment.RIGHT ->
                    org.readium.r2.navigator.preferences.TextAlign.RIGHT
            },
            // Justified text needs hyphenation, or word gaps grow ugly.
            hyphens = settings.alignment ==
                id.zayi.reader.data.ReaderAlignment.JUSTIFY,
        )
    }

    /**
     * Word count per chapter, aligned with [OpenedBook.chapters].
     * Reads each chapter resource once, strips tags, counts words.
     * Feeds the remaining-time estimate. Runs on the caller's dispatcher;
     * call it from IO. A chapter that fails to read counts as the
     * average of the chapters read so far, never as zero time.
     */
    suspend fun chapterWordCounts(book: OpenedBook): List<Long> {
        val byHref = mutableMapOf<String, Long>()
        for (link in book.readingOrder) {
            val href = link.href.toString().substringBefore('#')
            if (byHref.containsKey(href)) continue
            val words = runCatching {
                val bytes = book.publication.get(link)?.read()?.getOrNull()
                if (bytes == null) 0L else countWords(bytes.toString(Charsets.UTF_8))
            }.getOrDefault(0L)
            byHref[href] = words
        }
        val known = byHref.values.filter { it > 0 }
        val average = if (known.isEmpty()) 1500L else known.average().toLong()
        return book.chapters.map { chapter ->
            byHref[chapter.href.substringBefore('#')]
                ?.takeIf { it > 0 } ?: average
        }
    }

    /**
     * Plain paragraphs of one chapter, for quote capture and word
     * look-up. Readium selection is not used: the chapter text is
     * already readable, and a paragraph list works on e-ink too.
     */
    suspend fun chapterParagraphs(book: OpenedBook, chapterIndex: Long): List<String> {
        val entry = book.chapters.getOrNull(chapterIndex.toInt()) ?: return emptyList()
        val href = entry.href.substringBefore('#')
        val link = book.readingOrder.firstOrNull {
            it.href.toString().substringBefore('#') == href
        } ?: return emptyList()
        val html = runCatching {
            book.publication.get(link)?.read()?.getOrNull()
                ?.toString(Charsets.UTF_8)
        }.getOrNull() ?: return emptyList()
        return extractParagraphs(html)
    }

    /**
     * Search the whole open book on this device. Works
     * offline on a downloaded book; no server needed.
     * Reads each chapter once, stops at [maxHits] hits,
     * reports chapters checked through [onProgress] so
     * the sheet can show plain progress. Call from IO.
     */
    suspend fun searchBook(
        book: OpenedBook,
        query: String,
        maxHits: Int = 100,
        onProgress: (checked: Int, total: Int) -> Unit = { _, _ -> },
    ): List<BookSearchHit> {
        val hits = mutableListOf<BookSearchHit>()
        val seenHref = mutableSetOf<String>()
        for ((index, entry) in book.chapters.withIndex()) {
            if (hits.size >= maxHits) break
            if (index % 25 == 0) onProgress(index, book.chapters.size)
            val href = entry.href.substringBefore('#')
            if (!seenHref.add(href)) continue
            val link = book.readingOrder.firstOrNull {
                it.href.toString().substringBefore('#') == href
            } ?: continue
            val html = runCatching {
                book.publication.get(link)?.read()?.getOrNull()
                    ?.toString(Charsets.UTF_8)
            }.getOrNull() ?: continue
            val text = extractParagraphs(html).joinToString("\n")
            for ((snippet, position) in searchSnippets(
                text, query, maxHits = 3)) {
                hits += BookSearchHit(
                    chapterIndex = index.toLong(),
                    chapterTitle = entry.title,
                    snippet = snippet,
                    positionInChapter = position,
                )
                if (hits.size >= maxHits) break
            }
        }
        onProgress(book.chapters.size, book.chapters.size)
        return hits
    }

    /** Jump to a place inside a chapter, for search hits. */
    fun goToChapterPosition(
        fragment: Fragment,
        book: OpenedBook,
        chapterIndex: Long,
        positionInChapter: Double,
    ): Boolean {
        val nav = fragment as? EpubNavigatorFragment ?: return false
        val locator = locatorForChapter(
            book, chapterIndex, positionInChapter) ?: return false
        return nav.go(locator, animated = false)
    }

    internal fun extractParagraphs(html: String): List<String> {
        val body = html
            .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
        val parts = body.split(Regex("(?i)</p>|</div>|<br\\s*/?>"))
        return parts.map { part ->
            // Tags first, then entities: &lt;b&gt; is text the
            // reader should see, not markup. Numeric hex
            // (&#x27;) decodes too — it showed raw in the recap.
            id.zayi.reader.ui.common.decodeHtmlEntities(
                part.replace(Regex("<[^>]+>"), " "))
                .replace(Regex("\\s+"), " ").trim()
        }.filter { it.length >= 2 }
    }

    internal fun countWords(html: String): Long {
        val text = html
            .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("&[a-zA-Z#0-9]+;"), " ")
        return text.split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
    }

    fun submitPreferences(fragment: Fragment, settings: ReaderSettings) {
        // Guard: submitting before the fragment attaches crashes inside
        // Readium (ViewModel access from a detached fragment). Initial
        // preferences already cover the unattached window.
        if (!fragment.isAdded) return
        runCatching {
            (fragment as? EpubNavigatorFragment)?.submitPreferences(preferences(settings))
        }
    }

    @OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)
    fun locatorFlow(fragment: Fragment): StateFlow<Locator>? =
        (fragment as? EpubNavigatorFragment)?.currentLocator

    fun goForward(fragment: Fragment, animated: Boolean) {
        (fragment as? EpubNavigatorFragment)?.goForward(animated)
    }

    fun goBackward(fragment: Fragment, animated: Boolean) {
        (fragment as? EpubNavigatorFragment)?.goBackward(animated)
    }

    fun goToChapter(fragment: Fragment, book: OpenedBook, chapterIndex: Long): Boolean {
        val nav = fragment as? EpubNavigatorFragment ?: return false
        val locator = locatorForChapter(book, chapterIndex, 0.0) ?: return false
        return nav.go(locator, animated = false)
    }

    /**
     * Chapter indexes in this app are TOC indexes (0 = first chapter).
     * Spine (reading order) indexes differ when the EPUB carries cover,
     * title, or contents pages before Chapter 1. That offset made Detail
     * say Chapter 377 while the reader said Chapter 374 (milestone 4).
     * All progress reads and writes use the TOC index from here on.
     */
    private fun locatorForChapter(
        book: OpenedBook, chapterIndex: Long, position: Double,
    ): Locator? {
        val entry = book.chapters.getOrNull(chapterIndex.toInt())
        if (entry != null) {
            val href = entry.href.substringBefore('#')
            val link = book.readingOrder.firstOrNull {
                it.href.toString().substringBefore('#') == href
            }
            if (link != null) {
                return Locator(
                    href = link.url(),
                    mediaType = link.mediaType ?: MediaType.XHTML,
                    title = entry.title,
                    locations = Locator.Locations(
                        progression = position.coerceIn(0.0, 1.0)),
                )
            }
        }
        return locatorFor(book, chapterIndex, position)
    }

    /**
     * Map a Readium locator to the canonical progress shape: TOC chapter
     * index, position in chapter, and percent of chapters. Percent from
     * chapters, not spine items, so front matter cannot shift it. This
     * one source feeds the reader footer, Detail, Home, and the server.
     */
    fun positionOf(book: OpenedBook, locator: Locator): ReaderPosition {
        val href = locator.href.toString().substringBefore('#')
        val tocIndex = book.chapters.indexOfFirst {
            it.href.substringBefore('#') == href
        }
        val spineIndex = book.readingOrder.indexOfFirst {
            it.href.toString().substringBefore('#') == href
        }.let { if (it < 0) 0 else it }
        val inChapter = (locator.locations.progression ?: 0.0).coerceIn(0.0, 1.0)
        return if (tocIndex >= 0 && book.chapters.isNotEmpty()) {
            ReaderPosition(
                chapterIndex = tocIndex.toLong(),
                positionInChapter = inChapter,
                percent = ((tocIndex + inChapter) / book.chapters.size)
                    .coerceIn(0.0, 1.0),
                locatorJson = locator.toJSON().toString(),
                chapterTitle = book.chapters[tocIndex].title,
            )
        } else {
            val total = locator.locations.totalProgression
                ?: if (book.readingOrder.isEmpty()) 0.0
                else (spineIndex + inChapter) / book.readingOrder.size
            ReaderPosition(
                chapterIndex = spineIndex.toLong(),
                positionInChapter = inChapter,
                percent = total.coerceIn(0.0, 1.0),
                locatorJson = locator.toJSON().toString(),
                chapterTitle = locator.title,
            )
        }
    }

    private fun locatorFor(book: OpenedBook, chapterIndex: Long, position: Double): Locator? {
        val link = book.readingOrder.getOrNull(chapterIndex.toInt()) ?: return null
        return Locator(
            href = link.url(),
            mediaType = link.mediaType ?: MediaType.XHTML,
            title = link.title,
            locations = Locator.Locations(progression = position.coerceIn(0.0, 1.0)),
        )
    }

    private fun locatorFromJson(json: String?): Locator? {
        if (json.isNullOrBlank()) return null
        return try {
            Locator.fromJSON(org.json.JSONObject(json))
        } catch (e: Exception) {
            null
        }
    }
}
