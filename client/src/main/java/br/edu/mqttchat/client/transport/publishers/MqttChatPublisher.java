package br.edu.mqttchat.client.transport.publishers;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.protocol.models.ChatMessagePayload;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

/** Publica mensagens de conversas pessoais e em grupo. */
public final class MqttChatPublisher extends BaseMqttTransport {
    private UUID currentUserId;

    /** Cria o publisher usando o transporte MQTT informado. */
    public MqttChatPublisher(MqttGateway mqtt) {
        super(mqtt);
    }

    /** Define o usuário usado como remetente nas publicações da sessão atual. */
    public void configureUser(UUID userId) {
        currentUserId = Objects.requireNonNull(userId, "userId não pode ser nulo");
    }

    /** Publica uma mensagem usando o usuário configurado no publisher. */
    public void sendMessage(String conversationTopic, UUID messageId, String text, Instant timestamp) {
        sendMessage(
            conversationTopic,
            messageId,
            Objects.requireNonNull(currentUserId, "usuário do publisher não foi configurado"),
            text,
            timestamp
        );
    }

    /** Publica uma mensagem usando explicitamente o usuário remetente. */
    public void sendMessage(String conversationTopic, UUID fromUserId, String text) {
        sendMessage(conversationTopic, UUID.randomUUID(), fromUserId, text, Instant.now());
    }

    /** Serializa e publica uma mensagem no tópico de conversa informado. */
    public void sendMessage(
        String conversationTopic,
        UUID messageId,
        UUID fromUserId,
        String text,
        Instant timestamp
    ) {
        ChatMessagePayload payload = new ChatMessagePayload(
            Objects.requireNonNull(messageId, "messageId não pode ser nulo"),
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
