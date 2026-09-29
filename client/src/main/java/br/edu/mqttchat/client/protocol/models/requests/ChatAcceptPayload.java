package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

public record ChatAcceptPayload(
    String type,
    UUID requestId,
    String from,
    ChatAcceptData data
) implements RequestBaseInterface {

    public ChatAcceptPayload(
        UUID requestId,
        String fromUserId,
        String sessionTopic
    ) {
        this(
            EControlMessageType.CHAT_ACCEPT.label,
            requestId,
            fromUserId,
            new ChatAcceptData(sessionTopic)
        );
    }
}
