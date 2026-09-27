package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;


public record GroupJoinRequestPayload(
    UUID requestId,
    String from
) implements RequestBaseInterface{
    
    @Override
    public EControlMessageType type() {
        return EControlMessageType.GROUP_JOIN_REQUEST;
    }
}