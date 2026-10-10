package br.edu.mqttchat.client.transport.publishers;

import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.protocol.models.PresenceNotificationPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

/** Publica atualizações de presença dos usuários. */
public final class MqttUsersPublisher extends BaseMqttTransport {
    public MqttUsersPublisher(MqttGateway mqtt) {
        super(mqtt);
    }

    public void publishUserPresence(UUID userId, boolean online) {
        UUID id = Objects.requireNonNull(userId, "userId não pode ser nulo");
        mqtt.publish(
            MqttTopic.CONTROL_USERS.get(id),
            serialize(new PresenceNotificationPayload(id, online)),
            true
        );
    }
}
