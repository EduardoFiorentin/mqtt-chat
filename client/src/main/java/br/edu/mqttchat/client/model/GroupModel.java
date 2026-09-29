package br.edu.mqttchat.client.model;

import java.util.List;
import java.util.UUID;

public record GroupModel(
    String name,
    UserModel leader,
    List<UserModel> members,
    UUID conversationId
) {

    public GroupModel {
        members = List.copyOf(members);
    }
}
