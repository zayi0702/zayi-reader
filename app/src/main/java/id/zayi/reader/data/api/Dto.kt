package id.zayi.reader.data.api

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Server API shapes, aligned to library-server 0.10.0 (measured against the
 * server source, 2026-12-06). Parsing stays tolerant: unknown fields are
 * ignored, most fields have defaults, and numbers may arrive as strings.
 *
 * Wire facts that differ from the first design guess:
 * - Home rows nest under `rows` with keys continue/updated/recommended/random.
 * - Cards carry `new_badge`, `follow`, and a `progress` object (or null),
 *   not is_new/following/progress_percent.
 * - Browse returns `items`/`pages`; search returns `hits`.
 * - Detail volumes are `series_volumes`; signals are one object, not strings.
 * - Progress `updated_at` is unix SECONDS; position is `position`.
 * - Updates return `{since, generated_at, count, items}` of cards.
 */

/** Accepts 42, "42", and 42.0. Missing, null, or bad values become 0. */
object FlexibleLong : KSerializer<Long> {
    override val descriptor = PrimitiveSerialDescriptor("FlexibleLong", PrimitiveKind.LONG)
    override fun serialize(encoder: Encoder, value: Long) = encoder.encodeLong(value)
    override fun deserialize(decoder: Decoder): Long {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() as? JsonPrimitive
            ?: return try { decoder.decodeLong() } catch (e: Exception) { 0L }
        return el.longOrNull ?: el.doubleOrNull?.toLong()
            ?: el.contentOrNull?.toLongOrNull() ?: 0L
    }
}

/** Like [FlexibleLong], but missing or null stays null: not known. */
object FlexibleLongOrNull : KSerializer<Long?> {
    override val descriptor = PrimitiveSerialDescriptor(
        "FlexibleLongOrNull", PrimitiveKind.LONG)
    override fun serialize(encoder: Encoder, value: Long?) {
        if (value == null) encoder.encodeNull()
        else encoder.encodeLong(value)
    }
    override fun deserialize(decoder: Decoder): Long? {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement()
            as? JsonPrimitive
            ?: return try { decoder.decodeLong() }
                catch (e: Exception) { null }
        return el.longOrNull ?: el.doubleOrNull?.toLong()
            ?: el.contentOrNull?.toLongOrNull()
    }
}

object FlexibleDouble : KSerializer<Double> {
    override val descriptor = PrimitiveSerialDescriptor("FlexibleDouble", PrimitiveKind.DOUBLE)
    override fun serialize(encoder: Encoder, value: Double) = encoder.encodeDouble(value)
    override fun deserialize(decoder: Decoder): Double {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() as? JsonPrimitive
            ?: return try { decoder.decodeDouble() } catch (e: Exception) { 0.0 }
        return el.doubleOrNull ?: el.contentOrNull?.toDoubleOrNull() ?: 0.0
    }
}

@OptIn(ExperimentalSerializationApi::class)
/** Accepts "text", 1796498006, or null. Numbers become their decimal text. */
object FlexibleString : KSerializer<String?> {
    override val descriptor = PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }
    override fun deserialize(decoder: Decoder): String? {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() as? JsonPrimitive
            ?: return try { decoder.decodeString() } catch (e: Exception) { null }
        return el.contentOrNull
    }
}

/**
 * Rating and read facts on a card. The server calls this object
 * `choice` (measured on browse, home, and detail, 2026-12-06).
 * Any field may be missing. Missing means no badge, never a guess.
 */
@Serializable
data class ChoiceDto(
    @Serializable(with = FlexibleDouble::class) val rating: Double? = null,
    @Serializable(with = FlexibleLong::class) val ratingVotes: Long = 0,
    @Serializable(with = FlexibleLong::class) val reviewCount: Long = 0,
    @Serializable(with = FlexibleLong::class) val readCount: Long? = null,
    /** "clean" | "mixed" | rough MTL, or null: not checked. */
    val translationQuality: String? = null,
)

@Serializable
data class BookCardDto(
    @Serializable(with = FlexibleLong::class) val id: Long = 0,
    val title: String = "",
    val author: String? = null,
    /** "Ongoing" | "Completed" | null on the wire; null coerces to unknown. */
    val status: String = "unknown",
    @Serializable(with = FlexibleLong::class) val chapters: Long = 0,
    @Serializable(with = FlexibleLong::class) val sizeBytes: Long = 0,
    val coverUrl: String? = null,
    val genres: List<String> = emptyList(),
    /** Epoch seconds on the wire. Kept as text; the UI formats it. */
    @Serializable(with = FlexibleString::class) val updatedAt: String? = null,
    @SerialName("new_badge") val isNew: Boolean = false,
    val progress: ProgressDto? = null,
    val finished: Boolean = false,
    @SerialName("follow") val following: Boolean = false,
    val downloadUrl: String? = null,
    @SerialName("group_title") val groupTitle: String? = null,
    @SerialName("volume_count")
    @Serializable(with = FlexibleLong::class) val volumeCount: Long = 0,
    val choice: ChoiceDto? = null,
    /**
     * Proofread facts (server contract 2026-12-08). Null on an
     * old server: no badge, never a guess. Quality may also
     * ride in the choice object; top level wins.
     */
    @Serializable(with = FlexibleLongOrNull::class)
    val proofreadChapters: Long? = null,
    @Serializable(with = FlexibleLongOrNull::class)
    val proofreadTotal: Long? = null,
    @Serializable(with = FlexibleLongOrNull::class)
    val proofreadPercent: Long? = null,
    val translationQuality: String? = null,
    val translationBasis: String? = null,
    /** Ranking row only: 1-based rank and its plain fact line. */
    @Serializable(with = FlexibleLong::class) val rank: Long = 0,
    @SerialName("rank_label") val rankLabel: String? = null,
) {
    /** The server sends no new-chapter count on cards. Badge only. */
    val newChapters: Long get() = 0
    val progressPercent: Double? get() = progress?.normalizedPercent
    val lastChapter: Long? get() = progress?.chapterIndex
    val seriesTitle: String? get() = groupTitle
    val seriesCount: Long get() = volumeCount
    val volumeLabel: String? get() = null
    /** Top-level quality, else the choice object's. */
    val effectiveTranslationQuality: String?
        get() = translationQuality ?: choice?.translationQuality
}

@Serializable
data class HomeRowsDto(
    @SerialName("continue") val continueReading: List<BookCardDto> = emptyList(),
    val recommended: List<BookCardDto> = emptyList(),
    val ranking: List<BookCardDto> = emptyList(),
    @SerialName("updated") val recentlyUpdated: List<BookCardDto> = emptyList(),
    val random: List<BookCardDto> = emptyList(),
)

/**
 * Ranking row facts from the server (library-server 0.16.0).
 * The note is plain and honest: a monthly window that is
 * partial or too short says so, with the tracking start date.
 */
@Serializable
data class RankingMetaDto(
    val kind: String = "views_all",
    val label: String = "Views · All time",
    val note: String = "",
    @Serializable(with = FlexibleLong::class) val since: Long? = null,
    @SerialName("tracking_since")
    @Serializable(with = FlexibleLong::class) val trackingSince: Long? = null,
)

@Serializable
data class RankingDto(
    val kind: String = "views_all",
    val label: String = "Views · All time",
    val note: String = "",
    val items: List<BookCardDto> = emptyList(),
)

@Serializable
data class HomeDto(
    val rows: HomeRowsDto = HomeRowsDto(),
    val ranking: RankingMetaDto = RankingMetaDto(),
    @Serializable(with = FlexibleLong::class) val generatedAt: Long = 0,
) {
    val continueReading: List<BookCardDto> get() = rows.continueReading
    val recommended: List<BookCardDto> get() = rows.recommended
    val rankingBooks: List<BookCardDto> get() = rows.ranking
    val recentlyUpdated: List<BookCardDto> get() = rows.recentlyUpdated
    val random: List<BookCardDto> get() = rows.random
}

@Serializable
data class BrowseDto(
    @SerialName("items") val books: List<BookCardDto> = emptyList(),
    @Serializable(with = FlexibleLong::class) val page: Long = 1,
    @SerialName("pages")
    @Serializable(with = FlexibleLong::class) val totalPages: Long = 1,
    @Serializable(with = FlexibleLong::class) val total: Long = 0,
) {
    /** Not in the browse payload. The client fills this from /api/genres. */
    var genres: List<String> = emptyList()
}

@Serializable
data class GenreDto(
    val name: String = "",
    @Serializable(with = FlexibleLong::class) val count: Long = 0,
)

@Serializable
data class SearchDto(
    @SerialName("hits") val books: List<BookCardDto> = emptyList(),
)

/** Detail signals object. Null when the server has no observations. */
@Serializable
data class SignalsDto(
    @Serializable(with = FlexibleDouble::class) val rating: Double? = null,
    @Serializable(with = FlexibleLong::class) val ratingVotes: Long = 0,
    @Serializable(with = FlexibleLong::class) val reviewCount: Long = 0,
    @Serializable(with = FlexibleLong::class) val readCount: Long? = null,
    val sources: List<String> = emptyList(),
    val stale: Boolean = false,
) {
    /** Short plain lines for the detail screen. Facts only, no invention. */
    fun lines(): List<String> = buildList {
        rating?.takeIf { it > 0 }?.let {
            add(if (ratingVotes > 0) "Rating %.1f from %,d votes".format(it, ratingVotes)
                else "Rating %.1f".format(it))
        }
        readCount?.takeIf { it > 0 }?.let { add("%,d reads".format(it)) }
        if (stale) add("Rating may be out of date")
    }
}

/** The same facts from a `choice` object, as detail signal lines. */
fun ChoiceDto.toSignals(): SignalsDto = SignalsDto(
    rating = rating, ratingVotes = ratingVotes,
    reviewCount = reviewCount, readCount = readCount,
)

@Serializable
data class BookDetailDto(
    @Serializable(with = FlexibleLong::class) val id: Long = 0,
    val title: String = "",
    val author: String? = null,
    val status: String = "unknown",
    @Serializable(with = FlexibleLong::class) val chapters: Long = 0,
    @Serializable(with = FlexibleLong::class) val sizeBytes: Long = 0,
    val coverUrl: String? = null,
    val genres: List<String> = emptyList(),
    @Serializable(with = FlexibleString::class) val updatedAt: String? = null,
    @SerialName("new_badge") val isNew: Boolean = false,
    val synopsis: String? = null,
    val signals: SignalsDto? = null,
    val choice: ChoiceDto? = null,
    val finished: Boolean = false,
    @SerialName("follow") val following: Boolean = false,
    val progress: ProgressDto? = null,
    @SerialName("group_title") val groupTitle: String? = null,
    @SerialName("series_volumes") val volumes: List<BookCardDto> = emptyList(),
    /** Proofread facts, same contract as the card. Null: not known. */
    @Serializable(with = FlexibleLongOrNull::class)
    val proofreadChapters: Long? = null,
    @Serializable(with = FlexibleLongOrNull::class)
    val proofreadTotal: Long? = null,
    @Serializable(with = FlexibleLongOrNull::class)
    val proofreadPercent: Long? = null,
    val translationQuality: String? = null,
    val translationBasis: String? = null,
) {
    /** Top-level quality, else the choice object's. */
    val effectiveTranslationQuality: String?
        get() = translationQuality ?: choice?.translationQuality
    val seriesTitle: String? get() = groupTitle
    /** Signals object when sent, else the choice object. Same facts. */
    val mergedSignals: SignalsDto?
        get() = signals ?: choice?.toSignals()
    val signalLines: List<String> get() = mergedSignals?.lines() ?: emptyList()

    fun toCard() = BookCardDto(
        id = id, title = title, author = author, status = status, chapters = chapters,
        sizeBytes = sizeBytes, coverUrl = coverUrl, genres = genres, updatedAt = updatedAt,
        isNew = isNew, progress = progress,
        finished = finished, following = following, groupTitle = groupTitle,
        volumeCount = volumes.size.toLong(),
        choice = choice ?: signals?.let {
            ChoiceDto(it.rating, it.ratingVotes, it.reviewCount, it.readCount)
        },
        proofreadChapters = proofreadChapters,
        proofreadTotal = proofreadTotal,
        proofreadPercent = proofreadPercent,
        translationQuality = translationQuality,
        translationBasis = translationBasis,
    )
}

@Serializable
data class ProgressDto(
    @Serializable(with = FlexibleLong::class) val bookId: Long = 0,
    val deviceId: String? = null,
    /** Server locator text, for example "epub:27:0.5000". Not Readium JSON. */
    val locator: String? = null,
    @Serializable(with = FlexibleLong::class) val chapterIndex: Long = 0,
    /** 0.0 to 1.0 inside the chapter. Wire name is `position`. */
    @SerialName("position")
    @Serializable(with = FlexibleDouble::class) val positionInChapter: Double = 0.0,
    /** 0.0 to 1.0 in the whole book. */
    @Serializable(with = FlexibleDouble::class) val percent: Double = 0.0,
    /** Unix SECONDS when the position was read, not when it synced. */
    @Serializable(with = FlexibleLong::class) val updatedAt: Long = 0,
    val explicit: Boolean = false,
) {
    val updatedAtMs: Long get() = updatedAt * 1000
    /**
     * Some server rows store percent on a 0-100 scale (Moon+ import).
     * Normalise to 0.0-1.0 so bars and saves never see 85.3.
     */
    val normalizedPercent: Double
        get() = (if (percent > 1.0) percent / 100.0 else percent).coerceIn(0.0, 1.0)
    /** Readium locator JSON never round-trips through this server. */
    val locatorJson: String? get() = locator?.takeIf { it.startsWith("{") }
}

@Serializable
data class ProgressListDto(
    @SerialName("items") val progress: List<ProgressDto> = emptyList(),
    @Serializable(with = FlexibleLong::class) val count: Long = 0,
)

/** 200 and 409 both carry `{accepted, progress}`. 409 progress is canonical. */
@Serializable
data class ProgressReplyDto(
    val accepted: Boolean = false,
    val progress: ProgressDto? = null,
)

@Serializable
data class ProgressWriteDto(
    val deviceId: String,
    @Serializable(with = FlexibleLong::class) val chapterIndex: Long,
    @SerialName("position")
    @Serializable(with = FlexibleDouble::class) val positionInChapter: Double,
    @Serializable(with = FlexibleDouble::class) val percent: Double,
    /** Unix SECONDS. The server clamps future times to its own clock. */
    @Serializable(with = FlexibleLong::class) val updatedAt: Long,
    /** True only for a manual jump. Automatic sync never rewinds. */
    val explicit: Boolean = false,
    /** Chapter place text. Exact locator stays on device for now. */
    val locator: String? = null,
)

@Serializable
data class FollowWriteDto(val follow: Boolean)

@Serializable
data class FinishedWriteDto(val finished: Boolean)

@Serializable
data class UpdateItemDto(
    @Serializable(with = FlexibleLong::class) val id: Long = 0,
    val title: String = "",
    @Serializable(with = FlexibleLong::class) val chapters: Long = 0,
    @Serializable(with = FlexibleString::class) val updatedAt: String? = null,
    @SerialName("new_badge") val isNew: Boolean = false,
) {
    /** The server sends no per-book new count. The digest names books only. */
    val newChapters: Long get() = 0
}

@Serializable
data class UpdatesDto(
    @SerialName("items") val updates: List<UpdateItemDto> = emptyList(),
    @Serializable(with = FlexibleLong::class) val count: Long = 0,
)

/**
 * ID and password login (1.2.0). Wire: POST /api/auth/login with
 * {username, password, device_name}. The password lives only in this
 * request object in memory. It is never stored and never logged.
 * Do not add a toString that prints it: the data class default is a
 * risk, so toString is overridden to hide the password.
 */
@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String,
    val deviceName: String,
) {
    override fun toString(): String =
        "LoginRequestDto(username=$username, password=<hidden>, deviceName=$deviceName)"
}

/** 200 reply: {token, username}. The token is stored like a token login. */
@Serializable
data class LoginReplyDto(
    val token: String = "",
    val username: String = "",
) {
    override fun toString(): String =
        "LoginReplyDto(token=<hidden>, username=$username)"
}

/**
 * Book glossary (library-server 0.12.0, contract 2026-12-07).
 * GET /api/books/{id}/glossary?up_to_chapter=N, public read.
 * Empty entries means the book is not indexed yet: no popup, never
 * an error. first_chapter is a 0-based chapter index.
 */
@Serializable
data class GlossaryEntryDto(
    val term: String = "",
    /** The one spelling to show, whatever spelling was tapped. */
    val locked: String = "",
    /** "name" | "term" | "skill" on the wire. UI uses plain words. */
    val kind: String = "",
    /** Other spellings seen in the text, most frequent first. */
    val variants: List<String> = emptyList(),
    @Serializable(with = FlexibleLong::class) val firstChapter: Long = 0,
    @Serializable(with = FlexibleLong::class) val mentions: Long = 0,
    /** First-mention sentence, or absent. Cannot spoil. */
    val description: String? = null,
)

@Serializable
data class GlossaryDto(
    @Serializable(with = FlexibleLong::class) val bookId: Long = 0,
    @Serializable(with = FlexibleLong::class) val upToChapter: Long = 0,
    val entries: List<GlossaryEntryDto> = emptyList(),
)

/**
 * Quote capture to Bookmarks (library-server 0.13.0, 2026-12-07).
 * POST /api/bookmarks/quote with the device bearer token.
 * No field has a default: the JSON writer omits default values,
 * and every field here must reach the server, tags included.
 * Empty author or note sends as an empty string, never null.
 */
@Serializable
data class QuoteToBookmarksRequestDto(
    @Serializable(with = FlexibleLong::class) val bookId: Long,
    val bookTitle: String,
    val author: String,
    /** Plain chapter label, for example "Chapter 12" or its title. */
    val chapter: String,
    /** Stable place in the book. See [quoteLocator]. */
    val locator: String,
    val quote: String,
    val note: String,
    val tags: List<String>,
)

/**
 * 201 for a new quote, 200 with duplicate=true when the same
 * quote is already in Bookmarks. The id may arrive as a number
 * or as text; the app never shows it, so text is enough.
 */
@Serializable
data class QuoteToBookmarksReplyDto(
    val duplicate: Boolean = false,
    @Serializable(with = FlexibleString::class) val id: String? = null,
)

/** Stable place for one paragraph: chapter index + paragraph index. */
fun quoteLocator(chapterIndex: Long, paragraphIndex: Int): String =
    "chapter:$chapterIndex:paragraph:$paragraphIndex"
