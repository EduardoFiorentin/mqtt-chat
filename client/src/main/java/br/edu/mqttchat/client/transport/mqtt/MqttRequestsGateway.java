package br.edu.mqttchat.client.transport.mqtt;

import br.edu.mqttchat.client.protocol.models.requests.EControlMessageType;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.RequestService;
import br.edu.mqttchat.client.service.UserService;

public final class MqttRequestsGateway extends BaseMqttGateway {
    
    private final UserService userService;
    private final RequestService requestService;
    
    public MqttRequestsGateway(
        MqttGateway mqtt,
        UserService userService,
        RequestService requestService
    ) {
        super(mqtt);
        this.userService = userService;
        this.requestService = requestService;
    }

    // assinar o próprio tópico de requests
    public void subscribeRequestsTopic() {
        String connectedUserId = userService.connectedUser().get().id();
        mqtt.subscribe(MqttTopic.CONTROL_USER.get(connectedUserId));
    }

    private record ControlMessageHeader(String type) {}

    public void handleIncomingMessage(String topic, String payload) {
        ControlMessageHeader header = deserialize(payload, ControlMessageHeader.class);

        switch (EControlMessageType.fromLabel(header.type())) {
            case CHAT_REQUEST -> {}
            case CHAT_ACCEPT -> {}
            case CHAT_REJECT -> {}
            case GROUP_JOIN_REQUEST -> {}
            case GROUP_JOIN_ACCEPT -> {}
            case GROUP_JOIN_REJECT -> {}
        }
    }

}
