package br.edu.mqttchat.client.model.request;

import java.util.UUID;


public sealed interface BaseRequestModel
    permits ChatRequestModel, GroupJoinRequestModel {

    UUID id();
    String fromUserId();
    String toUserId();
    ERequestStatus status();
    String sessionTopic();
}
