package br.edu.mqttchat.client.transport.mqtt;

import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.UserService;

public final class MqttRequestsGateway extends BaseMqttGateway {
    
    private final UserService userService;
    
    public MqttRequestsGateway(
        MqttGateway mqtt,
        UserService userService
    ) {
        super(mqtt);
        this.userService = userService;
    }

    // assinar o próprio tópico de requests
    public void subscribeRequestsTopic() {
        String connectedUserId = userService.connectedUser().get().id();
        mqtt.subscribe(MqttTopic.CONTROL_USER.get(connectedUserId));
    }

    /** Mantém o tratamento provisório já existente para mensagens de controle. */
    public void handleIncomingMessage(String topic, String payload) {
        System.out.println("Mensagem de controle: " + payload);
    }

}
