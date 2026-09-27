package br.edu.mqttchat.client.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import br.edu.mqttchat.client.protocol.topics.MqttTopic;

/**
 * Mantém as solicitações de contato do cliente.
 *
 * @since 0.1.0
 */
public final class RequestService {
    private final List<String> receivedRequests = new ArrayList<>();
    private final List<String> sentRequests = new ArrayList<>();
    private final UserService userService;

    public RequestService(UserService userService) {
        this.userService = userService;
    }

    public void handleIncomingMessage(String topic, String payload) {
        System.out.println("RequestService recebeu: " + payload);

        if (topic.equals(MqttTopic.CONTROL_USER.get(userService.connectedUser().get().id()))) {
            
        }
    }


    /**
     * Retorna as solicitações de contato recebidas.
     *
     * @return visão não modificável das solicitações recebidas
     */
    public List<String> receivedRequests() {
        return Collections.unmodifiableList(receivedRequests);
    }

    /**
     * Retorna as solicitações de contato enviadas.
     *
     * @return visão não modificável das solicitações enviadas
     */
    public List<String> sentRequests() {
        return Collections.unmodifiableList(sentRequests);
    }
}
