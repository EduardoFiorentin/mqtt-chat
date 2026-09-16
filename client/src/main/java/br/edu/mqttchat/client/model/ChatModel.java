package br.edu.mqttchat.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mantém o estado de conversas do cliente.
 *
 * Este modelo concentra os dados usados pela interface enquanto a integração real
 * com MQTT ainda não está conectada. Ele fornece conversas iniciais para a tela e
 * controla a inclusão de novas mensagens em cada conversa.
 *
 * @see Conversation
 * @see Message
 * @since 0.1.0
 */
public final class ChatModel {
    private final List<Conversation> conversations = new ArrayList<>(List.of(
            new Conversation("Joao"),
            new Conversation("Maria"),
            new Conversation("Grupo MQTT")
    ));

    /**
     * Retorna as conversas disponíveis.
     *
     * A lista retornada é uma visão não modificável da coleção interna, permitindo
     * que a interface leia e renderize as conversas sem alterar diretamente a
     * estrutura mantida pelo modelo.
     *
     * @return conversas conhecidas pelo cliente
     */
    public List<Conversation> conversations() {
        return Collections.unmodifiableList(conversations);
    }

    /**
     * Adiciona uma mensagem de texto à conversa informada.
     *
     * Cria uma nova {@link Message} com o horário atual e a inclui no histórico da
     * {@link Conversation}. O método mantém a tela desacoplada da forma como as
     * mensagens são construídas.
     *
     * @param conversation conversa que receberá a mensagem
     * @param text conteúdo textual digitado pelo usuário
     */
    public void addMessage(Conversation conversation, String text) {
        conversation.addMessage(new Message(text));
    }
}
