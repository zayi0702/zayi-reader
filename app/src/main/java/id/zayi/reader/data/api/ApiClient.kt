package id.zayi.reader.data.api

import id.zayi.reader.data.SecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, message: String) : IOException(message) {
    val isAuth: Boolean get() = code == 401 || code == 403
}

/** Plain words for a refused sign-in. Shown as is, with a button. */
const val AUTH_ENDED_MESSAGE = "Your sign-in has ended. Sign in again."

/** Plain words for a load that failed. No codes, no host names. */
const val LOAD_FAILED_MESSAGE =
    "Could not load. Check your connection and try again."

/** Plain words for a missing book. Book screens only. */
const val BOOK_NOT_FOUND_MESSAGE = "That book could not be found."

/**
 * Plain words for an HTTP failure. The response body, the code, and
 * the host never reach the screen. A missing book is named only in
 * book context; elsewhere it reads as a plain load failure.
 */
fun plainApiError(code: Int, bookContext: Boolean = false): String = when {
    code == 401 || code == 403 -> AUTH_ENDED_MESSAGE
    code == 404 && bookContext -> BOOK_NOT_FOUND_MESSAGE
    else -> LOAD_FAILED_MESSAGE
}

/** True when the failure means the sign-in has ended. */
fun isAuthError(e: Throwable): Boolean = e is ApiException && e.isAuth

/**
 * Plain words for any load failure a screen can hit: sign-in ended,
 * missing book (book context only), or a plain load failure for
 * network and server trouble alike.
 */
fun plainErrorMessage(e: Throwable, bookContext: Boolean = false): String =
    if (e is ApiException) plainApiError(e.code, bookContext)
    else LOAD_FAILED_MESSAGE

/** Books per Browse page. Small, so page one lands fast on a
 *  slow connection. More pages load as the reader scrolls. */
const val BROWSE_PAGE_SIZE = 24

/** 409 progress_conflict. [canonical] is the server row to adopt. */
class ProgressConflictException(val canonical: ProgressDto) :
    IOException(LOAD_FAILED_MESSAGE)

/**
 * One client for the books server. Bearer token on every call.
 * The server address comes from SecretStore: the usual address by
 * default, or a different one saved under Advanced.
 * JSON keys are snake_case on the wire, camelCase in Kotlin.
 */
@OptIn(ExperimentalSerializationApi::class)
class ApiClient(private val secrets: SecretStore) {

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // Browse and search give up sooner. A slow answer must
    // fail in time for the retry, not hang for a minute.
    private val browseHttp: OkHttpClient = http.newBuilder()
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    fun baseUrl(): HttpUrl? = secrets.serverUrl.toHttpUrlOrNull()

    /** Absolute URL for a cover path or a full URL from the server. */
    fun resolveUrl(pathOrUrl: String?): String? {
        if (pathOrUrl.isNullOrBlank()) return null
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) return pathOrUrl
        val base = baseUrl() ?: return null
        return base.resolve(pathOrUrl)?.toString()
    }

    fun coverUrl(bookId: Long, serverCoverUrl: String?): String? =
        resolveUrl(serverCoverUrl) ?: resolveUrl("/api/books/$bookId/cover")

    /** Headers for Coil cover loads, so private covers carry the token. */
    fun authHeader(): Pair<String, String>? =
        secrets.token.takeIf { it.isNotBlank() }?.let { "Authorization" to "Bearer $it" }

    private fun request(path: String): Request.Builder {
        val base = baseUrl() ?: throw ApiException(0, LOAD_FAILED_MESSAGE)
        val url = base.resolve(path) ?: throw ApiException(0, LOAD_FAILED_MESSAGE)
        val builder = Request.Builder().url(url).header("Accept", "application/json")
        secrets.token.takeIf { it.isNotBlank() }
            ?.let { builder.header("Authorization", "Bearer $it") }
        return builder
    }

    private suspend inline fun <reified T> get(
        path: String, bookContext: Boolean = false,
        client: OkHttpClient = http,
    ): T = withContext(Dispatchers.IO) {
        client.newCall(request(path).get().build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ApiException(resp.code, plainApiError(resp.code, bookContext))
            json.decodeFromString<T>(body)
        }
    }

    private suspend inline fun <reified T, reified R> post(
        path: String, payload: T,
    ): R = withContext(Dispatchers.IO) {
        val body = json.encodeToString(payload)
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        http.newCall(request(path).post(body).build()).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw ApiException(resp.code, plainApiError(resp.code))
            }
            json.decodeFromString<R>(text)
        }
    }

    private suspend inline fun <reified T> put(path: String, payload: T) {
        withContext(Dispatchers.IO) {
            val body = json.encodeToString(payload)
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            http.newCall(request(path).put(body).build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw ApiException(resp.code, plainApiError(resp.code))
                }
            }
        }
    }

    /**
     * ID and password login: POST /api/auth/login.
     * The caller sets secrets.serverUrl first. No bearer token is sent,
     * so an old token can never leak into this call. The password is
     * held only in memory for this request. It is never stored, and
     * this client has no logging interceptor, so it is never logged.
     * A 401 always reads the same, whatever the server body says.
     * Network failures surface as IOException, apart from ApiException.
     */
    suspend fun login(
        username: String, password: String, deviceName: String,
    ): LoginReplyDto = withContext(Dispatchers.IO) {
        val base = baseUrl() ?: throw ApiException(0,
            "Could not sign in. Check your connection and try again.")
        val url = base.resolve("/api/auth/login")
            ?: throw ApiException(0,
                "Could not sign in. Check your connection and try again.")
        val payload = LoginRequestDto(username, password, deviceName)
        val body = json.encodeToString(payload)
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(url)
            .header("Accept", "application/json")
            .post(body)
            .build()
        http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            when {
                resp.isSuccessful -> {
                    val reply = runCatching {
                        json.decodeFromString<LoginReplyDto>(text)
                    }.getOrNull()
                    if (reply == null || reply.token.isBlank()) {
                        throw ApiException(resp.code,
                            "Could not sign in. Try again later.")
                    }
                    reply
                }
                resp.code == 401 ->
                    throw ApiException(401, "Wrong ID or password.")
                else -> throw ApiException(resp.code,
                    "Could not sign in. Try again later.")
            }
        }
    }

    /** Login check: the home call proves address and token together. */
    suspend fun checkLogin(): HomeDto = home()

    suspend fun home(): HomeDto = get("/api/home?limit=24")

    /** Ranking row for one selector kind. Public read. */
    suspend fun ranking(kind: String): RankingDto =
        get("/api/ranking?kind=$kind&limit=24")

    suspend fun browse(
        genres: List<String>, status: String?, minChapters: Long?, maxChapters: Long?,
        sort: String, page: Int, proofread: String? = null,
    ): BrowseDto {
        val base = baseUrl() ?: throw ApiException(0, LOAD_FAILED_MESSAGE)
        val url = base.newBuilder().encodedPath("/api/books").apply {
            if (genres.isNotEmpty()) addQueryParameter("genres", genres.joinToString(","))
            status?.let { addQueryParameter("status", it) }
            // started | full | none. Absent means all books.
            proofread?.let { addQueryParameter("proofread", it) }
            minChapters?.let { addQueryParameter("min_ch", it.toString()) }
            maxChapters?.let { addQueryParameter("max_ch", it.toString()) }
            addQueryParameter("grouped", "1")
            addQueryParameter("sort", sort)
            addQueryParameter("page", page.toString())
            addQueryParameter("per_page", BROWSE_PAGE_SIZE.toString())
        }.build()
        // Books only. The genre list is a separate call and
        // loads in the background, so it never delays page one
        // on a slow connection.
        return get(
            url.encodedPath + "?" + (url.encodedQuery ?: ""),
            client = browseHttp,
        )
    }

    /** Genre names for the Browse filter. Loaded in the background. */
    suspend fun genres(): List<String> =
        get<List<GenreDto>>("/api/genres", client = browseHttp)
            .map { it.name }

    suspend fun search(query: String): SearchDto {
        val base = baseUrl() ?: throw ApiException(0, LOAD_FAILED_MESSAGE)
        val url = base.newBuilder().encodedPath("/api/search")
            .addQueryParameter("q", query).build()
        return get(
            url.encodedPath + "?" + (url.encodedQuery ?: ""),
            client = browseHttp,
        )
    }

    suspend fun bookDetail(id: Long): BookDetailDto =
        // Short call timeout: the delta check and the detail
        // screen must fail in time to retry, not hang.
        get("/api/books/$id", bookContext = true, client = browseHttp)

    /**
     * Book glossary up to the chapter being read (0-based), so nothing
     * from ahead can spoil. Public read; the token rides along as usual.
     * Empty entries is a normal answer, never an error to show.
     */
    suspend fun glossary(bookId: Long, upToChapter: Long): GlossaryDto =
        get("/api/books/$bookId/glossary?up_to_chapter=$upToChapter",
            bookContext = true)

    /**
     * Save one quote to Bookmarks. The device token proves the
     * sign-in; no second login. A repeat of the same quote comes
     * back with duplicate=true instead of a second copy.
     * Failures throw [ApiException] with the server code, so the
     * caller can tell a sign-in problem (401) from the rest.
     */
    suspend fun sendQuoteToBookmarks(
        request: QuoteToBookmarksRequestDto,
    ): QuoteToBookmarksReplyDto = post("/api/bookmarks/quote", request)

    suspend fun allProgress(): List<ProgressDto> =
        get<ProgressListDto>("/api/progress").progress

    /**
     * Sync one position. On 409 the server sends its canonical row;
     * that surfaces as [ProgressConflictException] so the caller can
     * adopt it instead of retrying the stale write.
     */
    suspend fun putProgress(bookId: Long, write: ProgressWriteDto): ProgressDto? =
        withContext(Dispatchers.IO) {
            val body = json.encodeToString(write)
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            http.newCall(request("/api/progress/$bookId").put(body).build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful ->
                        runCatching { json.decodeFromString<ProgressReplyDto>(text).progress }
                            .getOrNull()
                    resp.code == 409 -> {
                        val canonical = runCatching {
                            json.decodeFromString<ProgressReplyDto>(text).progress
                        }.getOrNull()
                        if (canonical != null) throw ProgressConflictException(canonical)
                        throw ApiException(409, LOAD_FAILED_MESSAGE)
                    }
                    else -> throw ApiException(resp.code, plainApiError(resp.code))
                }
            }
        }

    suspend fun putFinished(bookId: Long, value: Boolean) =
        put("/api/books/$bookId/finished", FinishedWriteDto(value))

    suspend fun putFollow(bookId: Long, value: Boolean) =
        put("/api/books/$bookId/follow", FollowWriteDto(value))

    suspend fun updatesSince(epochMs: Long): List<UpdateItemDto> =
        get<UpdatesDto>("/api/updates?since=${epochMs / 1000}").updates

    /**
     * Stream the new-chapters delta zip to [target]. Only the new
     * chapter files plus contents and navigation travel, never
     * the whole book. Returns false when the server says the
     * downloaded copy is already up to date.
     */
    suspend fun downloadDelta(
        bookId: Long, fromChapters: Long, target: File,
    ): Boolean = withContext(Dispatchers.IO) {
        target.parentFile?.mkdirs()
        http.newCall(
            request("/api/books/$bookId/delta?from_chapters=$fromChapters")
                .get().build()
        ).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw ApiException(resp.code,
                    plainApiError(resp.code, bookContext = true))
            }
            val type = resp.header("Content-Type").orEmpty()
            if (!type.contains("zip")) return@use false
            val body = resp.body ?: throw ApiException(0, LOAD_FAILED_MESSAGE)
            val total = body.contentLength()
            var done = 0L
            body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                    }
                }
            }
            if (done <= 0 || (total > 0 && done != total)) {
                target.delete()
                throw ApiException(0,
                    "The new chapters did not finish downloading. Try again.")
            }
            true
        }
    }

    /**
     * Ask for proofread chapters this copy does not hold yet.
     * [knownJson] maps chapter index to corrected-text hash.
     * Only changed chapters travel, as a small zip. Returns
     * false when the server says the copy is already current.
     */
    suspend fun downloadProofreadDelta(
        bookId: Long, knownJson: String, target: File,
    ): Boolean = withContext(Dispatchers.IO) {
        target.parentFile?.mkdirs()
        val body = "{\"known\":$knownJson}"
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        http.newCall(
            request("/api/books/$bookId/proofread-delta")
                .post(body).build()
        ).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw ApiException(resp.code,
                    plainApiError(resp.code, bookContext = true))
            }
            val type = resp.header("Content-Type").orEmpty()
            if (!type.contains("zip")) return@use false
            val respBody = resp.body
                ?: throw ApiException(0, LOAD_FAILED_MESSAGE)
            val total = respBody.contentLength()
            var done = 0L
            respBody.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                    }
                }
            }
            if (done <= 0 || (total > 0 && done != total)) {
                target.delete()
                throw ApiException(0,
                    "The improved chapters did not finish " +
                        "downloading. Try again.")
            }
            true
        }
    }

    /**
     * Stream the EPUB to [target]. Writes to a .part file first, then renames,
     * so a cut download never looks like a finished book.
     */
    suspend fun downloadBook(
        bookId: Long, target: File, onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): Long = withContext(Dispatchers.IO) {
        val part = File(target.parentFile, target.name + ".part")
        target.parentFile?.mkdirs()
        http.newCall(request("/api/books/$bookId/download").get().build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw ApiException(resp.code,
                    plainApiError(resp.code, bookContext = true))
            }
            val body = resp.body ?: throw ApiException(0, LOAD_FAILED_MESSAGE)
            val total = body.contentLength()
            var done = 0L
            body.byteStream().use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        onProgress(done, total)
                    }
                }
            }
            // Never accept an empty, short, or non-EPUB body as a
            // finished download. A broken server response once sent
            // 0 bytes for every book over 16 MB, and the empty file
            // was cached as good (2026-12-07).
            val magicOk = try {
                part.inputStream().use { input ->
                    val magic = ByteArray(2)
                    input.read(magic) == 2 &&
                        magic[0] == 'P'.code.toByte() &&
                        magic[1] == 'K'.code.toByte()
                }
            } catch (e: Exception) {
                false
            }
            if (done <= 0 || (total > 0 && done != total) || !magicOk) {
                part.delete()
                throw ApiException(0,
                    "The book download did not finish. Try again.")
            }
            if (target.exists()) target.delete()
            check(part.renameTo(target)) { LOAD_FAILED_MESSAGE }
            done
        }
    }
}
