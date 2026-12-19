package br.com.chirusanrestart.suportedserver.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import br.com.chirusanrestart.suportedserver.net.WifiOnly

/**
 * Placeholder seguro: não inicia downloads nem processamento sem API,
 * autenticação e consentimento configurados.
 */
class QueueSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val ownerId = inputData.getString("owner_id")
            ?: return Result.failure()

        if (ownerId.isBlank()) return Result.failure()

        // Segunda barreira: não executar em dados móveis nem Ethernet.
        if (!WifiOnly.isConnectedToWifi(applicationContext)) {
            return Result.retry()
        }

        // TODO: consultar somente a fila autenticada deste usuário.
        // Retornar retry para falhas transitórias após implementar a API.
        return Result.success()
    }
}
