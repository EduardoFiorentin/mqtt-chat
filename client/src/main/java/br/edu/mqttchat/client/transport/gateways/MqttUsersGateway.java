package br.edu.mqttchat.client.transport.gateways;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.protocol.models.PresenceNotificationPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

/** Gateway MQTT com operações e inscrições específicas de usuários. */
public final class MqttUsersGateway extends BaseMqttTransport {
    private final UserService userService;

    public MqttUsersGateway(MqttGateway mqtt, UserService userService) {
        super(mqtt);
        this.userService = Objects.requireNonNull(userService, "userService não pode ser nulo");
    }

    public void subscribeUserControll(UUID userId) {
        mqtt.subscribe(MqttTopic.CONTROL_USER.get(
            Objects.requireNonNull(userId, "userId não pode ser nulo")
        ));
    }

    public void subscribeForListenAllKnownUsersPresence() {
        for (UserModel user : List.copyOf(userService.users())) {
            mqtt.subscribe(MqttTopic.CONTROL_USERS.get(user.id()));
        }
    }

    /** Adapta uma notificação MQTT de presença para a operação da aplicação. */
    public void handleIncomingMessage(String topic, String payload) {
        try {
            PresenceNotificationPayload presence = deserialize(payload, PresenceNotificationPayload.class);
            userService.updateUserStatus(presence.id(), presence.status());
        } catch (Exception exception) {
            System.err.println("[MqttUsersGateway] Erro ao receber presença: " + exception);
        }
    }

    public void publishUserPresence(UUID userId, boolean online) {
        UUID id = Objects.requireNonNull(userId, "userId não pode ser nulo");
        mqtt.publish(MqttTopic.CONTROL_USERS.get(id),
            serialize(new PresenceNotificationPayload(id, online)),
            true
        );
    }
}
