package br.edu.mqttchat.client.app;

import org.eclipse.paho.mqttv5.common.MqttException;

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
    private final ChatService chatService;
    private final UserService userService;
    private final ContactService contactService;
    private final GroupService groupService;
    private final MessageDispatcher dispatcher;
    private final MqttClientWrapper mqtt;

    private final String USER_NAME = "client-eduardo";

    public App() {
        chatService = new ChatService();
        userService = new UserService();
        contactService = new ContactService();
        groupService = new GroupService();

        dispatcher = new MessageDispatcher();
        configureDispatcher();

        try {
            mqtt = new MqttClientWrapper(
                    "tcp://localhost:1883",
                    USER_NAME,
                    dispatcher::dispatch
            );
            mqtt.connect();

            // TODO ajustar para tópicos necessários
            mqtt.subscribe("#");
            mqtt.publish("chat/maria", "Olá!");

        } catch (MqttException exception) {
            throw new IllegalStateException(
                    "Não foi possível inicializar o cliente MQTT",
                    exception
            );
        }
    }

    private void configureDispatcher() {
        dispatcher.register("chat/private/", chatService::handleIncomingMessage);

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
        try {
            mqtt.disconnect();
        } catch (MqttException exception) {
            System.err.println("Erro ao encerrar o cliente MQTT: " + exception.getMessage());
        }
    }
}
