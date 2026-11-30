package dk.familietavlen.google

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dk.familietavlen.container
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Synkroniserer kalenderen hvert 15. minut (også når appen ikke er synlig). */
class SyncArbejder(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val fejl = applicationContext.container.sync.synkroniser()
        return if (fejl == null) Result.success() else Result.retry()
    }
}

/** Natlig backup til Google Drive. */
class BackupArbejder(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext.container
        if (c.settings.nu().googleKonti.isEmpty()) return Result.success()
        val fejl = c.backup.lav()
        return if (fejl == null) Result.success() else Result.retry()
    }
}

object Arbejdere {
    fun planlaeg(context: Context) {
        val wm = WorkManager.getInstance(context)
        val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        wm.enqueueUniquePeriodicWork(
            "kalender-sync",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SyncArbejder>(15, TimeUnit.MINUTES).setConstraints(net).build(),
        )

        // Første backup kl. 03:00, derefter hver 24. time.
        val nu = LocalDateTime.now()
        var kl3 = nu.toLocalDate().atTime(3, 0)
        if (!kl3.isAfter(nu)) kl3 = kl3.plusDays(1)
        val ventetid = Duration.between(nu, kl3).toMinutes()
        wm.enqueueUniquePeriodicWork(
            "natlig-backup",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<BackupArbejder>(24, TimeUnit.HOURS)
                .setInitialDelay(ventetid, TimeUnit.MINUTES)
                .setConstraints(net)
                .build(),
        )
    }
}
