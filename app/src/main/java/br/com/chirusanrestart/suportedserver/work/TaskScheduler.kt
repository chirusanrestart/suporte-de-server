package br.com.chirusanrestart.suportedserver.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Agenda downloads individuais e a sincronização futura da fila.
 * O worker de download confirma novamente que a conexão ativa é Wi-Fi.
 */
object TaskScheduler {
    fun scheduleDownload(
        context: Context,
        mediaUrl: String,
        mode: String
    ): UUID {
        require(mediaUrl.isNotBlank()) { "O link da mídia não pode ficar vazio." }
        require(mode == "audio" || mode == "video") { "Modo de download inválido." }

        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(
                workDataOf(
                    DownloadWorker.KEY_MEDIA_URL to mediaUrl.trim(),
                    DownloadWorker.KEY_MODE to mode
                )
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "media-download-${request.id}",
            ExistingWorkPolicy.KEEP,
            request
        )
        return request.id
    }

    fun scheduleSync(context: Context, ownerId: String) {
        require(ownerId.isNotBlank()) { "ownerId não pode ficar vazio" }
        val request = OneTimeWorkRequestBuilder<QueueSyncWorker>()
            .setInputData(workDataOf("owner_id" to ownerId))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.UNMETERED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "queue-sync-$ownerId",
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}
