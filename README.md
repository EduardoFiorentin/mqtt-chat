# mqtt-chat — Documento Base de Arquitetura e Escopo

OBS: LLM usada para "brainstorm", organização das idéias e geração desta doc: `GPT 5.6-sol - hight effort`

## 1. Visão geral do projeto

O `mqtt-chat` é um trabalho acadêmico de Ciência da Computação cujo objetivo principal é estudar e aplicar o protocolo MQTT no desenvolvimento de um sistema de mensageria em tempo real baseado no modelo Publish/Subscribe.

A aplicação será uma versão simplificada de um serviço de mensagens inspirado conceitualmente em sistemas como WhatsApp e Facebook Messenger, mas deliberadamente limitada a um escopo compatível com um projeto acadêmico.

O objetivo não é reproduzir toda a infraestrutura de um mensageiro comercial. O projeto deve usar esse domínio para explorar, na prática, conceitos como:

* comunicação Publish/Subscribe;
* clientes MQTT independentes;
* roteamento baseado em tópicos;
* comunicação request/response construída sobre MQTT;
* recursos específicos do MQTT 5;
* sessões persistentes;
* diferentes níveis de QoS;
* mensagens retidas;
* Last Will;
* descoberta de usuários;
* autenticação;
* autorização;
* criptografia ponta-a-ponta;
* concorrência;
* dispatch de requisições;
* persistência relacional;
* separação entre domínio e infraestrutura;
* evolução de uma arquitetura simples para uma arquitetura distribuída.

Uma característica importante do projeto será evitar frameworks que eliminem justamente as partes que queremos estudar. O projeto terá bibliotecas para resolver problemas que não fazem sentido reinventar — cliente MQTT, JDBC, JSON, criptografia etc. — mas componentes como o dispatcher, o protocolo de aplicação e a organização interna do servidor serão implementados pela própria equipe.

---

# 2. Objetivos arquiteturais

A arquitetura deve atender simultaneamente a três objetivos.

O primeiro é manter o MVP pequeno o suficiente para ser implementado e compreendido integralmente.

O segundo é permitir que MQTT seja realmente o núcleo da aplicação, e não simplesmente uma tecnologia secundária adicionada a um sistema predominantemente HTTP.

O terceiro é deixar fronteiras arquiteturais claras para que tecnologias futuras como Cassandra, Redis e Blob Storage possam ser adicionadas sem uma reescrita completa do sistema.

Portanto, o projeto deve evitar tanto uma arquitetura excessivamente simplista quanto uma arquitetura artificialmente complexa.

Não haverá microserviços no MVP.

Não haverá Spring Boot no servidor.

Não haverá frontend web.

Também não haverá, inicialmente, mecanismos avançados de segurança de transporte ou autenticação criptográfica.

A complexidade será investida principalmente no funcionamento da mensageria, no protocolo de aplicação construído sobre MQTT e na criptografia ponta-a-ponta das mensagens.

---

# 3. Decisões já estabelecidas

As seguintes decisões são consideradas parte da direção atual do projeto.

### Cliente desktop em Java

Cada usuário executará uma aplicação desktop desenvolvida em Java.

A interface gráfica será implementada preferencialmente com JavaFX.

Cada instância da aplicação será um cliente MQTT real e independente.

Isso significa que Alice e Bob não estarão conectados a um servidor WebSocket intermediário. Cada aplicação possuirá sua própria conexão com o Mosquitto.

### Eclipse Paho MQTT 5

A comunicação MQTT dos clientes e do serviço central será implementada utilizando obrigatoriamente Eclipse Paho para Java.

O projeto deverá utilizar a API voltada ao MQTT 5.

### MQTT como principal protocolo da aplicação

MQTT não será utilizado apenas para enviar mensagens de chat.

Ele também será o mecanismo principal para operações como:

* login;
* registro;
* pesquisa de usuários;
* descoberta de contatos;
* obtenção de chaves públicas;
* registro de chaves;
* criação e administração de grupos;
* presença;
* notificações;
* entrega das próprias mensagens.

Assim, não haverá uma API REST tradicional como mecanismo principal de comunicação.

### Dispatcher próprio

O serviço Java central terá um dispatcher desenvolvido pela equipe.

Esse componente será responsável por receber requisições MQTT e encaminhá-las ao handler correspondente.

O desenvolvimento desse dispatcher é intencionalmente parte do aprendizado do projeto.

### Serviço Java central sem Spring Boot

Existirá um componente server-side confiável, mas ele não será tratado como um backend web tradicional.

Ele será uma aplicação Java relativamente pequena utilizando principalmente:

* Eclipse Paho;
* JDBC;
* driver PostgreSQL;
* biblioteca de serialização JSON;
* APIs padrão do Java.

Dependências serão conectadas explicitamente pela própria aplicação, sem container de Inversion of Control.

### PostgreSQL no MVP

Haverá uma única instância PostgreSQL responsável pelos dados estruturados essenciais da aplicação.

O PostgreSQL não será utilizado como histórico de mensagens no MVP.

### Infraestrutura em Docker

Mosquitto, PostgreSQL e o serviço Java central serão executados através de Docker Compose.

Os clientes JavaFX serão executados diretamente no sistema operacional e não dentro de containers.

### Autenticação através de MQTT

Registro e login também ocorrerão por MQTT.

Será disponibilizado um listener de bootstrap/autenticação que permitirá conexões não autenticadas com permissões extremamente restritas.

Após autenticação, o cliente passará a utilizar outro listener destinado à aplicação normal.

### Segurança simplificada para autenticação no MVP

O projeto não implementará inicialmente:

* TLS;
* mTLS;
* criptografia própria da senha durante login;
* handshake criptográfico de autenticação;
* challenge-response;
* autenticação MQTT 5 estendida.

Credenciais poderão trafegar em claro dentro do ambiente controlado do trabalho acadêmico.

Essa é uma limitação consciente e documentada.

A criptografia estudada no MVP será direcionada principalmente à E2EE das mensagens.

### E2EE no nível da aplicação

Mensagens privadas deverão ser criptografadas no cliente antes de serem publicadas.

O broker deverá receber somente ciphertext.

O serviço central também não deverá ter acesso ao plaintext das conversas.

---

# 4. Arquitetura geral

A arquitetura inicial será aproximadamente:

```text
                         Docker Compose
               ┌─────────────────────────────────┐
               │                                 │
               │       Eclipse Mosquitto         │
               │       MQTT 5 Broker             │
               │          ▲        ▲             │
               │          │        │             │
               │          │ MQTT   │ MQTT        │
               │          │        │             │
               │   mqtt-chat-server│             │
               │       Java + Paho │             │
               │          │        │             │
               │          │ JDBC   │             │
               │          ▼        │             │
               │      PostgreSQL   │             │
               │                                 │
               └──────────▲────────▲─────────────┘
                          │        │
                        MQTT 5   MQTT 5
                          │        │
                  ┌───────┘        └───────┐
                  │                        │
           ┌──────▼───────┐        ┌──────▼───────┐
           │ Alice Client │        │ Bob Client   │
           │ JavaFX       │        │ JavaFX       │
           │ Paho MQTT 5  │        │ Paho MQTT 5  │
           │ E2EE         │        │ E2EE         │
           └──────────────┘        └──────────────┘
```

O Mosquitto é o ponto central de comunicação.

O servidor é também um cliente MQTT.

Os clientes não conversam diretamente com PostgreSQL.

Mensagens entre usuários não precisam passar pelo serviço Java.

O servidor somente participa de operações que requerem autoridade central ou persistência estruturada.

---

# 5. Papel do Mosquitto

O Eclipse Mosquitto será responsável pelo transporte e distribuição dos eventos MQTT.

Ele terá pelo menos dois contextos lógicos de acesso.

## Listener público de bootstrap

Esse listener permite conexão sem autenticação.

Sua utilização será extremamente limitada.

Clientes anônimos poderão realizar operações como:

* registro;
* login.

Não deverão ter acesso aos tópicos privados da aplicação.

Conceitualmente:

```text
bootstrap listener
    ├── auth/register
    └── auth/login
```

A configuração específica de portas ainda não precisa ser considerada uma decisão definitiva. Podemos posteriormente utilizar, por exemplo:

* uma porta para bootstrap;
* outra porta para clientes autenticados.

O importante é a separação lógica e de permissões.

## Listener autenticado da aplicação

Após login, o cliente passará a utilizar o listener normal.

Neste listener cada dispositivo deverá possuir uma identidade MQTT reconhecida pelo broker.

Essa identidade determinará as ACLs aplicáveis.

O cliente poderá então acessar os tópicos relacionados a:

* mensagens;
* grupos;
* pesquisa;
* chaves;
* presença;
* outros serviços da aplicação.

No MVP esse listener não utilizará TLS.

A expressão "privado" deve, portanto, ser entendida como **autenticado e protegido por ACL**, e não como criptografado.

---

# 6. Papel do `mqtt-chat-server`

O `mqtt-chat-server` será um serviço Java central executado dentro do Docker Compose.

Ele não será um relay para mensagens privadas.

Sua função será manter aquilo que exige uma autoridade central.

Entre suas responsabilidades estarão:

* cadastro de usuários;
* autenticação;
* armazenamento seguro do hash das senhas;
* pesquisa de usuários;
* gerenciamento de dispositivos;
* armazenamento e distribuição de chaves públicas;
* gerenciamento de grupos;
* membership de grupos;
* integração entre identidade da aplicação e identidade MQTT;
* respostas a requisições request/response;
* futuramente, administração de permissões do Mosquitto.

O servidor será simultaneamente:

* uma aplicação Java;
* um cliente MQTT;
* um consumidor de requisições;
* um publicador de respostas;
* um cliente PostgreSQL.

Ele não será um servidor HTTP no MVP.

---

# 7. Por que ainda existe um servidor se tudo utiliza MQTT?

MQTT substitui o mecanismo de comunicação, mas não elimina a necessidade de autoridade.

Por exemplo, Alice pode publicar:

```text
users/search
```

mas alguém precisa:

1. receber essa requisição;
2. consultar o PostgreSQL;
3. aplicar regras da aplicação;
4. construir a resposta;
5. publicá-la novamente.

Esse componente é o `mqtt-chat-server`.

Da mesma forma, deixar cada cliente conectar diretamente ao PostgreSQL seria inadequado, pois exigiria distribuir credenciais do banco e permitiria acesso direto à persistência.

Portanto:

**MQTT é o meio de comunicação.**

**O servidor continua sendo a autoridade de negócio.**

---

# 8. Organização conceitual do servidor

Ainda não é necessário congelar a estrutura exata dos pacotes, mas a separação conceitual deverá seguir algo semelhante a:

* domínio;
* serviços de aplicação;
* protocolo;
* messaging;
* dispatcher;
* handlers;
* repositories;
* adapters de infraestrutura.

Uma possível separação futura seria:

```text
server
├── application
├── domain
├── protocol
├── messaging
├── dispatch
├── repository
└── infrastructure
```

As regras de negócio não devem depender diretamente de Paho ou JDBC.

Por exemplo, a pesquisa de usuários deve depender conceitualmente de um `UserRepository`, e não executar SQL diretamente dentro do handler MQTT.

Isso prepara o projeto para mudanças posteriores de infraestrutura.

---

# 9. O dispatcher

O dispatcher será um dos elementos centrais do trabalho.

Seu objetivo será fazer no universo MQTT algo semelhante ao que routers fazem em frameworks HTTP.

Quando uma mensagem chegar ao servidor, o dispatcher deverá identificar qual operação está sendo solicitada e encaminhá-la ao código responsável.

Conceitualmente:

```text
Paho callback
      ↓
Protocol decoder
      ↓
Dispatcher
      ↓
Request Handler
      ↓
Application Service
      ↓
Repository
      ↓
Database
```

O dispatcher também poderá assumir responsabilidades comuns aos handlers, como:

* validação básica do envelope;
* identificação da operação;
* desserialização;
* captura de erros;
* criação da resposta;
* publicação no Response Topic;
* preservação da Correlation Data;
* logging;
* futuramente, autorização.

Assim um handler não deverá precisar conhecer detalhes de baixo nível sobre publicação MQTT.

Por exemplo, um handler de pesquisa deve pensar apenas em:

> Recebi uma busca de usuários. Consulto o serviço correspondente e retorno um resultado.

Não em:

> Em qual tópico preciso publicar a resposta e qual correlation identifier preciso copiar?

Essa será responsabilidade da infraestrutura de dispatch.

---

# 10. Estratégia inicial de roteamento

A estratégia mais natural no momento é utilizar o próprio tópico MQTT como parte principal do roteamento.

Por exemplo:

```text
mqtt-chat/v1/auth/register
mqtt-chat/v1/auth/login

mqtt-chat/v1/users/search
mqtt-chat/v1/users/get

mqtt-chat/v1/keys/register
mqtt-chat/v1/keys/get

mqtt-chat/v1/groups/create
mqtt-chat/v1/groups/add-member
mqtt-chat/v1/groups/remove-member
```

Assim:

```text
mqtt-chat/v1/users/search
```

é direcionado para:

```text
SearchUsersHandler
```

Enquanto:

```text
mqtt-chat/v1/groups/create
```

é direcionado para:

```text
CreateGroupHandler
```

Posteriormente poderemos discutir se vale a pena também possuir um campo `type` dentro do envelope.

Neste momento, porém, o tópico deve carregar significado semântico real.

---

# 11. Versionamento do protocolo

Os tópicos serão versionados desde o início:

```text
mqtt-chat/v1/...
```

Isso custa praticamente nada e evita acoplamento futuro.

Se um dia houver uma mudança incompatível:

```text
mqtt-chat/v2/...
```

poderá coexistir durante uma migração.

A versão também poderá aparecer dentro de envelopes, caso seja considerado útil posteriormente.

---

# 12. Request/response sobre MQTT

Diversas operações da aplicação não são naturalmente eventos unidirecionais.

Por exemplo:

* login;
* pesquisa;
* buscar chave pública;
* criar grupo.

Essas operações possuem semântica request/response.

Em vez de criar HTTP somente para resolvê-las, o projeto utilizará recursos do MQTT 5.

Principalmente:

* Response Topic;
* Correlation Data.

O cliente publicará uma requisição informando onde deseja receber sua resposta.

O servidor responderá nesse tópico e reutilizará a mesma Correlation Data.

Com isso o cliente consegue manter diversas requisições simultâneas e identificar a resposta correspondente.

Isso permitirá estudar como um protocolo assíncrono pode implementar uma abstração semelhante a RPC.

A implementação deverá tratar futuramente:

* timeout;
* múltiplas requisições concorrentes;
* correlação;
* respostas de erro;
* respostas inválidas;
* requests sem handler registrado.

---

# 13. Envelope de aplicação

Além dos recursos do próprio MQTT, será útil definir um envelope padronizado para mensagens de controle.

Ainda não estamos definindo seu formato final, mas ele provavelmente precisará carregar informações como:

* versão do protocolo;
* identificador lógico da requisição;
* timestamp;
* payload;
* eventualmente metadados;
* eventualmente representação de erro.

O objetivo não é duplicar propriedades já fornecidas pelo MQTT 5.

Por exemplo, se Correlation Data já resolve correlação no protocolo MQTT, não devemos criar outro mecanismo paralelo sem necessidade.

O desenho desse envelope será uma das próximas decisões arquiteturais.

---

# 14. Registro

Um cliente que ainda não possui usuário poderá conectar ao listener público.

Ele publicará uma requisição para algo como:

```text
mqtt-chat/v1/auth/register
```

O payload deverá conter pelo menos:

* username;
* nome de exibição;
* senha;
* informações necessárias para criação do dispositivo.

O servidor:

1. recebe a requisição;
2. valida os dados;
3. verifica unicidade;
4. aplica hash seguro à senha;
5. cria o usuário no PostgreSQL;
6. cria o dispositivo correspondente;
7. prepara a identidade MQTT;
8. envia resposta ao cliente.

Mesmo sem criptografia de transporte no MVP, **a senha nunca deverá ser armazenada em plaintext no PostgreSQL**.

A simplificação adotada é apenas sobre o trânsito da credencial dentro da rede acadêmica.

---

# 15. Login

O login utilizará mecanismo semelhante.

Cliente não autenticado:

1. conecta ao listener público;
2. publica em `mqtt-chat/v1/auth/login`;
3. fornece usuário e senha;
4. informa Response Topic;
5. aguarda resposta.

Servidor:

1. recebe;
2. consulta usuário;
3. verifica senha;
4. identifica ou registra dispositivo conforme a política adotada;
5. retorna os dados necessários para acesso ao listener autenticado.

Depois disso o cliente encerra a conexão de bootstrap e estabelece sua conexão normal.

A forma exata da credencial MQTT ainda pode ser detalhada posteriormente.

Uma opção natural é possuir credenciais específicas por dispositivo.

---

# 16. Usuário e dispositivo são conceitos diferentes

Mesmo que o MVP inicialmente tenha apenas um computador por usuário, o modelo deverá distinguir:

**User**

da identidade concreta que conecta ao MQTT:

**Device / MQTT Client**

Isso prepara o projeto para algo como:

```text
Alice
├── desktop
├── notebook
└── celular
```

Cada dispositivo poderá futuramente possuir:

* `deviceId`;
* `mqttClientId`;
* chave pública própria;
* sessão MQTT própria;
* estado de presença próprio.

Essa separação também é importante para E2EE.

---

# 17. PostgreSQL

O PostgreSQL será utilizado somente para dados cuja natureza seja realmente relacional e persistente.

O modelo mínimo deverá contemplar aproximadamente os conceitos:

### Usuários

Informações de conta e descoberta.

### Dispositivos

Associação entre usuário, identidade MQTT e material criptográfico público.

### Grupos

Identidade e metadados do grupo.

### Membership

Relacionamento entre usuários e grupos.

Uma estrutura conceitual possível:

```text
users
devices
groups
group_members
```

A estrutura exata será modelada posteriormente.

Não haverá tabela de mensagens no MVP apenas porque PostgreSQL está disponível.

Essa é uma decisão importante.

---

# 18. Descoberta de usuários

O cliente poderá pesquisar outros usuários através de MQTT.

Exemplo conceitual:

```text
mqtt-chat/v1/users/search
```

A requisição irá para o servidor.

O servidor consulta PostgreSQL e retorna os resultados pelo mecanismo request/response.

Isso permite que Alice encontre Bob antes de iniciar uma conversa.

A pesquisa poderá ser feita inicialmente por username ou nome de exibição.

---

# 19. Gerenciamento de chaves

O servidor também atuará como diretório de chaves públicas.

Cada dispositivo terá seu próprio par de chaves.

A chave privada permanecerá no cliente.

A chave pública será registrada no servidor.

Operações conceituais:

```text
mqtt-chat/v1/keys/register
mqtt-chat/v1/keys/get
```

Quando Alice precisar estabelecer comunicação criptografada com Bob, ela solicitará a chave pública correspondente.

O servidor poderá consultar PostgreSQL e retornar essa informação.

O servidor jamais deverá receber a chave privada de Alice ou Bob.

---

# 20. E2EE

A criptografia ponta-a-ponta será aplicada antes da publicação de uma mensagem de chat.

A propriedade essencial será:

```text
plaintext
   ↓
Cliente Alice
   ↓
criptografia
   ↓
ciphertext
   ↓
Paho
   ↓
Mosquitto
   ↓
Paho
   ↓
Cliente Bob
   ↓
descriptografia
   ↓
plaintext
```

Consequentemente:

* Alice conhece o plaintext;
* Bob conhece o plaintext;
* Mosquitto não conhece o plaintext;
* `mqtt-chat-server` não conhece o plaintext;
* PostgreSQL não conhece o plaintext.

Esse é um requisito central do MVP.

A composição criptográfica exata ainda deve ser detalhada.

A opção atualmente considerada mais adequada para o nível do projeto é baseada em primitivas prontas, possivelmente:

* ECDH para estabelecimento de segredo;
* HKDF para derivação;
* AES-GCM para criptografia autenticada.

Não implementaremos primitivas criptográficas manualmente.

Também não é objetivo do MVP implementar protocolos complexos como Signal Double Ratchet.

---

# 21. Chat privado

No chat privado, o fluxo principal será diretamente entre clientes através do broker.

O servidor não participa da entrega.

Conceitualmente, cada usuário ou dispositivo poderá possuir uma inbox.

Uma estrutura inicial possível:

```text
mqtt-chat/v1/users/{userId}/inbox
```

ou, caso decidamos trabalhar diretamente em nível de dispositivo:

```text
mqtt-chat/v1/devices/{deviceId}/inbox
```

Essa é uma decisão que ainda merece aprofundamento.

Por enquanto, a ideia mais simples é trabalhar com uma inbox lógica por usuário.

Alice publica uma mensagem destinada a Bob.

Bob mantém subscription na sua própria inbox.

ACLs devem impedir que Alice faça subscribe na inbox privada de Bob.

---

# 22. Estrutura preliminar de tópicos

A árvore ainda não deve ser considerada congelada, mas a direção atual é:

```text
mqtt-chat/v1/

├── auth/
│   ├── register
│   └── login
│
├── users/
│   ├── search
│   └── {userId}/
│       ├── inbox
│       └── presence
│
├── keys/
│   ├── register
│   └── get
│
└── groups/
    ├── create
    ├── add-member
    ├── remove-member
    └── {groupId}/
        └── messages
```

Essa estrutura provavelmente mudará à medida que diferenciarmos melhor:

* comandos;
* queries;
* eventos;
* recursos;
* mensagens privadas.

Uma discussão futura importante será separar namespaces de maneira mais sistemática.

Por exemplo, podemos avaliar algo como:

```text
service/...
events/...
users/...
groups/...
```

em vez de misturar operações RPC e eventos no mesmo espaço.

---

# 23. Mensagens privadas e QoS

A estratégia atualmente mais promissora é utilizar:

```text
QoS 1
retain = false
```

para mensagens privadas.

QoS 1 fornece semântica de entrega "at least once".

Isso significa que duplicatas podem existir.

Portanto toda mensagem de aplicação deverá possuir um identificador próprio, provavelmente UUID.

O destinatário poderá realizar deduplicação utilizando esse identificador.

Essa estratégia é preferível a depender de QoS 2 para resolver toda semântica da aplicação.

O estado de uma mensagem no domínio também não deve ser confundido com o estado do protocolo MQTT.

Um `PUBACK` não significa necessariamente:

> Bob recebeu e processou esta mensagem.

Significa apenas que determinada etapa do protocolo MQTT foi concluída.

Delivery receipts da aplicação poderão ser implementados separadamente.

---

# 24. Persistência temporária das mensagens privadas

O MVP não terá Cassandra.

Também não armazenaremos histórico de chat no PostgreSQL.

Para permitir algum nível de funcionamento offline, queremos explorar recursos nativos do MQTT.

Principalmente:

* sessão persistente;
* Session Expiry Interval;
* fila de mensagens QoS 1;
* persistência local do Mosquitto.

Assim o broker poderá temporariamente manter mensagens destinadas a um cliente desconectado.

Exemplo:

Bob está offline.

Alice publica uma mensagem QoS 1.

Mosquitto mantém a mensagem associada à sessão de Bob.

Bob retorna dentro do período permitido.

A sessão é retomada e Bob recebe a mensagem.

Essa estratégia é suficiente para demonstrar offline delivery no MVP.

Ela não deve ser confundida com armazenamento robusto de histórico.

---

# 25. Message Expiry

Mensagens pendentes não devem ficar acumuladas indefinidamente.

MQTT 5 permite associar Message Expiry Interval às publicações.

Isso poderá ser explorado para definir por quanto tempo uma mensagem privada permanece válida na fila do broker.

A duração ainda deverá ser definida.

---

# 26. Retained messages

Mensagens de chat não utilizarão retained message.

Retained será reservado para estado atual, não histórico.

O principal candidato é presença.

Isso segue a semântica natural da funcionalidade:

> Qual é o último estado conhecido desse usuário?

e não:

> Quais foram todas as mensagens enviadas?

---

# 27. Presença

Presença é uma excelente oportunidade para explorar MQTT nativamente.

Cada usuário poderá possuir um tópico como:

```text
mqtt-chat/v1/users/{userId}/presence
```

Ao conectar, o cliente publica algo equivalente a `online`.

Esse valor poderá ser retained.

O cliente também configurará Last Will.

Caso a conexão desapareça inesperadamente, o broker publicará automaticamente o estado offline.

Recursos MQTT 5 como Will Delay Interval também poderão ser avaliados posteriormente para evitar alterações rápidas de presença causadas por reconexões curtas.

No MVP, presença poderá existir exclusivamente no broker.

Na Fase 2, os mesmos eventos poderão alimentar Redis.

---

# 28. Chat em grupo

O MVP também terá grupos.

O servidor será responsável por:

* criação;
* armazenamento do grupo;
* membership;
* inclusão;
* remoção;
* descoberta dos membros.

As mensagens de grupo utilizarão um tópico como:

```text
mqtt-chat/v1/groups/{groupId}/messages
```

Somente membros do grupo deverão poder realizar subscription.

A autorização deverá ser aplicada no broker através de ACL.

Como o requisito permite que mensagens de grupo não sejam persistentes inicialmente, a abordagem mais simples é:

```text
QoS 0
retain = false
```

Assim, quem estiver offline pode perder mensagens do grupo.

Isso é uma limitação aceitável e intencional do MVP.

---

# 29. E2EE de grupos

Como o objetivo é impedir que o broker leia o conteúdo das mensagens, mensagens de grupo também deverão eventualmente ser protegidas.

A abordagem simplificada mais adequada ao MVP provavelmente será utilizar uma chave simétrica de grupo.

Essa chave poderá ser distribuída individualmente aos membros utilizando a infraestrutura criptográfica das conversas privadas.

Quando membership mudar, especialmente quando um usuário for removido, deverá haver rotação da chave do grupo.

Esse mecanismo ainda precisa ser detalhado antes da implementação.

Não tentaremos reproduzir protocolos complexos de grupos utilizados por mensageiros comerciais.

---

# 30. ACLs

As ACLs serão parte essencial do sistema.

Não basta simplesmente utilizar nomes de tópicos difíceis de adivinhar.

O broker precisa impedir operações indevidas.

Exemplos de política esperada:

Alice pode publicar para a inbox de Bob.

Alice não pode fazer subscribe na inbox de Bob.

Bob pode fazer subscribe na própria inbox.

Um membro pode fazer subscribe no tópico do grupo.

Um não membro não pode.

Clientes de bootstrap podem acessar somente os tópicos necessários para autenticação.

O mecanismo específico de provisionamento dessas ACLs ainda precisa ser decidido.

O Dynamic Security Plugin do Mosquitto é um forte candidato porque permitiria ao `mqtt-chat-server` gerenciar identidades, roles e permissões dinamicamente através do próprio MQTT.

Entretanto, essa decisão ainda deve ser validada por protótipo antes de ser considerada definitiva.

---

# 31. Identidade MQTT

A identidade da aplicação e a identidade do broker não devem ser tratadas como necessariamente iguais.

Um usuário poderá possuir uma ou mais identidades MQTT de dispositivo.

Uma possibilidade:

```text
user:
alice

devices:
device-a812
device-f091
```

O broker autentica o dispositivo.

A aplicação sabe a qual usuário esse dispositivo pertence.

Isso permite no futuro:

* múltiplos dispositivos;
* revogação individual;
* sessões distintas;
* chaves distintas;
* presença por dispositivo.

No primeiro MVP podemos limitar a interface a um dispositivo por usuário sem destruir esse modelo.

---

# 32. Bibliotecas versus implementação própria

Queremos implementar bastante coisa manualmente, mas existe uma fronteira importante.

Será interessante implementar:

* dispatcher;
* router de operações MQTT;
* abstração request/response;
* gerenciamento de correlation;
* timeouts;
* services;
* repositories;
* dependency wiring;
* envelopes;
* regras de sessão;
* gerenciamento de conversas;
* deduplicação;
* gerenciamento de chaves;
* lógica de presença;
* estados das mensagens.

Não devemos implementar:

* algoritmo AES;
* algoritmo ECDH;
* hash criptográfico;
* parser JSON;
* driver PostgreSQL;
* protocolo MQTT;
* primitivas de rede que Paho já fornece.

O objetivo é aprender arquitetura e sistemas distribuídos, e não recriar bibliotecas criptográficas ou protocolos consolidados.

---

# 33. Stack inicial

A stack consolidada até este momento é aproximadamente:

### Cliente

* Java;
* JavaFX;
* Eclipse Paho MQTT 5;
* biblioteca JSON;
* Java Cryptography Architecture / bibliotecas criptográficas padrão quando necessário.

### Servidor

* Java;
* Eclipse Paho MQTT 5;
* JDBC;
* PostgreSQL Driver;
* biblioteca JSON;
* sem Spring Boot;
* sem Hibernate/JPA inicialmente.

### Infraestrutura

* Eclipse Mosquitto;
* PostgreSQL;
* Docker;
* Docker Compose.

---

# 34. Estrutura do projeto

Uma organização bastante coerente seria utilizar um projeto multimódulo:

```text
mqtt-chat/
├── client/
├── server/
├── protocol/
├── infra/
└── docs/
```

## `client`

Aplicação JavaFX.

Contém:

* UI;
* estado local;
* conexão MQTT;
* criptografia;
* gerenciamento de chaves;
* conversas;
* request/response client-side.

## `server`

Serviço central.

Contém:

* dispatcher;
* handlers;
* services;
* repositories;
* integração PostgreSQL;
* integração Mosquitto.

## `protocol`

Código compartilhado entre cliente e servidor.

Pode conter:

* DTOs;
* envelopes;
* tipos de mensagens;
* constantes do protocolo;
* estruturas comuns.

Esse módulo deve ser mantido pequeno.

Ele não deve compartilhar lógica de aplicação ou infraestrutura apenas para evitar duplicação.

## `infra`

Contém configuração operacional:

* Dockerfiles;
* Compose;
* Mosquitto;
* volumes;
* configuração PostgreSQL;
* scripts auxiliares.

## `docs`

Contém documentação arquitetural e decisões.

Esse projeto se beneficia bastante da utilização de ADRs — Architecture Decision Records — para documentar escolhas como:

* por que MQTT foi usado também para RPC;
* por que não utilizamos Spring;
* por que clientes ficam fora do Docker;
* por que QoS 1 foi escolhido para mensagens privadas;
* por que PostgreSQL não guarda mensagens;
* por que TLS ficou fora do MVP inicial.

---

# 35. Docker

Os clientes desktop ficam fora de Docker.

A infraestrutura fica dentro.

O Compose de desenvolvimento deverá executar:

* Mosquitto;
* PostgreSQL;
* `mqtt-chat-server`.

O Compose de produção deverá executar os mesmos componentes utilizando imagens otimizadas.

Ainda existe o requisito original de ter dois ambientes:

```text
docker-compose.dev.yml
docker-compose.prod.yml
```

ou nomenclatura equivalente.

No desenvolvimento queremos priorizar:

* rebuild rápido;
* logs;
* atualização fácil do servidor;
* volumes;
* debugging.

Em produção queremos priorizar:

* imagens multi-stage;
* runtime Java mínimo;
* somente artefatos necessários;
* healthchecks;
* volumes persistentes;
* configuração externa.

A forma exata de hot reload do serviço Java ainda pode ser determinada quando escolhermos Maven ou Gradle.

---

# 36. Escopo explicitamente fora do MVP atual

Para evitar o crescimento descontrolado do trabalho, ficam fora do núcleo inicial:

* frontend React;
* aplicação web;
* REST como protocolo principal;
* Spring Boot;
* microserviços;
* Cassandra;
* Redis;
* Blob Storage;
* histórico robusto de mensagens;
* TLS;
* mTLS;
* criptografia do login;
* handshake criptográfico próprio;
* MQTT Enhanced Authentication;
* múltiplos brokers;
* clustering;
* Signal Protocol;
* Double Ratchet;
* Perfect Forward Secrecy completa;
* sincronização avançada entre múltiplos dispositivos;
* mídia;
* chamadas de voz/vídeo.

Esses itens podem ser reconsiderados somente depois de o MVP estar funcional.

---

# 37. Evolução futura para Cassandra

Na Fase 2, Cassandra será responsável pela persistência durável e distribuída de mensagens.

A arquitetura deve permitir adicionar um consumidor de eventos MQTT responsável por arquivar mensagens.

Como a E2EE já terá sido aplicada pelo remetente, Cassandra poderá armazenar ciphertext.

O domínio não deverá depender diretamente do driver Cassandra.

Deverá existir uma abstração equivalente a um `MessageArchive`.

Hoje:

```text
nenhuma implementação persistente
```

No futuro:

```text
CassandraMessageArchive
```

Assim não precisamos reescrever o fluxo principal do chat.

---

# 38. Evolução futura para Redis

Redis será utilizado principalmente para presença e estados efêmeros.

Os próprios eventos MQTT de:

* online;
* offline;
* heartbeat;
* mudança de estado;

poderão alimentar um serviço que projeta presença no Redis.

Isso significa que presença não precisa ser redesenhada quando Redis entrar.

Apenas ganhamos uma nova representação otimizada para consulta.

---

# 39. Evolução futura para Blob Storage

Mídia não será enviada integralmente pelo broker.

Na Fase 2, o cliente poderá:

1. criptografar o arquivo localmente;
2. enviar o conteúdo criptografado ao Blob Storage;
3. publicar via MQTT somente metadados e referência ao objeto.

O destinatário:

1. recebe a referência;
2. baixa o conteúdo criptografado;
3. descriptografa localmente.

Assim o Blob Storage também não precisa ter acesso ao conteúdo.

---

# 40. Evolução futura de segurança

TLS permanece previsto para uma fase posterior.

Quando implementado, deverá proteger a comunicação:

```text
Cliente ↔ Mosquitto
```

Isso não substitui E2EE.

E2EE protege:

```text
Alice ↔ Bob
```

inclusive contra o broker.

TLS protege:

* credenciais;
* tópicos;
* metadados;
* transporte;
* integridade da conexão.

A decisão atual de não utilizar TLS é motivada exclusivamente por escopo acadêmico e ambiente controlado.

Ela não deve ser apresentada como arquitetura recomendada para produção pública.

---

# 41. Experiência esperada do usuário

Apesar do foco arquitetural, o cliente deve possuir uma interface simples e utilizável.

Um usuário deverá conseguir:

1. abrir a aplicação;
2. cadastrar-se ou entrar;
3. visualizar ou pesquisar usuários;
4. selecionar um contato;
5. iniciar uma conversa;
6. enviar e receber mensagens;
7. identificar presença básica;
8. criar um grupo;
9. adicionar membros;
10. trocar mensagens no grupo.

A interface JavaFX não precisa competir visualmente com mensageiros comerciais.

O foco é tornar os fluxos compreensíveis e demonstráveis.

---

# 42. Cenário principal de demonstração

Uma demonstração ideal deverá conseguir abrir duas instâncias da aplicação.

Por exemplo:

**Alice**

e

**Bob**.

Alice pesquisa Bob.

O servidor responde via MQTT.

Alice solicita a chave pública de Bob.

O servidor responde via MQTT.

Alice escreve uma mensagem.

O cliente criptografa localmente.

Alice publica via Paho.

Mosquitto recebe ciphertext.

Bob recebe a publicação.

Bob descriptografa localmente.

Em paralelo, pode ser utilizado um subscriber de diagnóstico para mostrar que o conteúdo observado no broker não contém plaintext.

Depois Bob pode ser desconectado.

Alice envia outra mensagem.

Bob reconecta.

A sessão MQTT entrega a mensagem pendente.

Por fim, ambos podem participar de um grupo e demonstrar a diferença entre mensagens privadas persistíveis temporariamente e mensagens de grupo não persistentes.

Esse cenário demonstra grande parte do valor acadêmico do projeto sem exigir uma infraestrutura enorme.

---

# 43. Princípios que devem guiar as próximas decisões

Sempre que surgir uma nova feature, devemos perguntar:

**MQTT já possui algum mecanismo que resolve parte desse problema?**

Se sim, vale estudá-lo antes de construir algo paralelo.

Ao mesmo tempo:

**Estamos usando determinada feature do MQTT porque ela resolve um problema ou apenas porque queremos marcar que utilizamos MQTT 5?**

O primeiro caso é desejável.

O segundo deve ser evitado.

Também devemos priorizar:

* implementações pequenas;
* componentes compreensíveis;
* responsabilidades claras;
* contratos explícitos;
* baixo acoplamento;
* testabilidade;
* possibilidade de evolução.

E evitar:

* abstrações prematuras;
* microserviços sem necessidade;
* infraestrutura que não contribui para os objetivos do trabalho;
* segurança sofisticada antes de o fluxo básico funcionar;
* uso de frameworks que escondam justamente aquilo que queremos estudar.

---

# 44. Pontos arquiteturais ainda em aberto

Apesar de já termos uma direção bastante definida, algumas decisões importantes devem ser aprofundadas antes da implementação.

Entre elas:

1. formato exato da árvore de tópicos;
2. distinção entre tópicos de comando, query e evento;
3. formato do envelope de aplicação;
4. design interno do dispatcher;
5. forma de registrar handlers;
6. política de concorrência do dispatcher;
7. timeout e gerenciamento de requests pendentes;
8. formato padronizado de erros;
9. modelo exato de autenticação entre aplicação e Mosquitto;
10. provisionamento das credenciais MQTT;
11. mecanismo de ACL;
12. utilização ou não do Dynamic Security Plugin;
13. modelagem final de User e Device;
14. gerenciamento local da chave privada;
15. protocolo E2EE exato;
16. como representar uma conversa privada;
17. se a inbox será por usuário ou por dispositivo;
18. formato da mensagem criptografada;
19. delivery receipts;
20. estratégia de deduplicação;
21. duração de Session Expiry e Message Expiry;
22. protocolo simplificado de chave de grupo;
23. estrutura definitiva dos módulos Java;
24. Maven versus Gradle;
25. estratégia de testes automatizados.

Esses itens não são falhas de definição. Pelo contrário: são as decisões que agora podem ser discutidas individualmente sem que o projeto inteiro fique mudando ao mesmo tempo.

---

# 45. Estado atual da arquitetura

Neste ponto, a essência do `mqtt-chat` pode ser resumida da seguinte maneira:

O sistema será formado por aplicações desktop JavaFX independentes que se conectam diretamente ao Eclipse Mosquitto utilizando Eclipse Paho e MQTT 5.

O próprio MQTT será usado tanto para mensagens de chat quanto para operações de controle, incluindo autenticação, registro, pesquisa, gerenciamento de usuários, chaves e grupos.

Um pequeno serviço Java central, também conectado ao Mosquitto, receberá as requisições que exigem autoridade central através de um dispatcher desenvolvido pela equipe.

Esse serviço utilizará JDBC para acessar PostgreSQL e não utilizará Spring Boot.

Mensagens privadas serão enviadas diretamente entre clientes através do broker e criptografadas ponta-a-ponta antes da publicação.

O broker deverá utilizar recursos nativos do MQTT 5 sempre que fizer sentido, especialmente QoS, sessões persistentes, Message Expiry, Last Will, retained messages, Response Topic e Correlation Data.

Mosquitto, PostgreSQL e o servidor serão executados através de Docker Compose, enquanto os clientes JavaFX serão executados diretamente no sistema operacional.

A primeira versão privilegiará aprendizado, clareza arquitetural e funcionamento do protocolo sobre requisitos de produção. Por isso TLS e mecanismos avançados de autenticação estão conscientemente adiados.

A arquitetura, porém, deve manter fronteiras suficientes para posteriormente incorporar Cassandra, Redis, Blob Storage e segurança de transporte sem abandonar os conceitos centrais desenvolvidos no MVP.
