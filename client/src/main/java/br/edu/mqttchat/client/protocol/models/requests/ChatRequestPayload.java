package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

public record ChatRequestPayload(
    String type,
    UUID requestId,
    String from,
    EmptyData data
) implements RequestBaseInterface {

    public ChatRequestPayload(UUID requestId, String fromUserId) {
        this(
            EControlMessageType.CHAT_REQUEST.label,
            requestId,
            fromUserId,
            new EmptyData()
        );
    }
}
