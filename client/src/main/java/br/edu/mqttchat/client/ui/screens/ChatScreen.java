package br.edu.mqttchat.client.ui.screens;

import br.edu.mqttchat.client.model.ChatModel;
import br.edu.mqttchat.client.model.Conversation;
import br.edu.mqttchat.client.model.Message;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import javafx.collections.FXCollections;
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
import javafx.scene.layout.VBox;

public final class ChatScreen extends BaseScreen {
    private static final DateTimeFormatter MESSAGE_TIME = DateTimeFormatter.ofPattern("HH:mm")
            .withZone(ZoneId.systemDefault());

    private final ChatModel model;
    private final Runnable backToEntry;
    private final ListView<Conversation> conversationList;
    private final ListView<Message> messageList = new ListView<>();
    private final TextField messageInput = new TextField();

    public ChatScreen(ChatModel model, Runnable backToEntry) {
        this.model = model;
        this.backToEntry = backToEntry;
        this.conversationList = new ListView<>(FXCollections.observableArrayList(model.conversations()));

        configureConversationList();
        configureMessageList();
    }

    @Override
    protected Node renderContent() {
        BorderPane chat = new BorderPane();
        chat.setLeft(renderSidebar());
        chat.setCenter(renderMessages());
        chat.setBottom(renderComposer());
        chat.getStyleClass().add("chat-screen");
        BorderPane.setMargin(chat.getBottom(), new Insets(12, 18, 18, 18));
        return chat;
    }

    private Node renderSidebar() {
        Label title = new Label("Conversas");
        title.getStyleClass().add("section-title");

        Button disconnect = new Button("Sair");
        disconnect.setOnAction(event -> backToEntry.run());

        VBox sidebar = new VBox(12, title, conversationList, disconnect);
        sidebar.setPadding(new Insets(18));
        sidebar.setPrefWidth(260);
        sidebar.getStyleClass().add("sidebar");
        VBox.setVgrow(conversationList, Priority.ALWAYS);
        return sidebar;
    }

    private Node renderMessages() {
        Label title = new Label();
        title.getStyleClass().add("topic-label");

        conversationList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            title.setText(selected == null ? "" : selected.name());
            refreshMessages(selected);
        });

        Conversation selected = conversationList.getSelectionModel().getSelectedItem();
        if (selected != null) {
            title.setText(selected.name());
            refreshMessages(selected);
        }

        VBox content = new VBox(10, title, messageList);
        content.setPadding(new Insets(18, 18, 0, 18));
        VBox.setVgrow(messageList, Priority.ALWAYS);
        return content;
    }

    private Node renderComposer() {
        messageInput.setPromptText("Digite uma mensagem...");
        messageInput.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                sendMessage();
            }
        });

        Button send = new Button("Enviar");
        send.getStyleClass().add("primary-button");
        send.setOnAction(event -> sendMessage());

        HBox composer = new HBox(12, messageInput, send);
        composer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(messageInput, Priority.ALWAYS);
        composer.getStyleClass().add("composer");
        return composer;
    }

    private void configureConversationList() {
        conversationList.getSelectionModel().selectFirst();
        conversationList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Conversation conversation, boolean empty) {
                super.updateItem(conversation, empty);
                if (empty || conversation == null) {
                    setText(null);
                    return;
                }
                setText(conversation.name());
            }
        });
    }

    private void configureMessageList() {
        messageList.setPlaceholder(new Label("Nenhuma mensagem ainda."));
        messageList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Message message, boolean empty) {
                super.updateItem(message, empty);
                if (empty || message == null) {
                    setGraphic(null);
                    return;
                }

                Label meta = new Label(MESSAGE_TIME.format(message.createdAt()));
                meta.getStyleClass().add("message-meta");

                Label text = new Label(message.text());
                text.setWrapText(true);

                VBox bubble = new VBox(4, meta, text);
                bubble.getStyleClass().add("message-bubble");
                bubble.getStyleClass().add("message-outbound");

                setText(null);
                setGraphic(bubble);
            }
        });
    }

    private void sendMessage() {
        Conversation selected = conversationList.getSelectionModel().getSelectedItem();
        String text = messageInput.getText().trim();
        if (selected == null || text.isEmpty()) {
            return;
        }

        model.addMessage(selected, text);
        refreshMessages(selected);
        messageInput.clear();
    }

    private void refreshMessages(Conversation conversation) {
        if (conversation == null) {
            messageList.getItems().clear();
            return;
        }

        messageList.getItems().setAll(conversation.messages());
        int lastIndex = messageList.getItems().size() - 1;
        if (lastIndex >= 0) {
            messageList.scrollTo(lastIndex);
        }
    }
}
