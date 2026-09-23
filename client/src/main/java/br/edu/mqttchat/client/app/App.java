package br.edu.mqttchat.client.app;

import java.util.Optional;

import org.eclipse.paho.mqttv5.common.MqttException;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.service.ContactService;
import br.edu.mqttchat.client.service.GroupService;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.transport.MessageDispatcher;
import br.edu.mqttchat.client.transport.mqtt.MqttClientWrapper;

/**
 * Ponto de composição da aplicação.
 *
 * Centraliza a criação dos serviços, do dispatcher e da infraestrutura MQTT.
 * A classe JavaFX fica responsável apenas pelo ciclo de vida da janela.
 */
public final class App {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ChatService chatService;
    private final UserService userService;
    private final ContactService contactService;
    private final GroupService groupService;
    private final MessageDispatcher dispatcher;
    private  MqttClientWrapper mqtt;

    // private final String USER_NAME = "client-eduardo";

    public App() {
        chatService = new ChatService();
        userService = new UserService();
        contactService = new ContactService();
        groupService = new GroupService();
        
        // carregamento inicial dos usuários
        // será chamado novamente para filtrar os usuários que 
        // aparecem em tela no chat
        userService.loadUsers();

        dispatcher = new MessageDispatcher();
        configureDispatcher();
    }

    private void configureDispatcher() {
        dispatcher.register("chat/private/", chatService::handleIncomingMessage);
        dispatcher.register("teste/online", userService::handleIncomingMessage);

        dispatcher.register(
            "chat/group/",
            (topic, payload) -> System.out.println(
                "Mensagem de grupo: " + payload
            )
        );

        dispatcher.register(
            "control/user/",
            (topic, payload) -> System.out.println(
                "Mensagem de controle: " + payload
            )
        );
    }

    public void connectMqtt() {
        configureAndSetupMqtt();
    }

    private void configureAndSetupMqtt() {

        Optional<UserModel> userConnected = userService.connectedUser();

        if (userConnected.isEmpty())
            throw new IllegalStateException("Usuário conectado não encontrado!");

        UserModel user = userConnected.get();

        try {
            mqtt = new MqttClientWrapper(
                "tcp://localhost:1883",
                user.id(),
                dispatcher::dispatch
            );
            mqtt.connect();

            mqtt.subscribe("chat/private/#");
            mqtt.subscribe("chat/group/#");
            mqtt.subscribe("control/user/" + user.id());

            // mqtt.subscribe("teste/online");

            // // A - 123
            // // B - 321

            // try {
            //     PresenceMessage pm = new PresenceMessage("321", true);
            //     mqtt.publish("teste/online", objectMapper.writeValueAsString(pm));
            // } 
            // catch (Exception e) {}


        } catch (MqttException exception) {
            throw new IllegalStateException(
                "Não foi possível inicializar o cliente MQTT",
                exception
            );
        }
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

    public void stop() {
        if (mqtt == null) {
            return;
        }

        try {
            mqtt.disconnect();
        } catch (MqttException exception) {
            System.err.println("Erro ao encerrar o cliente MQTT: " + exception.getMessage());
        }
    }
}
