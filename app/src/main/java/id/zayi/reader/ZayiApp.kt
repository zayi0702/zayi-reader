package id.zayi.reader

import android.app.Application
import androidx.room.Room
import id.zayi.reader.data.BookRepository
import id.zayi.reader.data.SecretStore
import id.zayi.reader.data.SettingsStore
import id.zayi.reader.data.api.ApiClient
import id.zayi.reader.data.db.ZayiDatabase
import id.zayi.reader.data.sync.SyncScheduler
import id.zayi.reader.data.sync.UpdateChecker

/** Manual wiring. One module, one reader: a DI framework earns nothing here. */
class ZayiApp : Application() {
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
                ZayiDatabase.MIGRATION_5_6)
            // No destructive fallback: progress, downloads,
            // quotes, and sessions must survive every update.
            // A missing migration fails loud in tests instead
            // of wiping the reader's place.
            .build()
        repository = BookRepository(this, api, db, secrets, settings)
        updateChecker = UpdateChecker(this)
        if (secrets.isLoggedIn) {
            SyncScheduler.enqueueProgressSync(this)
            if (settings.state.value.dailyDigest) SyncScheduler.scheduleDailyDigest(this)
        }
    }
}
