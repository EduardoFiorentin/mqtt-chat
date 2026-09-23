package br.edu.mqttchat.client.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import br.edu.mqttchat.client.model.ConversationModel;
import br.edu.mqttchat.client.model.MessageModel;
import br.edu.mqttchat.client.model.UserModel;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * Mantém o estado de conversas do cliente.
 *
 * Este modelo concentra os dados usados pela interface enquanto a integração real
 * com MQTT ainda não está conectada. Ele fornece dados iniciais para usuários,
 * contatos, grupos e conversas, além de controlar inclusões feitas pelas telas.
 *
 * @see ConversationModel
 * @see MessageModel
 * @since 0.1.0
 */
public final class ChatService {
    
    // controle de usuários
    private final ObservableList<UserModel> users = FXCollections.observableArrayList(
        new UserModel("123", "João", true),
        new UserModel("321", "Judas", false)
    );
    private final ObservableList<UserModel> readOnlyUsers = FXCollections.unmodifiableObservableList(users);


    private final List<String> receivedContactRequests = new ArrayList<>();
    private final List<String> sentContactRequests = new ArrayList<>();
    private final List<String> groups = new ArrayList<>(List.of("Grupo MQTT"));
    private final List<ConversationModel> conversations = new ArrayList<>(List.of(
        new ConversationModel("Joao"),
        new ConversationModel("Maria"),
        new ConversationModel("Grupo MQTT")
    ));

    /**
     * Retorna os usuários conhecidos.
     *
     * A lista retornada é uma visão observável e não modificável da coleção
     * interna. Alterações realizadas pelo serviço são propagadas imediatamente aos
     * controles JavaFX associados, sem permitir que a interface altere o estado.
     *
     * @return usuários conhecidos pelo cliente
     */
    public ObservableList<UserModel> users() {
        return readOnlyUsers;
    }

    /**
     * Adiciona um usuário conhecido.
     *
     * A inclusão é agendada na JavaFX Application Thread para permitir que este
     * método seja chamado com segurança por callbacks executados em background.
     *
     * @param user usuário que será adicionado
     */
    public void addUser(UserModel user) {
        final UserModel newUser = Objects.requireNonNull(user, "user não pode ser nulo");
        Platform.runLater(() -> users.add(newUser));
    }

    /**
     * Remove o usuário identificado pelo ID informado.
     *
     * A remoção é agendada na JavaFX Application Thread e gera automaticamente um
     * evento para os controles associados à lista observável.
     *
     * @param userId identificador do usuário que será removido
     */
    public void removeUser(String userId) {
        final String id = Objects.requireNonNull(userId, "userId não pode ser nulo");
        Platform.runLater(() -> users.removeIf(user -> user.id().equals(id)));
    }

    /**
     * Atualiza o estado online do usuário identificado.
     *
     * Como {@link UserModel} é imutável, o item atual é substituído por uma nova
     * instância. Essa substituição ocorre na JavaFX Application Thread e emite um
     * evento de alteração na lista observável, atualizando imediatamente a célula
     * correspondente no painel de usuários.
     *
     * @param userId identificador do usuário
     * @param online {@code true} para online; {@code false} para offline
     */
    public void updateUserStatus(String userId, boolean online) {
        final String id = Objects.requireNonNull(userId, "userId não pode ser nulo");
        Platform.runLater(() -> {
            for (int index = 0; index < users.size(); index++) {
                final UserModel current = users.get(index);
                if (current.id().equals(id) && !Objects.equals(current.status(), online)) {
                    users.set(index, new UserModel(current.id(), current.name(), online));
                    return;
                }
            }
        });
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
