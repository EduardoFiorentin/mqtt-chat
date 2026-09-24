package br.edu.mqttchat.client.transport.mqtt;

import java.util.Objects;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Funcionalidades compartilhadas pelos gateways específicos do domínio. */
abstract class BaseMqttGateway {
    protected final MqttGateway mqtt;
    private final ObjectMapper objectMapper = new ObjectMapper();

    protected BaseMqttGateway(MqttGateway mqtt) {
        this.mqtt = Objects.requireNonNull(mqtt, "mqtt não pode ser nulo");
    }

    protected final String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Não foi possível serializar o payload MQTT", exception);
        }
    }

    protected static String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " não pode ser vazio");
        }
        return value;
    }
}
