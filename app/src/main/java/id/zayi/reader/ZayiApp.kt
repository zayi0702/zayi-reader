package id.zayi.reader

import android.app.Application
import androidx.room.Room
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import id.zayi.reader.data.BookRepository
import id.zayi.reader.data.SecretStore
import id.zayi.reader.data.SettingsStore
import id.zayi.reader.data.api.ApiClient
import id.zayi.reader.data.db.ZayiDatabase
import id.zayi.reader.data.sync.SyncScheduler
import id.zayi.reader.data.sync.UpdateChecker

/** Manual wiring. One module, one reader: a DI framework earns nothing here. */
class ZayiApp : Application(), ImageLoaderFactory {
    lateinit var secrets: SecretStore
    lateinit var settings: SettingsStore
    lateinit var api: ApiClient
    lateinit var db: ZayiDatabase
    lateinit var repository: BookRepository
    lateinit var updateChecker: UpdateChecker

    override fun onCreate() {
        super.onCreate()
        secrets = SecretStore(this)
        settings = SettingsStore(this)
        api = ApiClient(secrets)
        db = Room.databaseBuilder(this, ZayiDatabase::class.java, "zayi.db")
            .addMigrations(
                ZayiDatabase.MIGRATION_1_2, ZayiDatabase.MIGRATION_2_3,
                ZayiDatabase.MIGRATION_3_4, ZayiDatabase.MIGRATION_4_5,
                ZayiDatabase.MIGRATION_5_6,
                ZayiDatabase.MIGRATION_6_7)
            // No destructive fallback: progress, downloads,
            // quotes, and sessions must survive every update.
            // A missing migration fails loud in tests instead
            // of wiping the reader's place.
            .build()
        repository = BookRepository(this, api, db, secrets, settings)
        // One-time heal, before any book can open: staged
        // proofread files from before 1.15.5 were fetched
        // against a poisoned manifest. Merging one could
        // store that manifest again. Delete them; the next
        // check fetches fresh against the cleared manifest.
        repository.deleteStagedProofreadOnce()
        updateChecker = UpdateChecker(this)
        if (secrets.isLoggedIn) {
            SyncScheduler.enqueueProgressSync(this)
            if (settings.state.value.dailyDigest) SyncScheduler.scheduleDailyDigest(this)
        }
    }

    /**
     * Covers stay on the device. A big named disk cache
     * keeps Browse and Home instant and keeps seen covers
     * visible with no connection. The folder is the one
     * Coil used by default, so covers already saved stay.
     * Cache headers do not evict a cover early: a cover
     * address names one book, and a stale cover beats a
     * blank box off line.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(128L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()
}
