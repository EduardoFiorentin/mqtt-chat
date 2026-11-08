package br.edu.mqttchat.client.service;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import java.util.function.Consumer;

import br.edu.mqttchat.client.model.ConversationModel;
import br.edu.mqttchat.client.model.MessageModel;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;

/** 
 * Recupera o contexto local e salva suas alterações sem conhecer o formato do arquivo. 
 * 
 * A maioria dos métodos deve ser executado dentro da Thread FX por conta da dependência
 * de leitura de ObservableLists para geração dos snapshots - garante que não será gerado um 
 * snapshot pela metade ao ler ao mesmo tempo em aque a thread do FX escreve.
 * Mas a escrita efetiva dos dados em disco ocorre em outra thread separada,
 * criado pelo writer (ExecutorService) - garante que a interface não congele 
 * em operações demoradas como write ou move
 */
public final class PersistenceService implements AutoCloseable {
    /** Fronteira com o armazenamento; a implementação cuida da leitura e da escrita. */
    public interface ConversationStore {
        List<ConversationData> load(UUID userId) throws IOException;
        void save(UUID userId, List<ConversationData> conversations) throws IOException;
    }

    /** 
     * Dados necessários para reabrir uma conversa com seu histórico, sem objetos JavaFX. 
     * 
     * Usado para ter um modelo enxuto para salvar, sem informações adicionais e detalhes do FX
     */
    public record ConversationData(String name, String topic, List<MessageModel> messages) {
        public ConversationData {
            if (name == null || name.isBlank() || topic == null || topic.isBlank()) {
                throw new IllegalArgumentException("Nome e identidade da conversa são obrigatórios");
            }
            // Arquivos anteriores à persistência do histórico não possuem este campo.
            // TODO Remover após finalizar atualização
            messages = messages == null ? List.of() : List.copyOf(messages);
            for (MessageModel message : messages) {
                if (message.messageId() == null || message.fromUserId() == null || message.text() == null
                    || message.createdAt() == null || message.receivedAt() == null) {
                    throw new IllegalArgumentException("Mensagem persistida incompleta");
                }
            }
        }
    }

    private final ChatService chatService;
    private final ObservableList<ConversationModel> conversations;
    private final ConversationStore store;
    private final Predicate<String> restoreOnLogin;
    private final Map<String, ConversationData> savedConversations = new LinkedHashMap<>();
    private final Set<ConversationModel> observedConversations = new HashSet<>();
    
    // executor das operações de escrita e leitura
    // thread única para todas as operações deste tipo que alteram arquivos especificos
    // cada operação é agendada - garante que não haja acesso concorrente
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    
    private final ListChangeListener<MessageModel> messageListener = change -> saveConversations();
    private final ListChangeListener<ConversationModel> listener = change -> {
        change.getList().forEach(this::observeConversation);
        saveConversations();
    };
    private UUID userId;
    private volatile IOException saveFailure;
    private Consumer<String> errorListener = System.err::println;

    public void setErrorListener(Consumer<String> listener) {
        errorListener = Objects.requireNonNull(listener);
    }

    public PersistenceService(
        ChatService chatService, ConversationStore store, Predicate<String> restoreOnLogin
    ) {
        this.chatService = Objects.requireNonNull(chatService, "chatService não pode ser nulo");
        this.conversations = chatService.conversations();
        this.store = Objects.requireNonNull(store, "store não pode ser nulo");
        this.restoreOnLogin = Objects.requireNonNull(restoreOnLogin, "filtro não pode ser nulo");
    }

    /** 
     * 
     * Recupera dados relacionados a um usuário específico
     * 
     * Deve executar na thread JavaFX, após escolher o usuário e antes de conectar ao MQTT. 
     * 
     * Operação deve ser executado logo após a seleção do usuário a ser conectado.
     * Obrigatoriamente antes da conexão com o broker, para que quando ocorrerem as inscrições nos tópicos padrão,
     * as mensagens que entrarem sejam direcionadas para as conversas já carregadas.
     * 
     * Carregar o estado antes da conexão permite que mensagens pendentes encontrem suas 
     * conversas quando forem entregues
     */
    public void restore(UUID userId) {
        requireFxThread();
        UUID id = Objects.requireNonNull(userId, "userId não pode ser nulo");
        if (!writer.isShutdown() && id.equals(this.userId)) {
            return;
        }

        // Impede uma nova inicialização indevida.
        if (this.userId != null || writer.isShutdown()) {
            throw new IllegalStateException("A persistência já foi iniciada ou encerrada");
        }

        final List<ConversationData> saved;
        try {
            // leitura do json
            saved = store.load(id);
        } catch (IOException exception) {
            throw new IllegalStateException("Não foi possível abrir seu histórico. Verifique o arquivo e as permissões antes de entrar. Seus dados não foram substituídos.", exception);
        }

        // mantém todos os históricos recuperados em memória
        saved.forEach(conversation -> savedConversations.put(conversation.topic(), conversation));

        // Restaura imediatamente apenas as conversas
        // autorizadas pelo filtro (atualmente, as privadas).
        // dos grupos é restaurado por callback em GroupService
        // TODO Refatorar para a restauração ser chamada pelo chatService
        for (ConversationData conversation : saved) {
            if (restoreOnLogin.test(conversation.topic())) {
                chatService.addConversation(conversation.topic(), conversation.name());
                restoreHistory(conversation.topic());
            }
        }

        this.userId = id;

        // Começa a observar as alterações somente após a restauração das conversas convenientes
        // para não gerar novos salvamentos automaticos ao colocar as conversas na lista
        conversations.forEach(this::observeConversation);
        conversations.addListener(listener);
    }

    /** 
     * Recupera mensagens locais relacionadas a um tópico de conversa
     * 
     * Em grupos, chamar após confirmar que o usuário ainda 
     * participa daquele grupo no snapshot mais recente recebido via MQTT. 
     */
    public void restoreHistory(String conversationTopic) {
        requireFxThread();
        ConversationData saved = savedConversations.get(conversationTopic);
        if (saved == null) {
            return;
        }
        conversations.stream()
            .filter(conversation -> conversation.topic().equals(conversationTopic))
            .findFirst()
            .ifPresent(conversation -> {
                List<MessageModel> merged = mergeMessages(saved.messages(), conversation.messages());
                if (!merged.equals(conversation.messages())) {
                    conversation.messages().setAll(merged);
                }
            });
    }

    private void observeConversation(ConversationModel conversation) {
        // passa a observar as conversas e salvar sempre que uma mensagem nova chega ou uma 
        // conversa nova inicia
        // O Set evita registrar o mesmo listener várias vezes no mesmo objeto de conversa.
        if (observedConversations.add(conversation)) {
            
            // Passa a observar a lista de mensagens pertencente à conversa.  
            conversation.messages().addListener(messageListener);
        }
    }

    // transforma o estado atual das conversas em dados que podem ser enviados para o armazenamento
    private void saveConversations() {
        // Método chamado essencialmente por callbacks de alteração de listas observáveis,
        // que, por regra, já rodam na thread do FX
        requireFxThread();
        
        // Copia os dados na thread JavaFX - somente a escrita acontece em segundo plano
        // Procura informações previamente salvas para essa mesma conversa e atualiza
        for (ConversationModel conversation : conversations) {
            ConversationData saved = savedConversations.get(conversation.topic());
            savedConversations.put(conversation.topic(), new ConversationData(
                conversation.name(), conversation.topic(),

                // cobina o histórico anterior com as mensagens atualmente carregadas
                mergeMessages(saved == null ? List.of() : saved.messages(), conversation.messages())
            ));
        }

        // cria cópia imutavel do estado acumulado
        // Preserva históricos de grupos enquanto o snapshot ainda não recuperou suas conversas
        List<ConversationData> snapshot = List.copyOf(savedConversations.values());
        
        // processo de cópia das conversas ocorre na thread do FX
        // processo de escrita é agendado em outra thread
        writer.execute(() -> {
            try {
                store.save(userId, snapshot);
                saveFailure = null;
            } 
            catch (IOException exception) {
                if (saveFailure == null) {
                    errorListener.accept("Não foi possível salvar o histórico. Verifique o espaço livre e a permissão de escrita. Mantenha o aplicativo aberto para preservar as mensagens em memória.");
                }
                saveFailure = exception;
            }
        });
    }

    // Faz merge entre mensagens sendo carregados de histórioco, mensagens que já estão na interface e
    // mensagens que chegam da rede
    private static List<MessageModel> mergeMessages(List<MessageModel> saved, List<MessageModel> current) {
        Map<UUID, MessageModel> messages = new LinkedHashMap<>();
        saved.forEach(message -> messages.putIfAbsent(message.messageId(), message));
        current.forEach(message -> messages.putIfAbsent(message.messageId(), message));
        return List.copyOf(messages.values());
    }

    /** Aguarda as gravações pendentes, inclusive quando o encerramento MQTT falhar. */
    @Override
    public void close() {
        requireFxThread();
        conversations.removeListener(listener);
        observedConversations.forEach(conversation -> conversation.messages().removeListener(messageListener));
        observedConversations.clear();
        
        // aguarda as gravações já agndadas terminarem
        writer.close();
        
        if (saveFailure != null) {
            throw new IllegalStateException("As últimas alterações das conversas não foram salvas", saveFailure);
        }
    }

    private static void requireFxThread() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("A persistência deve ser coordenada na thread JavaFX");
        }
    }
}
