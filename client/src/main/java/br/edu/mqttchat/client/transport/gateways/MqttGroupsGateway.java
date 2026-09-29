package br.edu.mqttchat.client.transport.gateways;

import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

/**
 * Cuida da inscrição, envio e recebimento de mensagens provenientes de grupos
 */
public final class MqttGroupsGateway extends BaseMqttTransport {
    public MqttGroupsGateway(MqttGateway mqtt) {
        super(mqtt);
    }

    /** Mantém o tratamento provisório já existente para mensagens de grupo. */
    public void handleIncomingMessage(String topic, String payload) {
        System.out.println("Mensagem de grupo: " + payload);
    }
}
