package br.edu.mqttchat.client.transport.gateways;

import java.util.Arrays;
import java.util.Objects;

import br.edu.mqttchat.client.protocol.models.GroupInformationPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.GroupService;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

/**
 * Cuida da inscrição, envio e recebimento de mensagens provenientes de grupos
 */
public final class MqttGroupsGateway extends BaseMqttTransport {
    private final GroupService groupService;

    public MqttGroupsGateway(MqttGateway mqtt, GroupService groupService) {
        super(mqtt);
        this.groupService = Objects.requireNonNull(groupService, "groupService não pode ser nulo");
    }

    /** Adapta o snapshot MQTT dos grupos para a operação da aplicação. */
    public void handleIncomingMessage(String topic, String payload) {
        try {
            if (payload.stripLeading().startsWith("[")) {
                GroupInformationPayload[] groups = deserialize(payload, GroupInformationPayload[].class);
                groupService.replaceGroups(Arrays.stream(groups)
                    .map(MqttGroupsGateway::toGroupData)
                    .toList());
            } else {
                // TODO remover 
                // usa formato antigo de grupo único por tópico
                groupService.updateGroup(toGroupData(
                    deserialize(payload, GroupInformationPayload.class)
                ));
            }
        } catch (Exception exception) {
            mqtt.reportError("Não foi possível atualizar a lista de grupos: os dados recebidos são inválidos.");
        }
    }

    private static GroupService.GroupData toGroupData(GroupInformationPayload group) {
        return new GroupService.GroupData(
            group.groupName(),
            group.groupId(),
            group.leaderId(),
            group.membersId(),
            group.conversationId()
        );
    }

    public void subscribeGroupsControllTopic() {
        mqtt.subscribe(MqttTopic.CONTROL_GROUPS.get());
    }
}
