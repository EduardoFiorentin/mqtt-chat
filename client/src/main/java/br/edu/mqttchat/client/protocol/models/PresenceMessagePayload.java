package br.edu.mqttchat.client.protocol.models;

public record PresenceMessagePayload(
    String id,
    Boolean status
){}