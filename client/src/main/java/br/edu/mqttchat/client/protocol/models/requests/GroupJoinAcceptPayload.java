package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;


public record GroupJoinAcceptPayload(
    String type,
    UUID requestId,
    String from,
    GroupAcceptData data
) implements RequestBaseInterface {

    public GroupJoinAcceptPayload(
        UUID requestId,
        String fromUserId,
        String groupName,
        String sessionTopic
    ) {
        this(
            EControlMessageType.GROUP_JOIN_ACCEPT.label,
            requestId,
            fromUserId,
            new GroupAcceptData(groupName, sessionTopic)
        );
    }
}
