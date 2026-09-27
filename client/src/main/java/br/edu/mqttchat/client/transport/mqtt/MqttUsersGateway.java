package br.edu.mqttchat.client.transport.mqtt;

import java.util.List;
import java.util.Objects;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.protocol.models.PresenceNotificationPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.UserService;

/** Gateway MQTT com operações e inscrições específicas de usuários. */
public final class MqttUsersGateway extends BaseMqttGateway {
    private final UserService userService;

    public MqttUsersGateway(MqttGateway mqtt, UserService userService) {
        super(mqtt);
        this.userService = Objects.requireNonNull(userService, "userService não pode ser nulo");
    }

    public void subscribeUserControll(String userId) {
        mqtt.subscribe(MqttTopic.CONTROL_USER.get(required(userId, "userId")));
    }

    public void subscribeForListenAllKnownUsersPresence() {
        for (UserModel user : List.copyOf(userService.users())) {
            mqtt.subscribe(MqttTopic.CONTROL_USERS.get(required(user.id(), "user.id")));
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

    public void publishUserPresence(String userId, boolean online) {
        String id = required(userId, "userId");
        mqtt.publish(MqttTopic.CONTROL_USERS.get(id),
            serialize(new PresenceNotificationPayload(id, online)),
            true
        );
    }
}
