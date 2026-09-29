package br.edu.mqttchat.client.model.request;

import java.util.UUID;

public record ChatRequestModel(
    UUID id,
    String fromUserId,
    String toUserId,
    ERequestStatus status,
    String sessionTopic
) 
implements BaseRequestModel {}
