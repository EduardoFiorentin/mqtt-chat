package br.edu.mqttchat.client.service;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.model.UserModel;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * Mantém os grupos conhecidos pelo cliente.
 *
 * @since 0.1.0
 */
public final class GroupService {
    private final ObservableList<GroupModel> groups = FXCollections.observableArrayList(
        new GroupModel(UUID.fromString("10000000-0000-0000-0000-000000000000"), "Redes", new UserModel(UUID.fromString("00000000-0000-0000-0000-000000000001"), "A", false), List.of(), UUID.randomUUID())
    );
    private final ObservableList<GroupModel> readOnlyGroups =
        FXCollections.unmodifiableObservableList(groups);
    private final UserService userService;

    public GroupService(UserService userService) {
        this.userService = Objects.requireNonNull(userService, "userService não pode ser nulo");
    }

    /**
     * Retorna os grupos conhecidos.
     *
     * @return visão não modificável dos grupos
     */
    public ObservableList<GroupModel> groups() {
        return readOnlyGroups;
    }

    /**
     * Adiciona um grupo.
     *
     * Remove espaços extras do nome informado e rejeita valores vazios.
     *
     * @param name nome do grupo que será criado
     * @return {@code true} quando o grupo foi criado; {@code false} quando o nome
     *         estava vazio
     */
    public boolean addGroup(String name) {
        final String normalizedName = name.trim();
        if (normalizedName.isEmpty()) {
            return false;
        }

        UserModel connectedUser = userService.connectedUser().orElse(null);
        if (connectedUser == null) {
            return false;
        }

        addGroup(new GroupModel(
            UUID.randomUUID(),
            normalizedName,
            connectedUser,
            List.of(connectedUser),
            UUID.randomUUID()
        ));
        return true;
    }

    /**
     * Adiciona um grupo conhecido à lista observável.
     *
     * @param group grupo que deve ser incluído
     */
    public void addGroup(GroupModel group) {
        final GroupModel newGroup = Objects.requireNonNull(group, "group não pode ser nulo");
        Platform.runLater(() -> groups.add(newGroup));
    }

    /**
     * Informa se o usuário conectado pertence ao grupo informado.
     *
     * @param group grupo consultado
     * @return {@code true} quando o usuário conectado for membro do grupo
     */
    public boolean currentUserIsMember(GroupModel group) {
        final GroupModel currentGroup = Objects.requireNonNull(group, "group não pode ser nulo");
        return userService.connectedUser()
            .map(UserModel::id)
            .map(userId -> currentGroup.leader().id().equals(userId)
                || currentGroup.members().stream()
                    .anyMatch(member -> member.id().equals(userId)))
            .orElse(false);
    }
}
