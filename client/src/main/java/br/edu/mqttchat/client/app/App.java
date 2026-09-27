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
import br.edu.mqttchat.client.transport.mqtt.MqttRequestsGateway;
import br.edu.mqttchat.client.transport.mqtt.MqttUsersGateway;

/** Ponto de composição da aplicação. */
public final class App {
    private final ChatService chatService;
    private final UserService userService;
    private final RequestService requestsService;
    private final GroupService groupService;
    private final MessageDispatcher dispatcher;
    private final MqttGateway transport;
    private MqttUsersGateway usersMqtt;
    private MqttChatGateway chatMqtt;
    private MqttRequestsGateway requestsMqtt;

    public App() {
        chatService = new ChatService();
        userService = new UserService();
        requestsService = new RequestService(userService);
        groupService = new GroupService();

        dispatcher = new MessageDispatcher();
        transport = new MqttGateway(dispatcher);
    }

    private void configureDispatcher() {
        dispatcher.register(MqttTopic.CONTROL_USERS.get(), userService::handleIncomingMessage);
        
        dispatcher.register("chat/private/", chatService::handleIncomingMessage);
        dispatcher.register("chat/group/", (topic, payload) ->
            System.out.println("Mensagem de grupo: " + payload));
        dispatcher.register("control/user/", (topic, payload) ->
            System.out.println("Mensagem de controle: " + payload));
    }

    private void setupAndConfigMqtt() {
        UserModel user = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"));


        // Cria instâncias dos Gateways específicos de cada aplicação
        //  Colocadas aqui pela necessidade de userService.users() estar definida no momento da inicialização do gateway
        chatMqtt = new MqttChatGateway(transport);
        usersMqtt = new MqttUsersGateway(transport, userService.users());
        requestsMqtt = new MqttRequestsGateway(transport, userService);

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
        return requestsService;
    }

    public GroupService groupService() {
        return groupService;
    }
}
