package br.edu.mqttchat.client.protocol.models;

import java.time.Instant;

public record ChatMessagePayload(
    String from,
    String text,
    Instant timestamp
) {}
