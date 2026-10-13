package br.edu.mqttchat.client.protocol.models;

import java.time.Instant;
import java.util.UUID;

public record ChatMessagePayload(
    UUID messageId,
    UUID fromUserId,
    String text,
    Instant timestamp
) {}
