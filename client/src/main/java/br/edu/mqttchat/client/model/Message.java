package br.edu.mqttchat.client.model;

import java.time.Instant;

public record Message(String text, Instant createdAt) {
    public Message(String text) {
        this(text, Instant.now());
    }
}
