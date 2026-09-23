package br.edu.mqttchat.client.model;

public record UserModel(
    String id,
    String name, 
    Boolean status
) {

}