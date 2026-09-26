package br.edu.mqttchat.client.protocol.models;

public record PresenceNotificationPayload(
    String id,
    Boolean status
){}