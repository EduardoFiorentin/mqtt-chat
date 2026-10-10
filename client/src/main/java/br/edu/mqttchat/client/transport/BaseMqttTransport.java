package br.edu.mqttchat.client.transport;

import java.util.Objects;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Funcionalidades compartilhadas pelos gateways específicos do domínio. */
public abstract class BaseMqttTransport {
    protected final MqttGateway mqtt;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    protected BaseMqttTransport(MqttGateway mqtt) {
        this.mqtt = Objects.requireNonNull(mqtt, "mqtt não pode ser nulo");
    }

    protected final String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Não foi possível serializar o payload MQTT", exception);
        }
    }

    protected final <T> T deserialize(String payload, Class<T> type) {
        try {
            return objectMapper.readValue(payload, type);
        } catch (JsonProcessingException exception) {
            System.out.println("payload: "+payload);
            System.out.println(exception.toString());
            throw new IllegalArgumentException("Não foi possível desserializar o payload MQTT", exception);
        }
    }

    protected static String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " não pode ser vazio");
        }
        return value;
    }

    protected final JsonNode readTree(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException(
                "Não foi possível desserializar o payload MQTT",
                exception
            );
        }
    }
}
