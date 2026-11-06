package br.edu.mqttchat.client.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.transport.publishers.MqttGroupsPublisher;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * Mantém os grupos conhecidos pelo cliente.
 *
 */
public final class GroupService {
    private final ObservableList<GroupModel> groups = FXCollections.observableArrayList(
        // new GroupModel(UUID.fromString("10000000-0000-0000-0000-000000000000"), "Redes", new UserModel(UUID.fromString("00000000-0000-0000-0000-000000000001"), "A", false), List.of(), UUID.randomUUID())
    );
    private final ObservableList<GroupModel> readOnlyGroups = FXCollections.unmodifiableObservableList(groups);
    
    private final UserService userService;
    private final MqttGroupsPublisher groupsPublisher;


    // Chamada por notifyConversation quando um novo grupo chega
    // e precisa ser notificado
    private final Consumer<GroupModel> conversationHandler;

    public GroupService(UserService userService, MqttGroupsPublisher groupsPublisher) {
        this(userService, groupsPublisher, group -> { });
    }

    /**
     * Cria o serviço de grupos e define a ação executada quando uma conversa de
     * grupo fica disponível para o usuário conectado.
     *
     * @param userService serviço que informa o usuário conectado e os usuários conhecidos
     * @param groupsPublisher publisher responsável pelo snapshot dos grupos
     * @param conversationHandler ação de preparação da conversa do grupo
     */
    public GroupService(
        UserService userService,
        MqttGroupsPublisher groupsPublisher,
        Consumer<GroupModel> conversationHandler
    ) {
        this.userService = Objects.requireNonNull(userService, "userService não pode ser nulo");
        this.groupsPublisher = groupsPublisher;
        this.conversationHandler = Objects.requireNonNull(
            conversationHandler, "conversationHandler não pode ser nulo"
        );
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
        List<GroupModel> updated = new ArrayList<>(groups);
        updated.add(group);
        groupsPublisher.publishGroups(List.copyOf(updated));
        groups.add(group);
        notifyConversation(group);

        return true;
    }

    /**
     * Adiciona um grupo conhecido à lista observável.
     *
     * @param group grupo que deve ser incluído
     */
    // TODO Remover - substituído por updateGroup na adição de novos grupos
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

        // 1- garante que não havera substituição por valor null 
        // 2- usa imutabilidade pois a parte seguinte é executada posteriormente, de forma 
        // assíncrona, na thread do FX
        final List<GroupData> snapshot = List.copyOf(
            Objects.requireNonNull(groupData, "lista de grupos não pode ser nula")
        );

        // OBS: Foram aproveitn novados os usuários já existentes em userService -
        // não são criados novos objetos para os mesmos usuários

        Platform.runLater(() -> {

            // Precisa de um mapeamento de usuários pois a lista de grupos vem apenas com os 
            // ids dos participantes, mas o model precisa do usuário inteiro
            
            Map<UUID, UserModel> usersById = new HashMap<>();
            
            // garante que o user conectado esteja na lista
            // pode não estar em userService.users()
            userService.connectedUser().ifPresent(user -> usersById.put(user.id(), user));
            for (UserModel user : userService.users()) {
                usersById.put(user.id(), user);
            }

            Map<UUID, UUID> conversationIds = new HashMap<>();
            for (GroupModel group : groups) {
                conversationIds.put(group.id(), group.conversationId());
            }

            // GroupData vem com id, name, leaderId, memberIds
            // GroupModel tem também conversationId
            // Precisa do mapeamento abaixo para preservar o conversationId entre atualizações 
            List<GroupModel> updatedGroups = snapshot.stream()
                .map(group -> new GroupModel(
                    group.id(),
                    group.name(),
                    knownUser(usersById, group.leaderId()),
                    
                    // Transforma List<UUID> em List<UserModel>
                    group.memberIds().stream()
                        .map(userId -> knownUser(usersById, userId))
                        .toList(), 

                    // Encontra o conversationId correspondente a cada grupo
                    // - Se for novo, não existe ainda: cria um novo
                    // Se o grupo já existia: encontra o original e mantém
                    group.conversationId() != null
                        ? group.conversationId()
                        : conversationIds.computeIfAbsent(group.id(), ignored -> UUID.randomUUID())
                ))
                .toList();

            groups.setAll(updatedGroups);
            updatedGroups.forEach(this::notifyConversation);
        });
    }

    /** 
     * Inclui ou atualiza um grupo recebido no formato legado individual. 
     *
     */
    // TODO Remover junto com a remoção do Gateway respectivo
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
                        group.conversationId() != null ? group.conversationId() : current.conversationId()
                    ));
                    notifyConversation(groups.get(index));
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
                group.conversationId() != null ? group.conversationId() : UUID.randomUUID()
            ));
            notifyConversation(groups.get(groups.size() - 1));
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
    public record GroupData(
        String name,
        UUID id,
        UUID leaderId,
        List<UUID> memberIds,
        UUID conversationId
    ) {
        /** Cria os dados de um grupo sem tópico de conversa informado. */
        public GroupData(
            String name,
            UUID id,
            UUID leaderId,
            List<UUID> memberIds
        ) {
            this(name, id, leaderId, memberIds, null);
        }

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
     * Incluír usuário solicitante em um grupo gerenciado pelo cliente conectado
     * @param requestingUser Usuário que pediu para entrar no grupo
     * @param requestedGroup Grupo ao qual o usuário solicitante quer entrar e que é gerenciado pelo usuário conectado
     */
    public void includeUserInGroup(UserModel requestingUser, GroupModel requestedGroup) {
        UserModel user = Objects.requireNonNull(requestingUser, "usuário solicitante não pode ser nulo");
        GroupModel group = Objects.requireNonNull(requestedGroup, "grupo solicitado não pode ser nulo");
        Runnable includeUser = () -> {
            for (int index = 0; index < groups.size(); index++) {
                GroupModel current = groups.get(index);
                if (!current.id().equals(group.id())) {
                    continue;
                }
                if (current.members().stream().anyMatch(member -> member.id().equals(user.id()))) {
                    return;
                }

                List<UserModel> members = new ArrayList<>(current.members());
                members.add(user);
                GroupModel updatedGroup = new GroupModel(
                    current.id(),
                    current.name(),
                    current.leader(),
                    members,
                    current.conversationId()
                );
                List<GroupModel> updated = new ArrayList<>(groups);
                updated.set(index, updatedGroup);
                groupsPublisher.publishGroups(List.copyOf(updated));
                groups.set(index, updatedGroup);
                notifyConversation(groups.get(index));
                return;
            }
            throw new IllegalArgumentException("Grupo solicitado não encontrado: " + group.id());
        };

        if (Platform.isFxApplicationThread()) {
            includeUser.run();
        } else {
            Platform.runLater(includeUser);
        }
    }

    private void notifyConversation(GroupModel group) {
        if (currentUserIsMember(group)) {
            conversationHandler.accept(group);
        }
    }
}
