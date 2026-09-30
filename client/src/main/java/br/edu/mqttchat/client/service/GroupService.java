package br.edu.mqttchat.client.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.transport.publishers.MqttGroupsPublisher;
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
        // new GroupModel(UUID.fromString("10000000-0000-0000-0000-000000000000"), "Redes", new UserModel(UUID.fromString("00000000-0000-0000-0000-000000000001"), "A", false), List.of(), UUID.randomUUID())
    );
    private final ObservableList<GroupModel> readOnlyGroups = FXCollections.unmodifiableObservableList(groups);
    
    private final UserService userService;
    private final MqttGroupsPublisher groupsPublisher;

    public GroupService(UserService userService, MqttGroupsPublisher groupsPublisher) {
        this.userService = Objects.requireNonNull(userService, "userService não pode ser nulo");
        this.groupsPublisher = groupsPublisher;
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
    public boolean createGroup(String name) {
        final String normalizedName = name.trim();
        if (normalizedName.isEmpty()) {
            return false;
        }

        UserModel connectedUser = userService.connectedUser().orElse(null);
        if (connectedUser == null) {
            return false;
        }

        // insere na lista local de grupos
        GroupModel group = new GroupModel(
            UUID.randomUUID(),
            normalizedName,
            connectedUser,
            List.of(connectedUser),
            UUID.randomUUID()
        );
        Platform.runLater(() -> {
            groups.add(group);
            groupsPublisher.publishGroups(List.copyOf(groups));
        });

        return true;
    }

    /**
     * Adiciona um grupo conhecido à lista observável.
     *
     * @param group grupo que deve ser incluído
     */
    private void addGroup(GroupModel group) {
        final GroupModel newGroup = Objects.requireNonNull(group, "group não pode ser nulo");
        Platform.runLater(() -> groups.add(newGroup));
    }

    /**
     * Substitui os grupos conhecidos pelo snapshot atual recebido do transporte.
     *
     * @param groupData descrições de todos os grupos conhecidos
     */
    public void replaceGroups(List<GroupData> groupData) {
        final List<GroupData> snapshot = List.copyOf(
            Objects.requireNonNull(groupData, "lista de grupos não pode ser nula")
        );

        Platform.runLater(() -> {
            Map<UUID, UserModel> usersById = new HashMap<>();
            userService.connectedUser().ifPresent(user -> usersById.put(user.id(), user));
            for (UserModel user : userService.users()) {
                usersById.put(user.id(), user);
            }

            Map<UUID, UUID> conversationIds = new HashMap<>();
            for (GroupModel group : groups) {
                conversationIds.put(group.id(), group.conversationId());
            }

            List<GroupModel> updatedGroups = snapshot.stream()
                .map(group -> new GroupModel(
                    group.id(),
                    group.name(),
                    knownUser(usersById, group.leaderId()),
                    group.memberIds().stream()
                        .map(userId -> knownUser(usersById, userId))
                        .toList(),
                    conversationIds.computeIfAbsent(group.id(), ignored -> UUID.randomUUID())
                ))
                .toList();

            groups.setAll(updatedGroups);
        });
    }

    /** Inclui ou atualiza um grupo recebido no formato legado individual. */
    public void updateGroup(GroupData groupData) {
        final GroupData group = Objects.requireNonNull(groupData, "grupo não pode ser nulo");

        Platform.runLater(() -> {
            Map<UUID, UserModel> usersById = new HashMap<>();
            userService.connectedUser().ifPresent(user -> usersById.put(user.id(), user));
            for (UserModel user : userService.users()) {
                usersById.put(user.id(), user);
            }

            for (int index = 0; index < groups.size(); index++) {
                GroupModel current = groups.get(index);
                if (current.id().equals(group.id())) {
                    groups.set(index, new GroupModel(
                        group.id(),
                        group.name(),
                        knownUser(usersById, group.leaderId()),
                        group.memberIds().stream()
                            .map(userId -> knownUser(usersById, userId))
                            .toList(),
                        current.conversationId()
                    ));
                    return;
                }
            }

            groups.add(new GroupModel(
                group.id(),
                group.name(),
                knownUser(usersById, group.leaderId()),
                group.memberIds().stream()
                    .map(userId -> knownUser(usersById, userId))
                    .toList(),
                UUID.randomUUID()
            ));
        });
    }

    private static UserModel knownUser(Map<UUID, UserModel> usersById, UUID userId) {
        UserModel user = usersById.get(userId);
        if (user == null) {
            throw new IllegalArgumentException("Usuário do grupo não encontrado: " + userId);
        }
        return user;
    }

    /** 
     * Objeto de transferência de dados entre payload e service. 
    */
    public record GroupData(String name, UUID id, UUID leaderId, List<UUID> memberIds) {
        public GroupData {
            name = Objects.requireNonNull(name, "nome do grupo não pode ser nulo").trim();
            id = Objects.requireNonNull(id, "id do grupo não pode ser nulo");
            leaderId = Objects.requireNonNull(leaderId, "id do líder não pode ser nulo");
            memberIds = List.copyOf(
                Objects.requireNonNull(memberIds, "membros do grupo não podem ser nulos")
            );
            if (name.isEmpty()) {
                throw new IllegalArgumentException("nome do grupo não pode ser vazio");
            }
        }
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

    /**
     * 
     */
    public void includeUserInGroup() {
        
    }
}
