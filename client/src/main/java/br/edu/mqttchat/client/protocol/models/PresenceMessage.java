package br.edu.mqttchat.client.protocol.models;

public record PresenceMessage(
    String id,
    Boolean status
){}