package br.edu.mqttchat.client.transport.gateways;

import java.util.Objects;

import br.edu.mqttchat.client.protocol.models.ChatMessagePayload;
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

    /** Adapta uma mensagem privada MQTT para a operação de chat da aplicação. */
    public void handleIncomingMessage(String topic, String payload) {
        ChatMessagePayload message = deserialize(payload, ChatMessagePayload.class);
        chatService.receiveMessage(topic, message.from(), message.text(), message.timestamp());
    }
}
