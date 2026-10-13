package br.edu.mqttchat.client.transport.gateways;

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

    /** Adapta uma mensagem privada MQTT para a operação de chat da aplicação. */
    public void handleIncomingMessage(String topic, String payload) {
        System.out.println("[MqttChatGateway] Mensagem privada recebida - Tópico: " + topic);
        ChatMessagePayload message = deserialize(payload, ChatMessagePayload.class);
        chatService.receivePrivateMessage(message.messageId(), message.fromUserId(), message.text(), message.timestamp());
    }
}
