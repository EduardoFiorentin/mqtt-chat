package br.edu.mqttchat.client.transport.mqtt;

/**
 * Cuida da inscrição, envio e recebimento de mensagens provenientes de grupos
 */
public final class MqttGroupsGateway extends BaseMqttGateway {
    public MqttGroupsGateway(MqttGateway mqtt) {
        super(mqtt);
    }

}
