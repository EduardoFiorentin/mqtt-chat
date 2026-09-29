package br.edu.mqttchat.client.model;

import java.util.UUID;

public record UserModel(
    UUID id,
    String name, 
    Boolean status
) {

}
