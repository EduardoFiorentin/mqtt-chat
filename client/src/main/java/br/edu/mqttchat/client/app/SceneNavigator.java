package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.service.ConnectionService;
import br.edu.mqttchat.client.service.GroupService;
import br.edu.mqttchat.client.service.RequestService;
import br.edu.mqttchat.client.service.UserService;
import br.edu.mqttchat.client.ui.screens.BaseScreen;
import br.edu.mqttchat.client.ui.screens.MainScreen;
import br.edu.mqttchat.client.ui.screens.UserSelectionScreen;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.geometry.Insets;
import javafx.stage.Stage;

/**
 * Controla a navegação entre as telas do cliente.
 *
 * Esta classe mantém uma única {@link Scene} associada ao {@link Stage} principal
 * e troca apenas o nó raiz da cena quando a aplicação precisa exibir uma tela
 * principal diferente. Isso concentra a lógica de navegação em um ponto simples,
 * evitando que cada tela precise conhecer detalhes da janela JavaFX.
 *
 * @see MainScreen
 * @see BaseScreen
 * @since 0.1.0
 */
public final class SceneNavigator {
    private final ChatService chatService;
    private final UserService userService;
    private final RequestService requestsService;
    private final GroupService groupService;
    private final Scene scene;
    private final ConnectionService connectionService;
    private final Runnable retryConnection;

    /**
     * Cria o navegador da aplicação.
     *
     * Recebe a janela principal e os serviços das áreas da aplicação, cria a cena
     * base com dimensões iniciais e configura propriedades gerais do palco.
     *
     * @param stage janela principal fornceida pelo JavaFX
     * @param chatService serviço de conversa e mensagens
     * @param userService serviço de usuários e presença
     * @param requestsService serviço de solicitações de contato
     * @param groupService serviço de grupos
     */
    public SceneNavigator(
            Stage stage,
            ChatService chatService,
            UserService userService,
            RequestService requestsService,
            GroupService groupService,
            ConnectionService connectionService,
            Runnable retryConnection
    ) {
        this.chatService = chatService;
        this.userService = userService;
        this.requestsService = requestsService;
        this.groupService = groupService;
        this.connectionService = connectionService;
        this.retryConnection = retryConnection;
        this.scene = new Scene(new StackPane(), 980, 640);

        stage.setTitle("mqtt-chat");
        stage.setMinWidth(820);
        stage.setMinHeight(560);
        stage.setScene(scene);
    }

    /**
     * Exibe a tela principal.
     */
    public void showMain() {
        setScreen(new MainScreen(
            chatService,
            userService,
            requestsService,
            groupService
        ).view());
    }

    /**
     * Exibe a escolha do usuário local antes da tela principal.
     */
    public void showUserSelection() {
        showUserSelection(this::showMain);
    }

    /**
     * Exibe a seleção do usuário e executa a ação informada após a escolha.
     *
     * @param onUserSelected ação executada depois que o usuário conectado for definido
     */
    public void showUserSelection(Runnable onUserSelected) {
        setScreen(new UserSelectionScreen(userService, onUserSelected).view());
    }

    /**
     * Substitui o conteúdo atual da cena.
     *
     * Obtém o nó raiz produzido pela tela informada e o define como raiz da
     * {@link Scene}. A janela permanece a mesma; apenas a árvore de componentes
     * visuais é alterada.
     *
     * @param screen tela que deve ocupar a cena principal
     */
    private void setScreen(Parent screen) {
        Label status = new Label();
        status.textProperty().bind(connectionService.statusProperty());
        status.setWrapText(true);
        status.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(status, Priority.ALWAYS);
        Button retry = new Button("Tentar novamente");
        if (userService.connectedUser().isPresent()) {
            retry.visibleProperty().bind(connectionService.connectedProperty().not());
        } else {
            retry.setVisible(false);
        }
        retry.managedProperty().bind(retry.visibleProperty());
        retry.setOnAction(event -> retryConnection.run());
        HBox banner = new HBox(12, status, retry);
        banner.setPadding(new Insets(10, 18, 10, 18));
        banner.setStyle("-fx-background-color: #eef3f8;");
        BorderPane root = new BorderPane(screen);
        root.setBottom(banner);
        scene.setRoot(root);
    }
}
