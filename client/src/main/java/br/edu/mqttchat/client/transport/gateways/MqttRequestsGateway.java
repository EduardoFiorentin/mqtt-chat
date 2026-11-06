package br.edu.mqttchat.client.transport.gateways;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;

import br.edu.mqttchat.client.protocol.models.requests.ChatAcceptPayload;
import br.edu.mqttchat.client.protocol.models.requests.ChatRejectPayload;
import br.edu.mqttchat.client.protocol.models.requests.ChatRequestPayload;
import br.edu.mqttchat.client.protocol.models.requests.EControlMessageType;
import br.edu.mqttchat.client.protocol.models.requests.GroupAcceptData;
import br.edu.mqttchat.client.protocol.models.requests.GroupJoinAcceptPayload;
import br.edu.mqttchat.client.protocol.models.requests.GroupJoinRejectPayload;
import br.edu.mqttchat.client.protocol.models.requests.GroupJoinRequestPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.RequestService;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.transport.BaseMqttTransport;
import br.edu.mqttchat.client.transport.MqttGateway;

public final class MqttRequestsGateway extends BaseMqttTransport {
    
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
        UUID connectedUserId = userService.connectedUser().get().id();
        mqtt.subscribe(MqttTopic.CONTROL_USER.get(connectedUserId));
    }


    // Tratamento de mensagens 
    // -------------------------------------------------------------------------------

    public void handleIncomingMessage(String topic, String payload) {
        try {
            System.out.println("Entrou!");
            // ControlMessageHeader header = deserialize(payload, ControlMessageHeader.class);
            JsonNode json = readTree(payload);
            String typeValue = json.get("type").asText();
            EControlMessageType requestType = EControlMessageType.fromLabel(typeValue);
            System.out.println(requestType.toString());
            
            switch (requestType) {
                case CHAT_REQUEST -> {
                    System.out.println("Request CHAT_REQUEST recebido - ainda não tratado");
                    ChatRequestPayload req_payload = deserialize(payload, ChatRequestPayload.class);
                    handleChatRequest(req_payload);
                }
                case CHAT_ACCEPT -> {
                    ChatAcceptPayload req_payload = deserialize(payload, ChatAcceptPayload.class);
                    handleChatRequestAccept(req_payload);
                    System.out.println("Request CHAT_ACCEPT recebido - ainda não tratado");
                }
                case CHAT_REJECT -> {                    
                    System.out.println("Request CHAT_REJECT recebido - ainda não tratado");
                    ChatRejectPayload req_payload = deserialize(payload, ChatRejectPayload.class);
                    handleChatRequestReject(req_payload);
                }
                case GROUP_JOIN_REQUEST -> {
                    System.out.println("Request GROUP_JOIN_REQUEST recebido");
                    GroupJoinRequestPayload payload_desc = deserialize(payload, GroupJoinRequestPayload.class);
                    handleGroupJoinRequestMessage(payload_desc);
                }
                case GROUP_JOIN_ACCEPT -> {
                    System.out.println("Request GROUP_JOIN_ACCEPT recebido");
                    GroupJoinAcceptPayload payload_accept = deserialize(payload, GroupJoinAcceptPayload.class);
                    handleGroupJoinAcceptMessage(payload_accept);
                }
                case GROUP_JOIN_REJECT -> {
                    GroupJoinRejectPayload payload_reject = deserialize(payload, GroupJoinRejectPayload.class);
                    handleGroupJoinRejectMessage(payload_reject);
                }
                default -> {
                    System.out.println(
                        "MqttRequestGateway - Solicitação não reconhecida. type: " 
                        + requestType.toString()
                    );
                }
            }
        } catch (Exception e) {
            mqtt.reportError("Uma solicitação recebida não pôde ser processada. Verifique se os clientes usam a mesma versão.");
        }
    }

    private void handleGroupJoinRequestMessage(GroupJoinRequestPayload payload) {
        UUID fromUserId = payload.from();
        requestService.handleJoinGroupRequest(
            payload.requestId(),
            fromUserId,
            payload.data().groupId()
        );
    }

    private void handleGroupJoinAcceptMessage(GroupJoinAcceptPayload payload) {
        requestService.handleGroupJoinAccept(
            payload.requestId(),
            payload.data().groupId(),
            payload.data().sessionTopic()
        );
    }

    private void handleGroupJoinRejectMessage(GroupJoinRejectPayload payload) {
        requestService.handleGroupJoinReject(payload.requestId(), payload.data().groupId());
    }

    private void handleChatRequest(ChatRequestPayload payload) {
        requestService.handleChatRequest(
            payload.requestId(),
            payload.from()
        );
    }

    private void handleChatRequestAccept(ChatAcceptPayload payload) {
        requestService.handleChatRequestAccept(
            payload.requestId(), 
            payload.data().sessionTopic()
        );
    }

    private void handleChatRequestReject(ChatRejectPayload payload) {
        requestService.handleChatRequestReject(
            payload.requestId() 
        );
    }

}
