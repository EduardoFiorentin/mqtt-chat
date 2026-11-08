package br.edu.mqttchat.client.service;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import br.edu.mqttchat.client.model.ConversationModel;
import br.edu.mqttchat.client.model.MessageModel;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * Mantém o estado e as operações das conversas do cliente.
 *
 * O serviço concentra exclusivamente o histórico de conversas e a inclusão de
 * mensagens. Usuários, contatos e grupos são mantidos por serviços próprios.
 *
 */
public final class ChatService {
    @FunctionalInterface
    public interface MessagePublisher {
        /** Publica uma mensagem já preparada pelo serviço de chat. */
        void publish(String conversationTopic, UUID messageId, String text, Instant timestamp);
    }

    private final MessagePublisher messagePublisher;
    private final Set<String> pendingOutgoingMessages = ConcurrentHashMap.newKeySet();

    // contabilização de envios simultâneamente ocorrendo
    private final AtomicInteger activeSends = new AtomicInteger();

    public boolean hasPendingSend() {
        return activeSends.get() > 0;
    }
    private final ObservableList<ConversationModel> conversations = FXCollections.observableArrayList(
        // new ConversationModel("Joao"),
        // new ConversationModel("Maria"),
        // new ConversationModel("Grupo MQTT")
    );
    /** Cria o serviço sem publicação externa, útil para uso local ou testes. */
    public ChatService() {
        this((conversationTopic, messageId, text, timestamp) -> { });
    }

    /** Cria o serviço usando o publicador fornecido pela composição da aplicação. */
    public ChatService(MessagePublisher messagePublisher) {
        this.messagePublisher = Objects.requireNonNull(messagePublisher, "messagePublisher não pode ser nulo");
    }


    /**
     * Recebe uma mensagem já convertida pela camada de transporte e a adiciona
     * à conversa correspondente.
     *
     * @param conversationTopic tópico da conversa que recebeu a mensagem
     * @param messageId identificador da mensagem recebida
     * @param fromUserId usuário que enviou a mensagem
     * @param text conteúdo da mensagem
     * @param timestamp instante registrado no payload
     */
    public void receiveMessage(String conversationTopic, UUID messageId, UUID fromUserId, String text, Instant timestamp) {
        final String topic = Objects.requireNonNull(conversationTopic, "conversationTopic não pode ser nulo");
        final UUID sender = Objects.requireNonNull(fromUserId, "fromUserId não pode ser nulo");
        final UUID id = Objects.requireNonNull(messageId, "messageId não pode ser nulo");
        final String messageText = Objects.requireNonNull(text, "text não pode ser nulo");
        final Instant messageTime = Objects.requireNonNull(timestamp, "timestamp não pode ser nulo");

        if (pendingOutgoingMessages.remove(messageKey(topic, messageText, messageTime))) {
            return;
        }

        final Instant receivedAt = Instant.now();
        Platform.runLater(() -> {
            ConversationModel conversation = conversations.stream()
                .filter(item -> item.topic().equals(topic))
                .findFirst()
                .orElseGet(() -> {
                    ConversationModel created = new ConversationModel(sender.toString(), topic);
                    conversations.add(created);
                    return created;
                });
            // Uma mensagem já restaurada do histórico pode ser reentregue pelo broker.
            if (conversation.messages().stream().noneMatch(message -> message.messageId().equals(id))) {
                conversation.addMessage(new MessageModel(id, sender, messageText, messageTime, receivedAt));
            }
        });
    }

    /**
     * Retorna as conversas disponíveis.
     *
     * @return visão não modificável das conversas conhecidas
     */
    public ObservableList<ConversationModel> conversations() {
        return FXCollections.unmodifiableObservableList(conversations);
    }

    /** Adiciona a conversa criada para o tópico de sessão informado. */
    public void addConversation(String conversationTopic, String conversationName) {
        final String topic = Objects.requireNonNull(conversationTopic, "conversationTopic não pode ser nulo");
        final String name = Objects.requireNonNull(conversationName, "conversationName não pode ser nulo");
        Runnable addConversation = () -> {
            for (int index = 0; index < conversations.size(); index++) {
                ConversationModel conversation = conversations.get(index);
                if (conversation.topic().equals(topic)) {
                    conversation.rename(name);
                    conversations.set(index, conversation);
                    return;
                }
            }
            conversations.add(new ConversationModel(name, topic));
        };
        // A restauração no login precisa terminar antes de iniciar o recebimento MQTT.
        if (Platform.isFxApplicationThread()) {
            addConversation.run();
        } else {
            Platform.runLater(addConversation);
        }
    }

    /** Cria uma conversa local e retorna seu tópico de sessão único. */
    public String createConversation(String conversationName) {
        String conversationTopic = UUID.randomUUID().toString();
        addConversation(conversationTopic, conversationName);
        return conversationTopic;
    }

    /**
     * Adiciona uma mensagem de texto à conversa informada.
     *
     * Cria uma nova {@link MessageModel} com o horário atual e agenda sua inclusão
     * no histórico da {@link ConversationModel} na JavaFX Application Thread. Esse
     * comportamento torna o método seguro tanto para ações da interface quanto para
     * futuros callbacks executados em threads de rede.
     *
     * @param conversation conversa que receberá a mensagem
     * @param text conteúdo textual digitado pelo usuário
     * @param fromUserId identificador do usuário que está enviando a mensagem
     * @throws RuntimeException se os dados da mensagem forem inválidos
     * @return resultado assíncrono da publicação, concluído após atualizar o histórico na thread JavaFX
     */
    public CompletableFuture<Void> addMessage(ConversationModel conversation, String text, UUID fromUserId) {
        Objects.requireNonNull(conversation, "conversation não pode ser nulo");
        final String messageText = Objects.requireNonNull(text, "text não pode ser nulo");
        final UUID sender = Objects.requireNonNull(fromUserId, "fromUserId não pode ser nulo");
        final MessageModel message = new MessageModel(sender, messageText);
        final Instant messageTime = message.createdAt();
        
        pendingOutgoingMessages.add(messageKey(conversation.topic(), messageText, messageTime));
        activeSends.incrementAndGet();

        // retorna imediatamente um objeto que permite que a resposta seja confirmada
        // apenas no futuro
        CompletableFuture<Void> result = new CompletableFuture<>();
        
        // agenda a publicação da mensagem 
        // quando broker confirma, agenda inclusão da mensagem na interface
        CompletableFuture.runAsync(() ->
            messagePublisher.publish(conversation.topic(), message.messageId(), messageText, messageTime)
        )

        .whenComplete((ignored, failure) -> Platform.runLater(() -> {
            try {
                if (failure != null) {
                    // houve problema ao completar a operação
                    // conclusão com falha
                    // Não lança a exceção, apenas guarda para que quem chamou (ChatPanel) trate de 
                    // acordo com sua necessidade
                    pendingOutgoingMessages.remove(messageKey(conversation.topic(), messageText, messageTime));
                    result.completeExceptionally(failure);
                } 
                else {
                    conversation.addMessage(message);
                    result.complete(null);
                }
            } 
            catch (RuntimeException exception) {
                result.completeExceptionally(exception);
            }
            finally {
                activeSends.decrementAndGet();
            }
        }));
        return result;
    }

    private static String messageKey(String topic, String text, Instant timestamp) {
        return topic + "\u0000" + text + "\u0000" + timestamp;
    }
}
