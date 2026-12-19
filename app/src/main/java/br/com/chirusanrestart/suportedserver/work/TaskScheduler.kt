package br.com.chirusanrestart.suportedserver.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Enfileira trabalho recuperável. A execução real só será conectada
 * depois que o contrato da API e as permissões do usuário estiverem definidos.
 */
object TaskScheduler {
    fun scheduleSync(context: Context, ownerId: String) {
        require(ownerId.isNotBlank()) { "ownerId não pode ficar vazio" }
        val request = OneTimeWorkRequestBuilder<QueueSyncWorker>()
            .setInputData(androidx.work.workDataOf("owner_id" to ownerId))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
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
