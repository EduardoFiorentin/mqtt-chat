package br.edu.mqttchat.client.transport.publishers;

import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.protocol.models.requests.GroupJoinRequestPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

public final class MqttRequestPublisher extends BaseMqttTransport {

    public MqttRequestPublisher(MqttGateway mqtt) {
        super(mqtt);
    }

    public void publishGroupJoinRequest(UUID fromUserId, GroupModel group) {
        // GroupModel targetGroup = java.util.Objects.requireNonNull(group, "group não pode ser nulo");
        GroupModel targetGroup = Objects.requireNonNull(group, "group não pode ser nulo");
        
        GroupJoinRequestPayload payload = new GroupJoinRequestPayload(
            UUID.randomUUID(),
            fromUserId,
            targetGroup.name()
        );

        mqtt.publish(
            MqttTopic.CONTROL_USER.get(targetGroup.leader().id()),
            serialize(payload)
        );
    }
}
