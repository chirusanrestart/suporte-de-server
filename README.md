# Suporte de Server

Aplicativo Android nativo para gerenciar tarefas de mídia autorizada e contribuir voluntariamente com o processamento do servidor.

## Estado atual
Este repositório começa como um esqueleto Android. A primeira etapa estabelece:
- Kotlin + Jetpack Compose;
- fila local persistente por instalação/conta;
- WorkManager para tarefas adiáveis e recuperação após reinício;
- comunicação HTTP com a API, sem credenciais embutidas;
- separação entre tarefas pessoais e tarefas voluntárias.

Também existe um primeiro adaptador Python de servidor em server/downloader, que faz uma única tentativa normal com yt-dlp para fontes cujo download foi autorizado pelo titular. Ele ainda não está conectado a uma API de backend.

## Regras de funcionamento
- Cada conta só consulta e altera suas próprias tarefas.
- O servidor é a autoridade da fila global, dos limites e do agendamento.
- O app não deve tentar permanecer vivo à força. Trabalho contínuo deve usar APIs oficiais do Android e notificações visíveis quando necessário.
- O adaptador yt-dlp não configura cookies, proxies, credenciais externas ou opções para contornar restrições. Se a tentativa falhar, a tarefa deve ser marcada como falha e a fila deve seguir.
- Só aceitar fontes e operações cujo download/processamento seja autorizado pelo titular.

## Configuração
Defina a URL da API em local.properties como API_BASE_URL=https://seu-servidor/. Não coloque tokens ou segredos no repositório.

## Próximas etapas
1. Implementar o backend de autenticação e isolamento por usuário.
2. Conectar o adaptador downloader ao worker da fila no servidor.
3. Implementar endpoints de criação/listagem/cancelamento de tarefas.
4. Implementar transferência com retomada e limites de rede/bateria.
5. Testar concorrência, falhas e recuperação.
6. Completar a interface de listas e painel de contribuição.
