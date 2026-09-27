package br.edu.mqttchat.client.protocol.models.requests;


public enum EControlMessageType {
    CHAT_REQUEST("Hydrogen"),
    GROUP_JOIN_REQUEST("group_join_request"),
    GROUP_JOIN_ACCEPTED("group_join_accept"),
    GROUP_JOIN_REJECTED("group_join_reject"),
    ;

    public final String label;

    private EControlMessageType(String label) {
        this.label = label;
    }
}