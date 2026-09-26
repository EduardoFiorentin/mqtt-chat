package br.edu.mqttchat.client.transport.mqtt;

import java.util.List;
import java.util.Objects;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.protocol.models.PresenceMessagePayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;

/** Gateway MQTT com operações e inscrições específicas de usuários. */
public final class MqttUsersGateway extends BaseMqttGateway {
    private final List<UserModel> users;

    public MqttUsersGateway(MqttGateway mqtt, List<UserModel> users) {
        super(mqtt);
        this.users = List.copyOf(Objects.requireNonNull(users, "users não pode ser nulo"));
    }

    public void subscribeUserControll(String userId) {
        mqtt.subscribe(MqttTopic.CONTROL_USER.get(required(userId, "userId")));
    }

    public void subscribeForListenAllKnownUsersPresence() {
        for (UserModel user : users) {
            mqtt.subscribe(MqttTopic.CONTROL_USERS.get(required(user.id(), "user.id")));
        }
    }

    public void publishUserPresence(String userId, boolean online) {
        String id = required(userId, "userId");
        mqtt.publish(
            MqttTopic.CONTROL_USERS.get(id),
            serialize(new PresenceMessagePayload(id, online)),
            true
        );
    }
}
