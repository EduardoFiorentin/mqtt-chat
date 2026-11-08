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

        // listner responsável por receber e exibir em tela 
        // os estados de conexão e mensagens correspondentes
        transport.setConnectionListener(connectionService::update);
        
        // publishers - contém regras de publicação
        requestPublisher = new MqttRequestPublisher(transport);
        chatPublisher = new MqttChatPublisher(transport);
        groupsPublisher = new MqttGroupsPublisher(transport);
        usersPublisher = new MqttUsersPublisher(transport);

        // regras de negócio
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

        // regras de recepção de mensagens 
        // lidam com protocolo e payload
        usersMqtt = new MqttUsersGateway(transport, userService);
        groupsMqtt = new MqttGroupsGateway(transport, groupService);
        requestsMqtt = new MqttRequestsGateway(transport, userService, requestService);
        
    }

    /**
     * Configura os pontos de recebimento de cada tipo de mensagem 
     * 
     * Trata de acordo com um prefixo do tópico onde ocorreu a publicação
     */
    private void configureDispatcher() {
        dispatcher.register(MqttTopic.CONTROL_USERS.get(), usersMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CONTROL_GROUPS.get(), groupsMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CHAT_PERSONAL.get(), chatMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CHAT_GROUP.get(), chatMqtt::handleIncomingMessage);
        dispatcher.register(MqttTopic.CONTROL_USER.get(), requestsMqtt::handleIncomingMessage);
    }

    /**
     * Configuração inicial de acesso a broker
     */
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
        // atualmente, usuários do broker tem user e senha iguais ao nome 
        // do cliente na aplicação
        transport.connect(user.id(), user.name(), user.name());
    }


    /**
     * Rotina que executa antes depois de ter havido
     * a escolha do usuário a se conectar na tela inicial
     */
    public void runAfterUserLogin() {

        // É necessário saber qual o usuário que vai se conectar para algumas
        // fnalidades, como restauração de conteúdo e login no broker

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

    /**
     * Rotina de coisas a executar antes de haver a escolha do usuário
     * 
     * Preparações gerais para escolha do usuário
     */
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
        } 
        finally {
            try {
                transport.disconnect();
            } 
            finally {
                persistenceService.close();
            }
        }
    }

    /**
     * Recebe o listner padrão de notificação de erros da aplicação vindo 
     * do ponto de montagem da interface e distribui para os demais serviços
     */
    public void setErrorListener(Consumer<String> listener) {
        // padronização para apresentação de erros na interface 
        transport.setErrorListener(listener);
        persistenceService.setErrorListener(listener);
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
