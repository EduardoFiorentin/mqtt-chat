package br.edu.mqttchat.client.transport;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.edu.mqttchat.client.protocol.models.PresenceNotificationPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;

import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.client.persist.MqttDefaultFilePersistence;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;

/** Acesso direto ao transporte MQTT da aplicação. */
public final class MqttGateway {
    private static final String BROKER_URI = "tcp://localhost:1883";
    private static final ObjectMapper JSON = new ObjectMapper();

    private final MessageDispatcher dispatcher;
    private final String brokerUri;
    private volatile MqttAsyncClient client;
    private final Set<String> subscriptions = ConcurrentHashMap.newKeySet();
    private final ScheduledExecutorService connectionWorker = Executors.newSingleThreadScheduledExecutor(
        Thread.ofPlatform().daemon().name("mqtt-connection").factory()
    );
    private volatile boolean stopping;
    private volatile boolean ready;
    private volatile boolean retryAllowed = true;
    private MqttConnectionOptions options;
    private UUID userId;
    private BiConsumer<Boolean, String> connectionListener = (connected, message) -> System.out.println(message);
    private Consumer<String> errorListener = System.err::println;

    public void setConnectionListener(BiConsumer<Boolean, String> listener) {
        connectionListener = Objects.requireNonNull(listener);
    }

    public void setErrorListener(Consumer<String> listener) {
        errorListener = Objects.requireNonNull(listener);
    }

    public void reportError(String message) {
        if (!stopping) errorListener.accept(message);
    }

    public void retryConnection() {
        retryAllowed = true;
    }

    public boolean isConnected() {
        return ready && client != null && client.isConnected() && !stopping;
    }

    public MqttGateway(MessageDispatcher dispatcher) {
        this(dispatcher, BROKER_URI);
    }

    public MqttGateway(MessageDispatcher dispatcher, String brokerUri) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher não pode ser nulo");
        this.brokerUri = Objects.requireNonNull(brokerUri, "brokerUri não pode ser nulo");
    }

    public void connect(UUID clientId, String username, String password) {
        if (client != null || stopping) return;
        userId = Objects.requireNonNull(clientId, "clientId não pode ser nulo");
        connectionListener.accept(false, "Conectando ao servidor de mensagens…");
        try {

            var persistence =
                new MqttDefaultFilePersistence("./mqtt-persistence");

            client = new MqttAsyncClient(
                brokerUri,
                Objects.requireNonNull(clientId, "clientId não pode ser nulo").toString(),
                persistence
            );
            client.setCallback(new MqttCallback() {
                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
                    try {
                        dispatcher.dispatch(topic, payload);
                    } catch (RuntimeException exception) {
                        reportError("Uma mensagem recebida não pôde ser processada. As demais mensagens continuarão sendo recebidas.");
                    }
                }

                @Override
                public void disconnected(MqttDisconnectResponse response) {
                    ready = false;
                    if (!stopping) {
                        retryAllowed = response.getReturnCode() != 142;
                        connectionListener.accept(false, retryAllowed
                            ? "Conexão perdida. Tentando reconectar automaticamente…"
                            : "Este usuário entrou em outra janela. Feche a outra sessão e clique em Tentar novamente.");
                    }
                }

                @Override
                public void mqttErrorOccurred(MqttException exception) {
                    reportError("Ocorreu uma falha na comunicação. Verifique o estado da conexão.");
                }

                @Override
                public void deliveryComplete(IMqttToken token) {
                }

                @Override
                public void connectComplete(boolean reconnect, String serverURI) {
                    // O callback não pode esperar pelo ACK: ele também processa os ACKs.
                    // A restauração das assinaturas e da presença ocorre no connectionWorker.
                }

                @Override
                public void authPacketArrived(int reasonCode, MqttProperties properties) {
                }
            });

            options = new MqttConnectionOptions();
            options.setUserName(username);
            options.setPassword(password.getBytes(StandardCharsets.UTF_8));
            // Uma única rotina trata tanto a primeira conexão quanto as reconexões.
            options.setAutomaticReconnect(false);
            options.setConnectionTimeout(5);
            options.setCleanStart(false);
            options.setSessionExpiryInterval(86400L);
            options.setKeepAliveInterval(30);
            options.setWill(MqttTopic.CONTROL_USERS.get(clientId), presenceMessage(clientId, false));
            connectionWorker.scheduleWithFixedDelay(this::ensureConnected, 0, 3, TimeUnit.SECONDS);
        } catch (MqttException exception) {
            String message = "Não foi possível preparar a conexão. Verifique se este usuário já está aberto em outra instância.";
            connectionListener.accept(false, message);
            throw new IllegalStateException(message, exception);
        }
    }

    private static MqttMessage presenceMessage(UUID userId, boolean online) {
        try {
            MqttMessage message = new MqttMessage(
                JSON.writeValueAsBytes(new PresenceNotificationPayload(userId, online))
            );
            message.setQos(1);
            message.setRetained(true);
            return message;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Não foi possível serializar a presença MQTT", exception);
        }
    }

    private void ensureConnected() {
        if (stopping || !retryAllowed || isConnected()) return;
        try {
            if (!client.isConnected()) {
                // O timeout de conexão encerra a tentativa antes da próxima execução.
                client.connect(options).waitForCompletion();
            }
            if (stopping) return;
            for (String topic : subscriptions) {
                if (stopping) return;
                await(client.subscribe(topic, 1), "receber mensagens");
            }
            await(client.publish(MqttTopic.CONTROL_USERS.get(userId), presenceMessage(userId, true)),
                "atualizar sua presença");
            if (!stopping && client.isConnected()) {
                ready = true;
                connectionListener.accept(true, "Conectado ao servidor de mensagens.");
            }
        } catch (MqttException | IllegalStateException exception) {
            ready = false;
            if (stopping) return;
            boolean refused = exception instanceof MqttException mqtt &&
                (mqtt.getReasonCode() == 134 || mqtt.getReasonCode() == 135);
            retryAllowed = !refused && !(exception instanceof IllegalStateException);
            connectionListener.accept(false, refused
                ? "Acesso recusado. Confira o usuário e a senha do broker e tente novamente."
                : !retryAllowed ? exception.getMessage()
                : "Servidor indisponível. Nova tentativa automática em 3 segundos…");
        }
    }

    public void subscribe(String topic) {
        subscriptions.add(Objects.requireNonNull(topic));
        if (client == null || !client.isConnected() || stopping) return;
        try {
            await(client.subscribe(topic, 1), "receber mensagens");
        } catch (MqttException exception) {
            throw communicationFailure("assinar a conversa", exception);
        }
    }

    public void publish(String topic, String payload) {
        publishMessage(topic, payload, 1, false);
    }

    public void publish(String topic, String payload, Integer QoS) {
        publishMessage(topic, payload, QoS, false);
    }

    public void publish(String topic, String payload, Boolean retained) {
        publishMessage(topic, payload, 1, retained);
    }

    private void publishMessage(String topic, String payload, int qos, boolean retained) {
        requireClient();
        try {
            MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            message.setQos(qos);
            message.setRetained(retained);
            await(client.publish(topic, message), "enviar esta mensagem");
        } catch (MqttException exception) {
            throw communicationFailure("confirmar o envio", exception);
        }
    }

    private static void await(IMqttToken token, String action) throws MqttException {
        token.waitForCompletion(5000);
        int[] reasons = token.getReasonCodes();
        if (reasons != null) {
            for (int reason : reasons) {
                if (reason >= 128) {
                    throw new IllegalStateException("O servidor recusou a operação. Verifique as permissões da sua conta para " + action + ".");
                }
            }
        }
    }

    private static IllegalStateException communicationFailure(String action, MqttException cause) {
        return new IllegalStateException("Não foi possível " + action
            + ". Verifique a conexão. Se o envio já começou, ele ainda pode ser entregue após a reconexão.", cause);
    }

    public void disconnect() {
        stopping = true;
        ready = false;
        connectionWorker.shutdown();
        if (client == null) return;
        try {
            // Aguarda uma tentativa em curso antes de liberar os recursos do Paho.
            connectionWorker.awaitTermination(7, TimeUnit.SECONDS);
            if (client.isConnected()) client.disconnect(1000).waitForCompletion(2000);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (MqttException exception) {
            System.err.println("A conexão já estava indisponível durante o encerramento.");
        } finally {
            try {
                client.disconnectForcibly(0, 1000, false);
                client.close();
            } catch (MqttException exception) {
                System.err.println("Não foi possível liberar todos os recursos da conexão.");
            }
            connectionWorker.shutdownNow();
        }
    }

    private void requireClient() {
        if (!isConnected()) {
            throw new IllegalStateException("Você está sem conexão. Aguarde a reconexão antes de tentar novamente.");
        }
    }
}
