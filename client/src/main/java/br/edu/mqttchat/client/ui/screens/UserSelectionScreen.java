package br.edu.mqttchat.client.ui.screens;

import java.util.Objects;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.service.UserService;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

/**
 * Tela apresentada antes da área principal para escolher o usuário local.
 */
public final class UserSelectionScreen {
    private final UserService userService;
    private final Runnable onUserSelected;

    public UserSelectionScreen(UserService userService, Runnable onUserSelected) {
        this.userService = Objects.requireNonNull(userService, "userService não pode ser nulo");
        this.onUserSelected = Objects.requireNonNull(onUserSelected, "onUserSelected não pode ser nulo");
    }

    /**
     * Monta a tela de escolha do usuário.
     *
     * @return nó raiz pronto para a cena JavaFX
     */
    public Parent view() {
        Label title = new Label("Quem está usando o chat?");
        Label description = new Label("Selecione o usuário desta instância.");

        ListView<UserModel> users = new ListView<>(userService.users());
        users.setPrefHeight(180);
        users.setPlaceholder(new Label("Nenhum usuário disponível."));
        users.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(UserModel user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setText(null);
                    return;
                }

                // String status = Boolean.TRUE.equals(user.status()) ? "online" : "offline";
                setText(user.name());
            }
        });

        Button enter = new Button("Entrar no chat");
        enter.disableProperty().bind(
                Bindings.isNull(users.getSelectionModel().selectedItemProperty())
        );
        enter.setOnAction(event -> selectUser(users.getSelectionModel().getSelectedItem()));
        users.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                selectUser(users.getSelectionModel().getSelectedItem());
            }
        });

        VBox card = new VBox(12, title, description, users, enter);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(360);
        card.setPadding(new Insets(24));

        BorderPane root = new BorderPane(card);
        root.setPadding(new Insets(32));
        BorderPane.setAlignment(card, Pos.CENTER);
        return root;
    }

    private void selectUser(UserModel user) {
        if (user == null) {
            return;
        }

        userService.setConnectedUser(user);
        userService.loadUsers();
        onUserSelected.run();
    }
}
