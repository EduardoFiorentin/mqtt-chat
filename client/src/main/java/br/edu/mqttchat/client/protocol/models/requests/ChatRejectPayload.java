package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

public record ChatRejectPayload(
    String type,
    UUID requestId,
    UUID from,
    EmptyData data
) implements RequestBaseInterface {

    public ChatRejectPayload(UUID requestId, UUID fromUserId) {
        this(
            EControlMessageType.CHAT_REJECT.label,
            requestId,
            fromUserId,
            new EmptyData()
        );
    }
}
