package br.edu.mqttchat.client.protocol.models;

import java.util.List;
import java.util.UUID;

import br.edu.mqttchat.client.model.GroupModel;


public record GroupInformationPayload(
    String groupName,
    UUID groupId,
    UUID leaderId,
    List<UUID> membersId
){}