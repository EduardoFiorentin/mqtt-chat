package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;


public record GroupJoinRequestPayload(
    String type,
    UUID requestId,
    UUID from,
    GroupRequestData data
) implements RequestBaseInterface {

    public GroupJoinRequestPayload(
        UUID requestId,
        UUID fromUserId,
        UUID groupId
    ) {
        this(
            EControlMessageType.GROUP_JOIN_REQUEST.label,
            requestId,
            fromUserId,
            new GroupRequestData(groupId)
        );
    }
}
