# Suporte de Server

Aplicativo Android nativo para gerenciar tarefas de mídia autorizada e contribuir voluntariamente com o processamento do servidor.

## Estado atual
Este repositório começa como um esqueleto Android. A primeira etapa estabelece:
- Kotlin + Jetpack Compose;
- fila local persistente por instalação/conta;
- WorkManager para tarefas adiáveis e recuperação após reinício;
- comunicação HTTP com a API, sem credenciais embutidas;
- separação entre tarefas pessoais e tarefas voluntárias.

## Regras de funcionamento
- Cada conta só consulta e altera suas próprias tarefas.
- O servidor é a autoridade da fila global, dos limites e do agendamento.
- O app não deve tentar permanecer vivo à força. Trabalho contínuo deve usar APIs oficiais do Android e notificações visíveis quando necessário.
- O app não implementa extração de vídeos do YouTube nem contorna restrições da plataforma. Integrações futuras devem usar APIs oficiais ou fontes cujo download seja autorizado pelo titular.

## Configuração
Defina a URL da API em `local.properties` como `API_BASE_URL=https://seu-servidor/`. Não coloque tokens ou segredos no repositório.

## Próximas etapas
1. Contrato de autenticação e isolamento por usuário na API.
2. Endpoints de criação/listagem/cancelamento de tarefas.
3. Worker de transferência com retomada e limites de rede/bateria.
4. Testes de concorrência e recuperação.
5. Interface completa para listas e painel de contribuição.
