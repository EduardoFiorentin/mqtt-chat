package br.edu.mqttchat.client.protocol.models;

import java.util.List;
import java.util.UUID;



public record GroupInformationPayload(
    String groupName,
    UUID groupId,
    UUID leaderId,
    List<UUID> membersId,
    UUID conversationId
) {
    /** Cria um payload legado sem identificador de conversa informado. */
    public GroupInformationPayload(
        String groupName,
        UUID groupId,
        UUID leaderId,
        List<UUID> membersId
    ) {
        this(groupName, groupId, leaderId, membersId, null);
    }
}
