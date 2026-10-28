**Progresso 0.0 — MQTT Chat**

Data da análise: **27/10/2026**. Referência do repositório: `c7a7561`, considerando também o conteúdo atual do diretório de trabalho.

A comunicação privada e em grupo já possui fluxo implementado entre interface, serviços e transporte MQTT. A entrega ainda requer fechamento dos cenários offline, revisão da conformidade dos tópicos e das permissões de controle, atualização da documentação e preparação do relatório final em PDF.

Este relatório compara a implementação com o [enunciado oficial](descricao-trabalho-2026.2.pdf), páginas 1 e 2. Documentos de planejamento são usados para identificar funcionalidades extras, não para ampliar as obrigações do trabalho. Criptografia e uso de broker público não são exigidos pelo PDF.

**Como interpretar os estados**

- **Implementado:** existe um fluxo correspondente no código atual. Não significa que todos os cenários foram demonstrados com clientes e broker reais nesta análise.
- **Parcial:** há implementação, mas também lacunas ou divergências identificáveis.
- **Pendente:** o item exigido não foi localizado ou precisa ser preparado.
- **A validar:** depende de execução integrada, confirmação de interpretação ou comprovação de entrega.

A verificação foi feita por leitura do PDF, dos fontes, das configurações e dos documentos. Os **51 arquivos Java compilaram com `javac --release 21`**, usando as dependências locais e saída isolada em `/tmp`. Isso não comprova instalação com cache vazio nem execução de ponta a ponta. Não foram executados novos testes com broker nesta iteração. Nenhum código-fonte foi alterado; a modificação preexistente em `MessageModel.java` foi preservada.

**1. Requisitos de desenvolvimento e serviços — página 1 do PDF**

| Requisito | Estado | Evidência e observações |
| --- | --- | --- |
| Aplicação de bate-papo baseada em MQTT | Implementado | O cliente JavaFX publica e recebe mensagens pelo Eclipse Paho e por um broker Mosquitto. |
| Execução em Linux | Implementado; execução final a validar | Há scripts Bash, Makefile e configuração Docker. A compilação desta análise foi realizada em Linux. |
| Biblioteca Paho e linguagem contemplada pelo projeto | Implementado | Java, com `org.eclipse.paho.mqttv5.client:1.2.5` no [pom.xml](../client/pom.xml); alvo de compilação Java 21. |
| Somente MQTT na comunicação da aplicação | Implementado | A comunicação distribuída observada utiliza MQTT. Não há backend REST, HTTP entre clientes ou banco remoto no fluxo. Maven e Docker são ferramentas de preparação do ambiente. |
| Identificadores de usuário únicos e previamente conhecidos | Implementado para o conjunto configurado | `UserService.loadUsers()` disponibiliza quatro usuários com UUIDs fixos distintos. A seleção pressupõe identidades diferentes por instância; não há cadastro nem mecanismo para impedir a escolha simultânea do mesmo usuário. O cadastro não é exigido. |
| Comunicação um-a-um com usuários online | Implementado | Solicitação e aceite criam uma sessão, os participantes assinam seu tópico e o chat publica/recebe mensagens nessa sessão. |
| Comunicação em grupo com usuários online | Implementado | O grupo tem `conversationId` compartilhado. Líder e membros são associados à conversa, que usa o mesmo fluxo de envio/recepção dos chats privados. |
| Persistência de dados para usuários offline | Parcial; demonstração pendente | Sessão persistente, QoS 1 e persistência do broker estão configurados. Há recuperação de conversas ao receber mensagens, mas faltam recuperar solicitações pendentes e completar a retomada quando não houver sessão preservada. Ver item 4. |
| Tópico individual `ID_Control` | Parcial quanto à forma literal | A função está implementada em `mqttchat/v1/control/<USER_ID>`, diferente do nome especificado no PDF. |
| Somente o proprietário assina o próprio canal de controle; os demais apenas publicam | Parcial | O cliente segue essa regra nas assinaturas. Entretanto, a configuração do broker permite leitura global, sem restringir a assinatura por proprietário. Ver item 3. |
| Negociar nova sessão pelo canal de controle | Implementado | `chat_request`, `chat_accept` e `chat_reject` trafegam pelo controle individual, correlacionados por `requestId`. |
| Solicitado define sessão única e informa o tópico ao solicitante | Implementado | `sendConversationAccept()` gera o tópico pelo publisher, registra e assina a conversa, e publica a confirmação no controle do solicitante. Um UUID novo distingue sessões, inclusive do mesmo par de usuários. O exemplo `X_Y_timestamp` do PDF não é a única forma possível de gerar um identificador único. |
| Tópico `USERS` com presença na entrada e na saída | Função implementada; nomenclatura divergente | A publicação retained ocorre por usuário em `mqttchat/v1/control/users/<USER_ID>`. `App` publica online ao conectar e offline no encerramento normal. |
| Tópico `GROUPS` com nome, líder e membros | Função implementada; nomenclatura divergente | Há snapshot retained em `mqttchat/v1/control/groups`. O payload contém IDs de líder/membros, resolvidos em nomes pelo cadastro local conhecido; a interface mostra esses nomes. |
| Pedido de ingresso dirigido ao líder e atualização do grupo após aceite | Implementado no fluxo normal | O pedido usa o canal de controle do líder. O aceite inclui o solicitante na lista de membros, republica o snapshot e responde à solicitação. Faltam verificações explícitas de autoridade e remetente para entradas inconsistentes. |

Principais evidências: [App.java](../client/src/main/java/br/edu/mqttchat/client/app/App.java), [UserService.java](../client/src/main/java/br/edu/mqttchat/client/service/UserService.java), [RequestService.java](../client/src/main/java/br/edu/mqttchat/client/service/RequestService.java), [ChatService.java](../client/src/main/java/br/edu/mqttchat/client/service/ChatService.java), [GroupService.java](../client/src/main/java/br/edu/mqttchat/client/service/GroupService.java) e [MqttGateway.java](../client/src/main/java/br/edu/mqttchat/client/transport/MqttGateway.java).

**2. Etapas e materiais de entrega — página 2 do PDF**

| Exigência | Estado | Situação atual e trabalho restante |
| --- | --- | --- |
| Etapa 1: descrição do projeto, arquitetura e formatos dos tópicos | Parcial | Existem `readme.md`, `docs/topicos.md`, diagrama e documentos de arquitetura. Há formatos antigos e afirmações que não correspondem ao código; precisam ser conciliados. |
| Interface amigável com menus básicos | Implementado | JavaFX com seleção de usuário, lista de usuários, chats, solicitações recebidas/enviadas, listagem e criação de grupos. O PDF permite interface textual, mas não a exige. |
| Listar usuários e status online/offline | Implementado | `UsersPanel` observa o estado de `UserService` e mostra nome e presença dos demais usuários. |
| Criar grupo, com criador como líder quando não existir | Implementado com ressalva | `createGroup()` cria UUID próprio, torna o criador líder e primeiro membro. Rejeita nome vazio, mas não verifica se já existe um grupo com o mesmo nome. É necessário explicitar o critério de identidade: nomes repetidos podem representar grupos distintos por UUID, porém não há tratamento de “grupo já existente” pelo nome informado. |
| Listar grupos, nome do líder e demais membros | Implementado | `MainScreen.renderGroups()` mostra o nome e uma lista de participantes, distinguindo líder e membros. |
| Solicitar conversa | Implementado | Há ação na lista de usuários e publicação pelo canal de controle. |
| Histórico de solicitações recebidas e confirmações | Implementado durante a execução | `RequestService` mantém listas observáveis com os estados pendente, aceito e rejeitado; as telas mostram os eventos. O PDF não exige histórico permanente em disco. |
| Mostrar o tópico criado para depuração do aceite privado | Implementado | `SHOW_CONVERSATION_TOPIC` está habilitado; solicitações privadas aceitas mostram `sessionTopic`. |
| Etapa 2: comunicação um-a-um e em grupo | Implementado; validação integrada final pendente | Ambos usam `ChatPanel`, `ChatService`, `MqttChatPublisher` e `MqttChatGateway`. O grupo já distribui sua identidade de conversa no snapshot. |
| Relatório descritivo final em PDF | Pendente | O único PDF localizado no repositório é o enunciado. Os arquivos Markdown não substituem o PDF solicitado para a entrega final. |
| Folha de rosto com identificação dos autores | Pendente no relatório final | Há identificação de Eduardo Fiorentin em documentos existentes, mas não foi localizado o relatório final com folha de rosto. |
| Descrição do projeto e arquitetura no relatório | Parcial como material de preparação | Há conteúdo reaproveitável em Markdown; precisa refletir os mecanismos atuais e integrar o PDF final. |
| Todos os tópicos, estruturas de mensagens e mecanismos de todas as funcionalidades | Parcial | Atualizar exemplos para incluir `messageId`, `conversationId`, formato real de presença e de controle, comportamento offline, permissões e fluxo de grupos. |
| Principais aspectos da implementação | Parcial como material de preparação | Documentar composição das dependências, separação das camadas, callbacks, atualização da interface, correlação de pedidos, sessões e limites conhecidos. |
| Instruções de compilação e utilização | Parcial | `LEIAME.TXT` contém autoria, dependências e comandos, mas sua lista de funcionalidades está desatualizada. As instruções devem constar também no PDF final. |
| Um arquivo comprimido por etapa com todos os fontes e LEIAME | Pendente de preparação/comprovação | Não foi localizado pacote final de entrega. O pacote da Etapa 2 deve incluir também o relatório PDF. |
| Submissão pelo SIGAA | A validar externamente | O repositório não comprova submissão. Se o trabalho for em dupla, o PDF pede apenas uma submissão por equipe. |

Datas registradas no enunciado: **Etapa 1 — 01/10/2026; Etapa 2 final — 11/11/2026; apresentação — 12/11/2026**. São as datas do PDF, sem verificação de eventuais alterações posteriores no SIGAA.

Evidências de interface e entrega: [MainScreen.java](../client/src/main/java/br/edu/mqttchat/client/ui/screens/MainScreen.java), [UsersPanel.java](../client/src/main/java/br/edu/mqttchat/client/ui/panels/UsersPanel.java), [ChatPanel.java](../client/src/main/java/br/edu/mqttchat/client/ui/panels/ChatPanel.java), [LEIAME.TXT](../LEIAME.TXT) e [Makefile](../client/Makefile).

**3. Contratos MQTT e conformidade com o PDF**

| Função | Nome no enunciado | Implementação atual |
| --- | --- | --- |
| Controle individual | `<ID>_Control` | `mqttchat/v1/control/<USER_ID>` |
| Presença | `USERS` | `mqttchat/v1/control/users/<USER_ID>` |
| Informações de grupos | `GROUPS` | `mqttchat/v1/control/groups` |
| Sessão privada | Nome correspondente ao identificador único da sessão; `X_Y_timestamp` como exemplo | `mqttchat/v1/chat/personal/<UUID_DA_SESSAO>` |
| Mensagens de grupo | Comunicação em grupo obrigatória; sem formato literal específico para esse tópico | `mqttchat/v1/chat/group/<CONVERSATION_ID>` |

O comportamento de controle tem correspondência funcional, mas os três primeiros nomes **não coincidem literalmente** com os exigidos. Para fechar essa pendência, deve-se adequar os nomes ou obter confirmação de que a convenção hierárquica será aceita e registrar essa decisão. Não é possível declarar conformidade literal apenas porque a função é equivalente. Os nomes não foram modificados nesta análise.

Em permissões, [MqttUsersGateway.java](../client/src/main/java/br/edu/mqttchat/client/transport/gateways/MqttUsersGateway.java) e [MqttRequestsGateway.java](../client/src/main/java/br/edu/mqttchat/client/transport/gateways/MqttRequestsGateway.java) assinam o controle do usuário conectado. Porém, a [ACL](../broker/mqtt/config/acl) autoriza `admin` a ler e escrever em todos os tópicos, além de permitir leitura global para anônimos; [mosquitto.conf](../broker/mqtt/config/mosquitto.conf) permite conexões anônimas. Assim, o comportamento correto do cliente está implementado, mas a restrição de que outros usuários somente publiquem no controle alheio não é imposta pelo broker. A escolha de como garantir essa restrição é distinta de implantar autenticação avançada ou criptografia, que não são exigidas.

Os formatos atuais são:

- Presença: `id` e `status` booleano; QoS 1 e retained.
- Grupos: lista de objetos com `groupName`, `groupId`, `leaderId`, `membersId` e `conversationId`; QoS 1 e retained. Os nomes dos usuários vêm da lista local conhecida.
- Controle: `type`, `requestId`, `from` e `data`; QoS 1 e sem retained. `data` varia entre solicitação, aceite e rejeição, com `groupId` e/ou `sessionTopic` quando aplicáveis.
- Chat privado e de grupo: `messageId`, `from`, `text` e `timestamp`; QoS 1 e sem retained. Na entrada, o cliente aceita também `fromUserId` como nome alternativo para o remetente e atribui um ID local quando recebe mensagem antiga sem `messageId`.
- O modelo local registra remetente, criação e recebimento. `receivedAt` é calculado no destinatário e não altera o contrato MQTT.

Esses contratos estão em [MqttTopic.java](../client/src/main/java/br/edu/mqttchat/client/protocol/topics/MqttTopic.java), [protocol/models](../client/src/main/java/br/edu/mqttchat/client/protocol/models) e [transport/publishers](../client/src/main/java/br/edu/mqttchat/client/transport/publishers).

**4. Persistência offline: o que existe e o que falta**

Já estão implementados Client ID estável por usuário, `Clean Start=false`, `Session Expiry Interval=86400` segundos, QoS 1 em publicações/assinaturas, persistência interna do Paho e persistência do Mosquitto em diretório montado pelo [setup.sh](../broker/setup.sh). As assinaturas das conversas privadas são feitas no aceite; as de grupos são preparadas para o líder e os membros.

Houve evolução em relação ao [mapeamento de 12/10](mapeamento_conclusao.md): `ChatService.receiveMessage()` agora cria uma conversa quando recebe uma mensagem para sessão ainda desconhecida. Portanto, **não é correto afirmar que toda mensagem entregue após reiniciar é descartada por ausência de conversa local**. Grupos podem recuperar nome, membros e `conversationId` pelo snapshot retained, e `addConversation()` atualiza o nome sem perder as mensagens já recebidas.

| Cenário | Avaliação do código atual |
| --- | --- |
| Conversa já estabelecida, destinatário fecha e retorna antes de expirar a sessão | Há suporte no transporte e no tratamento da mensagem recebida. Ainda precisa ser demonstrado com broker real, tanto no privado quanto no grupo. |
| Reinício sem novas mensagens pendentes | Conversas privadas e solicitações anteriores não são recarregadas do disco; a lista privada pode permanecer vazia até chegar uma mensagem. A persistência Paho não é persistência desses modelos de domínio. |
| Solicitante fecha antes de receber o aceite | `handleChatRequestAccept()` procura o request somente em `sentRequests`, que é reiniciado vazio. A confirmação pode ser consumida sem criar a conversa nem executar sua assinatura. É uma lacuna concreta na recuperação do fluxo de controle. |
| Membro volta a um grupo | O snapshot permite preparar a conversa novamente. A entrega de mensagens publicadas durante a ausência depende de assinatura anterior e sessão preservada. |
| Reconexão automática com sessão preservada | Paho está configurado para reconectar; é necessário demonstrar que o fluxo retoma sem perder a utilização da conversa. |
| Reconexão sem sessão preservada | `connectComplete()` apenas escreve no console. Não há rotina explícita de recuperação das assinaturas e republicação de presença nesse callback. |
| Usuário nunca assinou a sessão ou retorna após expiração | Não há garantia implementada de entrega retroativa. O limite de 24 horas e a necessidade de assinatura prévia devem ser explicados no relatório. |

Para fechar o requisito, recuperar o contexto mínimo necessário às operações pendentes, coordenar a retomada das assinaturas e demonstrar entrega offline nas duas modalidades. **Histórico permanente de todas as mensagens não é exigido pelo PDF** e não precisa ser introduzido para resolver esse requisito. O PDF também não especifica prazo mínimo de retenção; a política escolhida precisa ser documentada.

**5. Pendências de implementação e validação, em ordem de fechamento**

1. **Fechar os cenários offline.** Corrigir a recuperação das solicitações que aguardam resposta; verificar a retomada com e sem sessão preservada; demonstrar entrega privada e em grupo após encerrar e reabrir o cliente.
2. **Resolver a conformidade dos tópicos e do acesso ao controle.** Tratar a nomenclatura literal e a restrição de leitura do canal alheio, conforme item 3.
3. **Completar os pontos de consistência que afetam os fluxos exigidos.** Os riscos abaixo foram identificados no código; os casos concorrentes precisam ser reproduzidos para avaliar seu impacto prático.
4. **Consolidar documentação e relatório PDF.** Descrever o comportamento efetivo, os contratos finais, a política offline e os limites conhecidos; atualizar as instruções de utilização.
5. **Validar e preparar a entrega.** Executar o roteiro integrado, verificar compilação/execução em ambiente limpo, montar o arquivo comprimido e submeter pelo SIGAA.

| Ponto de consistência | Situação observada | Ação necessária ou recomendada |
| --- | --- | --- |
| Atualizações concorrentes de grupos | Cada publicação contém a lista inteira; `replaceGroups()` substitui o estado local. Dois clientes podem publicar snapshots baseados em estados antigos e sobrescrever grupos/membros. | Validar criação e adesão concorrentes; resolver perda de atualização para manter o catálogo consistente. |
| Autoridade do líder e remetente das respostas | O fluxo normal envia pedidos ao líder, mas o aceite não confere explicitamente a liderança do usuário conectado. Handlers de respostas não encaminham `from` ao serviço para verificar o remetente esperado. | Validar liderança e correlação antes de aplicar mudanças. |
| Solicitações duplicadas de ingresso | O botão é desabilitado na célula após o envio, mas pode reaparecer habilitado ao reconstruir a tela; o serviço não bloqueia novos pedidos enviados para o mesmo grupo. O receptor pode ignorá-los por já existir pedido da mesma pessoa/grupo. | Manter disponibilidade do botão coerente com o estado do serviço e evitar pedidos que fiquem pendentes sem resposta. |
| Reentrega de mensagens QoS 1 | `messageId` existe, mas não há conjunto de IDs já processados. `pendingOutgoingMessages` suprime um eco próprio por tópico/texto/horário, não toda reentrega recebida. | Implementar deduplicação se for assumir na documentação que uma mensagem aparece uma única vez. Não é uma função explicitamente exigida pelo PDF, mas é uma melhoria documentada relevante. |
| Primeiro envio após aceite | O solicitante só assina depois de processar a confirmação. O aceitante pode enviar antes dessa assinatura. | Demonstrar esse cenário e tratar eventual perda. Um terceiro passo de prontidão é uma opção, não uma exigência formal do enunciado. |
| Criação de grupo já conhecido | Nomes repetidos são aceitos com novos UUIDs. | Definir e documentar o critério de existência e ajustar o fluxo caso o nome deva identificar um grupo existente. |
| Falhas de rede e encerramento | Há esperas MQTT síncronas em caminhos chamados pela interface. Uma falha ao publicar offline em `App.stop()` pode impedir a desconexão posterior. | Verificar comportamento com broker indisponível e tratar falhas sem bloquear a utilização ou indicar sucesso indevido. |

Esses pontos não significam que o chat online esteja ausente. O envio, a recepção, as assinaturas e a atualização da interface já existem. Evitar usar TODOs antigos ou o levantamento de 12/10 como descrição atual da implementação.

**6. Funcionalidades extras e mecanismos documentados**

Esta lista distingue recursos já presentes de propostas futuras. O PDF exige o resultado funcional; não exige especificamente MQTT 5, retained, Last Will ou propriedades avançadas.

| Recurso | Estado atual | Relação com o trabalho e fonte documental |
| --- | --- | --- |
| JavaFX reativo e dispatcher próprio | Implementado | Escolhas de arquitetura além do mínimo tecnológico do PDF. Descritas em [readme.md](../readme.md) e nos documentos de arquitetura. |
| Mensagens com nome do remetente, horário local de recebimento e quebra de linha | Implementado | Melhoria de interface em `ChatPanel` e `MessageModel`; supera a exigência genérica de interface amigável. |
| Aceite e rejeição explícitos de pedidos privados e de grupos | Implementado | O PDF explicita o aceite; a rejeição e sua representação de estado complementam o fluxo. Documentadas em [topicos.md](topicos.md) e `readme.md`. |
| Retained para presença e catálogo de grupos | Implementado | Forma escolhida para distribuir estado, descrita em [recurso_por_funcionalidade.md](recurso_por_funcionalidade.md). |
| QoS 1, sessão com expiração e persistência Mosquitto/Paho | Implementado como mecanismo; resultado offline parcial | Sustentam o requisito obrigatório de entrega offline. Sua configuração não equivale, isoladamente, a cumprir todos os cenários. |
| Reconexão automática | Parcial | Configuração Paho presente; coordenação de recuperação incompleta. Prevista em [descricao_completa_v1.md](descricao_completa_v1.md). |
| ID de mensagem e deduplicação | Parcial | ID preservado no envio/recepção e supressão de eco próprio presentes; deduplicação geral ausente. Prevista em `descricao_completa_v1.md` e `recurso_por_funcionalidade.md`. |
| Last Will e Will Delay | Não implementados | Planejados para presença em encerramento inesperado. `topicos.md` afirma existir Last Will, mas não há sua configuração no código atual. O PDF exige explicitamente presença no início e no encerramento normal. |
| Message Expiry por tipo de evento | Não implementado | Não confundir com Session Expiry, que existe. Proposto em `recurso_por_funcionalidade.md`. |
| Response Topic e Correlation Data nativos do MQTT 5 | Não implementados | A correlação atual usa `requestId` no JSON e o destinatário é definido pela aplicação. Alternativa proposta em `recurso_por_funcionalidade.md`, sem necessidade de substituir o fluxo atual para cumprir o PDF. |
| No Local | Não configurado | O eco é tratado na aplicação. A opção de assinatura é sugerida em `recurso_por_funcionalidade.md`. |
| Handshake adicional de prontidão | Não implementado | Sugestão de robustez em `recurso_por_funcionalidade.md`; o fluxo atual tem solicitação e aceite/rejeição. |
| Exclusão de grupos | Não implementada | Evolução futura descrita em `recurso_por_funcionalidade.md`; não exigida pelo PDF. |
| Histórico permanente de conversas e eventos de controle | Não implementado | Históricos atuais ficam em memória. Arquivo local, SQLite/JSONL ou outro armazenamento são propostas, não obrigações de histórico permanente. |
| Criptografia ponta a ponta privada e em grupo | Não implementada | Planejada em [README.md](../README.md) e `descricao_completa_v1.md`; fora dos requisitos obrigatórios. As mensagens atuais trafegam como texto em JSON. |
| TLS e autenticação avançada/dispositivos | Não implementados | Há autenticação básica compartilhada no broker, sem isolamento por usuário. Evoluções citadas em `README.md`; distintas da regra de acesso ao controle exigida pelo PDF. |
| Broker público | Não configurado no cliente | `MqttGateway` aponta para `localhost:1883`. Citado como alternativa de testes em [etapas_entrega_1.md](etapas_entrega_1.md); não é requisito obrigatório. |
| Backend central, cadastro, pesquisa de usuários e consulta de chaves | Ausentes e fora da arquitetura-base atual | Aparecem no `README.md` antigo; `descricao_completa_v1.md` retira esses componentes do núcleo obrigatório. |
| PostgreSQL, Cassandra, múltiplos dispositivos e escalabilidade | Não implementados | Planejamento antigo ou evolução futura de `README.md`. Não são lacunas do escopo exigido pelo PDF. |
| Subscription Identifier, Payload Format Indicator, Content Type e User Properties | Sem configuração explícita localizada | Recursos de exploração descritos em `recurso_por_funcionalidade.md`; o dispatcher atual usa prefixos de tópicos e a serialização usa JSON. |
| Topic Alias e políticas específicas de limite de fila | Sem configuração explícita localizada | Otimizações/propostas em `recurso_por_funcionalidade.md`. Isso não afirma ausência de mecanismos ou limites padrão internos das bibliotecas e do broker. |
| TUI em Python/C++ e Docker Compose | Propostas anteriores, não a solução atual | O cliente é JavaFX e o broker usa `docker run` em script. A interface textual e o Compose não são requisitos do trabalho. |

**7. Documentação que precisa ser conciliada**

- [README.md](../README.md) e [readme.md](../readme.md) são arquivos distintos. O primeiro ainda mistura planos de backend, criptografia, inbox privada, Docker Compose e grupos sem entrega offline. O segundo está mais próximo da arquitetura atual, mas seus exemplos de chat e grupos não incluem respectivamente `messageId` e `conversationId`.
- [topicos.md](topicos.md) afirma que Last Will e replicação em arquivo local já existem, descreve presença como texto e mostra contratos antigos de controle. O código usa status booleano, snapshots de grupos com outros campos e envelopes com `requestId`/`data`. A afirmação de entrega “1 vez” não representa a deduplicação implementada.
- [arquitetura_de_integra_o_mqtt_e_javafx.md](arquitetura_de_integra_o_mqtt_e_javafx.md) atribui parse de JSON aos serviços, em conflito com [regras.md](regras.md). No fluxo atual, os gateways interpretam payloads e encaminham dados aos serviços.
- [mapeamento_conclusao.md](mapeamento_conclusao.md) é um registro histórico de 12/10. A ausência de chat real, de assinatura de sessão e de identidade compartilhada de conversa de grupo já foi superada. Suas pendências precisam ser lidas à luz deste relatório.
- [LEIAME.TXT](../LEIAME.TXT) ainda lista apenas presença, grupos e handshake como funcionais; incluir utilização dos chats privado e em grupo, demonstração offline e política de sessão.
- [pom.xml](../client/pom.xml) ainda contém a URL placeholder `%REPOURL%`. A compilação com dependências locais passou, mas o procedimento de preparação em ambiente limpo precisa ser validado e essa configuração revisada.

**8. Roteiro de aceitação para a entrega final**

| Verificação | Resultado esperado |
| --- | --- |
| Iniciar clientes com identidades diferentes e encerrar um deles normalmente | Lista de usuários e presença atualizadas nos outros clientes. |
| Solicitar conversa, aceitar e rejeitar em casos separados | Estados corretos em ambos os lados; tópico único exibido quando houver aceite. |
| Trocar mensagens privadas nos dois sentidos e manter mais de uma sessão | Mensagens na conversa correta, com remetente e horário; envio inicial após aceite sem perda. |
| Criar grupo e aceitar dois participantes | Nome, líder e membros iguais nos clientes; todos os membros conversam no mesmo tópico. |
| Rejeitar ingresso e usar cliente que não é membro | Membership não muda indevidamente; o cliente não prepara conversa de grupo para não membros. |
| Fechar cliente de sessão já estabelecida, enviar mensagens e reabrir | Entrega das mensagens pendentes no privado e no grupo dentro da política configurada. |
| Fechar solicitante antes da resposta e aceitar no outro cliente | Ao retornar, a confirmação é correlacionada e a conversa fica utilizável. Este caso expõe a lacuna atual de requests em memória. |
| Interromper e restabelecer broker/conexão | Operações retomadas, assinaturas recuperadas quando necessário e presença coerente. |
| Tentar assinar controle de outro usuário | Restrição de acesso compatível com o enunciado, além do comportamento cooperativo da interface. |
| Criar/atualizar grupos simultaneamente | Catálogo e membros não são perdidos por snapshots concorrentes. |
| Reproduzir envio repetido/reentrega | Identificar e documentar o comportamento; comprovar deduplicação se essa garantia for declarada. |
| Compilar e executar seguindo apenas o material entregue | Comandos, dependências, autoria, relatório PDF e arquivo comprimido completos e coerentes. |

O núcleo de chat online já está implementado. O fechamento deve concentrar-se nas lacunas de recuperação e conformidade, na demonstração dos fluxos e nos materiais obrigatórios da entrega, mantendo os extras claramente separados.
