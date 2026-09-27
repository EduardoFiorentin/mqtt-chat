package br.edu.mqttchat.client.protocol.models.requests;


public enum EControlMessageType {
    CHAT_REQUEST("chat_request"),
    CHAT_ACCEPT("chat_accept"),
    CHAT_REJECT("chat_reject"),

    GROUP_JOIN_REQUEST("group_join_request"),
    GROUP_JOIN_ACCEPT("group_join_accept"),
    GROUP_JOIN_REJECT("group_join_reject");

    public final String label;

    EControlMessageType(String label) {
        this.label = label;
    }

    public static EControlMessageType fromLabel(String label) {
        for (EControlMessageType type : values()) {
            if (type.label.equals(label)) {
                return type;
            }
        }

        throw new IllegalArgumentException(
            "Tipo de mensagem desconhecido: " + label
        );
    }
}