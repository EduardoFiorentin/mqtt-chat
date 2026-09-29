package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;


public record GroupJoinRequestPayload(
    String type,
    UUID requestId,
    String from,
    GroupRequestData data
) implements RequestBaseInterface {

    public GroupJoinRequestPayload(
        UUID requestId,
        String fromUserId,
        String groupName
    ) {
        this(
            EControlMessageType.GROUP_JOIN_REQUEST.label,
            requestId,
            fromUserId,
            new GroupRequestData(groupName)
        );
    }
}
