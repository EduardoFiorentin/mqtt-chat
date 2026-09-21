Aqui está uma estrutura formal e detalhada, pronta para ser copiada e colada no seu Documento de Arquitetura (Etapa 1). Ela padroniza a árvore de tópicos e define os *payloads* em JSON, cumprindo todas as exigências do trabalho.

---

# 1. Definição e Formato dos Tópicos MQTT

Para garantir a organização das mensagens e evitar conflitos no *broker*, a arquitetura do sistema adota uma estrutura hierárquica baseada no prefixo `mqttchat/v1/`. O sistema divide-se em **Tópicos de Controle** (para metadados, presenças e negociações de sessão) e **Tópicos de Conversação** (para o tráfego de mensagens de chat).

## 1.1 Tópicos de Controle Globais

Tópicos assinados por **todos** os clientes conectados, utilizados para manter o estado global da aplicação.

### 1.1.1 Presença de Usuários

* **Tópico:** `mqttchat/v1/control/USERS`
* **Descrição:** Utilizado para anunciar a entrada e saída de usuários no sistema.


* **Regra de Acesso:** Todos publicam (ao conectar/desconectar) e todos assinam.
* **Formato do Payload (JSON):**
```json
{
  "id": "nome_do_usuario",
  "status": "online" // ou "offline"
}

```



### 1.1.2 Metadados de Grupos

* **Tópico:** `mqttchat/v1/control/GROUPS`
* **Descrição:** Utilizado para divulgar e atualizar as informações estruturais de todos os grupos do sistema.


* **Regra de Acesso:** O líder de um grupo publica atualizações; todos os usuários assinam para manter a lista atualizada localmente.


* **Formato do Payload (JSON):**
```json
{
  "name": "nome_do_grupo",
  "leader": "id_do_lider",
  "members": ["id_membro_1", "id_membro_2"]
}

```



---

## 1.2 Tópico de Controle Individual

Canal exclusivo para interação de controle com um cliente específico, permitindo o roteamento de solicitações e respostas.

* **Tópico:** `mqttchat/v1/control/<ID_USUARIO>`
* **Descrição:** Funciona como a "caixa de entrada" de requisições do usuário `<ID_USUARIO>`. É utilizado para receber propostas de conversas um-a-um, respostas a solicitações enviadas e pedidos para ingressar em grupos liderados pelo proprietário do tópico.


* **Regra de Acesso:** **Apenas** o usuário `<ID_USUARIO>` assina seu próprio tópico. Qualquer outro usuário do sistema pode publicar neste tópico.


* **Formatos de Payload (JSON) por tipo de requisição:**
* **a) Solicitação de Conversa 1x1:**
```json
{
  "type": "chat_request",
  "from": "id_solicitante"
}

```


* **b) Aceite de Conversa 1x1:**
```json
{
  "type": "chat_accept",
  "from": "id_solicitado",
  "session_topic": "mqttchat/v1/chat/personal/<ID_X>_<ID_Y>_<TIMESTAMP>"
}

```


* **c) Solicitação de Ingresso em Grupo (enviada ao líder do grupo):**
```json
{
  "type": "group_join_request",
  "from": "id_solicitante",
  "group_name": "nome_do_grupo"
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
  "from": "id_remetente",
  "text": "Conteúdo da mensagem...",
  "timestamp": "2026-10-01T14:30:00Z"
}

```



### 1.3.2 Conversa em Grupo

* **Tópico:** `mqttchat/v1/chat/group/<NOME_DO_GRUPO>`
* **Descrição:** Canal estático gerado no momento da criação de um novo grupo.


* **Regra de Acesso:** Apenas os usuários presentes na lista de `members` (definida no tópico global `GROUPS`) devem assinar e publicar neste tópico.


* **Formato do Payload (JSON):**
```json
{
  "from": "id_remetente",
  "text": "Conteúdo da mensagem para o grupo...",
  "timestamp": "2026-10-01T15:45:12Z"
}

```