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

    public void sendPrivateMessage(String conversationTopic, String text, UUID fromUserId) {
        ChatMessagePayload payload = new ChatMessagePayload(
            UUID.randomUUID(),
            Objects.requireNonNull(fromUserId, "fromUserId não pode ser nulo"),
            Objects.requireNonNull(text, "text não pode ser nulo"),
            Instant.now()
        );
        mqtt.publish(
            conversationTopic,
            serialize(payload),
            1
        );
    }

    public void subscribeConversationTopic(String conversationTopic) {
        final String topic = Objects.requireNonNull(conversationTopic, "conversationTopic não pode ser nulo");
        System.out.println("[MqttChatPublisher] Inscrevendo em tópico de conversa: " + topic.toString());
        mqtt.subscribe(topic);
    }
}
