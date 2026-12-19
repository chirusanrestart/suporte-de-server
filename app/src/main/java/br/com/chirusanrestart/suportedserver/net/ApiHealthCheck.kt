package br.com.chirusanrestart.suportedserver.net

import android.content.Context
import br.com.chirusanrestart.suportedserver.net.WifiOnly
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

object ApiHealthCheck {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun check(context: Context, baseUrl: String): String =
        withContext(Dispatchers.IO) {
            if (!WifiOnly.isConnectedToWifi(context)) {
                return@withContext "Conecte-se ao Wi-Fi para testar a API."
            }

            val healthUrl = "${baseUrl.trim().trimEnd('/')}/health"
            val request = Request.Builder()
                .url(healthUrl)
                .get()
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        "API online. HTTP ${response.code}."
                    } else {
                        "Servidor respondeu com HTTP ${response.code}."
                    }
                }
            } catch (_: IOException) {
                "Não foi possível alcançar a API. Verifique o endereço e o servidor."
            } catch (_: IllegalArgumentException) {
                "Endereço da API inválido."
            }
        }
}
