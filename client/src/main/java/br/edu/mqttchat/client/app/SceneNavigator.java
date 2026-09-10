package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.model.ChatModel;
import br.edu.mqttchat.client.ui.screens.BaseScreen;
import br.edu.mqttchat.client.ui.screens.ChatScreen;
import br.edu.mqttchat.client.ui.screens.EntryScreen;
import java.net.URL;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public final class SceneNavigator {
    private final Stage stage;
    private final ChatModel chatModel;
    private final Scene scene;

    public SceneNavigator(Stage stage, ChatModel chatModel) {
        this.stage = stage;
        this.chatModel = chatModel;
        this.scene = new Scene(new StackPane(), 980, 640);

        URL stylesheet = getClass().getResource("/styles/app.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }

        stage.setTitle("mqtt-chat");
        stage.setMinWidth(820);
        stage.setMinHeight(560);
        stage.setScene(scene);
    }

    public void showEntry() {
        setScreen(new EntryScreen(this::showChat));
    }

    public void showChat() {
        setScreen(new ChatScreen(chatModel, this::showEntry));
    }

    private void setScreen(BaseScreen screen) {
        scene.setRoot(screen.view());
    }
}
