# Documentação Arquitetural — MQTT Chat

## Visão geral

O MQTT Chat é uma aplicação de comunicação entre usuários baseada em MQTT 5. Cada cliente é executado como uma aplicação Java local e utiliza o broker central Mosquitto como intermediário para a troca de mensagens. A comunicação entre os clientes acontece por publicação e assinatura de tópicos MQTT, enquanto o estado da aplicação, como usuários conhecidos, grupos, solicitações e conversas, é mantido localmente em cada cliente.

A arquitetura foi organizada para separar as responsabilidades de interface, regras da aplicação, modelos internos, protocolo e transporte. A interface, construída com a boblioteca JavaFX, interage com uma camada de `services`, que concentram as operações da aplicação e lógica de negócio, manipulando `models` e orquestrando as operações. A comunicação MQTT fica isolada na camada de transporte, responsável por receber publicações (componentes `gateway`), interpretar/converter os payloads e encaminhar os dados para os `services`. No caminho inverso, operações iniciadas pela aplicação são tratadas pela camada de `services` e, caso necessário, convertidas em mensagens MQTT e publicadas pelos `publishers`.

O broker não executa regras de negócio. Sua função é encaminhar publicações aos clientes inscritos, manter mensagens retained quando necessário e preservar sessões MQTT para possibilitar entrega posterior a clientes temporariamente offline.


## Organização do cliente

A arquitetura do cliente é dividida em camadas com responsabilidades bem definidas. A interface é responsável pela interação com o usuário e pela apresentação do estado da aplicação. A camada de aplicação concentra as regras e operações relacionadas a usuários, grupos, solicitações e conversas, mantendo o estado local necessário para o funcionamento do cliente.

A comunicação externa é isolada em uma camada de transporte, responsável por publicar e receber mensagens MQTT. Entre o transporte e a aplicação existe uma representação própria de protocolo, usada somente para descrever os dados que trafegam pela rede. Dessa forma, o formato das mensagens MQTT não se torna parte do modelo interno da aplicação.

Essa separação faz com que cada camada conheça apenas o necessário. A interface trabalha com operações e dados da aplicação, enquanto os detalhes de tópicos, serialização e comunicação com o broker permanecem concentrados no transporte. O fluxo de entrada parte do MQTT, passa pela adaptação do protocolo e chega às regras da aplicação. No sentido contrário, uma ação iniciada pela interface é processada pela aplicação e, quando necessário, transformada em uma publicação MQTT.

### Fluxo da arquitetura

O fluxo de entrada de uma publicação começa no broker Mosquitto. A camada de transporte recebe a publicação do broker, identifica a categoria da mensagem pelo tópico e interpreta o payload de protocolo. Em seguida, os dados relevantes são encaminhados para a camada de aplicação, que atualiza seu estado interno. Quando esse estado muda, a interface passa a apresentar a nova informação ao usuário.

No fluxo de saída, uma ação da interface é processada pela camada de aplicação. Quando essa operação exige comunicação externa, os dados são entregues à camada de transporte, que monta o payload apropriado e publica a mensagem no broker. Dessa forma, as regras da aplicação permanecem independentes dos detalhes de serialização e comunicação MQTT.

Essa organização mantém o domínio da aplicação separado da infraestrutura de comunicação e permite evoluir as funcionalidades de usuários, grupos, solicitações e conversas sem espalhar dependências MQTT por toda a aplicação.

## Comunicação MQTT

O cliente utiliza MQTT 5 com QoS 1 nas principais publicações e subscriptions. A conexão é criada com `Clean Start` desabilitado, reconexão automática habilitada e `Session Expiry Interval` de 86400 segundos. Com isso, a sessão de um cliente pode permanecer armazenada no broker por até 24 horas após sua desconexão. Quando o usuário reconecta utilizando o mesmo Client ID, mensagens QoS 1 destinadas a subscriptions pertencentes a aquela sessão podem ser entregues posteriormente.

O Client ID MQTT é derivado do UUID do usuário conectado. Isso permite associar uma sessão MQTT estável a cada usuário.

Mensagens retained são utilizadas apenas quando o conteúdo representa estado atual e não um evento. Presença dos usuários e a lista global de grupos são exemplos já implementados. Solicitações e mensagens de conversa não são retained, pois representam eventos individuais que não devem permanecer como o último valor de um tópico. Futuramente serão armazenadas localmente por cada cliente para manter histórico, mas por hora não há armazenamento ou retenção.

## Tópicos MQTT e Implementação

Todos os tópicos utilizados pela aplicação possuem o prefixo `mqttchat/v1`.

### Presença

O tópico `mqttchat/v1/control/users/<USER_ID>` é utilizado para presença. Cada usuário publica seu próprio estado nesse tópico e os demais clientes assinam os tópicos dos usuários conhecidos. O payload contém o UUID do usuário e um valor booleano indicando se ele está online. Essas publicações utilizam QoS 1 e são retained, fazendo com que novos assinantes recebam o último estado conhecido daquele usuário.

Formato de payload: 
```json
// mqttchat/v1/control/users/<USER_ID>
{
  "id": "00000000-0000-0000-0000-000000000001",
  "status": "online" // ou "offline"
}
```

Quando um usuário entra no sistema, seu cliente publica uma notificação em `mqttchat/v1/control/users/<USER_ID>`. O payload possui o identificador do usuário e seu estado atual. Quando outro cliente recebe essa publicação, a camada de transporte interpreta a mensagem e encaminha a atualização para a camada de aplicação, que modifica o estado local do usuário. A interface então reflete essa alteração.

Ao encerrar a aplicação de forma normal, o cliente publica o estado offline. Como a publicação é retained, o broker passa a manter esse valor como o último estado conhecido.


### Grupos 

O tópico `mqttchat/v1/control/groups` mantém o estado global conhecido dos grupos. O conteúdo publicado é um snapshot da lista de grupos, contendo para cada grupo seu nome, identificador, líder e membros. A publicação também utiliza QoS 1 e retain. Como existe apenas uma retained message por tópico, uma nova publicação substitui automaticamente o snapshot anterior. Neste sistema, cada cliente se compromete a alterar apenas aquilo que lhe é permitido dentro dessas informações (usuário altera apenas seus próprios grupos).

Formatos de payload: 
```json
// mqttchat/v1/control/groups
[
    {
        "name": "nome_do_grupo",
        "leader": "00000000-0000-0000-0000-000000000001",
        "members": [    // lista com id de cada membro
            "00000000-0000-0000-0000-000000000001",
            "00000000-0000-0000-0000-000000000002"
        ]
    },
    {...}
]
```

O estado global dos grupos é representado por `GroupInformationPayload`. Cada item contém `groupName`, `groupId`, `leaderId` e `membersId`. O `MqttGroupsPublisher` transforma os `GroupModel` locais em payloads de protocolo e publica o snapshot completo em `mqttchat/v1/control/groups`.

Quando outro cliente recebe esse snapshot, a camada de transporte interpreta a mensagem e encaminha os dados para a camada de aplicação, que atualiza a representação local dos grupos. A partir disso, a interface passa a refletir o estado mais recente conhecido pelo cliente.


### Controle

O tópico `mqttchat/v1/control/<USER_ID>` é o canal individual de controle de cada usuário. Ele é utilizado para solicitações de conversa, aceitações, rejeições e solicitações relacionadas a grupos. Cada cliente assina seu próprio tópico individual. Essas mensagens utilizam QoS 1 e não são retained. A entrega para clientes offline depende da sessão persistente mantida pelo broker.

Formatos de payload: 
```json
// Requisição de conversa
// (direcionada ao tópico de controle do solicitado)
{
    "type": "chat_request",
    "from": "00000000-0000-0000-0000-000000000002"
}

// Aceite de Conversa 1x1:
// (devolvida ao tópico de controle do solicitador)
{
    "type": "chat_accept",
    "from": "00000000-0000-0000-0000-000000000001",
    "session_topic": "mqttchat/v1/chat/personal/<UUID_X>_<UUID_Y>_<TIMESTAMP>"
}

// Rejeite de Conversa 1x1:
// (devolvida ao tópico de controle do solicitador)
{
    "type": "chat_reject",
    "from": "00000000-0000-0000-0000-000000000001",
    "session_topic": null
}

// Solicitação de entrada em grupo
// (direcionada ao tópico de controle do administrador)
{
    "type": "group_join_request",
    "from": "00000000-0000-0000-0000-000000000002",
    "groupId": "00000000-0000-0000-0000-000000000003"
}

// Aceite de Entrada em grupo:
// (enviada pelo adiministrador do grupo ao solicitante)

{
    "type": "group_join_accept",
    "from": "00000000-0000-0000-0000-000000000001",
    "session_topic": "mqttchat/v1/chat/group/<UUID_CONVERSA_GRUPO>"
}

// rejeite da entrada em grupo
// (enviada pelo adiministrador ao solicitante)
{
    "type": "group_join_reject",
    "from": "00000000-0000-0000-0000-000000000001",
    "session_topic": null
}
```

Todas as mensagens do tópico individual de controle possuem uma estrutura comum formada por `type`, `requestId`, `from` e `data`. O campo `type` define como o restante do payload deve ser interpretado. Os tipos atualmente definidos são `chat_request`, `chat_accept`, `chat_reject`, `group_join_request`, `group_join_accept` e `group_join_reject`.

Uma solicitação de conversa contém um `requestId`, o usuário de origem e um objeto `data` vazio. Quando a solicitação é aceita, a resposta utiliza o mesmo `requestId` e inclui em `data` o `sessionTopic` criado para a conversa. Em uma rejeição, o mesmo identificador é utilizado, mas não existe tópico de sessão.

Solicitações de entrada em grupo seguem a mesma lógica. O request contém o identificador do grupo em `data`. Uma aceitação inclui tanto o `groupId` quanto o `sessionTopic` associado ao grupo, enquanto uma rejeição mantém apenas o identificador do grupo.

A camada de transporte identifica o tipo da mensagem pelo campo `type`, interpreta o payload correspondente e encaminha apenas os dados necessários para a camada de aplicação. Dessa forma, as regras de negócio não precisam conhecer o formato das mensagens MQTT.

As solicitações recebidas e enviadas são mantidas separadamente no estado local da aplicação. Cada solicitação começa como pendente e pode posteriormente ser marcada como aceita ou rejeitada. O `requestId` é utilizado para relacionar uma resposta à solicitação que a originou.


### Conversas

Os tópicos `mqttchat/v1/chat/personal/<ID>` e `mqttchat/v1/chat/group/<ID>` são destinados às mensagens de conversa. O primeiro é utilizado em conversas individuais e o segundo em grupos. O identificador final separa sessões diferentes e impede que mensagens de conversas distintas compartilhem o mesmo fluxo.

Formato de payload: 
```json
// Payload de envio de mensagens em grupo e pessoal
{
    "from": "00000000-0000-0000-0000-000000000001",
    "text": "Conteúdo da mensagem...",
    "timestamp": "2026-10-01T14:30:00Z"
}
```

Mensagens de conversa utilizam `ChatMessagePayload`, que contém o UUID do remetente, o texto e o instante de envio. No fluxo de entrada, o `MqttChatGateway` desserializa o payload e encaminha os dados ao `ChatService`. No fluxo de saída, o gateway monta o payload e publica no tópico da conversa.

Uma conversa individual é criada após o aceite de uma solicitação de chat. O cliente que aceita gera um tópico de sessão e envia esse valor no `chat_accept`. O solicitante recebe a confirmação, associa o tópico à solicitação aceita e registra a nova conversa localmente.

A estrutura para mensagens em grupo utiliza a mesma separação conceitual, mas os tópicos pertencem à árvore `mqttchat/v1/chat/group`.
