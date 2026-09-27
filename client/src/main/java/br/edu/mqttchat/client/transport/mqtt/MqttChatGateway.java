package br.edu.mqttchat.client.transport.mqtt;

import java.time.Instant;
import java.util.Objects;

import br.edu.mqttchat.client.protocol.models.ChatMessagePayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.ChatService;

/**
 * Cuida da inscrição, envio e recebimento de mensagens provenientes de chats pessoais (1x1)
 */
public final class MqttChatGateway extends BaseMqttGateway {
    private final ChatService chatService;

    public MqttChatGateway(MqttGateway mqtt, ChatService chatService) {
        super(mqtt);
        this.chatService = Objects.requireNonNull(chatService, "chatService não pode ser nulo");
    }

    public void subscribeForUser(String userId) {
        String id = required(userId, "userId");
        mqtt.subscribe(MqttTopic.CHAT_PERSONAL.get(id));
    }

    public void sendPrivateMessage(String fromUserId, String destinationUserId, String text) {
        ChatMessagePayload payload = new ChatMessagePayload(
            required(fromUserId, "fromUserId"),
            Objects.requireNonNull(text, "text não pode ser nulo"),
            Instant.now()
        );
        mqtt.publish(
            MqttTopic.CHAT_PERSONAL.get(required(destinationUserId, "destinationUserId")),
            serialize(payload)
        );
    }

    /** Adapta uma mensagem privada MQTT para a operação de chat da aplicação. */
    public void handleIncomingMessage(String topic, String payload) {
        ChatMessagePayload message = deserialize(payload, ChatMessagePayload.class);
        chatService.receivePrivateMessage(message.from(), message.text(), message.timestamp());
    }
}
