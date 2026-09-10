package br.edu.mqttchat.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ChatModel {
    private final List<Conversation> conversations = new ArrayList<>(List.of(
            new Conversation("Joao"),
            new Conversation("Maria"),
            new Conversation("Grupo MQTT")
    ));

    public List<Conversation> conversations() {
        return Collections.unmodifiableList(conversations);
    }

    public void addMessage(Conversation conversation, String text) {
        conversation.addMessage(new Message(text));
    }
}
