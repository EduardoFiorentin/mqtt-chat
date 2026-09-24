package br.edu.mqttchat.client.transport.mqtt;

/** Porta de comunicação MQTT usada pela aplicação. */
public interface MqttGateway {
    void connect(String clientId);
    void subscribe(String topic);
    void publish(String topic, String payload);
    void disconnect();
}
