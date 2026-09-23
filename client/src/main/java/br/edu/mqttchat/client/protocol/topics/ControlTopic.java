package br.edu.mqttchat.client.protocol.topics;

public enum ControlTopic {

    USERS("/users"),
    GROUPS("/groups");

    private final String suffix;

    ControlTopic(String suffix) {
        this.suffix = suffix;
    }

    public String getTopic() {
        return MqttTopicPrefix.CONTROL.getPrefix() + suffix;
    }
}