package br.edu.mqttchat.client.transport.gateways;

import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.protocol.models.ChatMessagePayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

/**
 * Cuida da inscrição e do recebimento de mensagens de conversas pessoais e em grupo.
 */
public final class MqttChatGateway extends BaseMqttTransport {
    private final ChatService chatService;

    /** Cria o gateway com o transporte MQTT e o serviço de chat. */
    public MqttChatGateway(MqttGateway mqtt, ChatService chatService) {
        super(mqtt);
        this.chatService = Objects.requireNonNull(chatService, "chatService não pode ser nulo");
    }

    /** Inscreve o cliente no tópico de uma conversa ativa. */
    public void subscribeForConversation(String conversationTopic) {
        mqtt.subscribe(required(conversationTopic, "conversationTopic"));
    }

    /** Grupos são recuperados pelo snapshot retained, que confirma a participação atual. */
    public boolean isPrivateConversation(String conversationTopic) {
        return conversationTopic.startsWith(MqttTopic.CHAT_PERSONAL.get() + "/");
    }

    /** Restaura as assinaturas das conversas privadas já carregadas do armazenamento local. */
    public void subscribeRestoredConversations() {
        chatService.conversations().stream()
            .filter(conversation -> isPrivateConversation(conversation.topic()))
            .forEach(conversation -> subscribeForConversation(conversation.topic()));
    }

    /** Retorna o tópico MQTT associado à conversa de um grupo. */
    public String groupConversationTopic(UUID conversationId) {
        return MqttTopic.CHAT_GROUP.get(
            Objects.requireNonNull(conversationId, "conversationId não pode ser nulo")
        );
    }

    /** Registra a conversa do grupo e inscreve o cliente no tópico correspondente. */
    public void setupGroupConversation(GroupModel group) {
        GroupModel currentGroup = Objects.requireNonNull(group, "group não pode ser nulo");
        String conversationTopic = groupConversationTopic(currentGroup.conversationId());
        chatService.addConversation(conversationTopic, currentGroup.name());
        subscribeForConversation(conversationTopic);
    }

    /** Adapta uma mensagem MQTT para a operação de chat da aplicação. */
    public void handleIncomingMessage(String topic, String payload) {
        ChatMessagePayload message = deserialize(payload, ChatMessagePayload.class);
        UUID messageId = message.messageId() != null ? message.messageId() : UUID.randomUUID();
        chatService.receiveMessage(topic, messageId, message.from(), message.text(), message.timestamp());
    }
}
