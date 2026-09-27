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
        var handler = handlers.entrySet().stream()
            .filter(entry -> topic.startsWith(entry.getKey()))
            .max(Map.Entry.comparingByKey(java.util.Comparator.comparingInt(String::length)));

        if (handler.isPresent()) {
            handler.get().getValue().accept(topic, payload);
            return;
        }
        System.err.println("Não há tratamento para o tópico: " + topic);
    }
}
