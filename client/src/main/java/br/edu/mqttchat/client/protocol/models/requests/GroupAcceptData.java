package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

public record GroupAcceptData(
    UUID groupId,
    String sessionTopic
) {}
