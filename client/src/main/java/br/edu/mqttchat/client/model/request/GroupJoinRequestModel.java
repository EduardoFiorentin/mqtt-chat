package br.edu.mqttchat.client.model.request;

import java.util.UUID;

public record GroupJoinRequestModel(
    UUID id,
    UUID fromUserId,
    UUID toUserId,
    UUID groupId,
    ERequestStatus status,
    String sessionTopic
) 
implements BaseRequestModel {}
