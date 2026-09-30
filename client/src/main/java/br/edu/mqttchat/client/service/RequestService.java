package br.edu.mqttchat.client.service;

import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.model.request.BaseRequestModel;
import br.edu.mqttchat.client.model.request.ChatRequestModel;
import br.edu.mqttchat.client.model.request.ERequestStatus;
import br.edu.mqttchat.client.model.request.GroupJoinRequestModel;
import br.edu.mqttchat.client.transport.publishers.MqttRequestPublisher;
import javafx.application.Platform;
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
            // new ChatRequestModel(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), ERequestStatus.ACCEPTED, "topico/dd/d/d/d"),
            // new ChatRequestModel(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), ERequestStatus.PENDING, "topico/dd/d/d/d"),
            // new ChatRequestModel(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), ERequestStatus.REJECTED, "topico/dd/d/d/d"),
            // new GroupJoinRequestModel(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), ERequestStatus.PENDING, "topico/g/g/g/g/g/g")
        );

    private final ObservableList<BaseRequestModel> sentRequests = FXCollections.observableArrayList();
    private final ObservableList<BaseRequestModel> readOnlyReceivedRequests = FXCollections.unmodifiableObservableList(receivedRequests);
    private final ObservableList<BaseRequestModel> readOnlySentRequests = FXCollections.unmodifiableObservableList(sentRequests);

    private final UserService userService;
    private final MqttRequestPublisher requestPublisher;
    
    public RequestService(UserService userService, MqttRequestPublisher requestPublisher)  {
        this.userService = userService;
        this.requestPublisher = requestPublisher;
    }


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


    /**
     * Computa solicitação recebida de entrada em grupo.
     * 
     * Usada quando alguém direciona uma solicitação de entrada em grupo para o topico
     * de controle do usuário (para entrar em um grupo que está no controle dele)
     * 
     * @param requestId id único da requisição
     * @param requestFromUserId id do usuário solicitando a entrada
     * @param groupId id do grupo para o qual é direcionada a solicitação de entrada
     */
    public void handleJoinGroupRequest(
        UUID requestId,
        UUID requestFromUserId,
        UUID groupId
    ) {
        
        // request de entrada em grupo é o que inicia um registro na lista de solicitações
        // logo, não deve ter um registro existente do mesmo tipo 

        // verificar se: 
        // - Request não é repetido 
        //      (existe um request da mesma pessoa, 
        //      para o mesmo grupo e em estado PENDING ou ACCEPTED)

        // como a ObservableList está ligada diretamente a uma ListView (na screen)
        // a operação deve ocorrer dentro da JavaFX Application Thread

        Platform.runLater(() -> {
            System.out.println("Iniciando inclusão");
            
            BaseRequestModel requestFound = receivedRequests.stream().filter(item -> {
                if (!Objects.equals(item.fromUserId(), requestFromUserId)) {
                    return false;
                }

                // pattern matching com GroupJoinRequestModel 
                if (item instanceof GroupJoinRequestModel itemGroup) {
                    return Objects.equals(itemGroup.groupId(), groupId)
                        && (
                            itemGroup.status() == ERequestStatus.PENDING
                            || itemGroup.status() == ERequestStatus.ACCEPTED
                        );
                }
                
                return false;

            }).findFirst().orElse(null);
                
            if (requestFound != null) {
                System.out.println("RequestService: Solicitação encontrada para [id do usuário: "+requestFromUserId+", grupo: "+groupId+"]. Ignorando...");
                return;
            }
            System.out.println("Inclusão sucesso!");

            GroupJoinRequestModel newRequest =
                new GroupJoinRequestModel(
                    requestId, 
                    requestFromUserId,
                    userService.connectedUser().get().id(), 
                    groupId,
                    ERequestStatus.PENDING, null
                );
        
            receivedRequests.add(newRequest);

        });

    }


    /**
     * Publica solicitação para entrada em um grupo
     * Válido apenas se o cliente conectado no momento não participa do grupo
     */
    public void sendRequestGroupJoin(GroupModel group) {
        UUID fromUserId = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"))
            .id();
        requestPublisher.publishGroupJoinRequest(fromUserId, group.leader().id(), group.id());
    }

    /**
     * Aceita uma solicitação de entrada em um grupo
     * Usado para aceitar solicitações externas de usuários de entrar em um grupo gerenciado pelo
     * usuário conectado atualmente
     */
    public void sendGroupJoinAccept(GroupModel group) {
        // TODO Implementar
    }


    /**
     * Rejeita uma solicitação de entrada em um grupo
     * Usado para rejeitar solicitações externas de usuários de entrar em um grupo gerenciado pelo
     * usuário conectado atualmente
     */
    public void sendGroupJoinReject(GroupModel group) {
        // TODO Implementar
    }
}
