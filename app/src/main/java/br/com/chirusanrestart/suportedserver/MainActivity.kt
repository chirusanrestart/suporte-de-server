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
import androidx.compose.ui.unit.dp
import br.com.chirusanrestart.suportedserver.data.ApiKeyStore
import br.com.chirusanrestart.suportedserver.data.ApiSettingsStore
import br.com.chirusanrestart.suportedserver.net.ApiHealthCheck
import br.com.chirusanrestart.suportedserver.work.TaskScheduler
import kotlinx.coroutines.launch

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
        modifier = Modifier.fillMaxSize().padding(20.dp),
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
                                    downloadMessage = "Download agendado em segundo plano. ID: $workId. Acompanhe pela notificação."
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
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Fila e contribuição", style = MaterialTheme.typography.titleMedium)
                Text("A fila multiusuário e a contribuição em segundo plano ainda dependem da API de tarefas, que não existe no contrato atual.")
            }
        }
        Text("Rede: as chamadas e os downloads do app exigem Wi-Fi.", style = MaterialTheme.typography.bodySmall)
    }
}
