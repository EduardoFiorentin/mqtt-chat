package br.edu.mqttchat.client.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import br.edu.mqttchat.client.model.Conversation;
import br.edu.mqttchat.client.model.Message;

/**
 * Mantém o estado de conversas do cliente.
 *
 * Este modelo concentra os dados usados pela interface enquanto a integração real
 * com MQTT ainda não está conectada. Ele fornece dados iniciais para usuários,
 * contatos, grupos e conversas, além de controlar inclusões feitas pelas telas.
 *
 * @see Conversation
 * @see Message
 * @since 0.1.0
 */
public final class ChatService {
    private final List<String> users = new ArrayList<>(List.of("Joao", "Maria"));
    private final List<String> receivedContactRequests = new ArrayList<>();
    private final List<String> sentContactRequests = new ArrayList<>();
    private final List<String> groups = new ArrayList<>(List.of("Grupo MQTT"));
    private final List<Conversation> conversations = new ArrayList<>(List.of(
            new Conversation("Joao"),
            new Conversation("Maria"),
            new Conversation("Grupo MQTT")
    ));

    /**
     * Retorna os usuários conhecidos.
     *
     * A lista retornada é uma visão não modificável da coleção interna, permitindo
     * que a interface mostre os usuários sem alterar diretamente o estado do
     * modelo.
     *
     * @return usuários conhecidos pelo cliente
     */
    public List<String> users() {
        return Collections.unmodifiableList(users);
    }

    /**
     * Retorna as solicitações de contato recebidas.
     *
     * A lista retornada é uma visão não modificável da coleção interna. Neste
     * estágio do cliente, ela funciona como ponto de integração para dados futuros
     * vindos do MQTT.
     *
     * @return solicitações de contato recebidas
     */
    public List<String> receivedContactRequests() {
        return Collections.unmodifiableList(receivedContactRequests);
    }

    /**
     * Retorna as solicitações de contato enviadas.
     *
     * A lista retornada é uma visão não modificável da coleção interna. A tela de
     * contatos pode renderizar o estado atual sem assumir responsabilidade por
     * modificar a coleção.
     *
     * @return solicitações de contato enviadas
     */
    public List<String> sentContactRequests() {
        return Collections.unmodifiableList(sentContactRequests);
    }

    /**
     * Retorna os grupos conhecidos.
     *
     * A lista retornada é uma visão não modificável da coleção interna. Novos
     * grupos devem ser incluídos por {@link #addGroup(String)} para centralizar a
     * regra de validação no modelo.
     *
     * @return grupos conhecidos pelo cliente
     */
    public List<String> groups() {
        return Collections.unmodifiableList(groups);
    }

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

    /**
     * Adiciona um grupo ao modelo.
     *
     * Remove espaços extras do nome informado e rejeita valores vazios. A regra
     * simples fica no modelo para que futuras telas ou integrações possam criar
     * grupos pelo mesmo caminho.
     *
     * @param name nome do grupo que será criado
     * @return {@code true} quando o grupo foi criado; {@code false} quando o nome
     *         estava vazio
     */
    public boolean addGroup(String name) {
        String normalizedName = name.trim();
        if (normalizedName.isEmpty()) {
            return false;
        }

        groups.add(normalizedName);
        return true;
    }
}
