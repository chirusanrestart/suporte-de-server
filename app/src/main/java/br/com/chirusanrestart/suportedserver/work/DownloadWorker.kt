package br.com.chirusanrestart.suportedserver.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import br.com.chirusanrestart.suportedserver.data.ApiKeyStore
import br.com.chirusanrestart.suportedserver.data.ApiSettingsStore
import br.com.chirusanrestart.suportedserver.data.DownloadHistoryStore
import br.com.chirusanrestart.suportedserver.net.ApiDownloader
import br.com.chirusanrestart.suportedserver.net.WifiOnly
import kotlinx.coroutines.flow.first
import java.util.Locale

class DownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val mediaUrl = inputData.getString(KEY_MEDIA_URL) ?: return Result.failure()
        val mode = inputData.getString(KEY_MODE) ?: return Result.failure()
        val historyId = id.toString()

        createNotificationChannel()
        setForeground(foregroundInfo("Preparando solicitação à API...", null, null))

        if (!WifiOnly.isConnectedToWifi(applicationContext)) {
            DownloadHistoryStore.setWaitingForWifi(applicationContext, historyId)
            return Result.retry()
        }

        val baseUrl = ApiSettingsStore.apiBaseUrl(applicationContext).first()
        val apiKey = ApiKeyStore.apiKey(applicationContext).first()
        if (apiKey.isBlank()) {
            val message = "A chave da API não está configurada."
            DownloadHistoryStore.setFailed(applicationContext, historyId, message)
            return Result.failure(workDataOf(KEY_ERROR to message))
        }

        DownloadHistoryStore.setRunning(applicationContext, historyId)
        var lastNotificationUpdate = 0L
        return try {
            val result = ApiDownloader.download(
                context = applicationContext,
                baseUrl = baseUrl,
                apiKey = apiKey,
                mediaUrl = mediaUrl,
                mode = mode,
                onProgress = { received, total ->
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (received == 0L || now - lastNotificationUpdate >= NOTIFICATION_UPDATE_INTERVAL_MS) {
                        lastNotificationUpdate = now
                        DownloadHistoryStore.setProgress(
                            applicationContext,
                            historyId,
                            received,
                            total
                        )
                        setProgress(
                            workDataOf(
                                KEY_RECEIVED_BYTES to received,
                                KEY_TOTAL_BYTES to (total ?: -1L)
                            )
                        )
                        setForeground(
                            foregroundInfo(
                                if (received == 0L) "Aguardando o arquivo da API..." else formatBytes(received),
                                received,
                                total
                            )
                        )
                    }
                }
            )
            DownloadHistoryStore.setCompleted(
                applicationContext,
                historyId,
                result.file.absolutePath,
                result.file.name
            )
            Result.success(
                workDataOf(
                    KEY_FILE_PATH to result.file.absolutePath,
                    KEY_FILE_NAME to result.file.name
                )
            )
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) {
                DownloadHistoryStore.setCancelled(applicationContext, historyId)
                throw error
            }
            val message = error.message ?: "Falha no download."
            DownloadHistoryStore.setFailed(applicationContext, historyId, message)
            Result.failure(workDataOf(KEY_ERROR to message))
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progresso dos downloads em segundo plano"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun foregroundInfo(
        message: String,
        receivedBytes: Long?,
        totalBytes: Long?
    ): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Suporte de Server")
            .setContentText(message)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(
                100,
                if (receivedBytes != null && totalBytes != null && totalBytes > 0L) {
                    ((receivedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                } else {
                    0
                },
                receivedBytes == null || totalBytes == null || totalBytes <= 0L
            )
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun formatBytes(value: Long): String {
        val megabytes = value / (1024.0 * 1024.0)
        return String.format(Locale.getDefault(), "Recebido %.2f MB", megabytes)
    }

    companion object {
        const val KEY_MEDIA_URL = "media_url"
        const val KEY_MODE = "mode"
        const val KEY_FILE_PATH = "file_path"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_ERROR = "error"
        const val KEY_RECEIVED_BYTES = "received_bytes"
        const val KEY_TOTAL_BYTES = "total_bytes"

        private const val CHANNEL_ID = "background_downloads"
        private const val NOTIFICATION_ID = 4102
        private const val NOTIFICATION_UPDATE_INTERVAL_MS = 500L
    }
}
