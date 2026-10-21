package br.edu.mqttchat.client.protocol.topics;

import java.util.Objects;
import java.util.UUID;

public enum MqttTopic {

    // Onde é publicada a presença dos usuários
    CONTROL_USERS("/control/users/%s"),
    
    // onde são publicadas alterações em grupos
    CONTROL_GROUPS("/control/groups"),

    // Onde são publicadas mensagens específicas de aviso/solicitação para cada usuário
    CONTROL_USER("/control/%s"),

    // tópicos de conversa 
    CHAT_PERSONAL("/chat/personal/%s"),
    CHAT_GROUP("/chat/group/%s");

    private static final String PREFIX = "mqttchat/v1";

    private final String path;

    MqttTopic(String path) {
        this.path = path;
    }

    public String get() {
        return (PREFIX + path).replace("/%s", "");
    }

    public String get(UUID value) {
        return PREFIX + path.formatted(
            Objects.requireNonNull(value, "value não pode ser nulo")
        );
    }

    /**
     * Cria um tópico de sessão pessoal com um identificador único.
     *
     * @param firstUserId primeiro participante da sessão
     * @param secondUserId segundo participante da sessão
     * @return tópico MQTT único da conversa
     */
    public String getConversation(UUID firstUserId, UUID secondUserId) {
        Objects.requireNonNull(firstUserId, "firstUserId não pode ser nulo");
        Objects.requireNonNull(secondUserId, "secondUserId não pode ser nulo");
        return PREFIX + path.formatted(UUID.randomUUID());
    }
}
