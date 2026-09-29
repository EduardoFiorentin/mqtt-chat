package br.edu.mqttchat.client.transport.gateways;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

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

    public void subscribeForUser(UUID userId) {
        UUID id = Objects.requireNonNull(userId, "userId não pode ser nulo");
        mqtt.subscribe(MqttTopic.CHAT_PERSONAL.get(id));
    }

    public void sendPrivateMessage(UUID fromUserId, UUID destinationUserId, String text) {
        ChatMessagePayload payload = new ChatMessagePayload(
            Objects.requireNonNull(fromUserId, "fromUserId não pode ser nulo"),
            Objects.requireNonNull(text, "text não pode ser nulo"),
            Instant.now()
        );
        mqtt.publish(
            MqttTopic.CHAT_PERSONAL.get(
                Objects.requireNonNull(destinationUserId, "destinationUserId não pode ser nulo")
            ),
            serialize(payload)
        );
    }

    /** Adapta uma mensagem privada MQTT para a operação de chat da aplicação. */
    public void handleIncomingMessage(String topic, String payload) {
        ChatMessagePayload message = deserialize(payload, ChatMessagePayload.class);
        chatService.receivePrivateMessage(message.from(), message.text(), message.timestamp());
    }
}
