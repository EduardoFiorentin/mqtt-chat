package br.edu.mqttchat.client.app;

import java.nio.file.Path;
import java.util.function.Consumer;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.persistence.FileConversationStore;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.service.ConnectionService;
import br.edu.mqttchat.client.service.GroupService;
import br.edu.mqttchat.client.service.PersistenceService;
import br.edu.mqttchat.client.service.RequestService;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.transport.MessageDispatcher;
import br.edu.mqttchat.client.transport.MqttGateway;
import br.edu.mqttchat.client.transport.gateways.MqttChatGateway;
import br.edu.mqttchat.client.transport.gateways.MqttGroupsGateway;
import br.edu.mqttchat.client.transport.gateways.MqttRequestsGateway;
import br.edu.mqttchat.client.transport.gateways.MqttUsersGateway;
import br.edu.mqttchat.client.transport.publishers.MqttChatPublisher;
import br.edu.mqttchat.client.transport.publishers.MqttGroupsPublisher;
import br.edu.mqttchat.client.transport.publishers.MqttRequestPublisher;
import br.edu.mqttchat.client.transport.publishers.MqttUsersPublisher;

/** Ponto de composição da aplicação. */
public final class App {
    private final ConnectionService connectionService = new ConnectionService();
    private final ChatService chatService;
    private final UserService userService;
    private final RequestService requestService;
    private final GroupService groupService;
    private final PersistenceService persistenceService;
    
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
        transport.setConnectionListener(connectionService::update);
        
        requestPublisher = new MqttRequestPublisher(transport);
        chatPublisher = new MqttChatPublisher(transport);
        groupsPublisher = new MqttGroupsPublisher(transport);
        usersPublisher = new MqttUsersPublisher(transport);

        userService = new UserService();
        chatService = new ChatService(chatPublisher::sendMessage);
        chatMqtt = new MqttChatGateway(transport, chatService);
        persistenceService = new PersistenceService(
            chatService,
            new FileConversationStore(Path.of(System.getProperty("user.home"), ".mqtt-chat")),
            chatMqtt::isPrivateConversation
        );
        groupService = new GroupService(userService, groupsPublisher, group -> {
            chatMqtt.setupGroupConversation(group);
            persistenceService.restoreHistory(chatMqtt.groupConversationTopic(group.conversationId()));
        });
        requestService = new RequestService(
            userService,
            chatService,
            groupService,
            requestPublisher,
            chatMqtt::subscribeForConversation,
            chatMqtt::isPrivateConversation
        );
        usersMqtt = new MqttUsersGateway(transport, userService);
        groupsMqtt = new MqttGroupsGateway(transport, groupService);
        requestsMqtt = new MqttRequestsGateway(transport, userService, requestService);
        
    }

    private void configureDispatcher() {
        dispatcher.register(MqttTopic.CONTROL_USERS.get(), usersMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CONTROL_GROUPS.get(), groupsMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CHAT_PERSONAL.get(), chatMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CHAT_GROUP.get(), chatMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CONTROL_USER.get(), requestsMqtt::handleIncomingMessage);
    }

    private void setupAndConfigMqtt() {
        UserModel user = userService.connectedUser()
            .orElseThrow(() -> new IllegalStateException("Usuário conectado não encontrado!"));

        chatPublisher.configureUser(user.id());
        chatMqtt.subscribeRestoredConversations();

        // Inscrições em tópicos de controle/acompanhamento/comunicação
        usersMqtt.subscribeUserControll(user.id());
        usersMqtt.subscribeForListenAllKnownUsersPresence();
        requestsMqtt.subscribeRequestsTopic();
        groupsMqtt.subscribeGroupsControllTopic();
        // abre conexão com broker
        transport.connect(user.id(), user.name(), user.name());
    }

    public void runAfterUserLogin() {
        // executado novamente para declarar quais usuários aparecem como
        // possíveis contatos
        userService.loadUsers();
        
        // chamar restore antes de conectar aos tópicos, obrigatoriamente
        // Faz com que as atualizações de estado ocorram a partir da última snapshot
        // conhecida do sistema
        persistenceService.restore(userService.connectedUser().orElseThrow().id()); 
        
        // configura o direcionador de publicações para os services relacionados
        // separação por prefixos de tópicos 
        configureDispatcher();
        
        // abertura de conexão e inscrições
        setupAndConfigMqtt();
    }

    public void runBeforeUserLogin() {
        // executado antes para carregar os usuários disponíveis
        // neste ponto, ainda não é definido qual usuário está conectado
        userService.loadUsers();
    }

    public void stop() {
        try {
            userService.connectedUser().ifPresent(user -> {
                if (usersPublisher != null && transport.isConnected()) {
                    usersPublisher.publishUserPresence(user.id(), false);
                }
            });
        } finally {
            try {
                transport.disconnect();
            } finally {
                persistenceService.close();
            }
        }
    }

    public ChatService chatService() {
        return chatService;
    }

    public ConnectionService connectionService() {
        return connectionService;
    }

    public void retryConnection() {
        transport.retryConnection();
    }

    public void setErrorListener(Consumer<String> listener) {
        transport.setErrorListener(listener);
        persistenceService.setErrorListener(listener);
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
