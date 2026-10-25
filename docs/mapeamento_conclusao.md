Mapeamento da conclusão do mqtt-chat — 12/10/2026

O cliente já possui a base de controle: presença, catálogo de grupos, solicitações e respostas. A principal parte ainda incompleta é a comunicação efetiva entre clientes, seguida da recuperação das conversas para entrega offline. Criptografia e broker público estão fora deste levantamento, conforme a delimitação do projeto.

Escopo e fontes

- Regras para qualquer implementação: [regras.md](regras.md).
- Arquitetura atual: Java 21, JavaFX, Eclipse Paho MQTT 5, Jackson, Mosquitto local; clientes independentes, sem backend de negócio central. `app/App.java` monta as dependências; `ui` apresenta o estado; `service` executa operações; `model` representa o domínio; `protocol` descreve mensagens de rede; `transport` adapta MQTT e protocolo aos serviços.
- Base dos requisitos: [descricao_completa_v1.md](descricao_completa_v1.md), especialmente as etapas 1 e 2, e [etapas_entrega_1.md](etapas_entrega_1.md). O [readme.md](../readme.md) descreve melhor a arquitetura implementada; o [LEIAME.TXT](../LEIAME.TXT) reconhece o estágio atual.
- Não foi encontrado o enunciado original independente dessas descrições. A classificação abaixo representa o escopo obrigatório reconstruído dos documentos disponíveis, sem transformar todas as sugestões arquiteturais em exigências formais.
- A interface atual é JavaFX. Referências antigas a TUI, C++, Python, PostgreSQL e backend central não são trabalho pendente do cliente atual.
- Para entrega offline, considero conversas privadas e grupos: `descricao_completa_v1.md` explicita essa abrangência. O `README.md` maiúsculo contém uma proposta anterior que dispensa entrega offline em grupos; essa divergência precisa ser eliminada na documentação final.

Situação por funcionalidade

| Funcionalidade | Situação observada no código | O que falta |
| --- | --- | --- |
| Identidade e seleção de usuário | Implementada, com quatro usuários conhecidos e UUIDs fixos | Validar execução simultânea com identidades distintas; cadastro não é necessário |
| Transporte MQTT 5 e dispatcher próprio | Implementados | Integrar o ciclo de vida das conversas às assinaturas e ao roteamento |
| Presença online/offline | Implementada para abertura e fechamento normal, com retained por usuário | Validar com múltiplas instâncias; recuperação de conexão precisa ser completada |
| Criação e listagem de grupos, líder e membros | Implementadas com snapshot retained global | Resolver identidade da conversa e risco de sobrescrita entre atualizações concorrentes |
| Solicitar, aceitar e rejeitar conversa privada | Implementado o controle e o registro local de aceite/rejeição | Tornar o tópico negociado uma sessão de conversa efetivamente assinada e utilizada |
| Solicitar, aceitar e rejeitar entrada em grupo | Implementado o controle e a atualização de membros | Abrir/assinar a conversa para líder e membros; consolidar validações do fluxo |
| Histórico de solicitações e confirmação com tópico | Implementado em memória; tópico privado exibido na interface | Alinhar o valor exibido ao tópico real usado na comunicação |
| Mensagens privadas | Incompletas | Conectar envio, recepção, identificação da conversa e exibição |
| Mensagens em grupo | Ausentes como fluxo completo | Implementar publicação, assinatura, recepção e acesso pela interface |
| Entrega offline | Configuração MQTT presente; funcionalidade incompleta | Recuperar contexto local e processar mensagens pendentes na conversa correta |
| Reconexão | Paho configurado para reconectar | Recuperar assinaturas quando necessário, presença e estado operacional |
| Deduplicação | Parcial em solicitações; ausente em mensagens | Identificação e processamento idempotente das mensagens |
| Documentação e validação da entrega | Documentação e scripts existem | Conciliar documentos e executar os cenários de aceitação |

Bloqueios da comunicação obrigatória, em ordem de implementação

1. Unificar a identidade de conversa e o tópico utilizado pelo transporte.

   Evidências: `service/ChatService.java`, métodos `createConversation` e `addConversation`; `service/RequestService.java`, métodos `sendConversationAccept` e `handleChatRequestAccept`; `transport/gateways/MqttChatGateway.java`, método `subscribeForUser`; `transport/publishers/MqttChatPublisher.java`, método `sendPrivateMessage`.

   O aceite privado informa apenas uma string UUID como `sessionTopic`. Entretanto, a assinatura atual usa `mqttchat/v1/chat/personal/<UUID_DO_USUARIO>`, e o publisher também publica pelo ID do destinatário. Nenhum dos dois usa a sessão criada no aceite. Publicar diretamente no UUID informado também não corresponderia aos prefixos registrados no dispatcher.

   Falta definir uma representação coerente entre identificação de domínio, payload de aceite e tópico MQTT; assinar a sessão nos dois participantes; usar a mesma sessão no envio e na recepção. A montagem/interpretação do tópico deve ficar no transporte, respeitando `regras.md`. O contrato documentado usa `mqttchat/v1/chat/personal/<ID_DA_SESSAO>`.

   Critério de conclusão: após A solicitar e B aceitar, ambos utilizam a mesma sessão única, e o tópico mostrado na confirmação corresponde ao utilizado na rede. Rejeitar não abre conversa. Validar também o primeiro envio imediatamente após o aceite, para identificar eventual publicação anterior à assinatura do outro participante.

2. Completar mensagens privadas de ponta a ponta.

   Evidências: `ui/panels/ChatPanel.java`, método `sendMessage`; `service/ChatService.java`, métodos `addMessage` e `receivePrivateMessage`; `app/App.java`; `model/MessageModel.java`.

   O botão Enviar chama `addMessage`, que apenas adiciona texto ao histórico local. `MqttChatPublisher` existe, mas não é instanciado nem ligado ao fluxo da aplicação. O gateway recebe o tópico, mas não o repassa ao serviço. A recepção no serviço apenas imprime o texto no console. O modelo de mensagem possui texto e horário, sem remetente.

   Falta ligar a operação de envio ao publisher; encaminhar a identificação da conversa recebida; inserir a mensagem no histórico correto; preservar remetente e horário de origem; exibir quem enviou. Definir como o próprio envio aparecerá para evitar duplicação entre inclusão local e retorno pelo broker.

   Critério de conclusão: A e B trocam mensagens nos dois sentidos, com autoria e horário, e conversas simultâneas não misturam conteúdo. Cada mensagem aparece uma vez por participante.

3. Completar conversas em grupo, incluindo identidade estável.

   Evidências: `service/GroupService.java`, métodos `createGroup` e `replaceGroups`; `protocol/models/GroupInformationPayload.java`; `service/RequestService.java`, métodos `sendGroupJoinAccept` e `updateSentGroupJoinRequest`; `app/App.java`, método `configureDispatcher`; `ui/screens/MainScreen.java`, método `renderGroups`.

   O `conversationId` do grupo é aleatório e local: não integra o snapshot publicado. Cada cliente que descobre um grupo gera seu próprio identificador, e o líder também pode gerar outro ao reiniciar. O aceite informa o UUID local do líder, mas o receptor somente atualiza a solicitação; não cria a conversa nem assina o tópico. A criação do grupo também não abre a conversa para o líder.

   Além disso, `CHAT_GROUP` está registrado no gateway de metadados de grupos, que espera `GroupInformationPayload`, não mensagens de chat. Não há assinatura/publicação de mensagens de grupo ligada ao fluxo nem ação para abrir seu chat na listagem de grupos.

   Falta estabelecer uma identidade comum e estável da conversa do grupo, por derivação do ID do grupo ou distribuição explícita; criar/recuperar a conversa para membros e líder; integrar assinatura, publicação, recepção e interface. O tráfego de chat precisa de tratamento distinto do snapshot de grupos. Somente membros devem ter acesso à operação de conversar pela aplicação.

   Critério de conclusão: líder A aceita B e C; os três conversam na mesma sessão, reconhecem os remetentes e continuam usando a mesma conversa após reiniciar. D, sem ser membro, não recebe acesso ao chat pelo cliente.

4. Fechar a entrega offline no nível da aplicação.

   Evidências: `transport/MqttGateway.java`, método `connect`; listas em `ChatService` e `RequestService`; `broker/mqtt/config/mosquitto.conf`; `broker/setup.sh`.

   Já existem Client ID estável, `Clean Start=false`, expiração de sessão de 86400 segundos, QoS 1, persistência Paho em arquivo e persistência do Mosquitto em diretório montado. Esses itens não precisam ser refeitos.

   Faltam as assinaturas das conversas e a recuperação do contexto de domínio. Reiniciar a aplicação perde conversas e solicitações em memória. A persistência interna do Paho não grava esses modelos. Uma resposta de aceite recebida depois da reabertura procura a solicitação na lista vazia e não cria a conversa. Mensagens privadas recebidas ainda são apenas impressas no console.

   É necessário preservar ou reconstruir os metadados mínimos por usuário: identificação das conversas, participantes/grupos e correlação das solicitações que aguardam resposta. A recuperação deve ocorrer antes do consumo efetivo das mensagens pendentes, ou a aplicação deve adiá-las até ter contexto. Não é necessário implantar um banco de histórico permanente.

   Critério de conclusão: com conversa previamente estabelecida, B fecha o cliente, A envia mensagens e B reabre com a mesma identidade; as mensagens aparecem na conversa correta. Repetir com grupo e com aceite de uma solicitação enquanto o solicitante está offline. O prazo garantido precisa respeitar a expiração configurada da sessão.

5. Completar recuperação de conexão e tratamento de falhas do fluxo.

   Evidências: `transport/MqttGateway.java`, callbacks `disconnected` e `connectComplete`; `app/App.java`, métodos `setupAndConfigMqtt` e `stop`.

   A reconexão automática está habilitada, mas os callbacks apenas escrevem no console. Não há coordenação explícita para refazer as assinaturas quando a sessão não for recuperada nem para republicar presença e atualizar o estado operacional da aplicação. As operações aguardam conclusão MQTT e são chamadas a partir da thread JavaFX em vários fluxos, podendo bloquear a interface em falhas de rede. No fechamento, uma falha ao publicar presença pode impedir a chamada posterior de desconexão.

   Falta integrar o ciclo de conexão ao estado do cliente, tratar falhas de envio sem apresentar sucesso indevido e garantir encerramento dos recursos. Ao mover operações para background, manter alterações observáveis na thread JavaFX e evitar chamadas bloqueantes no callback MQTT.

   Critério de conclusão: interromper e restabelecer o broker permite voltar a conversar, com presença coerente e interface utilizável. Validar tanto sessão preservada quanto sessão ausente. Esta última não implica recuperar mensagens já perdidas pelo broker.

Correções de consistência para fechar os fluxos

| Item | Evidência e impacto | Correção necessária |
| --- | --- | --- |
| Mensagens duplicadas | `ChatMessagePayload` não possui ID de mensagem; não há controle de mensagens já processadas | Introduzir identificação e deduplicação no fluxo de mensagens, como previsto nos documentos; tratar também o retorno do próprio envio |
| Solicitações repetidas | `handleChatRequest` não ignora a repetição de um ID já rejeitado; pedidos de grupo são filtrados por pessoa/grupo/estado, não pelo mesmo critério de identidade | Tornar o processamento de um mesmo request idempotente; manter respostas associadas ao request correto |
| Pedidos de grupo presos em pendente | O botão de solicitar entrada volta a ficar disponível ao reconstruir a tela; o serviço publica outro request; o receptor pode ignorá-lo porque já existe pedido da mesma pessoa/grupo | Derivar a disponibilidade do botão do estado do serviço e impedir solicitações pendentes duplicadas no serviço |
| Autoridade e correlação | `sendGroupJoinAccept` confere o grupo do pedido, mas não verifica explicitamente que o usuário conectado é o líder; os handlers de resposta descartam `from` | Validar líder, remetente esperado, grupo e transição de estado antes de aplicar a resposta, sem exigir autenticação avançada |
| Sobrescrita do catálogo de grupos | `MqttGroupsPublisher.publishGroups` publica toda a lista; `GroupService.replaceGroups` substitui toda a lista local | Resolver perda de atualizações: dois clientes podem publicar snapshots derivados de estados antigos e apagar grupos/membros um do outro. É um risco inferido do fluxo, ainda não reproduzido em teste concorrente |

Para o catálogo, escolher uma estratégia pequena de atualização sem perda. Publicação retained por grupo é uma possibilidade, mas muda o contrato atual. Não trocar tópicos ou formatos silenciosamente: registrar a decisão e adaptar os participantes em conjunto. A seleção da solução é parte da implementação, não uma refatoração geral prévia.

Aplicação das regras de arquitetura

- `model` e `ui` não importam Paho, Jackson ou classes de protocolo. Os gateways desserializam payloads próprios e encaminham dados aos serviços; preservar essa separação.
- `service` não importa Paho, Jackson, `MqttTopic` ou payloads, mas `GroupService` e `RequestService` dependem de publishers concretos. Esse acoplamento existente merece atenção nas alterações; não justifica introduzir uma camada genérica ou refatorar todo o projeto antes de completar os fluxos.
- `ConversationModel.topic()` e `sessionTopic` nos requests merecem uma definição clara: identidade opaca da sessão no domínio, montagem/interpretação de endereço MQTT no transporte. Não introduzir manipulação de prefixos e caminhos MQTT nos serviços/modelos.
- O documento `arquitetura_de_integra_o_mqtt_e_javafx.md` atribui parse de JSON aos serviços. Isso conflita com `regras.md`; vale a regra atual: adaptação no transporte, regras de negócio nos serviços.
- Há TODOs e logs antigos que dizem “não tratado” sobre operações já implementadas. Não usar esses comentários como inventário confiável. Comentários e código comentado preexistentes devem ser preservados conforme `regras.md`; não incluir uma limpeza geral no escopo.
- Cada implementação deve alterar o mínimo necessário, preservar contratos salvo mudança exigida pela tarefa, compilar e conferir as fronteiras entre camadas.

Documentação e entrega

- Conciliar `README.md` e `readme.md`: o primeiro ainda descreve backend, criptografia e decisões antigas; o segundo descreve a estrutura atual, mas apresenta o chat negociado como se estivesse integrado. Deixar explícito o que está implementado e o que está planejado.
- Atualizar o `LEIAME.TXT` ao concluir a mensageria, com execução de múltiplas instâncias e demonstração offline. Os comandos de compilação e execução já existem.
- Registrar a convenção definitiva dos tópicos e formatos. As descrições do enunciado usam `USERS`, `GROUPS` e `<ID>_Control`; a implementação usa `mqttchat/v1/control/...`. Sem o enunciado original, não é possível concluir se os nomes literais são exigidos. Tratar como pendência de conformidade documental, não como motivo para renomear preventivamente.
- O `pom.xml` contém a URL placeholder `%REPOURL%`. A compilação com dependências em cache passou, mas isso não valida instalação em ambiente limpo; corrigir essa configuração e validar o build da entrega nesse ambiente.

Cenários mínimos para considerar concluído

| Cenário | Resultado esperado |
| --- | --- |
| Duas instâncias com identidades diferentes | Presença atualizada na abertura e no encerramento normal |
| Solicitação privada aceita/rejeitada | Estados corretos em ambos; tópico comum no aceite; nenhuma conversa criada na rejeição |
| Chat privado bidirecional e conversas simultâneas | Entrega e autoria corretas, sem misturar sessões |
| Grupo com líder e dois membros | Criação, descoberta, aceite/rejeição e mensagens para todos os membros |
| Cliente fechado durante mensagens privadas e de grupo | Ao reabrir, entrega das mensagens pendentes nas conversas corretas |
| Solicitante fechado antes da resposta | Ao reabrir, correlação da resposta e criação da conversa quando aceita |
| Reconexão e reinício do broker com persistência | Retomada das operações, assinaturas e presença; entrega pendente dentro das condições configuradas |
| Reentrega de publicação/request | Uma única mensagem ou transição de estado efetiva |
| Criações/alterações concorrentes de grupos | Nenhum grupo ou membro perdido por substituição de snapshot antigo |
| Compilação e execução Linux conforme LEIAME | Comandos reproduzíveis e documentação coerente com o comportamento |

O que não deve bloquear a conclusão obrigatória

Criptografia/E2EE, broker público, TLS, autenticação avançada, backend central, banco de histórico permanente, cadastro/pesquisa de usuários, migração para TUI, exclusão de grupos, transferência de liderança e funcionalidades avançadas de MQTT não são pendências obrigatórias identificadas neste escopo. Last Will é uma melhoria adequada à presença em quedas abruptas, descrita como extensão nos documentos; não substitui o fechamento normal já implementado. Um handshake adicional de prontidão é uma possível solução para a janela anterior à assinatura, não um requisito formal independente.

Limites da verificação

Este levantamento usa leitura estática do cliente e dos documentos/configurações locais. `mvn -o -DskipTests compile` terminou com `BUILD SUCCESS` usando as classes atualizadas existentes. Para verificar também os fontes sem reaproveitar essas classes, os 51 arquivos Java foram compilados com `javac --release 21`, dependências locais e saída isolada em `/tmp`, com código de saída 0. Não há fontes de testes automatizados em `client/src/test`. Os cenários com interface gráfica, múltiplos clientes e broker não foram executados nesta análise; funcionalidades identificadas no código não equivalem a validação de ponta a ponta. Nenhum código de implementação foi alterado.
