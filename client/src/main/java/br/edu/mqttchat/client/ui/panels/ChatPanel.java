package br.edu.mqttchat.client.ui.panels;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import br.edu.mqttchat.client.ui.Feedback;
import javafx.application.Platform;

import br.edu.mqttchat.client.model.ConversationModel;
import br.edu.mqttchat.client.model.MessageModel;
import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.service.UserService;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

/**
 * Renderiza o painel de chats.
 *
 * Este componente monta a experiência central de conversas usada em
 * Contatos > Chats. Ele mantém a lista de conversas, o histórico da conversa
 * selecionada e o compositor de mensagem reunidos em um painel reutilizável.
 */
public final class ChatPanel implements Panel {
    private static final DateTimeFormatter MESSAGE_TIME = DateTimeFormatter.ofPattern("HH:mm")
            .withZone(ZoneId.systemDefault());

    private final ChatService service;
    private final UserService userService;
    private final ListView<ConversationModel> conversationList;
    private final ListView<MessageModel> messageList = new ListView<>();
    private final TextField messageInput = new TextField();
    private final Label conversationTitle = new Label();
    private final ListChangeListener<MessageModel> autoScrollListener = change -> {
        while (change.next()) {
            if (change.wasAdded()) {
                final int lastIndex = messageList.getItems().size() - 1;
                if (lastIndex >= 0) {
                    messageList.scrollTo(lastIndex);
                }
            }
        }
    };
    private final Node view;

    /**
     * Cria o painel de chats.
     *
     * Recebe o modelo que fornece as conversas e guarda um nó raiz único para
     * evitar recriar controles ou registrar listeners repetidos sempre que o menu
     * volta para a opção de chats.
     *
     * @param service serviço que fornece conversas e recebe novas mensagens
     * @param userService serviço que fornece os nomes e o usuário conectado
     */
    public ChatPanel(ChatService service, UserService userService) {
        this.service = service;
        this.userService = userService;

        // observableArrayList cria uma lista que emite eventos quando algo é alterado
        this.conversationList = new ListView<>(service.conversations());

        configureConversationList();
        configureMessageList();
        this.view = renderView();
    }

    /**
     * Retorna a visualização do painel.
     *
     * O mesmo nó é reutilizado enquanto a tela principal alterna entre opções de
     * menu, preservando seleção, texto digitado e histórico visual do chat.
     *
     * @return nó JavaFX que representa o painel de chats
     */
    @Override
    public Node view() {
        return view;
    }

    /**
     * Renderiza a estrutura principal do painel.
     *
     * Organiza a lista de conversas à esquerda, as mensagens no centro e o
     * compositor na base. Essa estrutura fica restrita ao conteúdo central da
     * aplicação, sem controlar os menus globais.
     *
     * @return nó JavaFX com a estrutura completa do painel
     */
    private Node renderView() {
        BorderPane chat = new BorderPane();
        chat.setLeft(renderConversationList());
        chat.setCenter(renderMessages());
        chat.setBottom(renderComposer());
        BorderPane.setMargin(chat.getBottom(), new Insets(12, 0, 0, 0));
        return chat;
    }

    /**
     * Renderiza a lista de conversas.
     *
     * Cria uma coluna com título e lista de conversas, deixando a lista crescer
     * verticalmente para ocupar o espaço disponível no painel.
     *
     * @return nó JavaFX com a lista de conversas do chat
     */
    private Node renderConversationList() {
        Label title = new Label("Conversas");

        VBox sidebar = new VBox(12, title, conversationList);
        sidebar.setPadding(new Insets(0, 18, 0, 0));
        sidebar.setPrefWidth(240);
        VBox.setVgrow(conversationList, Priority.ALWAYS);
        return sidebar;
    }

    /**
     * Renderiza a área de mensagens.
     *
     * Monta o título da conversa selecionada e a lista que exibe o histórico de
     * mensagens. A lista cresce para preencher a área central restante.
     *
     * @return nó JavaFX com título e histórico de mensagens
     */
    private Node renderMessages() {
        VBox content = new VBox(10, conversationTitle, messageList);
        content.setMinWidth(0);
        messageList.setMinWidth(0);
        VBox.setVgrow(messageList, Priority.ALWAYS);
        return content;
    }

    /**
     * Renderiza o compositor de mensagens.
     *
     * Configura o campo de texto para enviar com Enter, cria o botão de envio e
     * organiza os controles em linha para compor novas mensagens.
     *
     * @return nó JavaFX com campo de texto e botão de envio
     */
    private Node renderComposer() {
        messageInput.setPromptText("Digite uma mensagem...");
        messageInput.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                sendMessage();
            }
        });

        Button send = new Button("Enviar");
        send.disableProperty().bind(messageInput.disabledProperty());
        send.setOnAction(event -> sendMessage());

        HBox composer = new HBox(12, messageInput, send);
        composer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(messageInput, Priority.ALWAYS);
        return composer;
    }

    /**
     * Configura a lista de conversas.
     *
     * Define como cada conversa aparece na lista, associa as mensagens da conversa
     * selecionada diretamente à lista visual e gerencia o listener de rolagem. Ao
     * trocar a seleção, o listener é removido da conversa anterior antes de ser
     * registrado na nova, evitando retenções desnecessárias.
     */
    private void configureConversationList() {
        conversationList.setCellFactory(list -> new ListCell<>() {
            /**
             * Atualiza a célula de conversa.
             *
             * O JavaFX chama este método ao reutilizar células da lista. Quando a
             * célula está vazia, o texto é limpo; quando há conversa, o nome dela
             * passa a ser exibido.
             *
             * @param conversation conversa associada à célula atual
             * @param empty indica se a célula está vazia
             */
            @Override
            protected void updateItem(ConversationModel conversation, boolean empty) {
                super.updateItem(conversation, empty);
                if (empty || conversation == null) {
                    setText(null);
                    return;
                }
                setText(conversation.name());
            }
        });
        conversationList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            if (oldValue != null) {
                oldValue.messages().removeListener(autoScrollListener);
            }

            if (selected == null) {
                conversationTitle.setText("");
                messageList.setItems(FXCollections.emptyObservableList());
                return;
            }

            conversationTitle.setText(selected.name());
            messageList.setItems(selected.messages());
            selected.messages().addListener(autoScrollListener);
        });
        conversationList.getItems().addListener((ListChangeListener<ConversationModel>) change -> {
            ConversationModel selected = conversationList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                conversationTitle.setText(selected.name());
            }
        });
        conversationList.getSelectionModel().selectFirst();
    }

    /**
     * Configura a lista de mensagens.
     *
     * Define o texto mostrado quando não há mensagens e cria uma fábrica de
     * células que monta a representação visual de cada mensagem com horário e
     * conteúdo textual.
     */
    private void configureMessageList() {
        messageList.setPlaceholder(new Label("Nenhuma mensagem ainda."));
        messageList.setCellFactory(list -> new ListCell<>() {
            private final Label text = new Label();
            private final Label time = new Label();
            private final Label sender = new Label();
            private final VBox content = new VBox(4, text, time);
            private final HBox bubble = new HBox(12, content, sender);

            {
                setPrefWidth(0);
                setPadding(new Insets(8));
                text.setWrapText(true);
                text.setMinWidth(0);
                text.setMaxWidth(Double.MAX_VALUE);
                time.setStyle("-fx-font-size: 0.85em; -fx-opacity: 0.7;");
                sender.setStyle("-fx-font-size: 0.85em; -fx-opacity: 0.7;");
                sender.setWrapText(true);
                sender.setTextAlignment(TextAlignment.RIGHT);
                sender.setAlignment(Pos.TOP_RIGHT);
                sender.prefWidthProperty().bind(bubble.prefWidthProperty().multiply(0.25));
                sender.setMinWidth(Region.USE_PREF_SIZE);
                sender.setMaxWidth(Region.USE_PREF_SIZE);
                content.setMinWidth(0);
                HBox.setHgrow(content, Priority.ALWAYS);
                bubble.setAlignment(Pos.TOP_LEFT);
                bubble.prefWidthProperty().bind(Bindings.max(0, widthProperty().subtract(16)));
            }

            /**
             * Atualiza a célula de mensagem.
             *
             * O JavaFX chama este método quando uma célula precisa representar uma
             * mensagem diferente. A implementação limpa células vazias e monta um
             * bloco com horário e texto para mensagens válidas.
             *
             * @param message mensagem associada à célula atual
             * @param empty indica se a célula está vazia
             */
            @Override
            protected void updateItem(MessageModel message, boolean empty) {
                super.updateItem(message, empty);
                setText(null);
                if (empty || message == null) {
                    setGraphic(null);
                    return;
                }

                text.setText(message.text());
                time.setText(MESSAGE_TIME.format(message.receivedAt()));
                sender.setText(senderName(message.fromUserId()));
                setGraphic(bubble);
            }
        });
    }

    // TODO refatorar
    private String senderName(UUID userId) {
        return userService.connectedUser()
            .filter(user -> user.id().equals(userId))
            .map(UserModel::name)
            .orElseGet(() -> userService.users().stream()
                .filter(user -> user.id().equals(userId))
                .map(UserModel::name)
                .findFirst()
                .orElse("Usuário desconhecido"));
    }

    /**
     * Envia a mensagem digitada.
     *
     * Lê a conversa selecionada e o texto do campo de entrada. Caso ambos sejam
     * válidos, delega a criação da mensagem ao serviço e limpa o campo. A lista
     * visual reage à alteração observável do modelo, sem sincronização imperativa.
     */
    private void sendMessage() {
        if (messageInput.isDisabled()) return;
        final ConversationModel selected = conversationList.getSelectionModel().getSelectedItem();
        final String text = messageInput.getText().trim();
        if (selected == null || text.isEmpty()) {
            return;
        }

        UUID sender = userService.connectedUser().orElseThrow().id();

        // ao iniciar o envio, o campo de texto é desabilitado
        // ser der certo: Campo de texto é limpo e liberado
        // senão: mensagem de erro e foco volta no campo de texto novamente

        // MqttChatClientApp também garante que a janela não seja fechada 
        // enquanto houver envios pendentes

        messageInput.setDisable(true);
        service.addMessage(selected, text, sender)
            .whenComplete((result, failure) -> Platform.runLater(() -> {
                messageInput.setDisable(false);
                if (failure == null) {
                    messageInput.clear();
                } 
                else {
                    Feedback.error("Não foi possível enviar a mensagem", failure);
                }
                messageInput.requestFocus();
            }));
    }
}
