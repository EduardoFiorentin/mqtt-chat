package br.edu.mqttchat.client.service;

import java.util.UUID;

import br.edu.mqttchat.client.model.request.BaseRequestModel;
import br.edu.mqttchat.client.model.request.ChatRequestModel;
import br.edu.mqttchat.client.model.request.ERequestStatus;
import br.edu.mqttchat.client.model.request.GroupJoinRequestModel;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * Mantém as solicitações de contato do cliente.
 *
 * @since 0.1.0
 */
public final class RequestService {
    private final ObservableList<BaseRequestModel> receivedRequests =
        FXCollections.observableArrayList(
            new ChatRequestModel(UUID.randomUUID(), "Eduardo", "Alice", ERequestStatus.ACCEPTED, "topico/dd/d/d/d"),
            new ChatRequestModel(UUID.randomUUID(), "Eduardo2", "Alice2", ERequestStatus.PENDING, "topico/dd/d/d/d"),
            new ChatRequestModel(UUID.randomUUID(), "Eduardo3", "Alice3", ERequestStatus.REJECTED, "topico/dd/d/d/d"),
            new GroupJoinRequestModel(UUID.randomUUID(), "edu", "ali", "nome grupo", ERequestStatus.PENDING, "topico/g/g/g/g/g/g")
        );

    private final ObservableList<BaseRequestModel> sentRequests =
        FXCollections.observableArrayList();

    private final ObservableList<BaseRequestModel> readOnlyReceivedRequests =
        FXCollections.unmodifiableObservableList(receivedRequests);

    private final ObservableList<BaseRequestModel> readOnlySentRequests =
        FXCollections.unmodifiableObservableList(sentRequests);

    /**
     * Retorna as solicitações de contato recebidas.
     *
     * @return visão não modificável das solicitações recebidas
     */
    public ObservableList<BaseRequestModel> receivedRequests() {
        return readOnlyReceivedRequests;
    }

    /**
     * Retorna as solicitações de contato enviadas.
     *
     * @return visão não modificável das solicitações enviadas
     */
    public ObservableList<BaseRequestModel> sentRequests() {
        return readOnlySentRequests;
    }

    public void computeJoinGroupRequest(UUID requestId, String requestFrom, String groupName) {
        
        // verificar se: 
        // - Grupo existe é o usuário atual é adm
        
        System.out.println("RequestId: "+requestId);


    }
}
