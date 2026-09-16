package br.edu.mqttchat.client.ui.screens;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public abstract class BaseScreen {
    public Parent view() {
        BorderPane shell = new BorderPane();
        shell.setTop(renderHeader());
        shell.setCenter(renderContent());
        return shell;
    }

    protected abstract Node renderContent();

    private Node renderHeader() {
        Label title = new Label("Chat");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(title, spacer);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }
}
