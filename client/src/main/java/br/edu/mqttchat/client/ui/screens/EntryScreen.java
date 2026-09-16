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

/**
 * Exibe a tela inicial do cliente.
 *
 * Esta tela apresenta um menu simples de áreas do aplicativo e oferece a ação
 * principal para abrir o chat. Ela não mantém estado próprio além do callback de
 * navegação recebido no construtor.
 *
 * @see BaseScreen
 * @since 0.1.0
 */
public final class EntryScreen extends BaseScreen {
    private final Runnable openChat;

    /**
     * Cria a tela inicial.
     *
     * Recebe a ação que deve ser executada quando o usuário escolher abrir o chat.
     * O callback é fornecido pelo navegador para preservar o desacoplamento entre
     * a tela e a lógica de troca de telas.
     *
     * @param openChat ação chamada para navegar até a tela de chat
     */
    public EntryScreen(Runnable openChat) {
        this.openChat = openChat;
    }

    /**
     * Renderiza o conteúdo da tela inicial.
     *
     * Monta o menu lateral, seleciona o primeiro item por padrão e cria o painel
     * principal com o botão que leva o usuário para a tela de chat.
     *
     * @return nó JavaFX com o conteúdo central da tela inicial
     * @see BaseScreen#renderContent()
     */
    @Override
    protected Node renderContent() {
        ListView<String> menu = new ListView<>(FXCollections.observableArrayList(
                "Solicitações",
                "Conversas",
                "Contatos",
                "Grupos"
        ));
        menu.getSelectionModel().selectFirst();
        menu.setPrefWidth(240);

        VBox panel = new VBox(16, sectionTitle("Principal"), buildActions());
        panel.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(panel, Priority.ALWAYS);

        HBox content = new HBox(18, menu, panel);
        content.setPadding(new Insets(18));
        return content;
    }

    /**
     * Cria as ações principais da tela.
     *
     * Monta o botão de abertura do chat, define-o como botão padrão da tela e
     * associa seu evento ao callback recebido no construtor.
     *
     * @return nó JavaFX contendo os controles de ação
     */
    private Node buildActions() {
        Button open = new Button("Abrir chat");
        open.setDefaultButton(true);
        open.setOnAction(event -> openChat.run());

        HBox actions = new HBox(12, open);
        actions.setAlignment(Pos.CENTER_LEFT);
        return actions;
    }

    /**
     * Cria um rótulo de seção.
     *
     * Centraliza a construção de títulos simples usados pela tela, facilitando
     * futuras alterações de comportamento ou estrutura sem duplicar criação de
     * componentes.
     *
     * @param text texto que será exibido no rótulo
     * @return rótulo JavaFX configurado com o texto informado
     */
    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        return label;
    }
}
