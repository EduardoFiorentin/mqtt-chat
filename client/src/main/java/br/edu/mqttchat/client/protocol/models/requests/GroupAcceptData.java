package br.edu.mqttchat.client.protocol.models.requests;

public record GroupAcceptData(
    String groupName,
    String sessionTopic
) {}
