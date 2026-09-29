Aqui está uma estrutura formal e detalhada, pronta para ser copiada e colada no seu Documento de Arquitetura (Etapa 1). Ela padroniza a árvore de tópicos e define os *payloads* em JSON, cumprindo todas as exigências do trabalho.

---

# 1. Definição e Formato dos Tópicos MQTT

A arquitetura do sistema adota uma estrutura hierárquica baseada no prefixo `mqttchat/v1/`. 

O sistema divide-se em **Tópicos de Controle** (metadados, presença e negociações de sessão) e **Tópicos de Conversação** (tráfego de mensagens de chat).

Todo o armazenamento das informações passadas por tópicos deve ser feito em cada cliente. O broker garante a entrega de cada alteração 1 vez, e os clientes garantes a atualização do seu "banco de dados" local.



## 1.1 Tópicos de Controle Globais

Tópicos assinados por todos os clientes conectados, utilizados para manter o estado global da aplicação.

### 1.1.1 Presença de Usuários

* **Tópico:** `mqttchat/v1/control/users/<user_id>`
* **Descrição:** Utilizado para anunciar a entrada e saída de usuários no sistema.
* Cada usuário publica seu status quando entra ou sai do sistema. 
* Uma configuração de last-will existe para notificar todos que um dos usuários caiu, caso ocorra. 
* Os tópicos usam retained-messages para guardar sempre o último estado conhecido de cada usuário.


* **Regra de Acesso:** Todos publicam e todos assinam.
* **Payload:**
```json
{
  "id": "00000000-0000-0000-0000-000000000001",
  "status": "online" // ou "offline"
}

```



### 1.1.2 Metadados de Grupos

* **Tópico:** `mqttchat/v1/control/groups`
* Usado para divulgação das informações de todos os grupos do sistema

* Todos os usuários assinam e guardam localmente sempre que uma nova publicação ocorre - criação de grupo ou alteração de um existente.
* Apenas o usuário criador do grupo publica em relação ao seu grupo
* Todos os outros usuários escutam qualquer alteração e as replicam para um arquivo local

* **Regra de Acesso:** Todos assinam. Donos de grupos publicam.
* **Payload:**
```json
{
  "name": "nome_do_grupo",
  "leader": "00000000-0000-0000-0000-000000000001",
  "members": [
    "00000000-0000-0000-0000-000000000001",
    "00000000-0000-0000-0000-000000000002"
  ]
}

```



---

## 1.2 Tópico de Controle

### 1.2.1 Individual

Canal exclusivo para interação de controle com clientes especficos, permitindo a troca de solicitações e respostas.

* **Tópico:** `mqttchat/v1/control/<uuid-usuário>`
* **Descrição:** Funciona como a "caixa de entrada" de requisições do usuário. É utilizado para receber propostas de conversas um-a-um, respostas a solicitações enviadas e pedidos para ingressar em grupos liderados pelo proprietário do tópico.


* **Regra de Acesso:** Apenas o usuário assina seu próprio tópico. Qualquer outro usuário do sistema pode publicar neste tópico.


* **Payload por tipo de requisição:**
* O campo `from` sempre contém o ID do usuário remetente; nomes de exibição não fazem parte dos payloads de controle.
* **Solicitação de Conversa 1x1:**
```json
{
  "type": "chat_request",
  "from": "00000000-0000-0000-0000-000000000002"
}

```


* **Aceite de Conversa 1x1:**
```json
{
  "type": "chat_accept",
  "from": "00000000-0000-0000-0000-000000000001",
  "session_topic": "mqttchat/v1/chat/personal/<UUID_X>_<UUID_Y>_<TIMESTAMP>"
}
```

* **Rejeite de Conversa 1x1:**
```json
{
  "type": "chat_reject",
  "from": "00000000-0000-0000-0000-000000000001",
  "session_topic": null
}
```


### 1.2.2 Grupos

Para entrar em um grupo, o usuário deve solicitar no tópico de controle do administrador.
Este, por sua vez, pode aceitar ou rejeitar a entrada.

* **Solicitação de Ingresso em Grupo**
* Solicitação é publicada no tópico de controle do lider.
* Id do lider de todos os grupos é conhecido por todos.
```json
{
  "type": "group_join_request",
  "from": "00000000-0000-0000-0000-000000000002",
  "groupId": "00000000-0000-0000-0000-000000000003"
}

```

* **Aceite de Entrada em grupo:**
* Ao aceitar, o administrador: 
  * Publica o aceite no tópico de controle do solicitante;
  * Publica uma atualização do grupo no tópico global de grupos incluíndo o novo membro na lista de membros.
```json
{
  "type": "group_join_accept",
  "from": "00000000-0000-0000-0000-000000000001",
  "session_topic": "mqttchat/v1/chat/group/<UUID_CONVERSA_GRUPO>"
}
```

* **Rejeite de Conversa 1x1:**
  * Ao rejeitar, o adm apenas publica no tópico de controle do solicitante a rejeição.
```json
{
  "type": "group_join_reject",
  "from": "00000000-0000-0000-0000-000000000001",
  "session_topic": null
}
```

---

## 1.3 Tópicos de Conversação (Sessões)

Canais destinados exclusivamente ao tráfego de mensagens de texto entre usuários em sessões ativas.

### 1.3.1 Conversa Pessoal (Um-a-Um)

* **Tópico:** `mqttchat/v1/chat/personal/<ID_USUARIO_A>_<ID_USUARIO_B>_<TIMESTAMP>`
* **Descrição:** Canal único gerado dinamicamente após o aceite de uma solicitação de bate-papo. O uso do *timestamp* garante a unicidade da sessão caso os mesmos usuários iniciem novas conversas no futuro.


* **Regra de Acesso:** Apenas os dois usuários envolvidos na sessão assinam e publicam.
* **Formato do Payload (JSON):**
```json
{
  "from": "00000000-0000-0000-0000-000000000001",
  "text": "Conteúdo da mensagem...",
  "timestamp": "2026-10-01T14:30:00Z"
}

```



### 1.3.2 Conversa em Grupo

A conversa em grupos é feita por um tópico conhecido apenas pelos membros do grupo.

Quando ingressa, o novo membro recebe no payload do seu aceite um tópico onde deve se inscrever para acessar as conversas do grupo.

Toda a conversa é feita por um canal estático gerado no momento da criação de um novo grupo.

* **Tópico de conversa:** `mqttchat/v1/chat/group/<uuid-conversa-grupo>`

* **Regra de Acesso:** Apenas os usuários presentes na lista de `members` (definida no tópico global `GROUPS`) devem assinar e publicar neste tópico.


* **Formato do Payload (JSON):**
```json
{
  "from": "00000000-0000-0000-0000-000000000001",
  "text": "Conteúdo da mensagem para o grupo...",
  "timestamp": "2026-10-01T15:45:12Z"
}

```
