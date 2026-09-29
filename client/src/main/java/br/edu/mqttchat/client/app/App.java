package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.service.GroupService;
import br.edu.mqttchat.client.service.RequestService;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.transport.MessageDispatcher;
import br.edu.mqttchat.client.transport.mqtt.MqttChatGateway;
import br.edu.mqttchat.client.transport.mqtt.MqttGateway;
import br.edu.mqttchat.client.transport.mqtt.MqttGroupsGateway;
import br.edu.mqttchat.client.transport.mqtt.MqttRequestsGateway;
import br.edu.mqttchat.client.transport.mqtt.MqttUsersGateway;

/** Ponto de composição da aplicação. */
public final class App {
    private final ChatService chatService;
    private final UserService userService;
    private final RequestService requestService;
    private final GroupService groupService;
    private final MessageDispatcher dispatcher;
    private final MqttGateway transport;
    private final MqttUsersGateway usersMqtt;
    private final MqttChatGateway chatMqtt;
    private final MqttGroupsGateway groupsMqtt;
    private final MqttRequestsGateway requestsMqtt;

    public App() {
        chatService = new ChatService();
        userService = new UserService();
        requestService = new RequestService(userService);
        groupService = new GroupService();

        dispatcher = new MessageDispatcher();
        transport = new MqttGateway(dispatcher);
        chatMqtt = new MqttChatGateway(transport, chatService);
        usersMqtt = new MqttUsersGateway(transport, userService);
        groupsMqtt = new MqttGroupsGateway(transport);
        requestsMqtt = new MqttRequestsGateway(transport, userService, requestService);
    }

    private void configureDispatcher() {
        dispatcher.register(MqttTopic.CONTROL_USERS.get(), usersMqtt::handleIncomingMessage);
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
        chatMqtt.subscribeForUser(user.id());
        usersMqtt.subscribeUserControll(user.id());
        usersMqtt.subscribeForListenAllKnownUsersPresence();
        usersMqtt.publishUserPresence(user.id(), true);
        requestsMqtt.subscribeRequestsTopic();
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
            if (usersMqtt != null) {
                usersMqtt.publishUserPresence(user.id(), false);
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
}
