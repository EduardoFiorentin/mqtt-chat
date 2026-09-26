package br.edu.mqttchat.client.service;

import java.util.Objects;
import java.util.Optional;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.protocol.models.PresenceNotificationPayload;
import br.edu.mqttchat.client.protocol.topics.MqttTopic;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

/**
 * Mantém os usuários conhecidos e seu estado de presença.
 *
 * Todas as mutações são encaminhadas para a JavaFX Application Thread para que
 * callbacks em background possam atualizar a lista observável com segurança.
 *
 * @see UserModel
 * @since 0.1.0
 */
public final class UserService {
    // controle de usuários
    private final ObjectMapper objectMapper = new ObjectMapper();
    private ObservableList<UserModel> users; 
    
    // lista de usuários observável e interagível no sistema
    // não inclui o usuário conectado
    private FilteredList<UserModel> filteredUsers;
    private ObservableList<UserModel> readOnlyUsers;
    
    private UserModel connectedUser;


    public void loadUsers() {
        users = FXCollections.observableArrayList(
            new UserModel("123", "A", false),
            new UserModel("321", "B", false)
        );
    
        // caso haja usuário conectado, a lista visível de usuários não inclui o mesmo
        // caso contrário, inclui todos
        filteredUsers = users.filtered(
            user -> !connectedUser().isPresent() || !user.id().equals(connectedUser().get().id())
        );

        readOnlyUsers = FXCollections.unmodifiableObservableList(filteredUsers);
    }

    public void handleIncomingMessage(String topic, String payload) {
        
        try {
            if (topic.startsWith(MqttTopic.CONTROL_USERS.get(""))) {
                PresenceNotificationPayload presence = 
                    objectMapper.readValue(payload, PresenceNotificationPayload.class);

                updateUserStatus(presence.id(), presence.status());
            }
                
        } catch (Exception e) {
            System.err.println("[UserService] Erro no HandleIncommingMessage: "+ e.toString());
        }
    }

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
     * Retorna o usuário que está usando esta instância da aplicação.
     *
     * @return usuário conectado, ou vazio enquanto nenhum usuário for selecionado
     */
    public Optional<UserModel> connectedUser() {
        return Optional.ofNullable(connectedUser);
    }

    /**
     * Define o usuário que está usando esta instância da aplicação.
     *
     * @param user usuário escolhido na tela inicial
     */
    public void setConnectedUser(UserModel user) {
        connectedUser = Objects.requireNonNull(user, "user não pode ser nulo");
    }

    /**
     * Adiciona um usuário conhecido.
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
     * instância. A substituição emite um evento na lista observável e atualiza a
     * célula correspondente no painel de usuários.
     *
     * @param userId identificador do usuário
     * @param online {@code true} para online; {@code false} para offline
     */
    public void updateUserStatus(String userId, boolean online) {
        final String id = Objects.requireNonNull(userId, "userId não pode ser nulo");

        // O runLater atualiza a lista base, que é observada pela readOnly,
        // que por sua vez é observada pelo resto do sistema.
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
}
