package br.edu.mqttchat.client.service;

import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.function.Consumer;
import java.util.function.Predicate;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.model.UserModel;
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
    private final ChatService chatService;
    private final GroupService groupService;
    private final MqttRequestPublisher requestPublisher;
    private final Consumer<String> conversationSubscriber;
    private final Predicate<String> isPrivateConversation;
    
    public RequestService(
        UserService userService,
        ChatService chatService,
        GroupService groupService,
        MqttRequestPublisher requestPublisher,
        Consumer<String> conversationSubscriber,
        Predicate<String> isPrivateConversation
    )  {
        this.userService = userService;
        this.chatService = chatService;
        this.groupService = groupService;
        this.requestPublisher = requestPublisher;
        this.conversationSubscriber = Objects.requireNonNull(
            conversationSubscriber, "conversationSubscriber não pode ser nulo"
        );
        this.isPrivateConversation = Objects.requireNonNull(
            isPrivateConversation, "filtro de conversas privadas não pode ser nulo"
        );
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
     * Verifica se o usuário conectado tem contato estabelecido com outro usuário com id dado
     * @param otherUserId Id do usuário que será comparado  
     */
    public Boolean hasEstablishedConversationWith(UUID otherUserId) {
        UUID connectedUserUuid = userService.connectedUser().orElseThrow().id();

        // O histórico atual identifica o contato pelo nome; conversas sem nome usam seu UUID.
        // A classificação é fornecida pelo transporte para não interpretar tópicos no serviço.
        boolean restoredConversation = userService.users().stream()
            .filter(user -> user.id().equals(otherUserId))
            .anyMatch(user -> chatService.conversations().stream()
                .filter(conversation -> isPrivateConversation.test(conversation.topic()))
                .anyMatch(conversation -> conversation.name().equals(user.name())
                    || conversation.name().equals(user.id().toString())));
        if (restoredConversation) {
            return true;
        }

        return Stream.concat(
            sentRequests.stream(), 
            receivedRequests.stream()
        )
        .filter(
            req -> 
                req instanceof ChatRequestModel && 
                req.status() == ERequestStatus.ACCEPTED
        )
        .map(req -> (ChatRequestModel) req)
        .anyMatch(req -> isSamePair(req, connectedUserUuid, otherUserId));

    }

    /**
     * Verifica se o usuário conectado tem solicitação pendente para se conectar com o usuário com id dado
     * @param otherUserId Id do usuário que será comparado  
     */
    public Boolean hasRequestSendedToChatWith(UUID otherUserId) {
        UUID connectedUserUuid = userService.connectedUser().orElseThrow().id();

        return sentRequests.stream()
        .filter(
            req -> 
                req instanceof ChatRequestModel && 
                req.status() == ERequestStatus.PENDING
        )
        .map(req -> (ChatRequestModel) req)
        .anyMatch(req -> isSamePair(req, connectedUserUuid, otherUserId));
    }

    private boolean isSamePair(
        ChatRequestModel request,
        UUID firstUserId,
        UUID secondUserId
    ) {
        return (request.fromUserId().equals(firstUserId)
                && request.toUserId().equals(secondUserId))
            || (request.fromUserId().equals(secondUserId)
                && request.toUserId().equals(firstUserId));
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

    public void handleGroupJoinAccept(
        UUID requestId,
        UUID groupId,
        String groupConversationTopic
    ) {
        updateSentGroupJoinRequest(
            requestId,
            groupId,
            ERequestStatus.ACCEPTED,
            groupConversationTopic
        );
    }

    public void handleGroupJoinReject(UUID requestId, UUID groupId) {
        updateSentGroupJoinRequest(requestId, groupId, ERequestStatus.REJECTED, null);
    }

    private void updateSentGroupJoinRequest(
        UUID requestId,
        UUID groupId,
        ERequestStatus status,
        String sessionTopic
    ) {
        Platform.runLater(() -> {
            for (int index = 0; index < sentRequests.size(); index++) {
                BaseRequestModel request = sentRequests.get(index);
                if (request instanceof GroupJoinRequestModel groupJoinRequest
                    && groupJoinRequest.id().equals(requestId)
                    && groupJoinRequest.groupId().equals(groupId)) {
                    sentRequests.set(index, new GroupJoinRequestModel(
                        groupJoinRequest.id(),
                        groupJoinRequest.fromUserId(),
                        groupJoinRequest.toUserId(),
                        groupJoinRequest.groupId(),
                        status,
                        sessionTopic
                    ));
                    return;
                }
            }
        });
    }


    // Requests relacionados a grupos -------------------------------------------------------------

    /**
     * Publica solicitação para entrada em um grupo
     * Válido apenas se o cliente conectado no momento não participa do grupo
     */
    public void sendGroupJoinRequest(GroupModel group) {
        UUID fromUserId = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"))
            .id();
        UUID requestId = requestPublisher.publishGroupJoinRequest(
            fromUserId,
            group.leader().id(),
            group.id()
        );
        GroupJoinRequestModel request = new GroupJoinRequestModel(
            requestId,
            fromUserId,
            group.leader().id(),
            group.id(),
            ERequestStatus.PENDING,
            null
        );
        Platform.runLater(() -> sentRequests.add(request));
    }

    /**
     * Aceita uma solicitação de entrada em um grupo
     * Usado para aceitar solicitações externas de usuários de entrar em um grupo gerenciado pelo
     * usuário conectado atualmente
     */
    public void sendGroupJoinAccept(GroupModel group, UUID requestId) {
        // TODO Implementar
        // Colocar estado da solicitação para aceita
        GroupJoinRequestModel groupJoinRequest = findPendingReceiveGroupJoinRequest(requestId);
        if (groupJoinRequest == null) {
            return;
        }
        if (!group.id().equals(groupJoinRequest.groupId())) {
            throw new IllegalArgumentException("Grupo da solicitação não corresponde ao grupo informado");
        }
        
        UUID connectedUserId = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"))
            .id();
        UserModel requestingUser = userService.users().stream()
            .filter(user -> user.id().equals(groupJoinRequest.fromUserId()))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Usuário solicitante não encontrado!"));
        String groupConversationTopic = requestPublisher.groupConversationTopic(group.conversationId());

        // Incluir usuário na lista de membros do grupo
        groupService.includeUserInGroup(requestingUser, group);
        // republicar tópico global de grupos
        // Publicar confirmação da solicitação
        requestPublisher.publishGroupJoinAccept(
            groupJoinRequest.id(),
            groupJoinRequest.fromUserId(),
            connectedUserId,
            group.id(),
            groupConversationTopic
        );
        receivedRequests.set(receivedRequests.indexOf(groupJoinRequest), new GroupJoinRequestModel(
            groupJoinRequest.id(),
            groupJoinRequest.fromUserId(),
            groupJoinRequest.toUserId(),
            groupJoinRequest.groupId(),
            ERequestStatus.ACCEPTED,
            groupConversationTopic
        ));
    }


    /**
     * Rejeita uma solicitação de entrada em um grupo
     * Usado para rejeitar solicitações externas de usuários de entrar em um grupo gerenciado pelo
     * usuário conectado atualmente
     */
    public void sendGroupJoinReject(UUID requestId) {
        GroupJoinRequestModel groupJoinRequest = findPendingReceiveGroupJoinRequest(requestId);
        if (groupJoinRequest == null) {
            return;
        }
        
        UUID connectedUserId = userService.connectedUser()
        .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"))
        .id();
        
        // UUID requestId,
        // UUID fromUserId,
        // UUID toUserId,
        // UUID groupId

        // Chamar publicação da rejeição
        requestPublisher.publishGroupJoinReject(
            requestId, 
            connectedUserId, 
            groupJoinRequest.fromUserId(), 
            groupJoinRequest.groupId()
        );        
        
        // Colocar estado da solicitação para rejeitado
        // receivedRequests.set(receivedRequests.indexOf(request), new ChatRequestModel(
        //     request.id(),
        //     request.fromUserId(),
        //     request.toUserId(),
        //     ERequestStatus.ACCEPTED,
        //     conversationTopic
        // ));

    //         UUID id,
    // UUID fromUserId,
    // UUID toUserId,
    // UUID groupId,
    // ERequestStatus status,
    // String sessionTopic

        Platform.runLater(() -> {
            receivedRequests.set(receivedRequests.indexOf(groupJoinRequest), new GroupJoinRequestModel(
                groupJoinRequest.id(), 
                groupJoinRequest.fromUserId(), 
                groupJoinRequest.toUserId(), 
                groupJoinRequest.groupId(), 
                ERequestStatus.REJECTED, 
                null
            ));
        });

    }


    // Requests relacionados a mensageria 1x1 -----------------------------------------------

    /**
     * Envia uma solicitação de início de conversa a uma pessoa existente no sistema
    */
    public void sendConversationRequest(UserModel sendRequestTo) {
        if (hasEstablishedConversationWith(sendRequestTo.id())) {
            return;
        }
        System.out.println("Enviando request para "+sendRequestTo.name());
        UUID fromUserId = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"))
            .id();
        UUID requestId = requestPublisher.publishConversationRequest(sendRequestTo.id(), fromUserId);
        ChatRequestModel request = new ChatRequestModel(
            requestId,
            fromUserId,
            sendRequestTo.id(),
            ERequestStatus.PENDING,
            null
        );
        Platform.runLater(() -> sentRequests.add(request));
    }
    /**
     * Aceita uma solicitação de inicio de conversa
    */
    public void sendConversationAccept(UUID requestId) {
        // TODO Chamar a partir do botão de aceitação presente nas solicitações
        // quando for uma solicitação de conversa

        // Criar tópico de conversa 

        // Chamar publicação da confirmação
        ChatRequestModel request = findPendingReceivedChatRequest(requestId);
        if (request == null) {
            return;
        }

        UUID connectedUserId = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"))
            .id();
        String conversationTopic = requestPublisher.createConversationTopic(
            request.fromUserId(), connectedUserId
        );
        conversationSubscriber.accept(conversationTopic);
        requestPublisher.publishConversationAccept(
            request.id(),
            connectedUserId,
            request.fromUserId(),
            conversationTopic
        );
        chatService.addConversation(conversationTopic, userName(request.fromUserId()));
        receivedRequests.set(receivedRequests.indexOf(request), new ChatRequestModel(
            request.id(),
            request.fromUserId(),
            request.toUserId(),
            ERequestStatus.ACCEPTED,
            conversationTopic
        ));
    }

    /**
     * Rejeita uma solicitação de início de conversationId
     * @param requestId 
    */
    public void sendConversationReject(UUID requestId) {
        // TODO Chamar a partir do botão de rejeição presente nas solicitações
        // quando for uma solicitação de conversa
        ChatRequestModel request = findPendingReceivedChatRequest(requestId);
        if (request == null) {
            return;
        }

        UUID connectedUserId = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"))
            .id();
        requestPublisher.publishConversationReject(
            request.id(),
            connectedUserId,
            request.fromUserId()
        );
        receivedRequests.set(receivedRequests.indexOf(request), new ChatRequestModel(
            request.id(),
            request.fromUserId(),
            request.toUserId(),
            ERequestStatus.REJECTED,
            null
        ));
    }

    /**
     * Encontra um request de conversa específico ainda em estado pendente
     * @param requestId Id do request a ser procurado
     * @return Model do request pendente
     */
    private ChatRequestModel findPendingReceivedChatRequest(UUID requestId) {
        for (BaseRequestModel request : receivedRequests) {
            if (request instanceof ChatRequestModel chat
                && chat.id().equals(requestId)
                && chat.status() == ERequestStatus.PENDING) {
                return chat;
            }
        }
        return null;
    }

    /**
     * Encontra um request de entrada em grupo específico ainda em estado pendente
     * @param requestId Id do request sendo procurado
     * @return {@link GroupJoinRequestModel} modelo associado ao request encontrado ou null
     */
    private GroupJoinRequestModel findPendingReceiveGroupJoinRequest(UUID requestId) {
        for (BaseRequestModel request : receivedRequests) {
            if (
                request instanceof GroupJoinRequestModel joinGroupReq && 
                joinGroupReq.id().equals(requestId) &&
                joinGroupReq.status() == ERequestStatus.PENDING
            ) return joinGroupReq;
        }
        return null;
    }


    /**
     * Ponto de entrada para receber uma solicitação de
     * conversa enviada por outra pessoa. 
     * @param requestId Id da requisição que foi aceita
     * @param fromUserId Id do usuário que enviou o convite
     */
    public void handleChatRequest(UUID requestId, UUID fromUserId) {
        // inclui na lista de requests recebidos
        
        // tenta encontrar um request da mesma pessoa que tenha o mesmo objetivo
        // e que ainda esteja pendente
        Platform.runLater(() -> {
            BaseRequestModel requestFound = receivedRequests.stream().filter(item -> {
                // Se não veio do mesmo usuário - passa reto
                if (!Objects.equals(item.fromUserId(), fromUserId)) {
                    return false;
                }   

                // se veio do mesmo usuário, confere tipo, e se é pendente ou aceita
                // pendente ou aceita - não tem necessidade de computar nova requisição
                if (item instanceof ChatRequestModel request) {
                    return Objects.equals(request.id(), requestId)
                        && (
                            request.status() == ERequestStatus.PENDING
                            || request.status() == ERequestStatus.ACCEPTED
                        );
                }
                return false;

            }).findFirst().orElse(null);


            if (requestFound != null) {
                System.out.println(String.format("[RequestService] Solicitação de conversa de usuário %s duplicada (já aceita ou pendente). Ignorando", requestId));
                return;
            }

            // public record ChatRequestModel(
            //     UUID id,
            //     UUID fromUserId,
            //     UUID toUserId,
            //     ERequestStatus status,
            //     String sessionTopic
            // ) 

            ChatRequestModel chatReqModel = new ChatRequestModel(
                requestId,
                fromUserId,
                userService.connectedUser().get().id(),
                ERequestStatus.PENDING,
                null
            );  

            receivedRequests.add(chatReqModel);
        });
    }

    /**
     * Ponto de entrada para receber uma confirmação relativa a uma solicitação de
     * conversa enviada a outra pessoa. 
     * @param requestId Id da requisição que foi aceita
     * @param conversationTopic Tópico criado pelo aceitante onde ocorrerá a conversa
     */
    public void handleChatRequestAccept(UUID requestId, String conversationTopic) {
        // Deve atualizar a lista de conversações para passar a conter esta conversa 
        //  Chama chatService para isso - ele incluirá a conversa na lista e criará o tópico de conversação 
        //  método de criação já retorna o tópico criado para a conversa
        // Deve atualizar a solicitação para o estado "aceito"
        Platform.runLater(() -> {
            for (int index = 0; index < sentRequests.size(); index++) {
                BaseRequestModel request = sentRequests.get(index);
                if (request instanceof ChatRequestModel chat && chat.id().equals(requestId)) {
                    sentRequests.set(index, new ChatRequestModel(
                        chat.id(),
                        chat.fromUserId(),
                        chat.toUserId(),
                        ERequestStatus.ACCEPTED,
                        conversationTopic
                    ));
                    chatService.addConversation(conversationTopic, userName(chat.toUserId()));
                    conversationSubscriber.accept(conversationTopic);
                    return;
                }
            }
        });
    }
    
    /**
     * Ponto de entrada para receber a rejeição de uma solicitação de conversa
     * 
     * @param requestId Id da requisição que foi rejeitada
     */
    public void handleChatRequestReject(UUID requestId) {
        // Deve atualizar a solicitação para o estado "rejeitado"
        Platform.runLater(() -> {
            for (int index = 0; index < sentRequests.size(); index++) {
                BaseRequestModel request = sentRequests.get(index);
                if (request instanceof ChatRequestModel chat && chat.id().equals(requestId)) {
                    sentRequests.set(index, new ChatRequestModel(
                        chat.id(),
                        chat.fromUserId(),
                        chat.toUserId(),
                        ERequestStatus.REJECTED,
                        chat.sessionTopic()
                    ));
                    return;
                }
            }
        });
    }

    // TODO Mandar método para userService
    private String userName(UUID userId) {
        return userService.connectedUser()
            .filter(user -> user.id().equals(userId))
            .map(UserModel::name)
            .orElseGet(() -> userService.users().stream()
                .filter(user -> user.id().equals(userId))
                .map(UserModel::name)
                .findFirst()
                .orElse("Usuário desconhecido"));
    }

    // private void sendGroupJoinReq

}
