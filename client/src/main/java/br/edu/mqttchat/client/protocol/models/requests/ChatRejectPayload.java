package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

public record ChatRejectPayload(
    String type,
    UUID requestId,
    String from,
    EmptyData data
) implements RequestBaseInterface {

    public ChatRejectPayload(UUID requestId, String from) {
        this(
            EControlMessageType.CHAT_REJECT.label,
            requestId,
            from,
            new EmptyData()
        );
    }
}
