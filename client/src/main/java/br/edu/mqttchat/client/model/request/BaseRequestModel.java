package br.edu.mqttchat.client.model.request;

import java.util.UUID;


public sealed interface BaseRequestModel
    permits ChatRequestModel, GroupJoinRequestModel {

    UUID id();
    String from();
    String to();
    ERequestStatus status();
    String sessionTopic();
}