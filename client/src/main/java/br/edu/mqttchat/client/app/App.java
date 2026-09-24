package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.service.ContactService;
import br.edu.mqttchat.client.service.GroupService;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.transport.MessageDispatcher;
import br.edu.mqttchat.client.transport.mqtt.MqttGateway;
import br.edu.mqttchat.client.transport.mqtt.MqttGatewayImpl;

/** Ponto de composição da aplicação. */
public final class App {
    private final ChatService chatService;
    private final UserService userService;
    private final ContactService contactService;
    private final GroupService groupService;
    private final MessageDispatcher dispatcher;
    private final MqttGateway mqtt;

    public App() {
        chatService = new ChatService();
        userService = new UserService();
        contactService = new ContactService();
        groupService = new GroupService();

        dispatcher = new MessageDispatcher();
        configureDispatcher();
        mqtt = new MqttGatewayImpl(dispatcher);
    }

    private void configureDispatcher() {
        dispatcher.register("chat/private/", chatService::handleIncomingMessage);
        dispatcher.register("teste/online", userService::handleIncomingMessage);
        dispatcher.register("chat/group/", (topic, payload) ->
            System.out.println("Mensagem de grupo: " + payload));
        dispatcher.register("control/user/", (topic, payload) ->
            System.out.println("Mensagem de controle: " + payload));
    }

    private void setupMqtt() {
        UserModel user = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"));

        // mqtt.connect(user.id());
        // mqtt.subscribe("chat/private/#");
        // mqtt.subscribe("chat/group/#");
        // mqtt.subscribe("control/user/" + user.id());
    }

    private void subscribeBaseMqttTopics() {
        mqtt.subscribe(MqttTopic.CONTROL_USERS.get());
    }

    public void runAfterUserLogin() {
        userService.loadUsers();
        setupMqtt();
        subscribeBaseMqttTopics();
    }

    public void runBeforeUserLogin() {
        userService.loadUsers();
    }

    public void stop() {
        mqtt.disconnect();
    }

    public ChatService chatService() {
        return chatService;
    }

    public UserService userService() {
        return userService;
    }

    public ContactService contactService() {
        return contactService;
    }

    public GroupService groupService() {
        return groupService;
    }
}
