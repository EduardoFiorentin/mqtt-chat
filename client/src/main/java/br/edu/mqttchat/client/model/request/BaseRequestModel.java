package br.edu.mqttchat.client.model.request;

import java.util.UUID;


public sealed interface BaseRequestModel
    permits ChatRequestModel, GroupJoinRequestModel {

    UUID id();
    UUID fromUserId();
    UUID toUserId();
    ERequestStatus status();
    String sessionTopic();
}
