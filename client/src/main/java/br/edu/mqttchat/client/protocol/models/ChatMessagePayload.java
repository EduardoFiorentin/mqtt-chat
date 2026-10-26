package br.edu.mqttchat.client.protocol.models;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAlias;

public record ChatMessagePayload(
    UUID messageId,
    @JsonAlias("fromUserId") UUID from,
    String text,
    Instant timestamp
) {}
