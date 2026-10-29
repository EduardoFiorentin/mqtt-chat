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

import br.edu.mqttchat.client.model.ConversationModel;
import br.edu.mqttchat.client.model.MessageModel;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;

/** Recupera o contexto local e salva suas alterações sem conhecer o formato do arquivo. */
public final class PersistenceService implements AutoCloseable {
    /** Fronteira com o armazenamento; a implementação cuida da leitura e da escrita. */
    public interface ConversationStore {
        List<ConversationData> load(UUID userId) throws IOException;
        void save(UUID userId, List<ConversationData> conversations) throws IOException;
    }

    /** Dados necessários para reabrir uma conversa com seu histórico, sem objetos JavaFX. */
    public record ConversationData(String name, String topic, List<MessageModel> messages) {
        public ConversationData {
            if (name == null || name.isBlank() || topic == null || topic.isBlank()) {
                throw new IllegalArgumentException("Nome e identidade da conversa são obrigatórios");
            }
            // Arquivos anteriores à persistência do histórico não possuem este campo.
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
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private final ListChangeListener<MessageModel> messageListener = change -> saveConversations();
    private final ListChangeListener<ConversationModel> listener = change -> {
        change.getList().forEach(this::observeConversation);
        saveConversations();
    };
    private UUID userId;
    private volatile IOException saveFailure;

    public PersistenceService(
        ChatService chatService, ConversationStore store, Predicate<String> restoreOnLogin
    ) {
        this.chatService = Objects.requireNonNull(chatService, "chatService não pode ser nulo");
        this.conversations = chatService.conversations();
        this.store = Objects.requireNonNull(store, "store não pode ser nulo");
        this.restoreOnLogin = Objects.requireNonNull(restoreOnLogin, "filtro não pode ser nulo");
    }

    /** Deve executar na thread JavaFX, após escolher o usuário e antes de conectar ao MQTT. */
    public void restore(UUID userId) {
        requireFxThread();
        UUID id = Objects.requireNonNull(userId, "userId não pode ser nulo");
        if (!writer.isShutdown() && id.equals(this.userId)) {
            return;
        }
        if (this.userId != null || writer.isShutdown()) {
            throw new IllegalStateException("A persistência já foi iniciada ou encerrada");
        }
        final List<ConversationData> saved;
        try {
            saved = store.load(id);
        } catch (IOException exception) {
            throw new IllegalStateException("Não foi possível recuperar as conversas de " + id, exception);
        }
        saved.forEach(conversation -> savedConversations.put(conversation.topic(), conversation));
        for (ConversationData conversation : saved) {
            if (restoreOnLogin.test(conversation.topic())) {
                chatService.addConversation(conversation.topic(), conversation.name());
                restoreHistory(conversation.topic());
            }
        }
        this.userId = id;
        conversations.forEach(this::observeConversation);
        conversations.addListener(listener);
    }

    /** Recupera mensagens locais; em grupos, chamar após confirmar a participação pelo snapshot. */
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
        if (observedConversations.add(conversation)) {
            conversation.messages().addListener(messageListener);
        }
    }

    private void saveConversations() {
        // Copia os dados na thread JavaFX; somente a escrita acontece em segundo plano.
        for (ConversationModel conversation : conversations) {
            ConversationData saved = savedConversations.get(conversation.topic());
            savedConversations.put(conversation.topic(), new ConversationData(
                conversation.name(), conversation.topic(),
                mergeMessages(saved == null ? List.of() : saved.messages(), conversation.messages())
            ));
        }
        // Preserva históricos de grupos enquanto o snapshot ainda não recuperou suas conversas.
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
    }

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
