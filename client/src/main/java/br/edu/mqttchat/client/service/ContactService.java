package br.edu.mqttchat.client.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mantém as solicitações de contato do cliente.
 *
 * @since 0.1.0
 */
public final class ContactService {
    private final List<String> receivedRequests = new ArrayList<>();
    private final List<String> sentRequests = new ArrayList<>();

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
