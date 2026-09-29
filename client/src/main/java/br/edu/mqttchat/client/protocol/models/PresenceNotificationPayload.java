package br.edu.mqttchat.client.protocol.models;

import java.util.UUID;

public record PresenceNotificationPayload(
    UUID id,
    Boolean status
){}
