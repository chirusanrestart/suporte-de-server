# Suporte de Server

Aplicativo Android nativo para gerenciar tarefas de mídia autorizada e contribuir voluntariamente com o processamento do servidor.

## Estado atual
- Kotlin + Jetpack Compose.
- Room para persistência local das tarefas.
- DataStore Preferences para salvar a URL da API no armazenamento privado do app.
- URL inicial preenchida com https://melissa-api-server.hostless.app; o usuário pode alterar e salvar outra URL na tela inicial.
- WorkManager para tarefas adiáveis e recuperação após reinício.
- Tarefas em segundo plano exigem rede não tarifada e o worker confirma transporte Wi-Fi, sem executar em dados móveis.
- Adaptador Python de servidor em server/downloader para uma única tentativa normal com yt-dlp, condicionado à autorização para baixar/processar a fonte. Ainda não está conectado a um backend funcional.

## Regras de funcionamento
- Cada conta só consulta e altera suas próprias tarefas.
- O servidor é a autoridade da fila global, dos limites e do agendamento.
- O app não deve tentar permanecer vivo à força. Trabalho contínuo deve usar APIs oficiais do Android e notificações visíveis quando necessário.
- O adaptador yt-dlp não configura cookies, proxies, credenciais externas ou opções para contornar restrições. Se a tentativa falhar, a tarefa deve ser marcada como falha e a fila deve seguir.
- Só aceitar fontes e operações cujo download/processamento seja autorizado pelo titular.

## Build
O workflow Android Build usa Java 17 e Gradle 8.9, executa assembleDebug e publica o APK como artefato do GitHub Actions.

## Próximas etapas
1. Implementar o backend de autenticação e isolamento por usuário.
2. Conectar o adaptador downloader ao worker da fila no servidor.
3. Implementar endpoints de criação/listagem/cancelamento de tarefas.
4. Implementar transferência com retomada e limites de rede/bateria.
5. Testar concorrência, falhas e recuperação.
6. Completar a interface de listas e painel de contribuição.
