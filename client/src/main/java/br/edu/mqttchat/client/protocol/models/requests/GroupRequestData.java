package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

public record GroupRequestData(
    UUID groupId
) {}
