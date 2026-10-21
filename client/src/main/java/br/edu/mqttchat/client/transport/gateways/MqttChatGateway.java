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
 * Cuida da inscrição, envio e recebimento de mensagens provenientes de chats pessoais (1x1)
 */
public final class MqttChatGateway extends BaseMqttTransport {
    private final ChatService chatService;

    public MqttChatGateway(MqttGateway mqtt, ChatService chatService) {
        super(mqtt);
        this.chatService = Objects.requireNonNull(chatService, "chatService não pode ser nulo");
    }

    public void subscribeForConversation(String conversationTopic) {
        mqtt.subscribe(required(conversationTopic, "conversationTopic"));
    }

    public String groupConversationTopic(UUID conversationId) {
        return MqttTopic.CHAT_GROUP.get(
            Objects.requireNonNull(conversationId, "conversationId não pode ser nulo")
        );
    }

    public void setupGroupConversation(GroupModel group) {
        GroupModel currentGroup = Objects.requireNonNull(group, "group não pode ser nulo");
        String conversationTopic = groupConversationTopic(currentGroup.conversationId());
        chatService.addConversation(conversationTopic, currentGroup.name());
        subscribeForConversation(conversationTopic);
    }

    /** Adapta uma mensagem privada MQTT para a operação de chat da aplicação. */
    public void handleIncomingMessage(String topic, String payload) {
        ChatMessagePayload message = deserialize(payload, ChatMessagePayload.class);
        chatService.receiveMessage(topic, message.from(), message.text(), message.timestamp());
    }
}
