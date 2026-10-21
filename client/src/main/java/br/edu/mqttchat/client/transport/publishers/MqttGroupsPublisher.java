package br.edu.mqttchat.client.transport.publishers;

import java.util.List;
import java.util.Objects;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.protocol.models.GroupInformationPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

public class MqttGroupsPublisher extends BaseMqttTransport {
    public MqttGroupsPublisher(MqttGateway mqtt) {
        super(mqtt);
    }

    /** Publica o snapshot atual dos grupos no tópico de controle. */
    public void publishGroups(List<GroupModel> groups) {
        List<GroupInformationPayload> payload = List.copyOf(
            Objects.requireNonNull(groups, "groups não pode ser nulo")
        ).stream().map(group -> new GroupInformationPayload(
            group.name(),
            group.id(),
            group.leader().id(),
            group.members().stream().map(member -> member.id()).toList(),
            group.conversationId()
        )).toList();

        mqtt.publish(MqttTopic.CONTROL_GROUPS.get(), serialize(payload), true);
    }
}
