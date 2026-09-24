package br.edu.mqttchat.client.transport.mqtt;

import br.edu.mqttchat.client.protocol.models.PresenceMessagePayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;

/** Gateway MQTT com operações específicas de usuários. */
public final class MqttUserGateway extends BaseMqttGateway {
    public MqttUserGateway(MqttGateway mqtt) {
        super(mqtt);
    }

    public void publishUserPresence(String userId, boolean online) {
        String message = serialize(new PresenceMessagePayload(required(userId, "userId"), online));
        mqtt.publish(MqttTopic.CONTROL_USERS.get(),message);
    }
}
