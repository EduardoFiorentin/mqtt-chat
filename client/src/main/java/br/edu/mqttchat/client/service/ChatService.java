package br.edu.mqttchat.client.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import br.edu.mqttchat.client.model.ConversationModel;
import br.edu.mqttchat.client.model.MessageModel;
import javafx.application.Platform;

/**
 * Mantém o estado e as operações das conversas do cliente.
 *
 * O serviço concentra exclusivamente o histórico de conversas e a inclusão de
 * mensagens. Usuários, contatos e grupos são mantidos por serviços próprios.
 *
 * @see ConversationModel
 * @see MessageModel
 * @since 0.1.0
 */
public final class ChatService {
    private final List<ConversationModel> conversations = new ArrayList<>(List.of(
        new ConversationModel("Joao"),
        new ConversationModel("Maria"),
        new ConversationModel("Grupo MQTT")
    ));

    


    /**
     * Recebe uma mensagem privada já interpretada pela camada de transporte.
     *
     * A inclusão da mensagem no histórico ainda não está implementada; por ora,
     * preserva a notificação que já era exibida pelo serviço.
     *
     * @param fromUserId identificador de quem enviou a mensagem
     * @param text conteúdo textual da mensagem
     * @param timestamp instante em que a mensagem foi enviada
     */
    public void receivePrivateMessage(UUID fromUserId, String text, Instant timestamp) {
        System.out.println("ChatService recebeu: " + text);

        // depois:
        // salva no repository
        // avisa a interface
    }

    /**
     * Retorna as conversas disponíveis.
     *
     * @return visão não modificável das conversas conhecidas
     */
    public List<ConversationModel> conversations() {
        return Collections.unmodifiableList(conversations);
    }

    /**
     * Adiciona uma mensagem de texto à conversa informada.
     *
     * Cria uma nova {@link MessageModel} com o horário atual e agenda sua inclusão
     * no histórico da {@link ConversationModel} na JavaFX Application Thread. Esse
     * comportamento torna o método seguro tanto para ações da interface quanto para
     * futuros callbacks executados em threads de rede.
     *
     * @param conversation conversa que receberá a mensagem
     * @param text conteúdo textual digitado pelo usuário
     */
    public void addMessage(ConversationModel conversation, String text) {
        final MessageModel message = new MessageModel(text);
        Platform.runLater(() -> conversation.addMessage(message));
    }
}
