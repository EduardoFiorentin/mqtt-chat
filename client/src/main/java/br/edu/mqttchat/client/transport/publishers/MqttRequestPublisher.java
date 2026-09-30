package br.edu.mqttchat.client.transport.publishers;

import java.util.UUID;

import br.edu.mqttchat.client.protocol.models.requests.ChatAcceptPayload;
import br.edu.mqttchat.client.protocol.models.requests.ChatRejectPayload;
import br.edu.mqttchat.client.protocol.models.requests.ChatRequestPayload;
import br.edu.mqttchat.client.protocol.models.requests.GroupJoinAcceptPayload;
import br.edu.mqttchat.client.protocol.models.requests.GroupJoinRequestPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

public final class MqttRequestPublisher extends BaseMqttTransport {

    public MqttRequestPublisher(MqttGateway mqtt) {
        super(mqtt);
    }

    // metodos relacionados a grupos -------------------------------------------------------
    
    public void publishGroupJoinRequest(UUID fromUserId, UUID groupLeaderId, UUID targetGroupId) {
        // GroupModel targetGroup = java.util.Objects.requireNonNull(group, "group não pode ser nulo");
        // GroupModel targetGroup = Objects.requireNonNull(group, "group não pode ser nulo");
        
        GroupJoinRequestPayload payload = new GroupJoinRequestPayload(
            UUID.randomUUID(),
            fromUserId,
            targetGroupId
        );

        mqtt.publish(
            MqttTopic.CONTROL_USER.get(groupLeaderId),
            serialize(payload),
            1
        );
    }

    public void publishGroupJoinAccept(UUID toUserId, UUID fromUserId, UUID groupId, String groupConversationTopic) {
        GroupJoinAcceptPayload acceptPayload = new GroupJoinAcceptPayload(
            UUID.randomUUID(), 
            fromUserId, 
            groupId, 
            groupConversationTopic
        );
        mqtt.publish(
            MqttTopic.CONTROL_USER.get(toUserId),
            serialize(acceptPayload),
            1
        );
    }

    public void publishGroupJoinReject() {
        // TODO Implementar
    }


    // métodos relacionados a mensagens 1x1 -------------------------------------------------------

    public UUID publishConversationRequest(UUID sendRequestToUserId, UUID fromUserId) {
        UUID requestId = UUID.randomUUID();
        ChatRequestPayload payload = new ChatRequestPayload(requestId, fromUserId);
        mqtt.publish(
            MqttTopic.CONTROL_USER.get(sendRequestToUserId), 
            serialize(payload), 
            1
        );
        return requestId;
    }

    public void publishConversationAccept(
        UUID requestId,
        UUID fromUserId,
        UUID toUserId,
        String conversationTopic
    ) {
        ChatAcceptPayload payload = new ChatAcceptPayload(requestId, fromUserId, conversationTopic);
        mqtt.publish(MqttTopic.CONTROL_USER.get(toUserId), serialize(payload), 1);
    }

    public void publishConversationReject(UUID requestId, UUID fromUserId, UUID toUserId) {
        ChatRejectPayload payload = new ChatRejectPayload(requestId, fromUserId);
        mqtt.publish(MqttTopic.CONTROL_USER.get(toUserId), serialize(payload), 1);
    }

}
