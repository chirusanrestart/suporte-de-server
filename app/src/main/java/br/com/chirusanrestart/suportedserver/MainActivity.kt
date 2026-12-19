package br.com.chirusanrestart.suportedserver

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import br.com.chirusanrestart.suportedserver.data.ApiSettingsStore
import br.com.chirusanrestart.suportedserver.net.ApiHealthCheck
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    var apiUrl by remember(savedUrl) { mutableStateOf(savedUrl) }
    var saveMessage by remember { mutableStateOf("Endereço padrão carregado.") }
    var connectionMessage by remember { mutableStateOf("Conexão ainda não testada.") }
    var checkingConnection by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Suporte de Server", style = MaterialTheme.typography.headlineMedium)
        Text("Gerencie suas tarefas e acompanhe sua contribuição.")

        Card {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Configuração da API", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = apiUrl,
                    onValueChange = { apiUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Endereço da API") },
                    placeholder = { Text("https://seu-servidor.com") },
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
                                saveMessage = "Endereço salvo neste dispositivo."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Salvar endereço")
                }
                Text(saveMessage, style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = {
                        val parsed = Uri.parse(apiUrl.trim())
                        val valid = parsed.host?.isNotBlank() == true &&
                            (parsed.scheme == "https" || parsed.scheme == "http")
                        if (!valid) {
                            connectionMessage = "Endereço inválido. Salve um endereço HTTP ou HTTPS."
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
                    "O endereço fica salvo localmente no armazenamento privado do app.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Minhas tarefas", style = MaterialTheme.typography.titleMedium)
                Text("A fila pessoal aparecerá aqui quando a API estiver conectada.")
            }
        }
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Contribuição voluntária", style = MaterialTheme.typography.titleMedium)
                Text("O processamento em segundo plano será ativado somente após consentimento.")
            }
        }
        Text("Rede: tarefas em segundo plano somente por Wi-Fi.", style = MaterialTheme.typography.bodySmall)
    }
}
