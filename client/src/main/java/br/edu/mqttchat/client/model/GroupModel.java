package br.edu.mqttchat.client.model;

import java.util.List;

public record GroupModel(
    String name,
    UserModel leader,
    List<UserModel> members,
    String conversation_id
) {

}