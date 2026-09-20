package br.edu.mqttchat.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Representa uma conversa do chat.
 *
 * Guarda o nome exibido para a conversa e a sequência de mensagens associadas a
 * ela. A lista interna pode ser alterada apenas pelo próprio pacote do modelo,
 * enquanto consumidores externos recebem uma visão não modificável dos dados.
 *
 * @see MessageModel
 * @since 0.1.0
 */
public final class ConversationModel {
    private final String name;
    private final List<MessageModel> messages = new ArrayList<>();

    /**
     * Cria uma conversa com o nome informado.
     *
     * O nome é usado pela interface para identificar o item na lista de conversas.
     * Esta classe não aplica validações próprias, então o chamador deve fornecer
     * um valor adequado para exibição.
     *
     * @param name nome visível da conversa
     */
    public ConversationModel(String name) {
        this.name = name;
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

    /**
     * Retorna as mensagens da conversa.
     *
     * A lista retornada é uma visão não modificável da coleção interna. Ela reflete
     * as mensagens atuais, mas impede que a interface ou outros consumidores
     * alterem a coleção diretamente.
     *
     * @return mensagens associadas à conversa
     */
    public List<MessageModel> messages() {
        return Collections.unmodifiableList(messages);
    }

    /**
     * Adiciona uma mensagem à conversa.
     *
     * Este método possui visibilidade de pacote para manter a escrita concentrada
     * no modelo, permitindo que {@link ChatModel} controle a criação e inclusão de
     * mensagens sem expor a lista mutável.
     *
     * @param message mensagem que será anexada ao histórico da conversa
     */
    public void addMessage(MessageModel message) {
        messages.add(message);
    }
}
