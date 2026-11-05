package br.edu.mqttchat.client.transport;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.client.persist.MqttDefaultFilePersistence;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;

/** Acesso direto ao transporte MQTT da aplicação. */
public final class MqttGateway {
    private static final String BROKER_URI = "tcp://localhost:1883";

    private final MessageDispatcher dispatcher;
    private MqttAsyncClient client;

    public MqttGateway(MessageDispatcher dispatcher) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher não pode ser nulo");
    }

    public void connect(UUID clientId, String username, String password) {
        try {

            var persistence =
                new MqttDefaultFilePersistence("./mqtt-persistence");

            client = new MqttAsyncClient(
                BROKER_URI,
                Objects.requireNonNull(clientId, "clientId não pode ser nulo").toString(),
                persistence
            );
            client.setCallback(new MqttCallback() {
                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
                    dispatcher.dispatch(topic, payload);
                }

                @Override
                public void disconnected(MqttDisconnectResponse response) {
                    System.out.println("MQTT disconnected");
                }

                @Override
                public void mqttErrorOccurred(MqttException exception) {
                    exception.printStackTrace();
                }

                @Override
                public void deliveryComplete(IMqttToken token) {
                }

                @Override
                public void connectComplete(boolean reconnect, String serverURI) {
                    System.out.println("Connected to " + serverURI);
                }

                @Override
                public void authPacketArrived(int reasonCode, MqttProperties properties) {
                }
            });

            MqttConnectionOptions options = new MqttConnectionOptions();
            options.setUserName(username);
            options.setPassword(password.getBytes(StandardCharsets.UTF_8));
            options.setAutomaticReconnect(true);
            options.setCleanStart(false);
            options.setSessionExpiryInterval(86400L);
            client.connect(options).waitForCompletion();
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível inicializar o cliente MQTT", exception);
        }
    }

    public void subscribe(String topic) {
        requireClient();
        try {
            client.subscribe(topic, 1).waitForCompletion();
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível assinar o tópico MQTT: " + topic, exception);
        }
    }



    public void publish(String topic, String payload) {
        requireClient();
        try {
            MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            message.setQos(1);
            client.publish(topic, message).waitForCompletion();
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível publicar no tópico MQTT: " + topic, exception);
        }
    }

    public void publish(String topic, String payload, Integer QoS) {
        requireClient();
        try {
            MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            message.setQos(QoS);
            client.publish(topic, message).waitForCompletion();
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível publicar no tópico MQTT: " + topic, exception);
        }
    }

    public void publish(String topic, String payload, Boolean retained) {
        requireClient();
        try {
            MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            message.setQos(1);
            message.setRetained(retained);
            client.publish(topic, message).waitForCompletion();
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível publicar no tópico MQTT: " + topic, exception);
        }
    }



    public void disconnect() {
        if (client == null || !client.isConnected()) {
            return;
        }

        try {
            client.disconnect().waitForCompletion();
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
