package br.com.chirusanrestart.suportedserver.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Enfileira trabalho recuperável. O WorkManager só libera a tarefa em rede
 * não tarifada; o worker também confirma que o transporte ativo é Wi-Fi.
 */
object TaskScheduler {
    fun scheduleSync(context: Context, ownerId: String) {
        require(ownerId.isNotBlank()) { "ownerId não pode ficar vazio" }
        val request = OneTimeWorkRequestBuilder<QueueSyncWorker>()
            .setInputData(androidx.work.workDataOf("owner_id" to ownerId))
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
