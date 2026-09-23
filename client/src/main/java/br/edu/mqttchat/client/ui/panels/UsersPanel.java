package br.edu.mqttchat.client.ui.panels;

import br.edu.mqttchat.client.model.UserModel;
import br.edu.mqttchat.client.service.ChatService;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Renderiza o painel de usuários conhecidos pelo cliente.
 *
 * O painel encapsula os controles e a composição visual da área de usuários,
 * deixando a tela principal responsável apenas por escolher qual painel exibir.
 *
 * @see ChatService
 * @see UserModel
 * @since 0.1.0
 */
public final class UsersPanel implements Panel {
    private final Node view;

    ListView<UserModel> usersView = new ListView<>(FXCollections.observableArrayList());

    /**
     * Cria o painel com os usuários fornecidos pelo serviço.
     *
     * @param service serviço que fornece os usuários conhecidos
     */
    public UsersPanel(ChatService service) {
        final Label title = new Label("Usuários");
        final ListView<String> users = new ListView<>(FXCollections.observableArrayList(
                service.users().stream().map(UserModel::name).toList()
        ));
        users.setPlaceholder(new Label("Nenhum usuário cadastrado."));

        final VBox content = new VBox(12, title, users);
        VBox.setVgrow(users, Priority.ALWAYS);
        this.view = content;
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
