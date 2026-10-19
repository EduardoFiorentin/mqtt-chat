package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.service.GroupService;
import br.edu.mqttchat.client.service.RequestService;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.transport.MessageDispatcher;
import br.edu.mqttchat.client.transport.MqttGateway;
import br.edu.mqttchat.client.transport.gateways.MqttChatGateway;
import br.edu.mqttchat.client.transport.gateways.MqttGroupsGateway;
import br.edu.mqttchat.client.transport.gateways.MqttRequestsGateway;
import br.edu.mqttchat.client.transport.gateways.MqttUsersGateway;
import br.edu.mqttchat.client.transport.publishers.MqttGroupsPublisher;
import br.edu.mqttchat.client.transport.publishers.MqttChatPublisher;
import br.edu.mqttchat.client.transport.publishers.MqttRequestPublisher;
import br.edu.mqttchat.client.transport.publishers.MqttUsersPublisher;

/** Ponto de composição da aplicação. */
public final class App {
    private final ChatService chatService;
    private final UserService userService;
    private final RequestService requestService;
    private final GroupService groupService;
    
    private final MqttRequestPublisher requestPublisher;
    private final MqttUsersPublisher usersPublisher;
    private final MqttChatPublisher chatPublisher;

    private final MessageDispatcher dispatcher;
    
    private final MqttGateway transport;
    private final MqttUsersGateway usersMqtt;
    private final MqttChatGateway chatMqtt;
    private final MqttGroupsGateway groupsMqtt;
    private final MqttRequestsGateway requestsMqtt;
    private final MqttGroupsPublisher groupsPublisher;

    public App() {
        dispatcher = new MessageDispatcher();
        transport = new MqttGateway(dispatcher);
        
        requestPublisher = new MqttRequestPublisher(transport);
        chatPublisher = new MqttChatPublisher(transport);
        groupsPublisher = new MqttGroupsPublisher(transport);
        usersPublisher = new MqttUsersPublisher(transport);

        userService = new UserService();
        chatService = new ChatService((conversationTopic, text, timestamp) -> chatPublisher.sendMessage(
            conversationTopic,
            userService.connectedUser()
                .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"))
                .id(),
            text,
            timestamp
        ));
        groupService = new GroupService(userService, groupsPublisher);
        chatMqtt = new MqttChatGateway(transport, chatService);
        requestService = new RequestService(
            userService,
            chatService,
            groupService,
            requestPublisher,
            chatMqtt::subscribeForConversation
        );
        usersMqtt = new MqttUsersGateway(transport, userService);
        groupsMqtt = new MqttGroupsGateway(transport, groupService);
        requestsMqtt = new MqttRequestsGateway(transport, userService, requestService);
        
    }

    private void configureDispatcher() {
        dispatcher.register(MqttTopic.CONTROL_USERS.get(), usersMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CONTROL_GROUPS.get(), groupsMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CHAT_PERSONAL.get(), chatMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CHAT_GROUP.get(), groupsMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CONTROL_USER.get(), requestsMqtt::handleIncomingMessage);
    }

    private void setupAndConfigMqtt() {
        UserModel user = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"));

        // abre conexão com broker 
        transport.connect(user.id());

        // Inscrições em tópicos de controle/acompanhamento/comunicação
        usersMqtt.subscribeUserControll(user.id());
        usersMqtt.subscribeForListenAllKnownUsersPresence();
        usersPublisher.publishUserPresence(user.id(), true);
        requestsMqtt.subscribeRequestsTopic();
        groupsMqtt.subscribeGroupsControllTopic();
    }

    public void runAfterUserLogin() {
        userService.loadUsers();
        configureDispatcher();
        setupAndConfigMqtt();
    }

    public void runBeforeUserLogin() {
        userService.loadUsers();
    }

    public void stop() {
        userService.connectedUser().ifPresent(user -> {
            if (usersPublisher != null) {
                usersPublisher.publishUserPresence(user.id(), false);
            }
        });
        transport.disconnect();
    }

    public ChatService chatService() {
        return chatService;
    }

    public UserService userService() {
        return userService;
    }

    public RequestService requestsService() {
        return requestService;
    }

    public GroupService groupService() {
        return groupService;
    }

    // public void requestGroupJoin(GroupModel group) {
    //     requestsMqtt.requestGroupJoin(group);
    // }
}
