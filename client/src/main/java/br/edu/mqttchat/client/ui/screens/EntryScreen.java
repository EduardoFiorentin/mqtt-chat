package br.edu.mqttchat.client.ui.screens;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public final class EntryScreen extends BaseScreen {
    private final Runnable openChat;

    public EntryScreen(Runnable openChat) {
        this.openChat = openChat;
    }

    @Override
    protected Node renderContent() {
        ListView<String> menu = new ListView<>(FXCollections.observableArrayList(
                "Solicitações",
                "Conversas",
                "Contatos",
                "Grupos"
        ));
        menu.getSelectionModel().selectFirst();
        menu.getStyleClass().add("entry-menu");
        menu.setPrefWidth(240);

        VBox panel = new VBox(16, sectionTitle("Principal"), buildActions());
        panel.setAlignment(Pos.TOP_LEFT);
        panel.getStyleClass().add("content-panel");
        HBox.setHgrow(panel, Priority.ALWAYS);

        HBox content = new HBox(18, menu, panel);
        content.setPadding(new Insets(18));
        content.getStyleClass().add("screen-content");
        return content;
    }

    private Node buildActions() {
        Button open = new Button("Abrir chat");
        open.getStyleClass().add("primary-button");
        open.setDefaultButton(true);
        open.setOnAction(event -> openChat.run());

        HBox actions = new HBox(12, open);
        actions.setAlignment(Pos.CENTER_LEFT);
        return actions;
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }
}
