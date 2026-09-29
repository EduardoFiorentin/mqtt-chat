# mqtt-chat — Recursos do MQTT 5 e Mosquitto por Funcionalidade

A arquitetura do `mqtt-chat` pode aproveitar recursos nativos do MQTT 5 em praticamente todas as funcionalidades centrais. Entretanto, é importante não transformar o broker em algo que ele não é: Mosquitto não é um banco de dados de histórico e MQTT não fornece conceitos de usuário, grupo ou conversa prontos. O protocolo fornece mecanismos de transporte, retenção de estado, sessões e entrega; os conceitos do chat continuam sendo definidos pelo nosso protocolo de aplicação.

A proposta abaixo busca usar recursos MQTT quando eles realmente resolvem o problema, sem acrescentar funcionalidades apenas para dizer que o projeto "usa MQTT 5".

---

## Identificação dos clientes

Cada usuário possui um ID único, conforme determinado pelo enunciado. Também podemos utilizar esse ID como `Client Identifier` MQTT, ou derivar dele um identificador estável.

Por exemplo:

```text
User ID: alice
MQTT Client ID: mqtt-chat-alice
```

O aspecto mais importante é que o `Client ID` seja estável entre execuções.

Isso permite ao Mosquitto associar ao mesmo cliente:

* subscriptions existentes;
* mensagens pendentes;
* informações da MQTT Session.

Um identificador aleatório criado a cada execução destruiria boa parte da utilidade das sessões persistentes.

É importante distinguir:

```text
User ID
```

de:

```text
MQTT Client ID
```

mesmo que inicialmente exista uma relação 1:1 entre eles.

---

## "Armazenamento" e encontro dos usuários

O enunciado permite assumir que cada usuário conhece os IDs dos demais, portanto não precisamos construir busca ou cadastro de usuários. A funcionalidade exigida é essencialmente conseguir listar os usuários conhecidos juntamente com seu estado online/offline.

Aqui o recurso MQTT mais adequado é **Retained Message**.

Em vez de enxergar `USERS` como um banco de usuários, podemos enxergá-lo como um espaço de publicação do **estado atual de cada usuário**.

Uma estrutura particularmente interessante seria:

```text
USERS/alice
USERS/bob
USERS/carol
```

Cada usuário publica seu estado com:

```text
retain = true
```

Por exemplo:

```text
topic:
USERS/alice

payload:
{
    "id": "alice",
    "status": "online",
    "timestamp": 1787869200
}
```

Um cliente interessado na lista faz:

```text
SUBSCRIBE USERS/+
```

O wildcard `+` corresponde a exatamente um nível da hierarquia MQTT.

Quando Alice entra pela primeira vez e assina:

```text
USERS/+
```

o Mosquitto entrega imediatamente as retained messages existentes:

```text
USERS/bob   → offline
USERS/carol → online
USERS/dudu  → online
```

Portanto, sem PostgreSQL e sem servidor central, Alice consegue reconstruir o estado atual conhecido dos usuários.

### Por que não publicar tudo literalmente em `USERS`?

Essa é uma pequena decisão que vale discutir com o professor.

O enunciado fala em "um tópico de controle USERS".

Se todos publicarem retained exatamente no mesmo tópico:

```text
USERS
```

existe apenas **uma retained message para aquele tópico**.

Alice publica:

```text
USERS → Alice online
```

Bob publica:

```text
USERS → Bob online
```

A retained message de Alice é substituída pela de Bob.

Por isso, tecnicamente é muito melhor interpretar `USERS` como namespace:

```text
USERS/<ID>
```

Mantemos o conceito exigido pelo professor, mas aproveitamos corretamente a hierarquia MQTT.

A alternativa seria manter no payload de `USERS` a lista inteira de usuários, mas aí todos os clientes estariam concorrendo para atualizar o mesmo estado global, o que é muito pior.

### Recursos empregados

Para essa funcionalidade, portanto:

```text
Topic Hierarchy
Wildcards (+)
Retained Messages
QoS 1
```

O Retained Message funciona como um pequeno **state store distribuído**.

Não é histórico. É somente o último estado conhecido.

---

## Presença online/offline

O próprio enunciado diz que o usuário publica `online` ao iniciar e `offline` antes de encerrar.

Podemos fazer exatamente isso, mas acrescentar uma funcionalidade MQTT extremamente apropriada: **Last Will and Testament (LWT)**.

Ao conectar, Alice configura:

```text
Will Topic:
USERS/alice

Will Payload:
{
    "id": "alice",
    "status": "offline"
}

Will Retain:
true
```

Depois publica normalmente:

```text
USERS/alice → online
retain = true
```

Ao fechar corretamente:

```text
USERS/alice → offline
retain = true

DISCONNECT
```

Mas suponha:

```text
kill -9 mqtt-chat
```

ou:

```text
cabo de rede desconectado
```

Alice não teve oportunidade de publicar `offline`.

O Mosquitto detecta a perda inesperada da conexão e publica automaticamente o Will configurado.

Assim temos:

```text
encerramento normal
→ publicação explícita offline

encerramento inesperado
→ Last Will offline
```

Essa é uma utilização extremamente natural do MQTT.

Também podemos usar **Will Delay Interval**, recurso do MQTT 5, para não marcar imediatamente um usuário como offline durante uma pequena oscilação de conexão. MQTT 5 inclui essa propriedade especificamente no Will.

Por exemplo:

```text
Will Delay = 5 segundos
```

Se Alice reconectar imediatamente, evitamos:

```text
online
offline
online
```

em poucos milissegundos.

Eu trataria Will Delay como melhoria, não requisito inicial.

---

## Persistência dos estados de USERS

Retained messages ficam no broker, mas precisamos pensar também no restart do próprio Mosquitto.

Mosquitto possui persistência em disco:

```text
persistence true
```

Com ela habilitada, dados de conexão, subscriptions e mensagens são armazenados em `mosquitto.db` e recarregados quando o broker reinicia.

Portanto:

```text
Alice → online retained
Bob   → offline retained
Carol → online retained

         ↓

Mosquitto reinicia

         ↓

retained states continuam disponíveis
```

Isso será especialmente importante porque o broker estará em Docker.

O diretório de persistência deverá estar em um Docker volume.

---

# Tópico individual de controle

O enunciado exige um tópico individual de controle para cada usuário. O usuário pode publicar e assinar seu próprio tópico; outros clientes devem apenas publicar nele.

O formato sugerido é:

```text
alice_Control
bob_Control
```

Isso funcionará.

Arquiteturalmente, porém, eu consideraria um formato hierárquico:

```text
CONTROL/alice
CONTROL/bob
```

porque ele se integra melhor aos recursos de wildcard e ACL do MQTT.

A semântica seria a mesma.

O canal de controle transportaria:

```text
conversation request
conversation accepted
conversation rejected

group join request
group join accepted
group join rejected

futuramente:
key exchange
```

Essas mensagens devem utilizar:

```text
QoS 1
retain = false
```

**Não usar retained no canal de controle.**

Uma solicitação de conversa é um evento, não estado atual. Não queremos que alguém abra o programa dois meses depois e receba uma solicitação retained antiga como se fosse atual.

Para evitar requisições excessivamente antigas na fila de um usuário offline, podemos usar uma propriedade MQTT 5 muito apropriada:

**Message Expiry Interval.**

Por exemplo:

```text
conversation_request
Message Expiry = 1 hora
```

Se o usuário não retornar dentro desse período, o broker descarta a requisição.

MQTT 5 define Message Expiry explicitamente como propriedade das mensagens.

---

# Controle de quem pode ler `ID_Control`

O enunciado especifica uma política de acesso:

> o proprietário pode assinar seu tópico de controle; os outros somente publicam nele.

Isso pode ser simplesmente respeitado pela aplicação, mas também pode ser imposto pelo próprio Mosquitto através de **ACLs**.

Mosquitto permite regras diferentes de leitura e escrita:

```text
read
write
readwrite
deny
```

e suporta regras baseadas em username e Client ID.

Se adotarmos:

```text
CONTROL/<ID>
```

e:

```text
Client ID = ID
```

fica particularmente natural estabelecer conceitualmente:

```text
usuário pode ler:
CONTROL/<seu próprio ID>

usuários podem publicar:
CONTROL/<outro ID>
```

Mosquitto suporta substituição `%c` pelo Client ID em ACLs.

Essa é uma das vantagens de:

```text
CONTROL/alice
```

em relação a:

```text
alice_Control
```

porque `%c` precisa ocupar um nível completo da hierarquia para o pattern matching do Mosquitto.

Ainda assim, ACL é uma melhoria. O MVP pode inicialmente confiar no comportamento correto dos clientes se quisermos reduzir escopo.

---

# Handshake para criação de conversa

Esse requisito casa quase perfeitamente com o padrão **Request/Response do MQTT 5**.

O enunciado determina aproximadamente:

```text
Bob quer conversar com Alice

Bob → Alice_Control:
conversation request

Alice aceita

Alice cria tópico único

Alice → Bob_Control:
conversation accepted + tópico
```

Podemos implementar isso usando duas propriedades MQTT 5:

```text
Response Topic
Correlation Data
```

Essas propriedades foram criadas justamente para permitir request/response sobre MQTT. O padrão MQTT 5 prevê que o requester informe o Response Topic e que o responder copie Correlation Data para a resposta.

Bob publica:

```text
Topic:
CONTROL/alice

Response Topic:
CONTROL/bob

Correlation Data:
<UUID da solicitação>
```

Payload:

```json
{
    "type": "conversation.request",
    "from": "bob"
}
```

Alice recebe.

Se aceitar, cria:

```text
alice_bob_1787869200
```

ou, preferencialmente:

```text
CONVERSATIONS/alice_bob/<UUID>
```

e publica a resposta diretamente no `Response Topic` recebido.

Payload:

```json
{
    "type": "conversation.accepted",
    "sessionTopic": "CONVERSATIONS/alice_bob/2d6c..."
}
```

mantendo:

```text
Correlation Data:
<mesmo UUID>
```

Bob consegue então dizer:

> esta resposta pertence à solicitação X.

Isso remove a necessidade de inventarmos nosso próprio campo de correlação.

---

# Quem gera o identificador da conversa?

Isso continua sendo responsabilidade da aplicação.

MQTT não possui conceito de:

```text
conversation
```

nem gera automaticamente IDs de conversa.

O cliente que aceita deve criar um identificador único.

Podemos usar:

```text
timestamp
```

como sugerido pelo enunciado, mas eu prefiro:

```text
UUID
```

ou:

```text
timestamp + UUID
```

pois garante unicidade mesmo se duas sessões forem criadas muito próximas.

Por exemplo:

```text
CONVERSATIONS/alice_bob/550e8400-e29b-41d4-a716-446655440000
```

O nome do tópico passa a ser simultaneamente:

```text
conversationId
+
MQTT topic
```

---

# Um pequeno aprimoramento do handshake

Existe um problema sutil.

Alice aceita a conversa e imediatamente começa a publicar no novo tópico.

Mas Bob ainda pode não ter recebido a confirmação e, portanto, ainda não realizou:

```text
SUBSCRIBE conversationTopic
```

Se Alice publicar antes da subscription de Bob existir, essa mensagem pode ser perdida.

Persistent Session não resolve uma subscription que **nunca chegou a existir**.

Por isso eu recomendo um handshake de três etapas:

```text
1. Bob → Alice
   conversation.request

2. Alice → Bob
   conversation.accepted
   + sessionTopic

3. Bob
   SUBSCRIBE sessionTopic

   Bob → Alice
   conversation.ready
```

Somente depois:

```text
SESSION_ACTIVE
```

Esse terceiro passo não é exigido explicitamente pelo enunciado, mas deixa o protocolo robusto.

E é um belo conceito para estudar: nosso próprio handshake de estabelecimento de sessão construído em cima de MQTT.

---

# Sessão da conversa versus MQTT Session

Precisamos tomar bastante cuidado com esses termos porque existem duas "sessões".

### Conversation Session

É nosso conceito:

```text
Alice ↔ Bob
```

representado por:

```text
CONVERSATIONS/alice_bob/<UUID>
```

### MQTT Session

É um conceito do protocolo MQTT.

Ela pertence ao cliente conectado ao broker e contém coisas como:

```text
subscriptions
queued messages
estado QoS
```

MQTT 5 controla isso principalmente através de:

```text
Clean Start
Session Expiry Interval
```

Não devemos misturar os dois conceitos na implementação ou documentação.

---

# Persistência para usuário offline

Este é provavelmente o recurso MQTT 5 mais importante para atender o trabalho.

O enunciado exige comunicação com usuários online e persistência de dados para usuários offline.

Não precisamos de PostgreSQL ou Cassandra para isso.

Podemos usar **durable MQTT sessions**.

Cada cliente conecta com:

```text
Client ID estável
Clean Start = false
Session Expiry Interval > 0
```

Quando Bob está conectado:

```text
Bob subscribe:
CONVERSATIONS/alice_bob/123
```

Depois Bob desconecta.

Sua sessão continua existindo.

Alice publica:

```text
QoS 1
```

para aquela conversa.

O Mosquitto mantém a mensagem na fila da sessão de Bob.

Quando Bob retorna usando o mesmo Client ID e reutiliza a sessão:

```text
Mosquitto
→ entrega mensagens pendentes
```

A documentação do Mosquitto confirma que uma sessão persistente mantém subscriptions e as mensagens QoS 1/2 recebidas durante a desconexão.

Esse é exatamente o mecanismo que devemos explorar.

---

# Session Expiry Interval

MQTT 5 melhora bastante esse comportamento.

Em vez de simplesmente manter sessões eternamente, podemos definir:

```text
Session Expiry Interval
```

Por exemplo:

```text
7 dias
```

Isso significa:

> depois que Bob desconectar, preserve sua MQTT Session por até sete dias.

Se ele voltar:

```text
subscription + mensagens pendentes
```

podem ser retomadas.

Se nunca voltar, o broker eventualmente limpa os recursos.

MQTT 5 separa `Clean Start` da duração posterior da sessão através de Session Expiry Interval.

Para o trabalho, esse recurso é muito mais interessante do que simplesmente configurar uma sessão permanente sem expiração.

---

# Message Expiry Interval

Nem toda mensagem precisa sobreviver tanto quanto a sessão.

Podemos utilizar:

```text
Message Expiry Interval
```

para controlar individualmente o tempo de vida.

Por exemplo:

```text
mensagem privada:
24 horas ou alguns dias

solicitação de conversa:
1 hora

evento temporário:
alguns minutos
```

Assim:

```text
Session Expiry = 7 dias
```

não implica necessariamente:

```text
toda mensagem fica 7 dias.
```

Essa diferença é um excelente exemplo prático de MQTT 5.

---

# Persistência em disco do Mosquitto

A MQTT Session pode estar persistida logicamente, mas se o container do broker morrer sem persistência em disco, perdemos o estado.

Por isso o Mosquitto deverá utilizar:

```text
persistence true
```

Quando habilitada, sua persistência integrada grava dados de conexão, subscription e mensagens no arquivo `mosquitto.db` e os restaura quando o broker reinicia.

No Docker:

```text
Mosquitto
       ↓
/mosquitto/data
       ↓
Docker Volume
```

Assim podemos demonstrar inclusive:

```text
Bob offline
Alice envia
broker reinicia
Bob conecta
mensagem chega
```

Esse é um teste excelente para o trabalho.

---

# Limites das filas offline

O broker não deve crescer indefinidamente se um usuário desaparecer.

Mosquitto possui controles como:

```text
max_queued_messages
max_queued_bytes
```

O primeiro limita quantas mensagens QoS 1/2 podem ficar aguardando por cliente, e o segundo limita o volume de bytes.

Para o trabalho não precisamos fazer tuning sofisticado, mas vale configurar limites razoáveis e documentá-los.

Temos então três mecanismos complementares:

```text
Session Expiry
→ até quando manter o cliente

Message Expiry
→ até quando manter determinada mensagem

max_queued_messages
→ quanto acumular
```

---

# Mensagens privadas

Depois que a conversation session está estabelecida, os dois clientes assinam o mesmo tópico.

Por exemplo:

```text
CONVERSATIONS/alice_bob/abc123
```

Mensagem:

```json
{
    "version": 1,
    "type": "chat.message",
    "messageId": "uuid",
    "from": "alice",
    "timestamp": 1787869200,
    "content": "Olá!"
}
```

Para mensagens privadas eu recomendo:

```text
QoS 1
retain = false
```

Retained **não deve ser usado para chat**.

Retained representa:

> último estado conhecido daquele tópico.

Uma conversa é uma sequência de eventos.

Se usássemos retained no tópico da conversa:

```text
mensagem 1
mensagem 2
mensagem 3
```

só a mensagem 3 ficaria retida.

A persistência offline correta vem das **MQTT Sessions + QoS**, não de retained messages.

---

# Deduplicação de mensagens

QoS 1 significa:

```text
at least once
```

portanto duplicatas são possíveis.

O protocolo da aplicação deverá possuir:

```text
messageId
```

único.

Quando uma mensagem chega:

```text
messageId já processado?
    sim → descarta
    não → processa
```

Isso é responsabilidade da aplicação.

O Packet Identifier do MQTT não deve ser utilizado como identificador permanente da mensagem de chat.

---

# No Local para conversas

Há um recurso MQTT 5 particularmente interessante para nossa arquitetura: **No Local**.

Alice e Bob estão ambos inscritos no mesmo tópico:

```text
CONVERSATIONS/... 
```

Quando Alice publica, por padrão ela também pode receber sua própria publicação.

MQTT 5 permite criar a subscription com:

```text
No Local = true
```

Isso instrui o broker:

> não envie para mim as mensagens que eu mesmo publiquei.

Mosquitto suporta essa subscription option.

Isso encaixa muito bem se nossa TUI fizer **local echo**:

```text
Alice digita
↓
UI mostra imediatamente
↓
publica MQTT
```

Sem `No Local`, Alice receberia novamente a própria mensagem e precisaria deduplicá-la.

Portanto eu considero:

```text
No Local = true
```

uma ótima escolha para tópicos de conversa.

---

# Histórico das conversas

Aqui o Mosquitto **não resolve nosso problema**.

O broker entrega mensagens, mantém filas offline e pode reter um último estado.

Ele não oferece:

```text
SELECT * FROM messages
ORDER BY timestamp
```

Depois que uma mensagem foi entregue e removida da fila, ela não se transforma automaticamente em histórico consultável.

Portanto, se decidirmos mostrar histórico permanente de chat, será necessário armazenamento local ou alguma solução futura.

Entretanto, isso não é exigência atual da conversa final.

---

# Histórico de solicitações exigido na Etapa 1

O enunciado exige, para depuração, a listagem das solicitações recebidas e confirmações de aceite.

Essa informação deve ser armazenada pelo cliente.

Por exemplo:

```text
ControlEventHistory
```

em memória durante a execução.

Se quisermos preservar após reiniciar:

```text
arquivo local
SQLite
JSONL
```

podem ser usados.

MQTT não deve ser distorcido para funcionar como banco de histórico.

As sessões persistentes garantem que eventos offline sejam **entregues**, mas depois da entrega o cliente é responsável por seu histórico.

---

# Armazenamento e descoberta de grupos

Aqui podemos aplicar exatamente o mesmo padrão usado em `USERS`.

Em vez de todos os grupos competirem por uma única retained message:

```text
GROUPS
```

podemos utilizar:

```text
GROUPS/redes/meta
GROUPS/so/meta
GROUPS/compiladores/meta
```

Cada metadata é publicada como:

```text
retain = true
QoS = 1
```

Payload:

```json
{
    "groupId": "00000000-0000-0000-0000-000000000003",
    "name": "Redes",
    "leader": "00000000-0000-0000-0000-000000000001",
    "members": [
        "00000000-0000-0000-0000-000000000001",
        "00000000-0000-0000-0000-000000000002",
        "00000000-0000-0000-0000-000000000004"
    ],
    "version": 4
}
```

Todos os clientes interessados assinam:

```text
GROUPS/+/meta
```

Ao entrar no sistema recebem imediatamente as retained messages dos grupos existentes.

Isso satisfaz muito bem a exigência de listar nome, líder e membros dos grupos.

Novamente:

**Retained Message está representando o snapshot atual do grupo.**

Não o histórico das alterações.

---

# Atualização de grupo

O líder é a autoridade sobre o estado do grupo.

Quando Bob entra:

```text
antes:
members = [alice]

depois:
members = [alice, bob]
```

Alice publica novamente:

```text
GROUPS/redes/meta
retain = true
```

O retained anterior é substituído automaticamente.

Isso é exatamente o comportamento desejado para um estado mutável.

---

# Exclusão de grupo

MQTT possui ainda um comportamento útil de retained messages.

Publicar um payload vazio com:

```text
retain = true
```

remove a retained message daquele tópico.

Portanto, se futuramente adicionarmos exclusão de grupo:

```text
PUBLISH GROUPS/redes/meta
payload = empty
retain = true
```

o grupo deixa de aparecer para novos subscribers.

---

# Handshake para entrada em grupo

O requisito diz que a solicitação deve ser enviada ao líder e, após aceite, o líder atualiza `GROUPS`.

Isso pode reutilizar exatamente a infraestrutura das conversas.

Bob consulta:

```text
GROUPS/redes/meta
```

e descobre:

```text
leader = alice
```

Bob publica:

```text
CONTROL/alice
```

com:

```text
Response Topic = CONTROL/bob
Correlation Data = <UUID>
```

Payload:

```json
{
    "type": "group.join.request",
    "groupId": "00000000-0000-0000-0000-000000000003",
    "from": "00000000-0000-0000-0000-000000000002"
}
```

Alice aceita.

Primeiro atualiza:

```text
GROUPS/redes/meta
```

e depois responde a Bob usando o Response Topic e a Correlation Data.

Assim podemos construir **uma única infraestrutura genérica request/response** para:

```text
conversation request
group join request
futuramente outras negociações
```

---

# Mensagens de grupo

O chat do grupo pode usar:

```text
GROUPS/<groupId>/messages
```

por exemplo:

```text
GROUPS/redes/messages
```

Todos os membros fazem subscription.

Para atender a exigência geral de persistência offline, eu usaria:

```text
QoS 1
retain = false
```

e deixaria a MQTT Session persistente manter mensagens destinadas ao usuário que estiver temporariamente desconectado.

Isso é uma mudança importante em relação às ideias iniciais do projeto, nas quais considerávamos grupos QoS 0.

Dado o enunciado oficial, QoS 1 é mais defensável.

---

# Não usar Shared Subscriptions no chat em grupo

MQTT possui **Shared Subscriptions**, mas elas são justamente o contrário do que queremos.

Com shared subscription:

```text
Alice ─┐
Bob   ─┼── $share/group/topic
Carol ─┘
```

o broker distribui as mensagens entre consumidores.

Isso é ótimo para workers.

É péssimo para chat.

Queremos:

```text
mensagem
├── Alice
├── Bob
└── Carol
```

e não:

```text
mensagem
└── apenas um deles
```

Portanto Shared Subscription deve ser explicitamente **evitada** nos tópicos de grupo.

É um bom detalhe para citar no relatório porque demonstra que conhecemos a funcionalidade e entendemos por que ela não se aplica.

---

# No Local em grupos

No Local volta a ser útil.

Alice participa de:

```text
GROUPS/redes/messages
```

e publica nesse mesmo tópico.

Com:

```text
No Local = true
```

Alice não recebe do broker sua própria publicação.

Isso é ótimo se a TUI já mostra imediatamente:

```text
Alice: olá pessoal
```

antes da confirmação do broker.

---

# Dispatcher e Subscription Identifier

Outra funcionalidade MQTT 5 que podemos explorar é **Subscription Identifier**.

Podemos associar IDs às diferentes subscriptions:

```text
1 → USERS/+
2 → GROUPS/+/meta
3 → CONTROL/alice
4 → GROUPS/+/messages
5+ → conversations
```

Quando uma mensagem chega, a informação pode ajudar nosso dispatcher a saber por qual subscription ela foi recebida.

MQTT 5 possui suporte a Subscription Identifier, e Mosquitto suporta essa funcionalidade.

Não considero obrigatório.

Nosso dispatcher consegue trabalhar perfeitamente analisando o próprio tópico:

```text
USERS/...
GROUPS/...
CONTROL/...
CONVERSATIONS/...
```

Mas Subscription Identifier é uma funcionalidade interessante para experimentar caso a API Paho da linguagem escolhida a exponha de maneira conveniente.

---

# Payload Format Indicator e Content Type

Como provavelmente utilizaremos JSON, MQTT 5 também permite declarar metadados da publicação.

Podemos utilizar:

```text
Payload Format Indicator = UTF-8
Content Type = application/json
```

Isso torna o protocolo um pouco mais autodescritivo.

Essas propriedades existem no MQTT 5.

Não são essenciais, mas são um uso simples e correto de MQTT 5.

---

# User Properties

MQTT 5 permite adicionar pares chave/valor através de **User Properties**.

Poderíamos usar algo como:

```text
schema-version = 1
```

ou:

```text
message-kind = conversation-request
```

Entretanto, eu evitaria exagerar.

Se já temos:

```json
{
    "version": 1,
    "type": "conversation.request"
}
```

não há motivo para duplicar tudo nas propriedades MQTT.

User Properties devem ser utilizadas somente quando houver valor claro em manter determinado metadado fora do payload.

---

# Topic Alias

MQTT 5 possui Topic Alias, que reduz o custo de repetir nomes de tópicos longos durante uma conexão.

Tecnicamente poderíamos explorar isso para:

```text
CONVERSATIONS/alice_bob/...
```

Mas, para mensagens pequenas e um projeto acadêmico com poucos usuários, a otimização é irrelevante.

Eu **não colocaria Topic Alias no MVP**.

É melhor conhecê-lo e explicar por que não precisamos dele.

---

# Message Expiry por tipo de mensagem

Uma utilização particularmente boa do MQTT 5 seria definir políticas diferentes conforme o evento:

```text
Presence retained:
sem expiração ou longa

Group metadata retained:
sem expiração

Conversation request:
curta/média

Group join request:
curta/média

Chat message:
mais longa

Delivery/status temporário:
curta
```

Assim o broker participa também da política de ciclo de vida dos eventos.

---

# QoS recomendado por funcionalidade

Eu utilizaria aproximadamente:

```text
USERS/<id>
QoS 1 + Retain

GROUPS/<id>/meta
QoS 1 + Retain

CONTROL/<id>
QoS 1 + sem Retain

CONVERSATIONS/<id>
QoS 1 + sem Retain

GROUPS/<id>/messages
QoS 1 + sem Retain
```

QoS 2 provavelmente não agrega valor suficiente para justificar sua complexidade.

QoS 0 pode aparecer em funcionalidades secundárias futuramente, mas o requisito de operação offline favorece QoS 1 no núcleo.

---

# Arquitetura MQTT consolidada

A árvore que mais aproveita MQTT seria algo próximo de:

```text
USERS/
    <userId>

GROUPS/
    <groupId>/
        meta
        messages

CONTROL/
    <userId>

CONVERSATIONS/
    <pair-or-users>/
        <conversationId>
```

Por exemplo:

```text
USERS/alice
USERS/bob

GROUPS/redes/meta
GROUPS/redes/messages

CONTROL/alice
CONTROL/bob

CONVERSATIONS/alice_bob/550e8400...
```

Se quisermos seguir literalmente a nomenclatura exemplificada pelo professor:

```text
alice_Control
```

podemos fazê-lo.

Mas estruturalmente:

```text
CONTROL/alice
```

aproveita melhor hierarquia, wildcard e ACL do MQTT.

---

# Mapeamento final

A relação entre requisitos e recursos fica, portanto:

| Necessidade                       | MQTT 5 / Mosquitto                         |
| --------------------------------- | ------------------------------------------ |
| Identificação estável             | Client Identifier                          |
| Lista de usuários                 | Topic hierarchy + wildcard                 |
| Estado atual do usuário           | Retained Message                           |
| Online/offline                    | Retained + Last Will                       |
| Queda inesperada                  | Last Will                                  |
| Oscilação curta                   | Will Delay Interval                        |
| Estado de grupos                  | Retained Message                           |
| Listagem de grupos                | Wildcard subscriptions                     |
| Canal individual                  | tópico `CONTROL/<id>`                      |
| Restringir leitura do controle    | Mosquitto ACL                              |
| Solicitação de conversa           | QoS 1                                      |
| Request/response                  | Response Topic                             |
| Correlacionar aceite              | Correlation Data                           |
| Evitar request antigo             | Message Expiry Interval                    |
| Conversation ID                   | responsabilidade da aplicação              |
| Conversation Topic                | tópico dinâmico MQTT                       |
| Confirmar estabelecimento         | handshake da aplicação                     |
| Mensagem privada                  | QoS 1                                      |
| Mensagem de grupo                 | QoS 1                                      |
| Evitar receber a própria mensagem | No Local                                   |
| Duplicatas QoS 1                  | deduplicação da aplicação                  |
| Cliente temporariamente offline   | Persistent MQTT Session                    |
| Manter subscription offline       | Session Expiry Interval                    |
| Guardar mensagens offline         | QoS 1 + persistent session                 |
| Sobreviver restart do broker      | `persistence true` + volume                |
| Limitar fila offline              | `max_queued_messages` / `max_queued_bytes` |
| Tipagem do payload                | Content Type / Payload Format              |
| Auxílio ao dispatcher             | Subscription Identifier                    |
| Histórico depois da entrega       | armazenamento local; MQTT não resolve      |

A característica mais legal dessa arquitetura é que **Retained Message, Persistent Session e broker persistence resolvem três problemas diferentes**:

```text
Retained Message
→ "qual é o estado atual?"

Persistent MQTT Session
→ "o que pertence a este cliente enquanto ele está offline?"

Mosquitto persistence
→ "o broker consegue recuperar esses dados depois de reiniciar?"
```

Essa distinção provavelmente vai ser uma das partes mais importantes para entender — e depois explicar no relatório.

Também há uma quarta distinção:

```text
Conversation Session
→ conceito criado pela nossa aplicação
```

O MQTT não sabe que Alice e Bob estão "conversando". Para o Mosquitto existe apenas um tópico com publishers e subscribers. Somos nós que definimos que aquele tópico representa uma sessão, estabelecemos seu handshake, criamos seu identificador e determinamos quando ela está ativa ou encerrada.

Essa divisão deixa muito claro onde termina o protocolo MQTT e onde começa o protocolo `mqtt-chat`, que é exatamente um dos aprendizados mais interessantes que esse trabalho pode proporcionar.
