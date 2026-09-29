package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

public record GroupJoinRejectPayload(
    String type,
    UUID requestId,
    String from,
    GroupRequestData data
) implements RequestBaseInterface {

    public GroupJoinRejectPayload(
        UUID requestId,
        String fromUserId,
        String groupName
    ) {
        this(
            EControlMessageType.GROUP_JOIN_REJECT.label,
            requestId,
            fromUserId,
            new GroupRequestData(groupName)
        );
    }
}
