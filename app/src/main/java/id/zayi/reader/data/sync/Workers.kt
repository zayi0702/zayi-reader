package id.zayi.reader.data.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import id.zayi.reader.MainActivity
import id.zayi.reader.ZayiApp
import java.util.concurrent.TimeUnit

object SyncScheduler {
    private const val PROGRESS_WORK = "progress-sync"
    private const val DIGEST_WORK = "daily-digest"

    /** Flush queued progress as soon as the network is back. */
    fun enqueueProgressSync(context: Context) {
        val request = OneTimeWorkRequestBuilder<ProgressSyncWorker>()
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        // Append, do not keep. A save that lands while a
        // flush runs must get a flush after it. With KEEP
        // that save waited for the next save or app start.
        WorkManager.getInstance(context).enqueueUniqueWork(
            PROGRESS_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    /** One check a day for followed books. One digest, never per-book alerts. */
    fun scheduleDailyDigest(context: Context) {
        val request = PeriodicWorkRequestBuilder<DailyDigestWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DIGEST_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancelDailyDigest(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DIGEST_WORK)
    }
}

class ProgressSyncWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? ZayiApp ?: return Result.failure()
        if (!app.secrets.isLoggedIn) return Result.success()
        return try {
            if (app.repository.flushProgressQueue()) Result.success() else Result.retry()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

/**
 * Daily digest: ask the server which followed books gained chapters since
 * the last check, then post ONE notification that names them.
 * No FCM, so this also works on the e-ink reader (design section 7).
 */
class DailyDigestWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? ZayiApp ?: return Result.failure()
        if (!app.secrets.isLoggedIn) return Result.success()
        val settings = app.settings.state.value
        if (!settings.dailyDigest) return Result.success()
        val since = settings.lastDigestCheckMs.takeIf { it > 0 }
            ?: (System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1))
        return try {
            val updates = app.api.updatesSince(since)
            if (updates.isEmpty()) {
                app.settings.update {
                    it.copy(lastDigestCheckMs = System.currentTimeMillis())
                }
            } else if (postDigest(applicationContext, updates.map {
                    it.title to it.newChapters
                })) {
                app.settings.update {
                    it.copy(lastDigestCheckMs = System.currentTimeMillis())
                }
            }
            // When the note cannot post (notifications off), the
            // check time stays. The next run asks again from the
            // same point, so no new chapters are lost in silence.
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    /** True only when the note was posted. */
    private fun postDigest(
        context: Context, items: List<Pair<String, Long>>,
    ): Boolean {
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) return false
        if (!NotificationManagerCompat.from(context)
                .areNotificationsEnabled()
        ) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "New chapters", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "One daily note when followed books gain chapters." })
        val total = items.sumOf { it.second }
        val title = if (items.size == 1) "New chapters: ${items[0].first}"
            else "New chapters in ${items.size} followed books"
        val body = items.joinToString("\n") { (name, count) ->
            if (count > 0) "$name: $count new" else name
        }
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(if (total > 0) "$total new chapters in total." else body.lines().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        return try {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID, notification)
            true
        } catch (e: SecurityException) {
            false // Permission went away between check and post.
        }
    }

    private companion object {
        const val CHANNEL = "new_chapters"
        const val NOTIFICATION_ID = 1001
    }
}
