package br.edu.mqttchat.client.protocol.models;

import java.util.List;

import br.edu.mqttchat.client.model.GroupModel;


public record GroupsInformationsPayload(
    List<GroupModel> groups
){} 