package br.edu.mqttchat.client.transport;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

public class MessageDispatcher {
    private final Map<String, BiConsumer<String, String>> handlers = new HashMap<>();

    public void register(String topicPrefix, BiConsumer<String, String> handler) {
        handlers.put(topicPrefix, handler);
    }

    public void dispatch (String topic, String payload) {
        for (var entry: handlers.entrySet()) {
            if (topic.startsWith(entry.getKey())) {
                entry.getValue().accept(topic, payload);
                return;
            }
        }
        System.err.println("Não há tratamento para o tópico: " + topic);
    }
}

