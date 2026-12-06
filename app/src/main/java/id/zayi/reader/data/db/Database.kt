package id.zayi.reader.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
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

@Dao
interface ProgressDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ProgressEntity)

    @Query("SELECT * FROM progress WHERE bookId = :bookId")
    suspend fun progress(bookId: Long): ProgressEntity?

    @Query("SELECT * FROM progress ORDER BY updatedAtMs DESC")
    suspend fun allProgress(): List<ProgressEntity>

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
}

@Database(
    entities = [
        BookEntity::class, HomeRowEntity::class, DownloadEntity::class,
        ProgressEntity::class, ProgressQueueEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ZayiDatabase : RoomDatabase() {
    abstract fun books(): BookDao
    abstract fun downloads(): DownloadDao
    abstract fun progress(): ProgressDao
}
