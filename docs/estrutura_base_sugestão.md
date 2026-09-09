Sua estrutura está apontando para o lugar certo. Eu só mudaria a forma de pensar nela: em vez de perguntar “quem usa esse arquivo?”, vale perguntar **“que tipo de conhecimento esse arquivo contém?”**.

Isso evita justamente o problema clássico do `shared/`. Um `Message` pode ser usado pela UI, pelo dispatcher e pela persistência, mas isso não significa que ele seja “shared”; significa que ele provavelmente é um **modelo do domínio**. Essa distinção parece frescura agora e salva o projeto quando ele crescer.

Para o `mqtt-chat`, eu partiria desta estrutura:

```text
mqtt-chat-client/
├── CMakeLists.txt
├── Makefile
├── README.md
├── .gitignore
│
├── docs/
│   ├── architecture/
│   └── protocol/
│
├── config/
│
├── src/
│   ├── main.cpp
│   │
│   ├── app/
│   │   ├── bootstrap.hpp
│   │   └── bootstrap.cpp
│   │
│   ├── domain/
│   │   ├── model/
│   │   │   ├── user.hpp
│   │   │   ├── group.hpp
│   │   │   ├── conversation.hpp
│   │   │   ├── chat_message.hpp
│   │   │   └── presence.hpp
│   │   │
│   │   └── types/
│   │       ├── user_id.hpp
│   │       ├── group_id.hpp
│   │       ├── message_id.hpp
│   │       └── conversation_id.hpp
│   │
│   ├── application/
│   │   ├── use_cases/
│   │   │   ├── send_message.hpp
│   │   │   ├── request_conversation.hpp
│   │   │   ├── accept_conversation.hpp
│   │   │   ├── create_group.hpp
│   │   │   └── join_group.hpp
│   │   │
│   │   ├── ports/
│   │   │   ├── messaging_port.hpp
│   │   │   ├── persistence_port.hpp
│   │   │   └── crypto_port.hpp
│   │   │
│   │   └── state/
│   │       ├── user_state.hpp
│   │       ├── conversation_state.hpp
│   │       └── group_state.hpp
│   │
│   ├── protocol/
│   │   ├── messages/
│   │   │   ├── conversation_request.hpp
│   │   │   ├── conversation_accept.hpp
│   │   │   ├── group_join_request.hpp
│   │   │   ├── user_status.hpp
│   │   │   └── chat_payload.hpp
│   │   │
│   │   ├── topics/
│   │   │   ├── topic.hpp
│   │   │   └── topic_resolver.hpp
│   │   │
│   │   ├── codec/
│   │   │   ├── encoder.hpp
│   │   │   └── decoder.hpp
│   │   │
│   │   └── version.hpp
│   │
│   ├── transport/
│   │   └── dispatcher/
│   │       ├── dispatcher.hpp
│   │       ├── dispatcher.cpp
│   │       ├── handler.hpp
│   │       └── handlers/
│   │           ├── conversation_request_handler.hpp
│   │           ├── conversation_accept_handler.hpp
│   │           ├── user_status_handler.hpp
│   │           ├── group_update_handler.hpp
│   │           └── chat_message_handler.hpp
│   │
│   ├── infrastructure/
│   │   ├── mqtt/
│   │   │   ├── mqtt_client.hpp
│   │   │   ├── paho_mqtt_client.cpp
│   │   │   ├── mqtt_publisher.hpp
│   │   │   └── mqtt_subscription_manager.hpp
│   │   │
│   │   ├── persistence/
│   │   │   └── ...
│   │   │
│   │   └── crypto/
│   │       └── ...
│   │
│   └── ui/
│       ├── application.hpp
│       ├── application.cpp
│       │
│       ├── screens/
│       │   ├── home_screen.hpp
│       │   ├── chat_screen.hpp
│       │   ├── users_screen.hpp
│       │   └── groups_screen.hpp
│       │
│       ├── components/
│       │   ├── message_list.hpp
│       │   ├── message_input.hpp
│       │   ├── user_list.hpp
│       │   ├── group_list.hpp
│       │   └── status_bar.hpp
│       │
│       └── view_models/
│           ├── chat_view_model.hpp
│           ├── user_view_model.hpp
│           └── group_view_model.hpp
│
└── tests/
    ├── unit/
    └── integration/
```

Isso parece bastante coisa olhando a árvore inteira, mas o detalhe importante é: **você não precisa criar todos esses arquivos agora**. A árvore representa fronteiras. Os diretórios podem nascer quando a primeira responsabilidade correspondente aparecer.

A arquitetura que eu gostaria que essa estrutura impusesse é aproximadamente esta:

```text
                UI
                 │
                 ▼
            Application
                 │
                 ▼
              Domain
                 ▲
                 │
      ┌──────────┴───────────┐
      │                      │
 Transport/Dispatcher   Infrastructure
      │                  MQTT / Files / Crypto
      │
   Protocol
```

A regra mais importante é a direção das dependências. `domain` não sabe que FTXUI existe. Não sabe que MQTT existe. Não sabe que Paho existe. Idealmente nem sabe que JSON existe.

Isso é o centro da arquitetura.

### O seu `shared/models` deveria virar `domain/model`

Pegando exatamente seu exemplo: você imaginou:

```text
shared/
└── models/
    └── message
```

porque `message` será usado pela UI, dispatcher, persistência etc.

Eu faria:

```text
domain/
└── model/
    └── chat_message.hpp
```

Porque `ChatMessage` é um conceito do sistema.

Algo conceitualmente assim:

```cpp
struct ChatMessage {
    MessageId id;
    UserId sender;
    std::string content;
    std::chrono::system_clock::time_point timestamp;
};
```

Não importa se amanhã essa mensagem chega por:

```text
MQTT
```

é desenhada por:

```text
FTXUI
```

ou armazenada em:

```text
arquivo
SQLite
Cassandra intergaláctico
```

Ela continua sendo uma mensagem.

Portanto pertence ao domínio.

Isso é muito diferente de algo como:

```cpp
struct MqttChatPayload {
    std::string message_id;
    std::string sender;
    std::string ciphertext;
    int protocol_version;
};
```

Esse segundo modelo existe porque **nosso protocolo de rede precisa dele**.

Portanto:

```text
protocol/messages/chat_payload.hpp
```

Não:

```text
domain/model/chat_message.hpp
```

Essa separação vai ser especialmente importante quando entrar E2EE.

Você provavelmente acabará tendo:

```text
domain::ChatMessage
```

representando:

> Alice disse “bom dia”.

Enquanto na rede existe algo como:

```text
protocol::EncryptedChatPayload
```

representando:

> message ID + nonce + ciphertext + metadados.

Eles não são a mesma coisa.

---

## `domain/`: o coração que não conhece tecnologia

Eu colocaria aqui somente conceitos que existem porque estamos construindo um chat.

Por exemplo:

```text
User
Group
Conversation
ChatMessage
Presence
```

E tipos importantes:

```text
UserId
GroupId
ConversationId
MessageId
```

Eu gosto particularmente da ideia de criar tipos para IDs em C++, porque isso evita passar `std::string` para absolutamente tudo.

Em vez de:

```cpp
void send_message(
    std::string sender,
    std::string conversation,
    std::string message
);
```

você começa a chegar perto de:

```cpp
void send_message(
    UserId sender,
    ConversationId conversation,
    std::string message
);
```

O compilador passa a ajudar.

Mas não precisa começar criando vinte wrappers antes de mandar o primeiro `"hello"` pelo MQTT. Isso pode evoluir gradualmente.

A regra é:

> `domain/` não inclui headers de FTXUI, Paho ou biblioteca JSON.

Se aparecer:

```cpp
#include <mqtt/...>
```

dentro de `domain/`, alguma fronteira provavelmente vazou.

---

## `application/`: o que o programa faz

Essa camada representa casos de uso.

Por exemplo:

```text
send_message
request_conversation
accept_conversation
create_group
join_group
```

Perceba a diferença.

`ChatMessage` responde:

> o que é uma mensagem?

`SendMessage` responde:

> o que acontece quando o usuário envia uma mensagem?

Essa segunda pergunta pertence à aplicação.

Por exemplo, conceitualmente:

```text
UI
 ↓
SendMessage
 ↓
MessagingPort
```

O `SendMessage` não deveria chamar Paho.

Ele deveria depender de uma abstração nossa:

```cpp
class MessagingPort {
public:
    virtual void send(const ChatMessage& message) = 0;
};
```

Depois:

```text
PahoMqttClient
```

implementa essa porta.

Esse é o ponto onde Dependency Inversion realmente começa a aparecer no projeto.

---

## `application/ports`: uma das partes mais importantes

Eu criaria esse diretório quando aparecer a primeira dependência externa séria.

As portas representam:

> coisas que nossa aplicação precisa que alguém faça.

Por exemplo:

```text
MessagingPort
PersistencePort
CryptoPort
```

A aplicação conhece:

```text
MessagingPort
```

mas não:

```text
PahoMqttClient
```

Então:

```text
application
     │
     ▼
MessagingPort
     ▲
     │ implementa
PahoMqttAdapter
```

Isso significa que, para testes, você pode criar:

```text
FakeMessagingPort
```

sem sequer iniciar Mosquitto.

E amanhã, se quiser trocar Paho por outra implementação MQTT:

```text
application
```

não muda.

Isso é desacoplamento útil, e não abstração por esporte.

---

## `protocol/`: o contrato distribuído

Esse diretório merece bastante atenção porque o projeto inteiro gira em torno de MQTT.

Aqui ficam as coisas que existem porque **dois clientes precisam concordar sobre como conversar**.

Por exemplo:

```text
conversation_request
conversation_accept
group_join_request
user_status
chat_payload
```

Assim como:

```text
topic_resolver
encoder
decoder
protocol version
```

Imagine:

```text
CONTROL/alice
```

recebendo:

```json
{
    "version": 1,
    "type": "conversation.request",
    "from": "bob"
}
```

Toda essa convenção pertence ao protocolo.

Nem FTXUI nem o domínio deveriam saber que a string é:

```text
"conversation.request"
```

A interpretação disso começa em:

```text
protocol/
```

---

## Eu centralizaria todos os tópicos em `protocol/topics`

Não quero ver isto espalhado pelo programa:

```cpp
mqtt.publish("USERS/" + id, ...);
```

depois:

```cpp
mqtt.subscribe("GROUPS/" + group + "/messages");
```

e em outro lugar:

```cpp
auto topic = "CONTROL/" + user;
```

Depois o professor aparece e diz:

> Era para ser `X_Control`.

Aí você caça strings em cinquenta arquivos. 😅

Em vez disso:

```text
protocol/topics/topic_resolver
```

é o único lugar que conhece convenções como:

```text
USERS/<id>
CONTROL/<id>
GROUPS/<id>/meta
GROUPS/<id>/messages
CONVERSATIONS/<id>
```

Então o resto do programa pensa:

```cpp
topics.control_for(user);
topics.presence_for(user);
topics.group_messages(group);
```

Esse arquivo provavelmente vai ser pequeno e extremamente valioso.

Especialmente porque justamente essa parte ainda depende de confirmação com o professor.

---

# O dispatcher: eu não colocaria junto do Paho

Essa é uma decisão que eu tomaria agora.

Você sugeriu:

```text
dispatcher/
```

como módulo próprio.

Concordo.

Mas eu colocaria:

```text
transport/
└── dispatcher/
```

e não:

```text
infrastructure/mqtt/dispatcher/
```

porque queremos conseguir testar nosso dispatcher sem Paho.

O fluxo ideal é:

```text
Paho
  ↓
Infrastructure MQTT Adapter
  ↓
Protocol decoder
  ↓
Dispatcher
  ↓
Handler
  ↓
Application
```

O Paho deveria entregar algo mais genérico para a camada seguinte.

Algo conceitualmente como:

```cpp
struct IncomingMessage {
    std::string topic;
    std::string payload;
    // propriedades MQTT necessárias
};
```

O dispatcher não recebe:

```cpp
mqtt::const_message_ptr
```

do Paho.

Isso seria vazamento da biblioteca.

Ele recebe **nosso tipo**.

Isso é especialmente importante porque você quer aprender dispatchers. Assim você aprende a abstração em si, e não simplesmente escreve um grande callback do Paho.

---

# O dispatcher também não deve fazer regra de negócio

Imagine:

```text
CONTROL/alice
```

recebe uma solicitação.

O dispatcher descobre:

```text
type = conversation.request
```

e escolhe:

```text
ConversationRequestHandler
```

Só isso.

Ele não deveria começar a decidir:

```text
Alice já tem uma conversa?
Deve aceitar?
Como atualiza a UI?
```

Essas decisões pertencem ao handler/aplicação.

Então:

```text
Dispatcher

"quem trata isso?"
```

Enquanto:

```text
Handler

"como transformo esse evento em uma ação da aplicação?"
```

E:

```text
Application Service / Use Case

"o que o sistema deve fazer?"
```

Essa separação vai deixar muito claro o que você está construindo.

---

# `transport/dispatcher/handlers`

Eu colocaria os handlers junto do dispatcher porque eles são **inbound adapters**.

Por exemplo:

```text
ConversationRequestHandler
```

recebe:

```text
protocol::ConversationRequest
```

e chama:

```text
application::ReceiveConversationRequest
```

Depois acaba.

Ele não deveria ter UI nem MQTT.

Isso produz uma cadeia muito limpa:

```text
NETWORK
   │
   ▼
PahoMqttAdapter
   │
   ▼
ProtocolDecoder
   │
   ▼
Dispatcher
   │
   ▼
ConversationRequestHandler
   │
   ▼
ReceiveConversationRequest
   │
   ▼
Application State
```

---

# `infrastructure/mqtt`: Paho fica preso aqui

Tudo que possui coisas como:

```cpp
#include <mqtt/async_client.h>
```

deveria ficar dentro desse módulo.

Por exemplo:

```text
infrastructure/mqtt/
├── paho_mqtt_client.cpp
├── mqtt_client.hpp
├── mqtt_publisher.cpp
└── mqtt_subscription_manager.cpp
```

A implementação pode saber tudo sobre:

```text
MqttAsyncClient
QoS
Clean Start
Session Expiry
Retain
No Local
callbacks
```

O resto da aplicação não precisa.

Essa será provavelmente a fronteira tecnológica mais importante do cliente.

---

# `infrastructure/persistence`

Hoje talvez esteja vazio.

Tudo bem.

Quando precisarmos armazenar:

```text
histórico de solicitações
configuração
identidade local
chaves
mensagens
```

criamos implementações aqui.

Por exemplo futuramente:

```text
JsonConversationRepository
FileMessageHistory
SqliteMessageRepository
```

Mas a aplicação continuará conhecendo algo como:

```text
ConversationRepository
```

ou:

```text
PersistencePort
```

A escolha concreta fica em infrastructure.

---

# `infrastructure/crypto`

Mesmo raciocínio.

O domínio não deve chamar OpenSSL diretamente.

Poderíamos chegar a:

```text
application/ports/
    crypto_port.hpp

infrastructure/crypto/
    openssl_crypto.cpp
```

ou libsodium, conforme decidirmos posteriormente.

A aplicação diz:

> criptografe esta mensagem para esta conversa.

A implementação sabe:

> X25519 + HKDF + AES-GCM.

---

# `ui/`: sua separação `screens/components` está muito boa

Essa parte eu manteria quase exatamente como você imaginou.

```text
ui/
├── screens/
├── components/
└── view_models/
```

Eu adicionaria `view_models`.

Porque existe uma diferença importante entre:

```text
domain::ChatMessage
```

e:

```text
ui::ChatMessageView
```

A UI talvez precise saber:

```text
texto formatado
alinhamento
hora "13:45"
é minha mensagem?
status visual
```

Essas coisas **não pertencem ao domínio**.

Por exemplo:

```text
domain::ChatMessage
    sender = alice
    timestamp = time_point

          ↓

ChatViewModel

          ↓

MessageComponent
    alignment = right
    formatted_time = "13:45"
```

Se colocar `alignment = RIGHT` dentro de `ChatMessage`, você acabou de deixar FTXUI contaminar seu modelo.

---

# `screens/` deve representar telas completas

Exemplos:

```text
HomeScreen
UsersScreen
GroupsScreen
ChatScreen
```

Uma `screen` conhece vários componentes e define seu layout.

Por exemplo:

```text
ChatScreen
├── ConversationHeader
├── MessageList
├── MessageInput
└── StatusBar
```

Ela não deveria fazer:

```cpp
mqtt.publish(...)
```

nem:

```cpp
std::ofstream(...)
```

A tela só chama casos de uso.

---

# `components/` são blocos reutilizáveis ou autocontidos

Seu exemplo de bloco de mensagens está perfeito.

Eu imagino coisas como:

```text
MessageBubble
MessageList
MessageInput
UserList
GroupList
StatusBar
Modal
```

Uma heurística boa:

Se você consegue dizer:

> “essa coisa pode aparecer dentro de mais de uma tela”

provavelmente é component.

Mas também pode ser um componente específico de uma screen se ele já tiver responsabilidade própria suficiente.

---

# `ui/application.*`

Eu também criaria uma raiz da TUI.

Algo como:

```text
ui/application.hpp
ui/application.cpp
```

Esse componente conhece o `ftxui::ScreenInteractive`, monta a tela principal e controla navegação.

Assim:

```text
main.cpp
```

não vira:

```cpp
300 linhas de configuração FTXUI
```

O `main` idealmente será absurdamente chato.

Algo próximo conceitualmente de:

```cpp
int main() {
    Application app = bootstrap();
    app.run();
}
```

E só.

Quanto mais entediante seu `main.cpp`, melhor.

---

# `app/`: o composition root

Esse diretório é pequeno, mas arquiteturalmente importantíssimo.

Aqui é onde todas as abstrações finalmente encontram implementações concretas.

Por exemplo, futuramente:

```text
bootstrap
│
├── cria PahoMqttClient
├── cria JsonSerializer
├── cria Dispatcher
├── registra handlers
├── cria ConversationService
├── cria UI
└── conecta tudo
```

Esse é o único lugar onde é aceitável algo como:

```text
Paho
+
ApplicationService
+
Dispatcher
+
FTXUI
```

aparecer junto.

É seu **composition root**.

Sem Spring.

Sem dependency injection framework.

A injeção é feita explicitamente por vocês.

Isso vai ser muito interessante para aprender C++ e arquitetura.

---

# Eu evitaria `utils/` também

Pelo mesmo motivo que evitaria `shared/`.

Diretórios chamados:

```text
shared/
common/
utils/
helpers/
misc/
```

costumam começar inocentes e terminar contendo o projeto inteiro.

Se aparecer uma função:

```cpp
format_timestamp()
```

primeiro pergunte:

> formatar para quê?

Se é para UI:

```text
ui/formatting/
```

Se é serialização de protocolo:

```text
protocol/codec/
```

Se é uma abstração genérica realmente transversal, aí talvez exista um pequeno:

```text
support/
```

Mas eu só criaria quando houver uma necessidade concreta.

---

# Testes já devem influenciar a estrutura agora

Eu deixaria:

```text
tests/
├── unit/
└── integration/
```

desde o início.

Unit:

```text
dispatcher
topic resolver
protocol decoder
use cases
crypto
```

Integration:

```text
Paho + Mosquitto
persistent sessions
QoS
offline delivery
```

A arquitetura está boa quando conseguimos testar:

```text
Dispatcher
```

sem Mosquitto.

E:

```text
ConversationService
```

sem FTXUI.

E:

```text
ChatScreen
```

sem MQTT real.

Esse é um teste muito melhor de desacoplamento do que olhar para os diretórios.

---

# Eu também modularizaria o CMake

Essa é a parte que muita gente esquece.

Não adianta ter:

```text
domain/
application/
ui/
infrastructure/
```

se todo mundo compila como um único saco:

```cmake
add_executable(mqtt-chat
    tudo.cpp
    tudo2.cpp
    tudo3.cpp
    ...
)
```

Diretório é organização visual.

**Targets CMake criam fronteiras reais de compilação.**

Com o projeto crescendo, eu gostaria de chegar em algo conceitualmente parecido com:

```text
mqtt_chat_domain
mqtt_chat_application
mqtt_chat_protocol
mqtt_chat_transport
mqtt_chat_mqtt
mqtt_chat_ui

mqtt-chat
```

E relações:

```text
mqtt_chat_domain
        ▲
        │
mqtt_chat_application
        ▲
        │
   ┌────┴─────┐
   │          │
mqtt_ui    mqtt_transport
              │
           mqtt_mqtt
```

O executável final liga tudo.

Isso inclusive evita acidentalmente fazer:

```cpp
domain
#include <ftxui/...>
```

porque o target de domínio simplesmente não linka FTXUI.

Essa é uma forma excelente de fazer o compilador fiscalizar a arquitetura por você.

Eu não montaria todos esses targets no primeiro commit, mas **estruturaria os diretórios pensando que eles virarão targets**.

---

# Sobre arquivos `.hpp` e `.cpp`

Eu colocaria os headers próximos às implementações:

```text
domain/model/chat_message.hpp

ui/screens/chat_screen.hpp
ui/screens/chat_screen.cpp
```

Não criaria agora:

```text
include/
src/
```

duplicando a árvore inteira.

Isso faz mais sentido quando estamos construindo uma biblioteca que oferece API pública para outros projetos.

Aqui estamos construindo um executável.

Se futuramente algum módulo realmente virar biblioteca reutilizável, podemos separar sua interface pública.

Para o estágio atual, collocation deixa a navegação muito melhor.

---

# Uma regra de dependências que eu documentaria no README

Eu colocaria isso literalmente como regra arquitetural do projeto:

```text
domain
    não depende de nenhum módulo interno.

application
    depende de domain.

protocol
    define o contrato de comunicação e não depende de UI/MQTT.

transport
    depende de protocol + application.

infrastructure
    implementa portas da application.

ui
    depende de application + domain.

app
    pode depender de tudo para realizar o wiring.
```

Essa regra é muito mais importante que os nomes exatos das pastas.

---

## Como eu começaria fisicamente

Apesar daquela árvore enorme, **hoje** eu criaria só isto:

```text
src/
├── main.cpp
│
├── app/
│
├── domain/
│   └── model/
│
├── application/
│   ├── use_cases/
│   └── ports/
│
├── protocol/
│   ├── messages/
│   ├── topics/
│   └── codec/
│
├── transport/
│   └── dispatcher/
│
├── infrastructure/
│   └── mqtt/
│
└── ui/
    ├── screens/
    ├── components/
    └── view_models/

tests/
├── unit/
└── integration/
```

Não colocaria placeholder `.cpp` dentro de tudo. Os diretórios vão sendo ocupados naturalmente.

E, principalmente, eu **não começaria implementando dez abstrações**.

A primeira evolução pode muito bem ser:

```text
src/main.cpp
src/ui/...
```

para aprender FTXUI.

Depois:

```text
infrastructure/mqtt/
```

quando adicionarmos Paho.

Depois:

```text
protocol/
```

quando a primeira mensagem estruturada nascer.

Depois:

```text
transport/dispatcher/
```

quando houver mais de um tipo de mensagem para rotear.

A arquitetura já está preparada, mas o código só aparece quando há um problema real para ele resolver.

Isso evita cair no outro extremo: construir uma Clean Architecture digna da NASA para um programa que ainda imprime `"hello world"`.

A principal mudança que eu faria em relação à sua proposta inicial, portanto, é esta:

```text
shared/models
```

vira

```text
domain/model
```

e o dispatcher fica separado tanto da UI quanto do Paho:

```text
infrastructure/mqtt
        ↓
protocol
        ↓
transport/dispatcher
        ↓
application
        ↓
domain
```

Enquanto a UI percorre o sistema pela outra ponta:

```text
ui
 ↓
application
 ↓
domain
```

Essa disposição nos deixa muito bem posicionados para as três coisas que vão complicar o cliente mais tarde: **callbacks assíncronos do Paho, event loop do FTXUI e E2EE**. Nenhuma delas precisa contaminar o restante do sistema.
