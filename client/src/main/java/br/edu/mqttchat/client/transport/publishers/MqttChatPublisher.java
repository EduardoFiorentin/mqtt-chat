package br.edu.mqttchat.client.transport.publishers;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.protocol.models.ChatMessagePayload;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

/** Publica mensagens de chats pessoais (1x1). */
public final class MqttChatPublisher extends BaseMqttTransport {
    public MqttChatPublisher(MqttGateway mqtt) {
        super(mqtt);
    }

    public void sendMessage(String conversationTopic, UUID fromUserId, String text) {
        sendMessage(conversationTopic, fromUserId, text, Instant.now());
    }

    public void sendMessage(
        String conversationTopic,
        UUID fromUserId,
        String text,
        Instant timestamp
    ) {
        ChatMessagePayload payload = new ChatMessagePayload(
            Objects.requireNonNull(fromUserId, "fromUserId não pode ser nulo"),
            Objects.requireNonNull(text, "text não pode ser nulo"),
            Objects.requireNonNull(timestamp, "timestamp não pode ser nulo")
        );
        mqtt.publish(
            required(conversationTopic, "conversationTopic"),
            serialize(payload)
        );
    }
}
