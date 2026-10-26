package br.edu.mqttchat.client.ui.screens;

import java.util.List;
import java.util.UUID;

import br.edu.mqttchat.client.model.GroupModel;
import br.edu.mqttchat.client.model.request.BaseRequestModel;
import br.edu.mqttchat.client.model.request.ChatRequestModel;
import br.edu.mqttchat.client.model.request.ERequestStatus;
import br.edu.mqttchat.client.model.request.GroupJoinRequestModel;
import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.service.GroupService;
import br.edu.mqttchat.client.service.RequestService;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.ui.navigation.MenuSelection;
import br.edu.mqttchat.client.ui.navigation.PrimaryMenuOption;
import br.edu.mqttchat.client.ui.navigation.SecondaryMenuOption;
import br.edu.mqttchat.client.ui.panels.ChatPanel;
import br.edu.mqttchat.client.ui.panels.Panel;
import br.edu.mqttchat.client.ui.panels.UsersPanel;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Exibe a tela principal da aplicação.
 *
 * Esta tela usa a estrutura comum de {@link BaseScreen} e decide qual conteúdo
 * central deve aparecer para cada combinação de menu geral e menu secundário.
 * Ela funciona como ponto de composição das áreas de usuários, contatos e grupos.
 */
public final class MainScreen extends BaseScreen {
    private static final boolean SHOW_CONVERSATION_TOPIC = true;

    private final UserService userService;
    private final RequestService requestsService;
    private final GroupService groupService;
    private final Panel chatPanel;
    private final Panel usersPanel;
    private String conversationParticipantName(ChatRequestModel chat) {
        UUID participantId = userService.connectedUser()
            .map(user -> user.id().equals(chat.fromUserId()) ? chat.toUserId() : chat.fromUserId())
            .orElse(chat.fromUserId());
        return userName(participantId);
    }

    private String userName(UUID userId) {
        return userService.connectedUser()
            .filter(user -> user.id().equals(userId))
            .map(user -> user.name())
            .orElseGet(() -> userService.users().stream()
                .filter(user -> user.id().equals(userId))
                .map(user -> user.name())
                .findFirst()
                .orElse("Usuario desconhecido"));
    }

    private String groupName(UUID groupId) {
        return groupService.groups().stream()
            .filter(group -> group.id().equals(groupId))
            .map(group -> group.name())
            .findFirst()
            .orElse("Grupo desconhecido");
    }


    /**
     * Cria a tela principal.
     *
     * Recebe os serviços dedicados das áreas da aplicação e inicializa os painéis
     * reutilizáveis usados pelas opções de menu, preservando estado entre trocas.
     *
     * @param chatService serviço de conversas e mensagens
     * @param userService serviço de usuários e presença
     * @param requestsService serviço de solicitações de contato
     * @param groupService serviço de grupos
     */
    public MainScreen(
        ChatService chatService,
        UserService userService,
        RequestService requestsService,
        GroupService groupService
    ) {
        this.userService = userService;
        this.requestsService = requestsService;
        this.groupService = groupService;
        this.chatPanel = new ChatPanel(chatService, userService);
        this.usersPanel = new UsersPanel(userService, requestsService);
    }

    /**
     * Renderiza o conteúdo central selecionado.
     *
     * A seleção recebida vem da base comum da tela. Quando existe uma opção
     * secundária, ela tem prioridade para decidir o conteúdo; quando não existe,
     * a decisão usa apenas a opção geral.
     *
     * @param selection seleção atual dos menus laterais
     * @return nó JavaFX que deve ocupar a área central
     */
    @Override
    protected Node renderContent(MenuSelection selection) {
        return selection.secondary()
            .map(this::renderSecondaryContent)
            .orElseGet(() -> renderPrimaryContent(selection.primary()));
    }

    /**
     * Renderiza conteúdo baseado apenas no menu geral.
     *
     * Este caminho atende opções gerais sem submenu, como usuários, e também
     * fornece estados de orientação caso uma seção com submenu esteja sem opção
     * específica selecionada.
     *
     * @param primary opção geral selecionada
     * @return nó JavaFX correspondente à opção geral
     */
    private Node renderPrimaryContent(PrimaryMenuOption primary) {
        return switch (primary) {
            case USERS -> usersPanel.view();
            case CONTACTS -> renderEmptySection("Contatos", "Selecione uma opção de contatos.");
            case GROUPS -> renderEmptySection("Grupos", "Selecione uma opção de grupos.");
        };
    }

    /**
     * Renderiza conteúdo baseado no menu secundário.
     *
     * Cada opção específica aponta para um método pequeno e dedicado, mantendo o
     * roteamento visual concentrado e fácil de ampliar quando novas telas forem
     * adicionadas.
     *
     * @param secondary opção específica selecionada
     * @return nó JavaFX correspondente à opção secundária
     */
    private Node renderSecondaryContent(SecondaryMenuOption secondary) {
        return switch (secondary) {
            case CHATS -> chatPanel.view();
            case RECEIVED_REQUESTS -> renderReceivedRequests();
            case SENT_REQUESTS -> renderSentRequests();
            case ALL_GROUPS -> renderGroups();
            case CREATE_GROUP -> renderCreateGroup();
        };
    }

    private Node renderRequestSection(
        String title,
        ObservableList<BaseRequestModel> requests,
        String emptyMessage,
        boolean showConversationActions
    ) {
        Label sectionTitle = new Label(title);

        ListView<BaseRequestModel> list = new ListView<>(requests);
        list.setPlaceholder(new Label(emptyMessage));

        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(BaseRequestModel request, boolean empty) {
                super.updateItem(request, empty);

                if (empty || request == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                setText(null);
                setGraphic(renderRequest(request, showConversationActions));
            }
        });

        VBox content = new VBox(12, sectionTitle, list);
        VBox.setVgrow(list, Priority.ALWAYS);

        return content;
    }

    private Node renderRequest(BaseRequestModel request, boolean showConversationActions) {
        Label description = switch (request) {
            case ChatRequestModel chat ->
                new Label("Solicitação de conversa com " + conversationParticipantName(chat));

            case GroupJoinRequestModel group ->
                new Label(
                    "Solicitação para entrar no grupo " + groupName(group.groupId())
                );
        };

        Label status = new Label(
            switch (request.status()) {
                case PENDING -> "Pendente";
                case ACCEPTED -> "Aceita";
                case REJECTED -> "Rejeitada";
            }
        );

        VBox content = new VBox(4, description, status);

        if (SHOW_CONVERSATION_TOPIC
            && request instanceof ChatRequestModel chat
            && request.status() == ERequestStatus.ACCEPTED
            && chat.sessionTopic() != null
            && !chat.sessionTopic().isBlank()) {
            Label conversationTopic = new Label("Tópico: " + chat.sessionTopic());
            conversationTopic.setStyle("-fx-opacity: 0.35; -fx-font-size: 10px;");
            content.getChildren().add(conversationTopic);
        }
        content.setStyle(
            "-fx-background-color: " + switch (request.status()) {
                case PENDING -> "#fff3cd";
                case ACCEPTED -> "#dff0d8";
                case REJECTED -> "#f8d7da";
            } + "; -fx-padding: 10;"
        );

        if (showConversationActions
            && request.status() == ERequestStatus.PENDING
            && request instanceof ChatRequestModel chat) {
            Button accept = new Button("Aceitar");
            accept.setOnAction(event -> requestsService.sendConversationAccept(chat.id()));

            Button reject = new Button("Rejeitar");
            reject.setOnAction(event -> requestsService.sendConversationReject(chat.id()));

            content.getChildren().add(new HBox(8, accept, reject));
        } else if (showConversationActions
            && request.status() == ERequestStatus.PENDING
            && request instanceof GroupJoinRequestModel group) {
            Button accept = new Button("Aceitar");
            accept.setOnAction(event -> groupService.groups().stream()
                .filter(targetGroup -> targetGroup.id().equals(group.groupId()))
                .findFirst()
                .ifPresent(targetGroup ->
                    requestsService.sendGroupJoinAccept(targetGroup, group.id())
                ));

            Button reject = new Button("Rejeitar");
            reject.setOnAction(event -> requestsService.sendGroupJoinReject(group.id()));

            content.getChildren().add(new HBox(8, accept, reject));
        }

        return content;
    }

    /**
     * Renderiza as solicitações recebidas.
     *
     * Mostra a lista de pedidos de contato recebidos. Enquanto não houver dados, a
     * própria lista apresenta uma mensagem vazia consistente com o restante da
     * interface.
     *
     * @return nó JavaFX com solicitações de contato recebidas
     */
    private Node renderReceivedRequests() {
        return renderRequestSection(
            "Solicitações recebidas",
            requestsService.receivedRequests(),
            "Nenhuma solicitação recebida.",
            true
        );
    }

    /**
     * Renderiza as solicitações enviadas.
     *
     * Mostra a lista de pedidos de contato enviados pelo usuário. O método usa o
     * mesmo helper de listas para manter o comportamento visual uniforme.
     *
     * @return nó JavaFX com solicitações de contato enviadas
     */
    private Node renderSentRequests() {
        return renderRequestSection(
            "Solicitações enviadas",
            requestsService.sentRequests(),
            "Nenhuma solicitação enviada.",
            false
        );
}

    /**
     * Renderiza a área de grupos.
     *
     * Exibe todos os grupos conhecidos pelo modelo. A lista é reconstruída ao
     * selecionar a opção, refletindo grupos criados anteriormente na sessão.
     *
     * @return nó JavaFX com a lista de grupos
     */
    private Node renderGroups() {
        Label title = new Label("Todos os grupos");
        ListView<GroupModel> list = new ListView<>(groupService.groups());
        list.setPlaceholder(new Label("Nenhum grupo criado."));
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(GroupModel group, boolean empty) {
                super.updateItem(group, empty);
                setText(null);

                if (empty || group == null) {
                    setGraphic(null);
                    return;
                }

                boolean currentUserIsMember = groupService.currentUserIsMember(group);
                Label name = new Label(group.name());
                ComboBox<String> participants = new ComboBox<>(FXCollections.observableArrayList(
                    java.util.stream.Stream.concat(
                        java.util.stream.Stream.of("Líder: " + group.leader().name()),
                        group.members().stream()
                            .filter(member -> !member.id().equals(group.leader().id()))
                            .map(member -> "Membro: " + member.name())
                    ).toList()
                ));
                participants.setPromptText("Ver participantes");
                participants.setEditable(false);

                HBox content = new HBox(12, name, participants);
                content.setAlignment(Pos.CENTER_LEFT);
                content.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(name, Priority.ALWAYS);
                content.setStyle(
                    "-fx-background-color: "
                        + (currentUserIsMember ? "#dff0d8" : "#fff3cd")
                        + "; -fx-padding: 10;"
                );

                if (!currentUserIsMember) {
                    Button requestJoin = new Button("Solicitar entrada");
                    requestJoin.setOnAction(event -> {
                        requestsService.sendGroupJoinRequest(group);
                        requestJoin.setText("Solicitação enviada");
                        requestJoin.setDisable(true);
                    });
                    content.getChildren().add(requestJoin);
                }

                setGraphic(content);
            }
        });

        VBox content = new VBox(12, title, list);
        VBox.setVgrow(list, Priority.ALWAYS);
        return content;
    }

    /**
     * Renderiza o formulário de criação de grupo.
     *
     * Monta um campo de texto e um botão para incluir um novo grupo no modelo. A
     * mensagem de status orienta o usuário quando o nome está vazio e confirma a
     * criação quando a inclusão é aceita.
     *
     * @return nó JavaFX com formulário de criação de grupo
     */
    private Node renderCreateGroup() {
        Label title = new Label("Criar grupo");
        TextField groupName = new TextField();
        groupName.setPromptText("Nome do grupo");

        Label status = new Label();
        Button create = new Button("Criar");
        create.setOnAction(event -> {
            String name = groupName.getText().trim();
            if (groupService.createGroup(name)) {
                groupName.clear();
                status.setText("Grupo criado: " + name);
                return;
            }
            status.setText("Informe o nome do grupo.");
        });

        HBox actions = new HBox(12, groupName, create);
        actions.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(groupName, Priority.ALWAYS);

        VBox content = new VBox(12, title, actions, status);
        content.setAlignment(Pos.TOP_LEFT);
        return content;
    }

    /**
     * Renderiza uma seção baseada em lista.
     *
     * Cria um título e uma {@link ListView} preenchida com os itens informados. Se
     * a lista estiver vazia, o componente exibe a mensagem de placeholder
     * recebida pelo chamador.
     *
     * @param title título da seção
     * @param items itens que devem aparecer na lista
     * @param emptyMessage mensagem exibida quando não houver itens
     * @return nó JavaFX com título e lista
     */
    private Node renderListSection(String title, List<String> items, String emptyMessage) {
        Label sectionTitle = new Label(title);
        ListView<String> list = new ListView<>(FXCollections.observableArrayList(items));
        list.setPlaceholder(new Label(emptyMessage));

        VBox content = new VBox(12, sectionTitle, list);
        VBox.setVgrow(list, Priority.ALWAYS);
        return content;
    }

    /**
     * Renderiza uma seção informativa sem lista.
     *
     * Este helper mantém estados vazios e mensagens de orientação com a mesma
     * estrutura básica das demais áreas da tela principal.
     *
     * @param title título da seção
     * @param message mensagem exibida no corpo da seção
     * @return nó JavaFX com título e mensagem
     */
    private Node renderEmptySection(String title, String message) {
        return new VBox(12, new Label(title), new Label(message));
    }
}
