package br.edu.mqttchat.client.transport.mqtt;

import java.time.Instant;
import java.util.Objects;

import br.edu.mqttchat.client.protocol.models.ChatMessagePayload;
import br.edu.mqttchat.client.protocol.models.PresenceMessagePayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;

/** Gateway com operações MQTT específicas do chat. */
public final class MqttChatGateway extends BaseMqttGateway {
    public MqttChatGateway(MqttGateway mqtt) {
        super(mqtt);
    }

    public void connect(String userId) {
        mqtt.connect(required(userId, "userId"));
    }

    // Todo encontrar lugar melhor para isso 
    public void subscribeForUser(String userId) {
        String id = required(userId, "userId");
        mqtt.subscribe(MqttTopic.CONTROL_USERS.get());
        mqtt.subscribe(MqttTopic.CONTROL_USER.get(id));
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

    public void publishUserPresence(String userId, boolean online) {
        mqtt.publish(MqttTopic.CONTROL_USERS.get(),
            serialize(new PresenceMessagePayload(required(userId, "userId"), online))
        );
    }

    public void disconnect() {
        mqtt.disconnect();
    }
}
