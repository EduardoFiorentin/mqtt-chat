# mqtt-chat

## Descrição do projeto e arquitetura proposta

O `mqtt-chat` é um projeto acadêmico cujo objetivo é desenvolver uma aplicação de bate-papo baseada exclusivamente no protocolo MQTT para a comunicação entre os componentes da aplicação. O sistema será executado em Linux e utilizará uma implementação do Eclipse Paho compatível com a linguagem escolhida para o cliente.

A proposta busca atender integralmente aos requisitos formais do trabalho e, ao mesmo tempo, utilizar o projeto como laboratório para estudar MQTT 5, comunicação Publish/Subscribe, concorrência, roteamento de mensagens, interfaces de terminal e, como extensão, criptografia ponta a ponta.

A descrição oficial altera de maneira importante a arquitetura considerada inicialmente. O enunciado define explicitamente tópicos de controle por usuário, um domínio de controle para estado dos usuários, um domínio de controle para informações dos grupos e uma negociação direta de sessões entre clientes. Além disso, é permitido assumir que os usuários conhecem previamente os identificadores dos demais participantes.

Com isso, um backend central, PostgreSQL e uma camada própria de cadastro, pesquisa e autenticação deixam de ser necessários para cumprir o trabalho. A arquitetura pode ser menor, descentralizada e mais alinhada ao próprio modelo Publish/Subscribe.

O núcleo do sistema passa a ser formado por clientes independentes conectados diretamente a uma instância do Eclipse Mosquitto. O broker será responsável pelo roteamento das mensagens, subscriptions e persistência necessária para clientes temporariamente offline.

A interface será uma aplicação de terminal interativa, ou TUI. A linguagem ainda não precisa ser congelada: Python + Textual + Paho Python é uma candidata forte, enquanto C++ + FTXUI + Paho C++ permanece uma alternativa válida. A arquitetura é independente dessa escolha.

## Arquitetura geral

```text
                    +-------------------------+
                    |   Eclipse Mosquitto     |
                    |       MQTT Broker       |
                    |                         |
                    | USERS / GROUPS          |
                    | *_Control               |
                    | conversation topics     |
                    +-----------+-------------+
                                |
                   MQTT / Paho  |
                 +--------------+--------------+
                 |                             |
        +--------+---------+          +--------+---------+
        | Cliente Alice    |          | Cliente Bob      |
        | TUI              |          | TUI              |
        | Paho MQTT        |          | Paho MQTT        |
        | Dispatcher       |          | Dispatcher       |
        | Estado local     |          | Estado local     |
        +------------------+          +------------------+
```

Não haverá comunicação REST ou outro protocolo auxiliar entre componentes. Todas as interações distribuídas serão representadas por publicação e assinatura de tópicos MQTT.

## Adequação da arquitetura anterior

O serviço central anteriormente planejado deixa de fazer parte da arquitetura-base. Registro, login, pesquisa centralizada de usuários e PostgreSQL resolviam problemas que o enunciado deliberadamente simplifica.

O dispatcher próprio continua sendo uma parte importante da proposta, mas passa a existir em cada cliente. O Paho entrega uma mensagem recebida ao dispatcher, que identifica seu tópico e tipo e a encaminha para o handler correspondente.

A E2EE também permanece como uma extensão planejada, mas somente depois das funcionalidades obrigatórias. Ela poderá aproveitar a própria negociação de sessões para troca das chaves públicas.

## Identidade

Cada participante possui um ID único, conhecido previamente pelos demais usuários.

O ID identifica a instância da aplicação, seu tópico individual de controle e aparece nas mensagens do protocolo. Sempre que possível, poderá também ser utilizado como base para o `clientId` MQTT.

Não haverá cadastro central no MVP. A unicidade é uma pré-condição da execução do sistema.

## Canal individual de controle

Cada usuário possui:

```text
<ID>_Control
```

Por exemplo:

```text
alice_Control
bob_Control
```

Cada cliente assina seu próprio tópico de controle. Outros usuários podem publicar nele para iniciar operações direcionadas, mas não devem utilizá-lo para consumir as mensagens destinadas ao proprietário.

Esse canal transportará eventos como:

* solicitação de conversa;
* aceitação ou rejeição;
* solicitação de entrada em grupo;
* resposta do líder;
* futuramente, material necessário à negociação E2EE.

## Negociação de conversa privada

Se Bob deseja conversar com Alice, publica uma solicitação em:

```text
alice_Control
```

Alice recebe a requisição através de seu dispatcher e pode aceitá-la ou rejeitá-la.

Ao aceitar, Alice cria um identificador único para a nova sessão. Uma convenção adequada é:

```text
alice_bob_<timestamp>
```

O próprio identificador será utilizado como tópico MQTT da conversa.

Alice publica então em:

```text
bob_Control
```

uma confirmação contendo o tópico criado.

Os dois clientes realizam subscription nesse tópico e passam a utilizá-lo para a comunicação.

Uma requisição pode assumir a forma:

```json
{
  "version": 1,
  "type": "conversation_request",
  "requestId": "uuid",
  "from": "bob",
  "timestamp": 1787869200123
}
```

E a aceitação:

```json
{
  "version": 1,
  "type": "conversation_accepted",
  "requestId": "uuid",
  "from": "alice",
  "sessionTopic": "alice_bob_1787869200123",
  "timestamp": 1787869200450
}
```

O `requestId` permite correlacionar solicitação e resposta.

## Dispatcher

O dispatcher será uma abstração própria do projeto.

O callback do Paho deve fazer o mínimo necessário e encaminhar a publicação recebida para esse componente. O dispatcher analisa tópico e tipo da mensagem e chama o handler adequado.

A arquitetura conceitual será:

```text
Paho
  ↓
MQTT callback
  ↓
Dispatcher
  ↓
Handler
  ↓
Application Service
  ↓
Estado local / TUI
```

Handlers poderão existir para eventos como:

```text
UserStatusHandler
ConversationRequestHandler
ConversationAcceptedHandler
GroupInfoHandler
GroupJoinRequestHandler
PrivateMessageHandler
GroupMessageHandler
```

Essa estrutura permitirá estudar roteamento, concorrência, filas internas e separação de responsabilidades sem depender de frameworks.

## Estado dos usuários

O domínio `USERS` será responsável pela presença dos participantes.

Uma implementação tecnicamente interessante é utilizar:

```text
USERS/<ID>
```

como:

```text
USERS/alice
USERS/bob
```

e todos os clientes assinam:

```text
USERS/+
```

Ao iniciar, Alice publica seu estado:

```json
{
  "version": 1,
  "id": "alice",
  "status": "online",
  "timestamp": 1787869200123
}
```

Antes de encerrar normalmente, publica `offline`.

Cada tópico de usuário pode utilizar retained message, permitindo que novos clientes recuperem imediatamente o último estado conhecido.

Last Will também poderá ser utilizado como melhoria para publicar `offline` caso o cliente morra sem conseguir realizar o encerramento normal.

Caso o professor interprete `USERS` como a exigência de utilizar literalmente apenas o tópico exato `USERS`, a estrutura poderá ser ajustada. Entretanto, `USERS/<ID>` preserva o namespace exigido e resolve de maneira mais adequada a retenção independente do estado de cada usuário.

## Grupos

As informações dos grupos serão publicadas sob o domínio `GROUPS`.

Uma organização proposta é:

```text
GROUPS/<groupId>
```

Cada cliente pode assinar:

```text
GROUPS/+
```

A descrição de um grupo contém:

```json
{
  "version": 1,
  "groupId": "00000000-0000-0000-0000-000000000003",
  "name": "Redes",
  "leader": "00000000-0000-0000-0000-000000000001",
  "members": [
    "00000000-0000-0000-0000-000000000001",
    "00000000-0000-0000-0000-000000000002",
    "00000000-0000-0000-0000-000000000004"
  ],
  "updatedAt": 1787869200123
}
```

Essas informações podem ser retained, permitindo reconstruir a lista de grupos ao conectar.

## Criação de grupo

Se o grupo ainda não existe, seu criador torna-se automaticamente líder.

O cliente cria a estrutura inicial do grupo e publica seu estado em:

```text
GROUPS/<groupId>
```

com o criador simultaneamente como líder e primeiro membro.

## Entrada em grupos

Para ingressar em um grupo, o usuário consulta sua descrição e identifica o líder.

Se Alice lidera um grupo e Bob deseja entrar, Bob publica uma solicitação em:

```text
alice_Control
```

Alice aceita ou rejeita.

Caso aceite, atualiza a lista de membros e publica uma nova versão do estado do grupo em:

```text
GROUPS/<groupId>
```

Assim, a autoridade sobre membership está distribuída e pertence ao líder, sem exigir servidor central.

## Comunicação em grupo

Cada grupo terá também um tópico para mensagens:

```text
GROUPS/<groupId>/messages
```

Seus membros fazem subscription nesse tópico e publicam mensagens nele.

Como o requisito oficial exige persistência de dados para usuários offline sem restringir essa exigência somente às conversas privadas, a implementação deverá considerar sessões persistentes também para os tópicos de grupo.

## Persistência offline

A persistência será resolvida usando mecanismos nativos do MQTT e do Mosquitto.

Não será necessário banco de mensagens.

Cada cliente utilizará um `clientId` estável e sessões MQTT persistentes. As subscriptions permanecem associadas ao cliente durante o período configurado e mensagens relevantes são publicadas com QoS 1.

Quando Bob estiver offline, o broker poderá manter mensagens pendentes e entregá-las quando Bob retomar sua sessão.

MQTT 5 permite explorar:

```text
Session Expiry Interval
Message Expiry Interval
```

O primeiro controla por quanto tempo a sessão sobrevive após a desconexão. O segundo evita que mensagens antigas permaneçam indefinidamente enfileiradas.

A persistência em disco do Mosquitto também deverá estar habilitada.

Isso não representa histórico permanente de conversas. É uma solução para entrega a usuários temporariamente offline, exatamente o problema necessário no trabalho.

## QoS e deduplicação

Mensagens relevantes serão enviadas preferencialmente com:

```text
QoS 1
```

Isso fornece semântica `at least once`, podendo causar duplicações.

Por esse motivo, cada mensagem de aplicação possuirá um identificador próprio, como UUID.

Exemplo:

```json
{
  "version": 1,
  "type": "message",
  "messageId": "uuid",
  "from": "alice",
  "timestamp": 1787869200123,
  "content": "Olá, Bob!"
}
```

O cliente mantém uma estrutura de IDs já processados para evitar exibir novamente uma publicação duplicada.

## Histórico de solicitações

A primeira etapa exige visualização das solicitações de conversa recebidas e das confirmações de aceitação, incluindo o tópico criado.

O cliente manterá um histórico local de eventos de controle recebidos durante a execução.

A TUI possuirá uma visão de depuração contendo informações como:

```text
origem
tipo
timestamp
resultado
sessionTopic
```

Esse recurso será útil tanto para avaliação quanto para debug do protocolo.

## Interface TUI

A interface de terminal não será simplesmente uma sequência de `input()` e `print()`.

A aplicação deverá oferecer uma experiência interativa com visualização das principais entidades do sistema.

Na Etapa 1 deverá ser possível:

* visualizar usuários e status;
* criar grupos;
* visualizar grupos, líderes e membros;
* solicitar conversa;
* aceitar ou rejeitar solicitações;
* visualizar o histórico de controle e os tópicos criados.

Na Etapa 2 serão adicionadas as telas efetivas de conversa privada e em grupo.

Uma organização possível é usar uma lista lateral de usuários, grupos e conversas, um painel central de conteúdo, uma barra de entrada e uma visão separada de eventos de controle/debug.

A TUI deverá permanecer desacoplada do Paho.

## Estrutura conceitual do cliente

Independentemente da linguagem escolhida, o cliente deverá conter responsabilidades equivalentes a:

```text
TUI
Application Services
MQTT Client
Dispatcher
Handlers
Topic Resolver
Protocol / DTOs
Local State
Crypto (extensão)
```

A interface manipula estado e casos de uso.

A camada MQTT conhece Paho.

O dispatcher conhece o protocolo de roteamento.

Os handlers transformam eventos MQTT em ações de aplicação.

Essa separação evita colocar lógica de negócio dentro de callbacks ou componentes visuais.

## E2EE como extensão

A criptografia ponta a ponta não é necessária para aprovação dos requisitos formais e não deve bloquear o desenvolvimento do núcleo.

Depois que a comunicação obrigatória estiver pronta, a própria negociação pelo `<ID>_Control` poderá ser utilizada para troca de chaves públicas.

Bob envia sua chave pública junto à solicitação.

Alice envia a sua junto à aceitação e ao tópico da sessão.

Os clientes podem então derivar uma chave comum utilizando primitivas como:

```text
X25519/ECDH
HKDF
AES-GCM
```

As primitivas serão fornecidas por bibliotecas criptográficas existentes.

A mensagem publicada passa de:

```json
{
  "content": "Olá, Bob!"
}
```

para algo conceitualmente semelhante a:

```json
{
  "messageId": "uuid",
  "nonce": "...",
  "ciphertext": "..."
}
```

O broker continua responsável apenas pelo roteamento e deixa de conhecer o plaintext.

Um `mosquitto_sub` pode ser utilizado durante a apresentação para demonstrar essa propriedade.

E2EE para grupos poderá ser considerada posteriormente através de uma chave simétrica compartilhada e distribuída pelo líder.

## Estrutura preliminar dos tópicos

| Tópico                        | Função                                  |
| ----------------------------- | --------------------------------------- |
| `<ID>_Control`                | Canal individual de controle            |
| `USERS/<ID>`                  | Estado online/offline do usuário        |
| `USERS/+`                     | Subscription para presença dos usuários |
| `GROUPS/<groupId>`            | Estado atual de um grupo                |
| `GROUPS/+`                    | Subscription para descoberta dos grupos |
| `GROUPS/<groupId>/messages`   | Chat do grupo                           |
| `<userA>_<userB>_<timestamp>` | Sessão privada única                    |

Essa estrutura deverá ser congelada antes da entrega da Etapa 1.

## Etapa 1

A primeira entrega será essencialmente a implementação do plano de controle.

Deverão estar concluídos:

* arquitetura;
* protocolo;
* definição dos tópicos;
* cliente Paho;
* dispatcher;
* TUI;
* estado dos usuários;
* criação/listagem de grupos;
* membership básico;
* solicitação de conversa;
* aceitação/rejeição;
* criação do tópico da sessão;
* histórico de solicitações e confirmações.

Embora a troca completa de mensagens somente seja exigida na Etapa 2, pequenos testes de publicação devem existir desde cedo para validar Mosquitto, Paho e subscriptions.

## Etapa 2

A etapa final implementará a comunicação propriamente dita.

Serão adicionados:

```text
chat um-a-um
chat em grupo
QoS apropriado
sessões persistentes
entrega offline
deduplicação
reconexão
```

Depois que o núcleo obrigatório estiver estável, E2EE poderá ser adicionada como extensão.

## Infraestrutura

O Mosquitto será executado através de Docker, com sua configuração e armazenamento persistente versionados junto ao projeto.

Os clientes serão executados diretamente no Linux.

A infraestrutura se torna propositalmente pequena:

```text
Docker Compose
└── Mosquitto
```

Duas ou mais instâncias da TUI poderão ser abertas simultaneamente para simular diferentes usuários.

Isso também facilita utilizar clientes auxiliares como `mosquitto_sub` para depuração.

## Componentes removidos do núcleo

Depois da publicação do enunciado, deixam de ser necessários:

```text
mqtt-chat-server
PostgreSQL
REST
cadastro
login
pesquisa centralizada de usuários
listener de autenticação
Redis
Cassandra
Blob Storage
microserviços
```

Não são tecnologias proibidas por definição, mas resolvem problemas que o enunciado já simplifica e aumentariam significativamente a implementação.

TLS e autenticação avançada também permanecem fora do escopo obrigatório.

## Conclusão

A arquitetura oficializada fica mais simples e, ao mesmo tempo, mais interessante para o propósito da disciplina.

Cada aplicação TUI é um cliente MQTT real, simultaneamente publisher e subscriber. Os participantes coordenam sessões, presença e grupos diretamente através do broker. Os tópicos individuais de controle permitem negociação entre pares. `USERS` distribui presença. `GROUPS` distribui estado dos grupos. Novos tópicos são criados dinamicamente para sessões privadas.

O Mosquitto deixa de ser apenas um barramento escondido atrás de um backend e passa a representar efetivamente o centro da arquitetura distribuída.

O dispatcher próprio fornece uma camada organizada sobre as mensagens recebidas e mantém a lógica da aplicação desacoplada do Paho e da TUI.

Por fim, sessões persistentes, QoS e persistência do broker resolvem o requisito de comunicação com usuários offline sem introduzir um banco de mensagens.

Depois de o núcleo estar completo, a mesma arquitetura permite acrescentar E2EE sem alterar seu modelo de comunicação.

O resultado é um projeto suficientemente pequeno para ser implementado e compreendido integralmente durante a disciplina, mas rico o bastante para explorar MQTT, sistemas distribuídos, concorrência, design de protocolos, interfaces de terminal e segurança de aplicação.
