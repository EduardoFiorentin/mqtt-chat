package br.edu.mqttchat.client.transport.mqtt;

import java.util.Objects;

import org.eclipse.paho.mqttv5.common.MqttException;

import br.edu.mqttchat.client.transport.MessageDispatcher;

/** Implementação da porta MQTT baseada no wrapper do Paho. */
public final class MqttGatewayImpl implements MqttGateway {
    private static final String BROKER_URI = "tcp://localhost:1883";

    private final MessageDispatcher dispatcher;
    private MqttClientWrapper client;

    public MqttGatewayImpl(MessageDispatcher dispatcher) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher não pode ser nulo");
    }

    @Override
    public void connect(String clientId) {
        try {
            client = new MqttClientWrapper(BROKER_URI, clientId, dispatcher::dispatch);
            client.connect();
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível inicializar o cliente MQTT", exception);
        }
    }

    @Override
    public void subscribe(String topic) {
        requireClient();
        try {
            client.subscribe(topic);
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível assinar o tópico MQTT: " + topic, exception);
        }
    }

    @Override
    public void publish(String topic, String payload) {
        requireClient();
        try {
            client.publish(topic, payload);
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível publicar no tópico MQTT: " + topic, exception);
        }
    }

    @Override
    public void disconnect() {
        if (client == null) {
            return;
        }

        try {
            client.disconnect();
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível encerrar o cliente MQTT", exception);
        }
    }

    private void requireClient() {
        if (client == null) {
            throw new IllegalStateException("O cliente MQTT ainda não foi conectado");
        }
    }
}
