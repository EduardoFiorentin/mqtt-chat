Com a base reativa da sua interface estruturada, o front-end está pronto para refletir dinamicamente os eventos da rede. Para atingir a **Etapa 1** descrita no documento do trabalho, você precisará sair dos dados "mockados" (fictícios) no `ChatService` e implementar o motor MQTT real, além de documentar o projeto.

Aqui estão os próximos passos arquiteturais e práticos, divididos para fechar os requisitos exatos da Etapa 1:

### 1. Definição do Documento de Arquitetura (Obrigatório para Etapa 1)

Antes de codificar, você precisa elaborar o documento descrevendo o projeto do sistema. Este documento deve conter:

* **A arquitetura do sistema**.


* **A definição e o formato dos tópicos de controle** para comunicação um-a-um e em grupo.


* *Dica prática:* Defina como serão os *payloads* (o conteúdo das mensagens). Como a linguagem é livre, utilizar JSON (via biblioteca como Jackson ou Gson no Java) é a melhor abordagem para padronizar os dados que trafegam nos tópicos `USERS`, `GROUPS` e `ID_Control`.

### 2. Integração da Biblioteca Paho e Gestão de Conexão

O trabalho exige o uso exclusivo do protocolo MQTT através da biblioteca Eclipse Paho.

* Adicione a dependência do Eclipse Paho ao seu projeto Java (via Maven ou Gradle).
* Crie a classe de conexão (ex: `MqttClientManager`) que se conectará a um *broker* (como o Mosquitto local no Linux ou um broker público para testes).


* Garanta que a aplicação publique o status *online* ao iniciar e *offline* antes de encerrar. O JavaFX possui o método `stop()` no ciclo de vida da `Application` que é o lugar perfeito para disparar a mensagem *offline* e fechar a conexão graciosamente.



### 3. Implementação do Tópico `USERS` (Presença)

A interface exige a listagem dos usuários e de seus respectivos status (online/offline).

* Faça o cliente assinar o tópico de controle `USERS`.


* Ao receber uma mensagem neste tópico, o `ChatService` deve extrair o ID do usuário e o status, e atualizar a `ObservableList<UserModel>`. Graças à refatoração que fizemos, a tela `renderUsers()` da sua interface será atualizada automaticamente.

### 4. Implementação do Tópico `GROUPS` (Gestão de Grupos)

A Etapa 1 exige a criação de grupos e a listagem dos grupos cadastrados (nome, líder e membros).

* Faça o cliente assinar o tópico de controle `GROUPS`.


* Na função `renderCreateGroup()` da sua interface, quando o usuário criar o grupo, ele deve publicar um *payload* no tópico `GROUPS` se declarando como líder.


* A lista de grupos da interface deverá ser adaptada para exibir não apenas o nome, mas também o líder e os demais membros de cada grupo.



### 5. Negociação de Sessão via `ID_Control`

A solicitação e aceitação de bate-papo um-a-um deve ocorrer através de tópicos exclusivos por usuário.

* O cliente deve assinar seu próprio tópico de controle (ex: `X_Control` para um usuário X) e permitir que os demais publiquem nele.


* **Solicitação:** O usuário X envia um pedido de conversa publicando no tópico `Y_Control`.


* **Aceitação:** O usuário Y aceita, gera um ID de sessão único (ex: `X_Y_timestamp`) e responde publicando no tópico `X_Control`.


* **Depuração na Interface:** Para a Etapa 1, a tela precisa listar o histórico de solicitações recebidas e as confirmações de aceitação, exibindo explicitamente a informação do novo tópico criado (`X_Y_timestamp`) para fins de depuração. As telas `renderReceivedRequests()` e `renderSentRequests()` do seu `MainScreen` devem ser alimentadas por esses eventos.



**Preparação do ambiente Linux:** Como o sistema operacional exigido é o Linux, certifique-se de testar sua interface JavaFX e o cliente MQTT em ambiente Linux antes da entrega, garantindo que o arquivo `LEIAME.TXT` contenha os comandos exatos de compilação (ex: `mvn clean javafx:run`).

Para começarmos a colocar a mão na massa, você prefere começar desenhando a estrutura dos JSONs para o documento de arquitetura, ou prefere integrar a biblioteca Paho no código Java primeiro?