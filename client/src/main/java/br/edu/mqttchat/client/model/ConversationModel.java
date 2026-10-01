package br.edu.mqttchat.client.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * Representa uma conversa do chat.
 *
 * Guarda o nome exibido para a conversa e a sequência de mensagens associadas a
 * ela. A coleção observável é criada uma única vez e mantida durante todo o ciclo
 * de vida da conversa, permitindo que a interface reaja às suas mutações.
 *
 * @see MessageModel
 * @since 0.1.0
 */
public final class ConversationModel {
    private final String name;
    private final String topic;
    private final ObservableList<MessageModel> messages = FXCollections.observableArrayList();

    /**
     * Cria uma conversa com o nome informado.
     *
     * O nome é usado pela interface para identificar o item na lista de conversas.
     * Esta classe não aplica validações próprias, então o chamador deve fornecer
     * um valor adequado para exibição.
     *
     * @param name nome visível da conversa
     */
    public ConversationModel(String name, String topic) {
        this.name = name;
        this.topic = topic;
    }

    /**
     * Retorna o nome da conversa.
     *
     * Esse valor é usado como rótulo principal na lista lateral da tela de chat e
     * no título da conversa selecionada.
     *
     * @return nome visível da conversa
     */
    public String name() {
        return name;
    }

    public String topic() {
        return topic;
    }

    /**
     * Retorna as mensagens da conversa.
     *
     * A mesma instância observável é retornada durante todo o ciclo de vida da
     * conversa. Consumidores podem registrar listeners ou associá-la diretamente a
     * controles JavaFX; a escrita deve continuar concentrada em
     * {@link #addMessage(MessageModel)}.
     *
     * @return mensagens associadas à conversa
     */
    public ObservableList<MessageModel> messages() {
        return messages;
    }

    /**
     * Adiciona uma mensagem à conversa.
     *
     * A coleção é mutada sem ser substituída, preservando bindings e listeners já
     * registrados. O chamador deve garantir que a operação ocorra na JavaFX
     * Application Thread.
     *
     * @param message mensagem que será anexada ao histórico da conversa
     */
    public void addMessage(MessageModel message) {
        messages.add(message);
    }
}
