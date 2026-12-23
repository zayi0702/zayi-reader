package id.zayi.reader.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** Cached card, so Home and Library open at once and work offline. */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val author: String?,
    val status: String,
    val chapters: Long,
    val sizeBytes: Long,
    val coverUrl: String?,
    val genresCsv: String,
    val updatedAt: String?,
    val isNew: Boolean,
    val newChapters: Long,
    val progressPercent: Double?,
    val lastChapter: Long?,
    val finished: Boolean,
    val following: Boolean,
    val seriesTitle: String?,
    val cachedAtMs: Long,
    /** Cover badge facts from the server choice object. Null: none. */
    val rating: Double? = null,
    val ratingVotes: Long = 0,
    val readCount: Long? = null,
    /** Proofread and translation facts. Null: server did not say. */
    val proofreadChapters: Long? = null,
    val proofreadTotal: Long? = null,
    val proofreadPercent: Long? = null,
    val translationQuality: String? = null,
)

/** One home row membership. Row order is the server order. */
@Entity(tableName = "home_rows", primaryKeys = ["rowKey", "bookId"])
data class HomeRowEntity(val rowKey: String, val bookId: Long, val position: Int)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val bookId: Long,
    val filePath: String,
    val sizeBytes: Long,
    val downloadedAtMs: Long,
    /** Chapters held in the downloaded file. 0 = not counted yet. */
    val chapters: Long = 0,
    /**
     * Proofread chapters held in the file, as JSON mapping
     * chapter index to corrected-text hash. Empty: none yet.
     * The check sends this, so only changed chapters travel.
     */
    val proofreadManifest: String = "",
)

/** Local progress. Written on every page turn, before any network call. */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val bookId: Long,
    val chapterIndex: Long,
    val positionInChapter: Double,
    val percent: Double,
    val updatedAtMs: Long,
    val locatorJson: String?,
)

/**
 * Offline write queue. One row per book: a newer position replaces an older
 * unsent one. [explicit] marks a manual jump, the only write that may rewind.
 */
@Entity(tableName = "progress_queue")
data class ProgressQueueEntity(
    @PrimaryKey val bookId: Long,
    val chapterIndex: Long,
    val positionInChapter: Double,
    val percent: Double,
    val updatedAtMs: Long,
    val explicit: Boolean,
    val locatorJson: String?,
    val attempts: Int = 0,
)

/** One reading session, for statistics, streaks, and pace by genre. */
@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val genre: String?,
    val startedAtMs: Long,
    val minutes: Double,
    val words: Long,
)

/**
 * One bookmark, highlight, or quote. Local first; quote capture can
 * also send to the Bookmarks site. Colour is a plain name.
 */
@Entity(tableName = "annotations")
data class AnnotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val chapterIndex: Long,
    val chapterTitle: String?,
    val text: String,
    val note: String?,
    val colour: String,
    val locatorJson: String?,
    val createdAtMs: Long,
)

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: SessionEntity)

    @Query("SELECT * FROM sessions ORDER BY startedAtMs DESC")
    suspend fun all(): List<SessionEntity>

    @Query("DELETE FROM sessions")
    suspend fun clear()
}

@Dao
interface AnnotationDao {
    @Insert
    suspend fun insert(annotation: AnnotationEntity): Long

    @Query("SELECT * FROM annotations WHERE bookId = :bookId ORDER BY createdAtMs DESC")
    suspend fun forBook(bookId: Long): List<AnnotationEntity>

    @Query("SELECT * FROM annotations ORDER BY createdAtMs DESC")
    suspend fun all(): List<AnnotationEntity>

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface BookDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBooks(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBook(book: BookEntity)

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun book(id: Long): BookEntity?

    @Query("SELECT * FROM books WHERE id IN (:ids)")
    suspend fun books(ids: List<Long>): List<BookEntity>

    /**
     * Every saved card, newest first, for search on this
     * device. The cap keeps a long-used app fast. Cards are
     * small; 5,000 is far past Home plus Browse use.
     */
    @Query("SELECT * FROM books ORDER BY cachedAtMs DESC LIMIT 5000")
    suspend fun allBooks(): List<BookEntity>

    @Query("DELETE FROM home_rows")
    suspend fun clearHomeRows()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeRows(rows: List<HomeRowEntity>)

    @Query("SELECT * FROM home_rows ORDER BY rowKey, position")
    suspend fun homeRows(): List<HomeRowEntity>

    @Query("UPDATE books SET finished = :value WHERE id = :id")
    suspend fun setFinished(id: Long, value: Boolean)

    @Query("UPDATE books SET following = :value WHERE id = :id")
    suspend fun setFollowing(id: Long, value: Boolean)
}

@Dao
interface DownloadDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: DownloadEntity)

    @Query("SELECT * FROM downloads WHERE bookId = :bookId")
    suspend fun download(bookId: Long): DownloadEntity?

    @Query("SELECT * FROM downloads ORDER BY downloadedAtMs DESC")
    fun allFlow(): Flow<List<DownloadEntity>>

    @Query("DELETE FROM downloads WHERE bookId = :bookId")
    suspend fun delete(bookId: Long)

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM downloads")
    fun totalBytesFlow(): Flow<Long>
}

/** The book read last, with its cached title when the book is known. */
data class LatestRead(val bookId: Long, val title: String?)

@Dao
interface ProgressDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ProgressEntity)

    @Query("SELECT * FROM progress WHERE bookId = :bookId")
    suspend fun progress(bookId: Long): ProgressEntity?

    @Query("SELECT * FROM progress ORDER BY updatedAtMs DESC")
    suspend fun allProgress(): List<ProgressEntity>

    // The floating continue button follows this. A page turn
    // writes progress, so the button moves to that book at once.
    @Query(
        "SELECT progress.bookId AS bookId, books.title AS title " +
            "FROM progress LEFT JOIN books ON books.id = progress.bookId " +
            "ORDER BY progress.updatedAtMs DESC, progress.bookId DESC LIMIT 1")
    fun latestReadFlow(): Flow<LatestRead?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: ProgressQueueEntity)

    @Query("SELECT * FROM progress_queue ORDER BY updatedAtMs ASC")
    suspend fun queue(): List<ProgressQueueEntity>

    @Query("DELETE FROM progress_queue WHERE bookId = :bookId AND updatedAtMs = :updatedAtMs")
    suspend fun dequeue(bookId: Long, updatedAtMs: Long)

    @Query("UPDATE progress_queue SET attempts = attempts + 1 WHERE bookId = :bookId")
    suspend fun bumpAttempts(bookId: Long)

    @Query("SELECT COUNT(*) FROM progress_queue")
    fun queueCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM progress_queue")
    suspend fun queueCount(): Int
}

@Database(
    entities = [
        BookEntity::class, HomeRowEntity::class, DownloadEntity::class,
        ProgressEntity::class, ProgressQueueEntity::class,
        SessionEntity::class, AnnotationEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class ZayiDatabase : RoomDatabase() {
    abstract fun books(): BookDao
    abstract fun downloads(): DownloadDao
    abstract fun progress(): ProgressDao
    abstract fun sessions(): SessionDao
    abstract fun annotations(): AnnotationDao

    companion object {
        /**
         * v7 heal: clear every held proofread manifest once.
         * Before 1.15.5 a chapters delta stored the server
         * manifest as held without the proofread text, so
         * the check sent current hashes, got nothing, and
         * old text stayed. Clearing only this column makes
         * the next check send known={} and fetch every
         * proofread chapter. Downloads, files, and progress
         * are untouched.
         */
        const val CLEAR_PROOFREAD_MANIFEST_SQL =
            "UPDATE `downloads` SET `proofreadManifest` = ''"

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CLEAR_PROOFREAD_MANIFEST_SQL)
            }
        }

        /** v6 caches proofread and translation facts on books. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `books` ADD COLUMN `proofreadChapters` INTEGER")
                db.execSQL(
                    "ALTER TABLE `books` ADD COLUMN `proofreadTotal` INTEGER")
                db.execSQL(
                    "ALTER TABLE `books` ADD COLUMN `proofreadPercent` INTEGER")
                db.execSQL(
                    "ALTER TABLE `books` ADD COLUMN `translationQuality` TEXT")
            }
        }

        /** v5 remembers proofread chapters held in each download. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `downloads` ADD COLUMN " +
                        "`proofreadManifest` TEXT NOT NULL DEFAULT ''")
            }
        }

        /** v4 counts chapters in each download, for new-chapter updates. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `downloads` ADD COLUMN `chapters` " +
                        "INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v3 adds cover badge facts to cached books. Rows stay. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `books` ADD COLUMN `rating` REAL")
                db.execSQL(
                    "ALTER TABLE `books` ADD COLUMN `ratingVotes` " +
                        "INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `books` ADD COLUMN `readCount` INTEGER")
            }
        }

        /** v2 adds sessions and annotations. Nothing existing is touched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sessions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`bookId` INTEGER NOT NULL, `genre` TEXT, " +
                        "`startedAtMs` INTEGER NOT NULL, " +
                        "`minutes` REAL NOT NULL, `words` INTEGER NOT NULL)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `annotations` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`bookId` INTEGER NOT NULL, " +
                        "`chapterIndex` INTEGER NOT NULL, " +
                        "`chapterTitle` TEXT, `text` TEXT NOT NULL, " +
                        "`note` TEXT, `colour` TEXT NOT NULL, " +
                        "`locatorJson` TEXT, `createdAtMs` INTEGER NOT NULL)")
            }
        }
    }
}
