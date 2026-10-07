package br.edu.mqttchat.client.ui.panels;


import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.model.request.BaseRequestModel;
import br.edu.mqttchat.client.service.RequestService;
import br.edu.mqttchat.client.service.UserService;
import javafx.collections.ListChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * Renderiza o painel de usuários conhecidos pelo cliente.
 *
 * O painel encapsula os controles e a composição visual da área de usuários,
 * deixando a tela principal responsável apenas por escolher qual painel exibir.
 *
 */
public final class UsersPanel implements Panel {
    private final ListView<UserModel> usersView;
    private final Node view;
    private final UserService userService;
    private final RequestService requestService;

    /**
     * Cria o painel com os usuários fornecidos pelo serviço.
     *
     * @param service serviço que fornece os usuários conhecidos
     */
    public UsersPanel(UserService service, RequestService requestService) {
        final Label title = new Label("Usuários");
        this.usersView = new ListView<>(service.users());

        userService = service;
        this.requestService = requestService;

        configureUsersView();
        configureRequestListners();


        final VBox content = new VBox(12, title, usersView);
        VBox.setVgrow(usersView, Priority.ALWAYS);
        this.view = content;
    }

    /**
     * Configura a representação reativa dos usuários.
     *
     * A lista visual utiliza diretamente a lista observável do serviço. Quando um
     * usuário é adicionado, removido ou substituído após uma mudança de status, o
     * JavaFX atualiza apenas as células afetadas.
     */
    private void configureUsersView() {
        usersView.setPlaceholder(new Label("Nenhum usuário cadastrado."));
        usersView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(UserModel user, boolean empty) {
                super.updateItem(user, empty);
                setText(null);

                if (empty || user == null) {
                    setGraphic(null);
                    return;
                }


                final boolean online = Boolean.TRUE.equals(user.status());
                final Circle indicator = new Circle(5, online ? Color.SEAGREEN : Color.GRAY);
                final Label name = new Label(user.name());
                final Label status = new Label(online ? "Online" : "Offline");
                final Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);
                final Button requestConversation = new Button("Solicitar conversa");
                
                if (requestService.hasEstablishedConversationWith(user.id())) {
                    requestConversation.setVisible(false);
                    requestConversation.setManaged(false);
                }
                if (requestService.hasRequestSendedToChatWith(user.id())) {
                    requestConversation.setDisable(true);
                    requestConversation.setText("Solicitação enviada...");

                }
                // boolean conversationEstablished =
                //     requestService.hasEstablishedConversationWith(user.id());

                // requestConversation.setVisible(!conversationEstablished);
                // requestConversation.setManaged(!conversationEstablished);

                requestConversation.setOnAction(event -> requestService.sendConversationRequest(user));
                final HBox content = new HBox(8, indicator, name, status, spacer, requestConversation);
                content.setAlignment(Pos.CENTER_LEFT);
                setGraphic(content);
            }
        });
    }

    /**
     * Configura listners para atualizar renderização quando algo for alterado nas
     * listas de requisições 
     */
    private void configureRequestListners() {
        final ListChangeListener<BaseRequestModel> refreshUsers = change -> usersView.refresh();
        requestService.sentRequests().addListener(refreshUsers);
        requestService.receivedRequests().addListener(refreshUsers);
    }

    /**
     * Retorna a visualização persistente do painel de usuários.
     *
     * @return nó JavaFX que representa o painel
     */
    @Override
    public Node view() {
        return view;
    }
}
