package br.edu.mqttchat.client.protocol.topics;

public enum MqttTopic {

    CONTROL_USERS("/control/users"),
    CONTROL_GROUPS("/control/groups"),
    CONTROL_USER("/control/%s"),

    CHAT_PERSONAL("/chat/personal/%s"),
    CHAT_GROUP("/chat/group/%s");

    private static final String PREFIX = "mqttchat/v1";

    private final String path;

    MqttTopic(String path) {
        this.path = path;
    }

    public String get() {
        return PREFIX + path;
    }

    public String get(String value) {
        return PREFIX + path.formatted(value);
    }
}