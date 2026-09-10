package br.edu.mqttchat.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Conversation {
    private final String name;
    private final List<Message> messages = new ArrayList<>();

    public Conversation(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public List<Message> messages() {
        return Collections.unmodifiableList(messages);
    }

    void addMessage(Message message) {
        messages.add(message);
    }
}
