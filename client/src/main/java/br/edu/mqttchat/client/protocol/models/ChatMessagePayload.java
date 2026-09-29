package br.edu.mqttchat.client.protocol.models;

import java.time.Instant;
import java.util.UUID;

public record ChatMessagePayload(
    UUID from,
    String text,
    Instant timestamp
) {}
