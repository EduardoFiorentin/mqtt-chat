package br.edu.mqttchat.client.protocol.topics;

public enum MqttTopicPrefix {

    BASE("mqttchat/v1"),
    CONTROL(BASE.prefix + "/control"),
    CHAT(BASE.prefix + "/chat");

    private final String prefix;

    MqttTopicPrefix(String prefix) {
        this.prefix = prefix;
    }

    public String getPrefix() {
        return prefix;
    }
}