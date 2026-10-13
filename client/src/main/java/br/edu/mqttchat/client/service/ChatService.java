package br.edu.mqttchat.client.service;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;


import br.edu.mqttchat.client.model.ConversationModel;
import br.edu.mqttchat.client.model.MessageModel;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.transport.publishers.MqttChatPublisher;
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
    private final ObservableList<ConversationModel> conversations = FXCollections.observableArrayList(
        // new ConversationModel("Joao"),
        // new ConversationModel("Maria"),
        // new ConversationModel("Grupo MQTT")
    ); 

    private final MqttChatPublisher chatPublisher;
    private final UserService userService;

    public ChatService(MqttChatPublisher chatPublisher, UserService userService) {
        this.chatPublisher = chatPublisher;
        this.userService = userService;
    }

    /**
     * Recebe uma mensagem privada já interpretada pela camada de transporte.
     *
     * A inclusão da mensagem no histórico ainda não está implementada; por ora,
     * preserva a notificação que já era exibida pelo serviço.
     *
     * @param messageId identificador da mensagem recebida
     * @param fromUserId identificador de quem enviou a mensagem
     * @param text conteúdo textual da mensagem
     * @param timestamp instante em que a mensagem foi enviada
     */
    public void receivePrivateMessage(UUID messageId, UUID fromUserId, String text, Instant timestamp) {
        System.out.println("ChatService recebeu: " + text);
        Platform.runLater(() -> {
            if (userService.connectedUser().filter(user -> user.id().equals(fromUserId)).isPresent()) {
                return;
            }
            findConversationByUserId(fromUserId).ifPresent(conversation ->
                conversation.addMessage(new MessageModel(messageId, text, timestamp))
            );
        });
        // depois:
        // salva no repository
        // avisa a interface
    }

    private Optional<ConversationModel> findConversationByUserId(UUID fromUserId) {
        return conversations.stream().filter(conversation -> fromUserId.equals(conversation.withUserID())).findFirst();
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
    public void addConversation(String conversationTopic, String conversationName, UUID withUserID) {
        final String topic = Objects.requireNonNull(conversationTopic, "conversationTopic não pode ser nulo");
        Platform.runLater(() -> {
            boolean alreadyExists = conversations.stream()
                .anyMatch(conversation -> conversation.topic().equals(topic));
            if (!alreadyExists) {
                conversations.add(new ConversationModel(conversationName, topic, withUserID));
            }
        });
        chatPublisher.subscribeConversationTopic(conversationTopic);
    }

    /** Cria uma conversa local e retorna seu tópico de sessão único. */
    public String createConversation(String conversationName, UUID withUserID) {
        String conversationTopic = MqttTopic.CHAT_PERSONAL.get(UUID.randomUUID());
        addConversation(conversationTopic, conversationName, withUserID);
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
     */
    public void addMessage(ConversationModel conversation, String text) {
        final MessageModel message = new MessageModel(text);
        sendPrivateMessage(conversation.topic(), text);
        Platform.runLater(() -> conversation.addMessage(message));
    }

    private void sendPrivateMessage(String conversationTopic, String text) {
        chatPublisher.sendPrivateMessage(conversationTopic, text, userService.connectedUser().get().id());
    }
}
