package br.com.chirusanrestart.suportedserver.net

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DownloadResult(val file: File, val contentType: String)

object ApiDownloader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .build()

    suspend fun download(
        context: Context,
        baseUrl: String,
        apiKey: String,
        mediaUrl: String,
        mode: String,
        onProgress: (Long, Long?) -> Unit = { _, _ -> }
    ): DownloadResult = withContext(Dispatchers.IO) {
        check(WifiOnly.isConnectedToWifi(context)) {
            "Conecte-se ao Wi-Fi antes de iniciar o download."
        }
        require(apiKey.isNotBlank()) { "Configure a chave da API nas configurações." }
        require(mode == "audio" || mode == "video") { "Modo de download inválido." }

        val parsedMediaUrl = java.net.URL(mediaUrl.trim())
        require(parsedMediaUrl.protocol == "https" || parsedMediaUrl.protocol == "http") {
            "Informe uma URL HTTP ou HTTPS válida."
        }
        require(parsedMediaUrl.userInfo == null) { "A URL não pode conter credenciais." }

        val payload = JSONObject()
            .put("url", parsedMediaUrl.toString())
            .put("mode", mode)
            .toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url(baseUrl.trim().trimEnd('/') + "/download")
            .header("X-API-Key", apiKey)
            .header("Accept", "*/*")
            .post(payload)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string().orEmpty()
                val message = try {
                    JSONObject(errorBody).optString("error").ifBlank { "HTTP ${response.code}" }
                } catch (_: Exception) {
                    "HTTP ${response.code}"
                }
                throw IOException("A API recusou o download: $message")
            }

            val body = response.body ?: throw IOException("A API retornou uma resposta vazia.")
            val contentType = body.contentType()?.toString().orEmpty()
            val totalBytes = body.contentLength().takeIf { it > 0L }
            withContext(Dispatchers.Main) { onProgress(0L, totalBytes) }
            if (contentType.startsWith("application/json", ignoreCase = true)) {
                val errorBody = body.string()
                val message = try { JSONObject(errorBody).optString("error") } catch (_: Exception) { "" }
                throw IOException(message.ifBlank { "A API retornou JSON em vez do arquivo." })
            }

            val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "downloads")
            if (!directory.exists() && !directory.mkdirs()) {
                throw IOException("Não foi possível criar a pasta de downloads.")
            }

            val disposition = response.header("Content-Disposition").orEmpty()
            val suggestedName = Regex("filename\\*?=(?:UTF-8''|\")?([^;\"\r\n]+)", RegexOption.IGNORE_CASE)
                .find(disposition)?.groupValues?.getOrNull(1)
                ?.trim()?.trim('"')?.substringAfterLast('/')?.substringAfterLast('\\')
            val safeName = suggestedName
                ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
                ?.take(120)
                ?.takeIf { it.isNotBlank() }
            val extension = if (mode == "audio") "m4a" else "mp4"
            val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val output = File(directory, safeName ?: "download-$timestamp.$extension")

            try {
                body.byteStream().use { input ->
                    output.outputStream().buffered().use { destination ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            destination.write(buffer, 0, count)
                            copied += count
                            withContext(Dispatchers.Main) {
                                onProgress(copied, totalBytes)
                            }
                        }
                        destination.flush()
                    }
                }
            } catch (error: Exception) {
                output.delete()
                throw error
            }

            if (!output.exists() || output.length() == 0L) {
                output.delete()
                throw IOException("A API não entregou um arquivo válido.")
            }
            DownloadResult(output, contentType)
        }
    }
}
