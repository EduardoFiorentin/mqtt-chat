# Documentação Arquitetural — MQTT Chat

> **Universidade Federal da Fronteira Sul** <br> TÓPICOS ESPECIAIS EM COMPUTAÇÃO XIII <br> **Discente**: Eduardo Fiorentin

<!-- > **Sistema ainda em desenvolvimento. Parte das funcionalidades descritas ainda não foram implementadas, e algumas funcionalidades previstas não foram descritas aqui.** -->

## Visão geral

Esta é uma aplicação de comunicação entre usuários baseada em MQTT 5. Cada cliente é executado como uma aplicação Java local e utiliza um broker Mosquitto central como intermediário para a troca de mensagens. A comunicação entre os clientes ocorre por publicação e assinatura de tópicos MQTT, enquanto informações como usuários conhecidos, grupos, solicitações e conversas são mantidas localmente por cada cliente.

A arquitetura foi construída pensando em separar a interface, as regras da aplicação, os modelos internos, o protocolo de comunicação e o transporte MQTT. A interface, construída com JavaFX, interage com a camada de aplicação, responsável por concentrar as regras de negócio e estado da aplicação, e coordenar as operações do cliente. A comunicação MQTT permanece isolada na camada de transporte, que recebe publicações, interpreta os payloads e encaminha os dados para a aplicação. No sentido contrário, operações que exigem comunicação externa são convertidas em mensagens MQTT e publicadas no broker.

O broker não se preocupa com regras de negócio. Sua função é distribuir publicações aos clientes inscritos, manter mensagens retained quando necessário e preservar sessões MQTT para permitir a entrega posterior de determinadas mensagens a clientes temporariamente desconectados.

## Organização do cliente

A arquitetura do cliente é dividida em camadas com responsabilidades bem definidas. A interface é responsável pela interação com o usuário e pela apresentação do estado da aplicação. A camada de aplicação concentra as operações relacionadas a usuários, grupos, solicitações e conversas, mantendo o estado local necessário para o funcionamento do cliente.

A comunicação externa é isolada em uma camada de transporte. Entre o transporte e a aplicação existe uma representação própria do protocolo, utilizada somente para descrever os dados que trafegam pela rede. Dessa forma, o formato das mensagens MQTT não se torna parte do modelo interno da aplicação.

Essa separação faz com que cada parte do sistema conheça apenas o necessário. A interface trabalha com operações e dados da aplicação, enquanto tópicos, serialização e comunicação com o broker permanecem concentrados no transporte.

O esquema abaixo mostra a estrutura de pacotes utilizada para esta separação, assim como suas principais classes: 

```txt
br.edu.mqttchat.client
├── app
│   ├── App.java                  // Composição das dependências
│   ├── MqttChatClientApp.java    // Inicialização e ciclo de vida JavaFX
│   └── SceneNavigator.java      // Navegação e montagem das telas
│
├── model                         // Modelos e estado local da aplicação
│
├── protocol
│   ├── models                    // Payloads do protocolo MQTT
│   └── topics
│       └── MqttTopic.java        // Definição dos tópicos MQTT
│
├── service                       // Regras e operações da aplicação
│   ├── ChatService.java          // Conversas e mensagens
│   ├── GroupService.java         // Gerenciamento de grupos
│   ├── RequestService.java       // Solicitações entre usuários
│   ├── UserService.java          // Usuários e presença
│   ├── ConnectionService.java    // Estado da conexão MQTT
│   └── PersistenceService.java   // Recuperação e salvamento do histórico
│
├── persistence
│   └── FileConversationStore.java // Leitura e escrita do histórico em JSON
│
├── transport                     // Comunicação MQTT
│   ├── MqttGateway.java          // Conexão, reconexão e assinaturas
│   ├── MessageDispatcher.java    // Distribuição de mensagens recebidas
│   ├── gateways                  // Recebimento e tratamento de payloads
│   └── publishers                // Serialização e publicação de mensagens
│
└── ui                            // Interface JavaFX
    ├── Feedback.java             // Apresentação de erros
    ├── screens                   // Telas
    ├── panels                    // Painéis
    └── navigation                // Componentes de navegação
```

### Fluxo da arquitetura

No fluxo de entrada, uma publicação chega ao cliente pelo broker. A camada de transporte identifica a categoria da mensagem a partir do tópico, interpreta o payload e encaminha os dados relevantes para a camada de aplicação. A aplicação então atualiza seu estado local e a interface e, por meio de um sistema de monitoramento reativo, passa a refletir a nova informação na interface.

No fluxo de saída, uma ação da interface é processada pela camada de aplicação. Quando essa operação exige comunicação com outro cliente, os dados são entregues à camada de transporte, que monta o payload correspondente e publica a mensagem no tópico adequado.

O diagrama abaixo apresenta o fluxo de informações dentro da arquitetura descrita:

![Texto alternativo](docs/mqtt-chat.svg)

Essa organização mantém as regras da aplicação independentes dos detalhes de comunicação MQTT e facilita a evolução das funcionalidades sem espalhar dependências de transporte pelo restante do sistema.

## Comunicação MQTT

O cliente utiliza MQTT 5 com QoS 1 nas principais publicações e assinaturas. A conexão é configurada com `Clean Start` desabilitado, reconexão automática e `Session Expiry Interval` de 86400 segundos. Com isso, uma sessão pode permanecer no broker por até 24 horas após a desconexão. Quando o cliente retorna utilizando o mesmo Client ID, mensagens QoS 1 destinadas a assinaturas preservadas naquela sessão podem ser entregues posteriormente.

O Client ID MQTT é derivado do UUID do usuário conectado, permitindo associar uma sessão MQTT estável a cada usuário.

Mensagens retained são utilizadas quando a publicação representa o estado atual de alguma informação, e não um evento. A presença dos usuários e o snapshot dos grupos utilizam esse mecanismo. Solicitações e mensagens de conversa não são retained, pois cada publicação representa um evento individual.

## Tópicos MQTT e implementação

Todos os tópicos utilizados pela aplicação possuem o prefixo `mqttchat/v1`. A partir dele, os tópicos são separados entre controle e conversação.

### Presença

O tópico `mqttchat/v1/control/users/<USER_ID>` é utilizado para divulgar o estado de presença de um usuário. Cada cliente publica seu próprio estado e assina os tópicos dos usuários conhecidos. A publicação utiliza QoS 1 e retain, fazendo com que o broker mantenha apenas o estado mais recente de cada usuário.

O payload possui o seguinte formato:

```json
{
  "id": "00000000-0000-0000-0000-000000000001",
  "status": true
}
```

Quando uma publicação de presença é recebida, a camada de transporte interpreta o payload e encaminha a atualização para a aplicação. Ao encerrar normalmente, o cliente publica `status: false`, substituindo a retained message anterior.

### Grupos

O tópico `mqttchat/v1/control/groups` mantém um snapshot dos grupos conhecidos pelo sistema. Cada grupo informa seu identificador, nome, líder e membros. A publicação utiliza QoS 1 e retain, portanto cada nova versão do snapshot substitui a anterior.

O líder de um grupo é responsável pelas alterações em sua composição. Os demais clientes utilizam as informações publicadas para atualizar sua representação local dos grupos.

A implementação atual assume que os usuários são concientes e não alteram dados que não correspondem ao seu domínio.

O payload par aesta funcionalidade é uma lista no seguinte formato:

```json
[
  {
    "groupName": "redes",
    "groupId": "10000000-0000-0000-0000-000000000001",
    "leaderId": "00000000-0000-0000-0000-000000000001",
    "membersId": [
      "00000000-0000-0000-0000-000000000001",
      "00000000-0000-0000-0000-000000000002"
    ],
    "conversationId": "20000000-0000-0000-0000-000000000001"
  }
]
```

Quando o snapshot é recebido, a camada de transporte interpreta os dados e a aplicação substitui sua visão local dos grupos pelo estado mais recente.

### Controle

O tópico `mqttchat/v1/control/<USER_ID>` é o canal individual de controle de cada usuário. Ele é utilizado para envio de solicitações e respostas relacionadas a operações de primeiro contato para conversa ou participação em grupos. Cada cliente assina seu próprio tópico de controle, e os outros clientes apenas publicam nos tópicos de controle de outros.

Essas mensagens utilizam QoS 1 e não são retained. Quando o usuário já possui uma sessão MQTT persistente, o broker pode manter publicações destinadas a essa assinatura durante uma desconexão temporária.

As mensagens de controle seguem uma estrutura comum composta por `type`, `requestId`, `from` e `data`. O `requestId` identifica a solicitação e é reutilizado nas respostas para permitir a correlação entre um request e seu respectiva aceitação ou rejeição. O campo `data` contém apenas as informações específicas de cada operação.

Os formatos utilizados são:

```json
// Solicitação de conversa

{
  "type": "chat_request",
  "requestId": "6d99e670-14bb-4b80-8659-a9e4ef23bb11",
  "from": "00000000-0000-0000-0000-000000000001",
  "data": {}
}

// Aceite de conversa

{
  "type": "chat_accept",
  "requestId": "6d99e670-14bb-4b80-8659-a9e4ef23bb11",
  "from": "00000000-0000-0000-0000-000000000002",
  "data": {
    "sessionTopic": "mqttchat/v1/chat/personal/30000000-0000-0000-0000-000000000001"
  }
}

// Rejeição de conversa

{
  "type": "chat_reject",
  "requestId": "6d99e670-14bb-4b80-8659-a9e4ef23bb11",
  "from": "00000000-0000-0000-0000-000000000002",
  "data": {}
}

// Operações relacionadas a conversas em grupo

// Solicitação de entrada em grupo

{
  "type": "group_join_request",
  "requestId": "8f040cca-3b04-46cb-8787-734205af66c7",
  "from": "00000000-0000-0000-0000-000000000002",
  "data": {
    "groupId": "10000000-0000-0000-0000-000000000001"
  }
}

// Aceite de entrada em grupo

{
  "type": "group_join_accept",
  "requestId": "8f040cca-3b04-46cb-8787-734205af66c7",
  "from": "00000000-0000-0000-0000-000000000001",
  "data": {
    "groupId": "10000000-0000-0000-0000-000000000001",
    "sessionTopic": "mqttchat/v1/chat/group/20000000-0000-0000-0000-000000000001"
  }
}

// Rejeição de entrada em grupo

{
  "type": "group_join_reject",
  "requestId": "8f040cca-3b04-46cb-8787-734205af66c7",
  "from": "00000000-0000-0000-0000-000000000001",
  "data": {
    "groupId": "10000000-0000-0000-0000-000000000001"
  }
}

```

As solicitações recebidas e enviadas são mantidas separadamente no estado local da aplicação. Uma solicitação começa como pendente e pode posteriormente ser marcada como aceita ou rejeitada. O mesmo `requestId` permite identificar qual solicitação deve ser atualizada quando uma resposta é recebida.

### Conversas

Os tópicos `mqttchat/v1/chat/personal/<ID>` e `mqttchat/v1/chat/group/<ID>` são destinados ao tráfego das conversas. O primeiro representa sessões individuais e o segundo sessões de grupo. O identificador final diferencia sessões distintas.

As mensagens de conversa possuem o remetente, o conteúdo e o instante de envio:

```json
// O mesmo formato é utilizado para mensagens individuais e em grupo. A distinção ocorre pelo tópico MQTT no qual a mensagem é publicada.
{
  "messageId": "4dce64e1-0db3-4790-851c-4b80a532e5da",
  "from": "00000000-0000-0000-0000-000000000001",
  "text": "Conteúdo da mensagem...",
  "timestamp": "2026-11-09T14:30:00Z"
}
```

Em uma conversa individual, a sessão é estabelecida após o aceite de uma solicitação. O usuário que aceita informa ao solicitante o tópico da sessão, que passa a ser utilizado pelos participantes para a troca de mensagens. Em grupos, o mesmo princípio é aplicado utilizando a árvore de tópicos destinada às conversas de grupo.