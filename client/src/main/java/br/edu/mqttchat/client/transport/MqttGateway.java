package br.edu.mqttchat.client.transport;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.edu.mqttchat.client.protocol.models.PresenceNotificationPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;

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
    private static final ObjectMapper JSON = new ObjectMapper();

    private final MessageDispatcher dispatcher;
    private final String brokerUri;
    private MqttAsyncClient client;

    public MqttGateway(MessageDispatcher dispatcher) {
        this(dispatcher, BROKER_URI);
    }

    public MqttGateway(MessageDispatcher dispatcher, String brokerUri) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher não pode ser nulo");
        this.brokerUri = Objects.requireNonNull(brokerUri, "brokerUri não pode ser nulo");
    }

    public void connect(UUID clientId, String username, String password) {
        try {

            var persistence =
                new MqttDefaultFilePersistence("./mqtt-persistence");

            client = new MqttAsyncClient(
                brokerUri,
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
                    if (reconnect) {
                        try {
                            // O callback não pode esperar pelo ACK: ele também processa os ACKs.
                            client.publish(MqttTopic.CONTROL_USERS.get(clientId), presenceMessage(clientId, true));
                        } catch (MqttException exception) {
                            System.err.println("Não foi possível republicar a presença após reconectar");
                            exception.printStackTrace();
                        }
                    }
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
            options.setKeepAliveInterval(30);
            options.setWill(MqttTopic.CONTROL_USERS.get(clientId), presenceMessage(clientId, false));
            client.connect(options).waitForCompletion();
        } catch (MqttException exception) {
            throw new IllegalStateException("Não foi possível inicializar o cliente MQTT", exception);
        }
    }

    private static MqttMessage presenceMessage(UUID userId, boolean online) {
        try {
            MqttMessage message = new MqttMessage(
                JSON.writeValueAsBytes(new PresenceNotificationPayload(userId, online))
            );
            message.setQos(1);
            message.setRetained(true);
            return message;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Não foi possível serializar a presença MQTT", exception);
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
