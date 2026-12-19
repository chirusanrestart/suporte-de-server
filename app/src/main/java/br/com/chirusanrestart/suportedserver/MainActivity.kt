package br.com.chirusanrestart.suportedserver

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.work.WorkManager
import br.com.chirusanrestart.suportedserver.data.ApiKeyStore
import br.com.chirusanrestart.suportedserver.data.ApiSettingsStore
import br.com.chirusanrestart.suportedserver.data.DownloadHistoryEntity
import br.com.chirusanrestart.suportedserver.data.DownloadHistoryStore
import br.com.chirusanrestart.suportedserver.net.ApiHealthCheck
import br.com.chirusanrestart.suportedserver.work.TaskScheduler
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (
            Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HomeScreen()
                }
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    val context = LocalContext.current
    val savedUrl by ApiSettingsStore.apiBaseUrl(context)
        .collectAsState(initial = ApiSettingsStore.DEFAULT_API_URL)
    val savedApiKey by ApiKeyStore.apiKey(context).collectAsState(initial = "")
    val history by DownloadHistoryStore.observeAll(context).collectAsState(initial = emptyList())
    var apiUrl by remember(savedUrl) { mutableStateOf(savedUrl) }
    var apiKey by remember(savedApiKey) { mutableStateOf(savedApiKey) }
    var mediaUrl by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("video") }
    var saveMessage by remember { mutableStateOf("Endereço padrão carregado.") }
    var connectionMessage by remember { mutableStateOf("Conexão ainda não testada.") }
    var downloadMessage by remember { mutableStateOf("Pronto para receber um link.") }
    var checkingConnection by remember { mutableStateOf(false) }
    var schedulingDownload by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Suporte de Server", style = MaterialTheme.typography.headlineMedium)
        Text("Downloads autorizados e processamento pelo servidor.")

        Card {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Conexão com a API", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = apiUrl,
                    onValueChange = { apiUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Endereço da API") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Chave da API (X-API-Key)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        val parsed = Uri.parse(apiUrl.trim())
                        val valid = parsed.host?.isNotBlank() == true &&
                            (parsed.scheme == "https" || parsed.scheme == "http")
                        if (!valid) {
                            saveMessage = "Endereço inválido. Use http:// ou https://."
                        } else {
                            scope.launch {
                                ApiSettingsStore.saveApiBaseUrl(context, apiUrl)
                                ApiKeyStore.saveApiKey(context, apiKey)
                                saveMessage = "Endereço e chave salvos neste dispositivo."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Salvar configuração")
                }
                Text(saveMessage, style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = {
                        val parsed = Uri.parse(apiUrl.trim())
                        val valid = parsed.host?.isNotBlank() == true &&
                            (parsed.scheme == "https" || parsed.scheme == "http")
                        if (!valid) {
                            connectionMessage = "Endereço inválido. Use HTTP ou HTTPS."
                        } else {
                            checkingConnection = true
                            connectionMessage = "Testando conexão pelo Wi-Fi..."
                            scope.launch {
                                connectionMessage = ApiHealthCheck.check(context, apiUrl)
                                checkingConnection = false
                            }
                        }
                    },
                    enabled = !checkingConnection,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (checkingConnection) "Testando..." else "Testar conexão")
                }
                Text(connectionMessage, style = MaterialTheme.typography.bodySmall)
                Text(
                    "A chave é protegida com Android Keystore e fica armazenada localmente.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Card {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Novo download", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = mediaUrl,
                    onValueChange = { mediaUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Link da mídia") },
                    placeholder = { Text("https://...") },
                    singleLine = true
                )
                Text("Formato")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { selectedMode = "video" },
                        enabled = selectedMode != "video"
                    ) { Text("Vídeo") }
                    Button(
                        onClick = { selectedMode = "audio" },
                        enabled = selectedMode != "audio"
                    ) { Text("Áudio") }
                }
                Button(
                    onClick = {
                        val parsed = Uri.parse(mediaUrl.trim())
                        if (parsed.host.isNullOrBlank() ||
                            (parsed.scheme != "https" && parsed.scheme != "http")) {
                            downloadMessage = "Informe um link HTTP ou HTTPS válido."
                        } else if (apiKey.isBlank()) {
                            downloadMessage = "Configure a chave X-API-Key nas configurações primeiro."
                        } else {
                            schedulingDownload = true
                            downloadMessage = "Salvando configuração e preparando a tarefa..."
                            scope.launch {
                                try {
                                    ApiSettingsStore.saveApiBaseUrl(context, apiUrl)
                                    ApiKeyStore.saveApiKey(context, apiKey)
                                    val workId = TaskScheduler.scheduleDownload(
                                        context = context,
                                        mediaUrl = mediaUrl,
                                        mode = selectedMode
                                    )
                                    downloadMessage = "Download agendado. ID: $workId."
                                    mediaUrl = ""
                                } catch (error: Exception) {
                                    downloadMessage = error.message ?: "Não foi possível agendar o download."
                                } finally {
                                    schedulingDownload = false
                                }
                            }
                        }
                    },
                    enabled = !schedulingDownload,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (schedulingDownload) "Agendando..." else "Iniciar download")
                }
                Text(downloadMessage, style = MaterialTheme.typography.bodySmall)
                Text(
                    "O download continua em segundo plano com notificação. A transferência exige Wi-Fi. Use apenas mídias que você tem autorização para baixar.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Card {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Histórico de downloads", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Os registros ficam salvos localmente mesmo depois de fechar o app.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (history.isEmpty()) {
                    Text("Nenhum download registrado ainda.")
                } else {
                    history.forEach { item ->
                        DownloadHistoryCard(
                            item = item,
                            onCancel = {
                                scope.launch {
                                    DownloadHistoryStore.setCancelled(context, item.id)
                                    runCatching {
                                        WorkManager.getInstance(context)
                                            .cancelWorkById(UUID.fromString(item.id))
                                    }
                                }
                            },
                            onRetry = {
                                scope.launch {
                                    try {
                                        val newId = TaskScheduler.scheduleDownload(
                                            context,
                                            item.mediaUrl,
                                            item.mode
                                        )
                                        downloadMessage = "Nova tentativa agendada. ID: $newId."
                                    } catch (error: Exception) {
                                        downloadMessage = error.message ?: "Não foi possível repetir o download."
                                    }
                                }
                            },
                            onDelete = {
                                scope.launch { DownloadHistoryStore.delete(context, item.id) }
                            }
                        )
                    }
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Fila e contribuição", style = MaterialTheme.typography.titleMedium)
                Text("A fila multiusuário e a contribuição em segundo plano ainda dependem da API de tarefas, que não existe no contrato atual.")
            }
        }
        Text("Rede: as chamadas e os downloads do app exigem Wi-Fi.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DownloadHistoryCard(
    item: DownloadHistoryEntity,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val active = item.status == "QUEUED" || item.status == "RUNNING" || item.status == "WAITING_WIFI"
    val statusLabel = when (item.status) {
        "QUEUED" -> "Na fila"
        "RUNNING" -> "Baixando"
        "WAITING_WIFI" -> "Aguardando Wi-Fi"
        "COMPLETED" -> "Concluído"
        "FAILED" -> "Falhou"
        "CANCELLED" -> "Cancelado"
        else -> item.status
    }
    val progressText = if (item.totalBytes != null && item.totalBytes > 0L) {
        val percent = ((item.receivedBytes * 100L) / item.totalBytes).coerceIn(0L, 100L)
        "$percent% • ${formatBytes(item.receivedBytes)} / ${formatBytes(item.totalBytes)}"
    } else if (item.receivedBytes > 0L) {
        formatBytes(item.receivedBytes)
    } else {
        "Progresso ainda não disponível"
    }

    Card {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(statusLabel, style = MaterialTheme.typography.titleSmall)
            Text(
                item.mediaUrl,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(if (item.mode == "audio") "Áudio" else "Vídeo", style = MaterialTheme.typography.bodySmall)
            if (active) Text(progressText, style = MaterialTheme.typography.bodySmall)
            item.fileName?.let { Text("Arquivo: $it", style = MaterialTheme.typography.bodySmall) }
            item.errorMessage?.let { Text("Erro: $it", style = MaterialTheme.typography.bodySmall) }
            if (active) {
                Button(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancelar download")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.status == "FAILED" || item.status == "CANCELLED") {
                        Button(onClick = onRetry) { Text("Tentar novamente") }
                    }
                    Button(onClick = onDelete) { Text("Remover") }
                }
            }
        }
    }
}

private fun formatBytes(value: Long): String {
    val megabytes = value / (1024.0 * 1024.0)
    return String.format(Locale.getDefault(), "%.2f MB", megabytes)
}
