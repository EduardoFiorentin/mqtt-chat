package br.edu.mqttchat.client.transport.mqtt;

import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;

import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;

public class MqttClientWrapper {

    private final MqttAsyncClient client;

    public MqttClientWrapper(
            String brokerUri,
            String clientId,
            BiConsumer<String, String> messageHandler
    ) throws MqttException {

        client = new MqttAsyncClient(
                brokerUri,
                clientId
        );

        client.setCallback(
            new MqttCallback() {
                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
                    messageHandler.accept(topic, payload);
                }

                @Override
                public void disconnected( MqttDisconnectResponse response ) {
                    System.out.println("MQTT disconnected");
                }

                @Override
                public void mqttErrorOccurred(MqttException exception) {
                    exception.printStackTrace();
                }

                @Override
                public void deliveryComplete(IMqttToken token) {}

                @Override
                public void connectComplete( boolean reconnect, String serverURI) {
                    System.out.println("Connected to " + serverURI);
                }

                @Override
                public void authPacketArrived(int reasonCode, MqttProperties properties) {}
            }
        );
    }

    public void connect() throws MqttException {
        MqttConnectionOptions options = new MqttConnectionOptions();
        options.setUserName("admin");
        options.setPassword("admin".getBytes(StandardCharsets.UTF_8));
        options.setAutomaticReconnect(true);
        options.setCleanStart(true);
        client.connect(options).waitForCompletion();
    }

    public void publish(String topic, String payload) throws MqttException {
        MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
        message.setQos(1);
        client.publish(topic, message).waitForCompletion();
    }

    public void subscribe(String topic) throws MqttException {
        client.subscribe(topic, 1).waitForCompletion();
    }

    public void unsubscribe(String topic) throws MqttException {
        client.unsubscribe(topic).waitForCompletion();
    }

    public boolean isConnected() {
        return client.isConnected();
    }

    public void disconnect() throws MqttException {
        if (client.isConnected()) {
            client.disconnect().waitForCompletion();
        }
    }
}