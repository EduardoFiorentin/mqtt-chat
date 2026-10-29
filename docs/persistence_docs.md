A persistência do MQTT Chat guarda, no computador em que o cliente está sendo executado, as conversas conhecidas e o histórico de mensagens de cada usuário. Ao abrir o aplicativo novamente e selecionar a mesma identidade, o cliente consegue reconstruir as conversas privadas com seus nomes, tópicos e mensagens anteriores. O histórico dos grupos também é guardado, mas sua recuperação na interface acompanha o fluxo que confirma a participação do usuário no grupo.

Essa implementação conserva dados da aplicação entre execuções. As mensagens enviadas por outros clientes enquanto este aplicativo está fechado continuam dependendo das sessões persistentes, das assinaturas e das filas do broker MQTT. O arquivo local contém aquilo que o cliente já conheceu e conseguiu gravar; mensagens ainda não recebidas serão acrescentadas ao histórico quando chegarem pelo transporte.

O código está distribuído principalmente entre [PersistenceService.java](../client/src/main/java/br/edu/mqttchat/client/service/PersistenceService.java), [FileConversationStore.java](../client/src/main/java/br/edu/mqttchat/client/persistence/FileConversationStore.java), [ChatService.java](../client/src/main/java/br/edu/mqttchat/client/service/ChatService.java) e [App.java](../client/src/main/java/br/edu/mqttchat/client/app/App.java). Cada classe participa de uma etapa: o serviço de persistência acompanha o estado das conversas; o armazenamento converte os dados para JSON e acessa o disco; o serviço de chat mantém os modelos usados pela interface; e `App` conecta essas responsabilidades ao ciclo de vida do aplicativo.

Essa divisão segue as fronteiras descritas em [regras.md](regras.md). Os modelos não receberam métodos de serialização nem dependências de Jackson. `PersistenceService` também não conhece JSON, classes do Paho ou a nomenclatura MQTT. Ele trabalha com dados Java e com um contrato de armazenamento definido dentro da própria classe:

```java
public interface ConversationStore {
    List<ConversationData> load(UUID userId) throws IOException;
    void save(UUID userId, List<ConversationData> conversations) throws IOException;
}
```

O método `load` recebe a identidade do usuário e devolve suas conversas persistidas. O método `save` recebe essa identidade e uma representação do estado a ser guardado. `FileConversationStore` implementa esse contrato e concentra os detalhes de formato, caminho, validação e escrita. Dessa forma, acompanhar uma mudança no chat não exige conhecer como o arquivo é organizado.

O objeto usado para transportar uma conversa até o armazenamento é o record `ConversationData`. Seus componentes são `String name`, `String topic` e `List<MessageModel> messages`. O nome é o rótulo apresentado na interface. O tópico mantém a identidade de comunicação da conversa, permitindo que uma conversa restaurada continue usando a sessão já estabelecida. As mensagens são os registros imutáveis que já existem no domínio.

O arquivo não recebe diretamente um `ConversationModel` completo. Esse modelo contém uma `ObservableList` do JavaFX, utilizada para atualizar a interface e registrar observadores. A persistência extrai os dados dessa lista e produz uma lista imutável. Assim, listeners, controles gráficos e vínculos da interface não fazem parte do conteúdo salvo. `MessageModel` pode ser utilizado diretamente no arquivo local porque contém apenas os dados imutáveis da mensagem; sua classe continua sem conhecer Jackson. Isso também não altera o caminho das mensagens de rede, que passam pelo payload e pelo gateway antes de chegar ao serviço.

O construtor de `ConversationData` rejeita nome ou tópico nulos, vazios ou compostos apenas por espaços. Ele também verifica se cada mensagem contém identificador, remetente, texto e os dois horários. A lista é copiada com `List.copyOf`, de modo que mudanças posteriores na lista da interface não alterem um estado já preparado para gravação. Existe ainda uma compatibilidade explícita com os arquivos anteriores à inclusão do histórico:

```java
// Arquivos anteriores à persistência do histórico não possuem este campo.
messages = messages == null ? List.of() : List.copyOf(messages);
```

Por exemplo, uma conversa antiga que contenha apenas `name` e `topic` é carregada com uma lista de mensagens vazia. O tópico continua válido e novas mensagens podem ser acrescentadas normalmente. O formato atual continua usando a versão `1`; a inclusão do campo `messages` foi tratada como uma extensão opcional desse formato.

A composição em `App` define onde os dados serão armazenados e quais conversas podem ser reconstruídas imediatamente no login:

```java
persistenceService = new PersistenceService(
    chatService,
    new FileConversationStore(Path.of(System.getProperty("user.home"), ".mqtt-chat")),
    chatMqtt::isPrivateConversation
);
```

`System.getProperty("user.home")` fornece o diretório pessoal usado pela JVM. Dentro dele, a aplicação utiliza `.mqtt-chat`, seguido de um diretório com o UUID do usuário selecionado. O método que termina de montar o caminho está em `FileConversationStore`:

```java
private Path fileFor(UUID userId) {
    return directory.resolve(Objects.requireNonNull(userId, "userId não pode ser nulo").toString())
        .resolve("conversations.json");
}
```

Para o usuário `00000000-0000-0000-0000-000000000001`, um exemplo de caminho é `/home/eduardo/.mqtt-chat/00000000-0000-0000-0000-000000000001/conversations.json`. A identidade escolhida no aplicativo determina o subdiretório; o usuário do sistema operacional determina a localização de `.mqtt-chat`. Os arquivos ficam fora de `src` e de `target`, portanto a recompilação do projeto não deveria apagá-los. Os diretórios necessários são criados no primeiro salvamento. Apenas abrir o aplicativo com um usuário novo não exige que um arquivo vazio seja criado.

Todas as conversas persistidas de um usuário ficam no mesmo arquivo. O conteúdo é um snapshot, isto é, uma representação completa do estado selecionado para aquela gravação. Um exemplo ilustrativo, com uma conversa privada e uma conversa de grupo, é:

```json
{
  "version": 1,
  "userId": "00000000-0000-0000-0000-000000000001",
  "conversations": [
    {
      "name": "B",
      "topic": "mqttchat/v1/chat/personal/11111111-1111-4111-8111-111111111111",
      "messages": [
        {
          "messageId": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
          "fromUserId": "00000000-0000-0000-0000-000000000002",
          "text": "Olá! Podemos continuar a conversa?",
          "createdAt": "2026-10-28T18:30:00.123456789Z",
          "receivedAt": "2026-10-28T18:30:01.987654321Z"
        }
      ]
    },
    {
      "name": "Estudos",
      "topic": "mqttchat/v1/chat/group/22222222-2222-4222-8222-222222222222",
      "messages": [
        {
          "messageId": "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb",
          "fromUserId": "00000000-0000-0000-0000-000000000001",
          "text": "Vou compartilhar as anotações.\nAté mais!",
          "createdAt": "2026-10-28T18:35:00Z",
          "receivedAt": "2026-10-28T18:35:00.000001Z"
        }
      ]
    }
  ]
}
```

`version` identifica o formato aceito pelo leitor, e `userId` permite conferir se o conteúdo corresponde à identidade solicitada. `messageId` identifica uma mensagem individualmente, enquanto `fromUserId` identifica seu autor. `createdAt` registra o instante de criação e `receivedAt` conserva o instante registrado localmente. Para mensagens recebidas, este último é atribuído no cliente destinatário. Para mensagens criadas pelo próprio cliente, o construtor de `MessageModel` preenche ambos os campos localmente. Ao restaurar uma mensagem, esses horários são reaproveitados, sem substituí-los pela hora em que o programa foi reaberto.

O tópico é usado como chave da conversa, inclusive no mapa interno da persistência. O arquivo atual não mantém um cadastro separado dos participantes de uma conversa privada: guarda seu nome visível, seu tópico e os remetentes presentes no histórico. Também não salva o catálogo completo de grupos, suas listas de membros ou seus líderes. Essas informações continuam sendo responsabilidade do fluxo de grupos existente.

A configuração do Jackson fica restrita ao armazenamento:

```java
private final ObjectMapper mapper = new ObjectMapper()
    .registerModule(new JavaTimeModule())
    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
```

`JavaTimeModule` permite converter os campos `Instant`. Desabilitar `WRITE_DATES_AS_TIMESTAMPS` faz com que os instantes sejam escritos como texto, como no exemplo, preservando sua precisão. O sufixo `Z` representa UTC. `FAIL_ON_TRAILING_TOKENS` faz o leitor rejeitar conteúdo JSON adicional depois do objeto esperado, como dois objetos completos concatenados no mesmo arquivo.

A restauração começa depois que o usuário escolhe sua identidade. `MqttChatClientApp` aciona `App.runAfterUserLogin()` antes de mostrar a tela principal. O método estabelece a seguinte ordem:

```java
public void runAfterUserLogin() {
    userService.loadUsers();
    persistenceService.restore(userService.connectedUser().orElseThrow().id());
    configureDispatcher();
    setupAndConfigMqtt();
}
```

Carregar o estado antes da conexão permite que mensagens pendentes encontrem suas conversas quando forem entregues. `restore` exige execução na thread JavaFX, lê o arquivo e coloca todos os registros recuperados no mapa `savedConversations`. Depois, percorre esses registros e reconstrói imediatamente apenas aqueles aprovados pelo predicado `restoreOnLogin`. Na composição atual, esse predicado é `chatMqtt::isPrivateConversation`.

```java
saved.forEach(conversation -> savedConversations.put(conversation.topic(), conversation));
for (ConversationData conversation : saved) {
    if (restoreOnLogin.test(conversation.topic())) {
        chatService.addConversation(conversation.topic(), conversation.name());
        restoreHistory(conversation.topic());
    }
}
```

O predicado decide o que aparece imediatamente no login; ele não limita o salvamento às conversas privadas. Conversas de grupo também entram no arquivo quando estão presentes no serviço de chat. A interpretação da nomenclatura dos tópicos permanece no gateway, e o serviço de persistência apenas utiliza a decisão recebida.

`ChatService.addConversation()` procura uma conversa com o mesmo tópico antes de criar outra. Se encontrar, atualiza seu nome e conserva seu histórico. Se não encontrar, cria o modelo com o tópico recebido. Durante a restauração, esse método não gera um novo UUID para a conversa. Além disso, quando chamado na thread JavaFX, executa a inclusão imediatamente; em outras threads, agenda a operação com `Platform.runLater`. Isso permite que a restauração termine antes de o aplicativo começar a receber mensagens MQTT.

Depois de restaurar as conversas privadas e seus históricos, `PersistenceService` registra a identidade em uso e instala os observadores. Esse momento evita que a carga inicial seja interpretada como uma sequência de alterações que precisam ser gravadas novamente. Uma nova chamada a `restore` para o mesmo usuário, enquanto o serviço permanece aberto, retorna sem repetir o processo. Isso permite tentar novamente a conexão sem duplicar observadores. A mesma instância do serviço não aceita trocar para outra identidade nem ser reiniciada depois de encerrada.

Na etapa MQTT, `App` conecta o transporte, configura o remetente no publicador e chama `chatMqtt.subscribeRestoredConversations()`. Esse método percorre as conversas privadas recuperadas e assina seus tópicos existentes. Assim, a lista de conversas e as assinaturas voltam a usar as mesmas identidades. Reconstruir o histórico não chama o publicador de mensagens: os textos antigos reaparecem apenas no estado local.

O comportamento dos grupos depende do fluxo de [GroupService.java](../client/src/main/java/br/edu/mqttchat/client/service/GroupService.java). Ao receber o catálogo, o serviço prepara as conversas dos grupos em que o usuário é membro ou líder. A função registrada por `App` executa a preparação MQTT e depois recupera as mensagens locais:

```java
groupService = new GroupService(userService, groupsPublisher, group -> {
    chatMqtt.setupGroupConversation(group);
    persistenceService.restoreHistory(chatMqtt.groupConversationTopic(group.conversationId()));
});
```

`setupGroupConversation` usa o identificador da conversa recebido no grupo, registra ou atualiza seu nome e prepara a assinatura. `restoreHistory` procura o histórico pelo mesmo tópico e o incorpora à conversa já disponível. O nome continua sendo aquele fornecido pelo fluxo atual de grupos. A existência de um histórico no disco, por si só, não recria o grupo no login nem confirma sua participação atual.

Há uma situação adicional já prevista no recebimento de mensagens: uma mensagem pendente de grupo pode chegar antes do snapshot e criar uma conversa provisória pelo `ChatService`. Nesse caso, as novas mensagens ficam nessa conversa. Quando o fluxo de grupos preparar a mesma identidade, seu nome será atualizado e o histórico antigo será unido às mensagens já recebidas. O arquivo local não precisa substituir o catálogo de grupos para resolver essa ordem de chegada.

O mapa `savedConversations` é necessário também durante o salvamento. Imagine que o arquivo contenha uma conversa privada e o histórico do grupo “Estudos”. Ao abrir o cliente, a privada aparece primeiro. Se uma mensagem privada chegar antes do snapshot dos grupos, o aplicativo já precisará salvar uma alteração. Se gravasse apenas as conversas visíveis naquele instante, descartaria o histórico de “Estudos”. A implementação mantém esse registro no mapa e o inclui nos próximos arquivos, mesmo enquanto sua conversa ainda não foi recuperada na interface. O mapa representa o estado acumulado para persistência; ele pode conter mudanças cuja escrita ainda está na fila.

O salvamento automático é acionado por observadores das listas JavaFX. Há um observador da lista de conversas e outro das listas de mensagens:

```java
private final ListChangeListener<MessageModel> messageListener = change -> saveConversations();
private final ListChangeListener<ConversationModel> listener = change -> {
    change.getList().forEach(this::observeConversation);
    saveConversations();
};
```

Quando uma conversa aparece, `observeConversation` passa a acompanhar sua lista de mensagens. Um conjunto chamado `observedConversations` evita instalar o mesmo observador mais de uma vez no mesmo objeto. Isso é necessário porque uma atualização de nome pode notificar novamente a lista de conversas sem criar outro `ConversationModel`.

No fluxo atual, `ChatService.addConversation()` chama `rename` e depois `conversations.set(index, conversation)` ao atualizar uma conversa existente. Esse `set` produz a notificação usada pelo salvamento. Uma chamada isolada a `ConversationModel.rename()`, fora desse fluxo, não dispara automaticamente o observador, pois o nome é uma `String` comum, não uma propriedade observável. A mudança poderá entrar em um salvamento posterior provocado por outro evento, mas não agenda uma escrita por conta própria.

Nas mensagens enviadas, `ChatService.addMessage()` cria o registro, tenta publicá-lo e agenda sua inclusão no histórico local após a publicação retornar sem erro. É essa inclusão na lista que dispara o salvamento. Se a publicação lançar uma exceção, o método não acrescenta a mensagem ao histórico. Isso não constitui uma fila local de reenvio: a persistência acompanha as mensagens que o serviço efetivamente adicionou à conversa.

Nas mensagens recebidas, o transporte converte o payload e chama `ChatService.receiveMessage()`. O serviço encaminha a atualização para a thread JavaFX, encontra ou cria a conversa e acrescenta a mensagem quando seu ID ainda não está presente. O observador acompanha tanto as conversas restauradas quanto as criadas depois do login.

Antes de escrever, `saveConversations()` percorre as conversas atuais, combina suas mensagens com as já conhecidas e atualiza o mapa. Em seguida, obtém uma lista imutável dos registros e envia a gravação ao executor:

```java
List<ConversationData> snapshot = List.copyOf(savedConversations.values());
writer.execute(() -> {
    try {
        store.save(userId, snapshot);
        saveFailure = null;
    } catch (IOException exception) {
        saveFailure = exception;
        System.err.println("Não foi possível salvar as conversas de " + userId + ": " + exception);
    }
});
```

O executor foi criado com `Executors.newSingleThreadExecutor()`. As gravações dessa instância são executadas em sequência, evitando que duas tarefas de escrita concorram pelo mesmo arquivo. A leitura dos modelos e a montagem do snapshot acontecem na thread JavaFX; a serialização e a escrita acontecem na thread do executor. Como as listas foram copiadas e as mensagens são records imutáveis, uma nova mensagem na interface não modifica uma tarefa já enfileirada.

A leitura inicial do arquivo continua sendo síncrona na thread JavaFX. O encerramento também pode esperar pelas gravações. Portanto, a implementação retira a escrita rotineira da interface, mas não torna todas as operações de persistência assíncronas. Para históricos muito grandes, tanto a leitura inicial quanto a preparação das cópias podem levar mais tempo.

A união dos históricos usa `messageId` como chave:

```java
private static List<MessageModel> mergeMessages(List<MessageModel> saved, List<MessageModel> current) {
    Map<UUID, MessageModel> messages = new LinkedHashMap<>();
    saved.forEach(message -> messages.putIfAbsent(message.messageId(), message));
    current.forEach(message -> messages.putIfAbsent(message.messageId(), message));
    return List.copyOf(messages.values());
}
```

O `LinkedHashMap` conserva a ordem de inserção. Primeiro entram as mensagens já conhecidas pela persistência; depois, as mensagens atuais cujos IDs ainda não apareceram. Se o histórico salvo contém os IDs `A` e `B`, e a lista atual contém `B` e `C`, o resultado é `A`, `B`, `C`. A versão já salva de `B` é preservada, inclusive seu `receivedAt`. Duas mensagens com o mesmo texto e IDs diferentes continuam sendo duas mensagens distintas. Não há ordenação adicional por horário: a ordem resulta da combinação dessas listas.

`restoreHistory()` utiliza essa união e atualiza o conteúdo da lista observável apenas quando ele realmente muda:

```java
List<MessageModel> merged = mergeMessages(saved.messages(), conversation.messages());
if (!merged.equals(conversation.messages())) {
    conversation.messages().setAll(merged);
}
```

`setAll` conserva a instância da lista e substitui seu conteúdo, permitindo que a interface receba a atualização pelos vínculos já existentes. O método não cria uma conversa ausente e não altera seu nome. Se não houver histórico para aquele tópico, retorna sem fazer nada. Por isso, no fluxo de grupos, ele é chamado depois da preparação da conversa.

Há também uma verificação no recebimento para evitar que uma mensagem já restaurada apareça novamente quando o broker a reentregar:

```java
if (conversation.messages().stream().noneMatch(message -> message.messageId().equals(id))) {
    conversation.addMessage(new MessageModel(id, sender, messageText, messageTime, receivedAt));
}
```

Essa verificação consulta as mensagens atualmente carregadas na conversa. A união dos históricos complementa esse comportamento quando parte das mensagens ainda está apenas no estado persistido, como pode acontecer com grupos antes da recuperação de seu histórico. O tratamento existente do eco do próprio envio também permanece no serviço de chat. A identificação de duplicatas depende de um ID estável: mensagens antigas de rede sem `messageId` recebem um UUID novo no gateway, portanto reentregas dessas mensagens antigas não têm a mesma garantia de reconhecimento.

No armazenamento, cada tarefa reescreve o snapshot completo em um arquivo temporário. O trecho central é:

```java
Files.createDirectories(target.getParent());
Path temporary = Files.createTempFile(target.getParent(), "conversations-", ".tmp");
try {
    Files.write(temporary, bytes);
    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
} finally {
    Files.deleteIfExists(temporary);
}
```

Os bytes JSON são preparados antes desse trecho. O temporário fica no mesmo diretório do arquivo de destino. Depois que a escrita termina, a aplicação solicita uma movimentação atômica para substituir `conversations.json`. Isso evita abrir o arquivo definitivo e deixá-lo parcialmente reescrito se a escrita do temporário falhar. O bloco `finally` tenta remover o temporário que ainda existir. A implementação exige suporte à movimentação atômica: se o sistema de arquivos não oferecer esse recurso, a operação falha e segue o tratamento de erro de salvamento, sem recorrer a outra forma de substituição.

Uma gravação agendada ainda pode estar aguardando execução quando o processo é interrompido abruptamente. Além disso, o código não realiza sincronização explícita com o dispositivo de armazenamento, como `fsync`. A substituição atômica protege a troca do arquivo, mas não representa uma garantia de que toda mudança recente sobreviverá a uma queda de energia. No encerramento normal, a aplicação aguarda as tarefas que já foram enfileiradas.

A leitura distingue a ausência de arquivo de um arquivo inválido. Quando `Files.readAllBytes` lança `NoSuchFileException`, o armazenamento retorna uma lista vazia. Quando o arquivo existe, ele é desserializado e validado. A raiz precisa representar um snapshot da versão `1`, e seu `userId` deve corresponder ao usuário solicitado. A lista de conversas precisa existir, não pode conter conversas nulas e não pode repetir tópicos. As validações de `ConversationData` verificam os dados de cada conversa e mensagem.

Se o arquivo estiver truncado, contiver JSON inválido, uma versão incompatível ou dados que violem essas verificações, a restauração falha. `PersistenceService` transforma a falha de leitura em uma `IllegalStateException`, preservando sua causa. Como isso acontece antes de instalar os observadores e antes da conexão MQTT, esse caminho não inicia um salvamento automático que substitua o arquivo problemático por uma lista vazia. Não existe recuperação automática por backup nem uma interface específica para corrigir o arquivo.

Nas falhas de escrita, o serviço registra a `IOException` em `saveFailure` e escreve uma mensagem em `System.err`. Uma alteração posterior agenda um novo snapshot e pode resultar em uma gravação bem-sucedida; nesse caso, `saveFailure` volta a ser `null`. Não existe um temporizador de novas tentativas. Se nenhuma outra alteração ocorrer, a falha continua registrada até o encerramento. O comportamento atual informa erros pelo console e por exceções, sem apresentar um indicador visual de “histórico salvo”.

Quando a janela é encerrada normalmente, `MqttChatClientApp.stop()` chama `App.stop()`. A aplicação tenta publicar a presença offline, desconectar o transporte e fechar o serviço de persistência. Os blocos `finally` garantem que o fechamento da persistência seja tentado mesmo se uma etapa MQTT lançar uma exceção. Essa garantia depende de as chamadas retornarem ou falharem; não impõe um prazo máximo a uma operação bloqueada.

O método `PersistenceService.close()` remove os observadores da lista de conversas e das listas de mensagens, limpa o conjunto de objetos observados e chama `writer.close()`. O fechamento do executor aguarda suas tarefas pendentes. Se a última tentativa de gravação ainda estiver registrada como falha, o método lança uma exceção indicando que as últimas alterações não foram salvas. Ele não cria um novo snapshot de encerramento nem força o processamento de callbacks JavaFX ainda não executados; aguarda as escritas que os eventos já processados produziram.

Como exemplo completo, considere que A conversou com B, recebeu duas mensagens e respondeu uma vez. Cada inclusão no histórico acionou o salvamento, e o arquivo de A passou a conter o tópico da conversa e as três mensagens. Ao fechar normalmente, A aguarda as gravações pendentes. Quando reabre o cliente e seleciona sua identidade, a aplicação lê o arquivo, recria a conversa com B e recoloca as três mensagens na lista, com os IDs e horários originais. Depois conecta ao broker e assina o mesmo tópico. Se chegar uma nova mensagem enviada durante a ausência, ela entra nessa conversa e provoca um novo salvamento. Se chegar uma reentrega de uma mensagem já carregada com o mesmo ID, ela não é acrescentada novamente.

Para um grupo, o arquivo de A pode conter mensagens de “Estudos” mesmo antes de esse grupo reaparecer na interface após o login. O estado em memória conserva esse histórico enquanto o catálogo é recebido. Quando o serviço de grupos confirmar que A participa e preparar a conversa, o histórico será unido às mensagens já recebidas para o mesmo tópico. Se o catálogo fornecer outro nome para o grupo, a conversa usará esse nome atual e conservará o histórico associado à identidade original.

O alcance atual da persistência é local e por identidade. A separação por UUID evita misturar os arquivos dos usuários no fluxo normal, mas não adiciona autenticação ou criptografia aos arquivos. Eles são JSON legível, sujeitos às permissões do sistema de arquivos. Também não existe sincronização de histórico entre computadores nem coordenação de escrita entre dois processos usando o mesmo diretório e UUID. A fila de uma instância ordena suas próprias gravações; ela não funciona como um bloqueio compartilhado entre processos.

O histórico cresce sem um limite de retenção implementado, e cada alteração observada pode enfileirar uma nova gravação completa. Não há paginação, compactação ou agrupamento temporal das gravações. A união por ID conserva mensagens já conhecidas, de modo que remover uma mensagem apenas da lista em memória não implementa sua exclusão permanente. Da mesma forma, registros de grupos ainda não recuperados permanecem no mapa e no arquivo, sem uma política automática de expiração.

Solicitações pendentes, seus resultados, presença dos usuários e credenciais não fazem parte desse snapshot. A recuperação de uma conversa salva também não recria a fila de mensagens que o broker já tenha descartado por expiração da sessão. O arquivo conserva o histórico conhecido pelo cliente e fornece o contexto para continuar a conversa; o transporte e os serviços de controle mantêm suas responsabilidades próprias.
