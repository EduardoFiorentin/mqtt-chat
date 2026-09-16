package br.edu.mqttchat.client.ui.screens;

import br.edu.mqttchat.client.ui.navigation.MenuSelection;
import br.edu.mqttchat.client.ui.navigation.PrimaryMenuOption;
import br.edu.mqttchat.client.ui.navigation.SecondaryMenuOption;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * Define a estrutura comum das telas.
 *
 * A classe monta um contêiner base com cabeçalho fixo, menu geral, menu
 * secundário e uma área central fornecida pelas subclasses. Esse contrato evita
 * repetição entre telas e mantém a navegação trabalhando sempre com um
 * {@link Parent} pronto para ser colocado na cena.
 *
 * @see Parent
 * @see Node
 * @see MenuSelection
 * @since 0.1.0
 */
public abstract class BaseScreen {
    /**
     * Monta a visualização completa da tela.
     *
     * Cria o contêiner principal, adiciona o cabeçalho comum e monta o corpo com
     * dois menus laterais à esquerda e uma área central reativa à seleção atual.
     *
     * @return nó raiz que representa a tela completa
     */
    public final Parent view() {
        BorderPane shell = new BorderPane();
        shell.setTop(renderHeader());
        shell.setCenter(renderBody());
        return shell;
    }

    /**
     * Renderiza o conteúdo específico da seleção atual.
     *
     * Subclasses implementam este método para fornecer a parte central da
     * interface de acordo com a opção geral e, quando existir, a opção secundária
     * selecionada pelo usuário.
     *
     * @param selection seleção atual dos menus laterais
     * @return nó JavaFX que ocupa a área central da tela
     */
    protected abstract Node renderContent(MenuSelection selection);

    /**
     * Renderiza o cabeçalho comum.
     *
     * Cria uma linha simples com o título da aplicação e um espaçador expansível.
     * O cabeçalho é usado por todas as telas derivadas de {@link BaseScreen}.
     *
     * @return nó JavaFX que representa o cabeçalho da tela
     */
    private Node renderHeader() {
        Label title = new Label("Chat MQTT");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(title, spacer);
        header.setPadding(new Insets(12, 18, 12, 18));
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    /**
     * Renderiza o corpo comum da tela.
     *
     * Cria o menu geral, o menu secundário e a área central. Também registra os
     * listeners responsáveis por atualizar submenu e conteúdo conforme o usuário
     * altera a seleção.
     *
     * @return nó JavaFX com menus laterais e área central
     */
    private Node renderBody() {
        ListView<PrimaryMenuOption> primaryMenu = new ListView<>(
                FXCollections.observableArrayList(PrimaryMenuOption.values())
        );
        primaryMenu.setPrefWidth(160);

        ListView<SecondaryMenuOption> secondaryMenu = new ListView<>();
        secondaryMenu.setPrefWidth(220);
        secondaryMenu.setPlaceholder(new Label("Sem opções"));

        StackPane contentArea = new StackPane();
        contentArea.setPadding(new Insets(18));
        contentArea.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(contentArea, Priority.ALWAYS);

        configurePrimaryMenu(primaryMenu, secondaryMenu, contentArea);
        configureSecondaryMenu(primaryMenu, secondaryMenu, contentArea);
        primaryMenu.getSelectionModel().selectFirst();

        HBox body = new HBox(primaryMenu, secondaryMenu, contentArea);
        return body;
    }

    /**
     * Configura o menu geral.
     *
     * Observa a seleção do primeiro menu lateral e troca as opções disponíveis no
     * menu secundário. Quando a opção geral não possui submenu, a área central é
     * atualizada diretamente com a seleção geral.
     *
     * @param primaryMenu menu de opções gerais
     * @param secondaryMenu menu de opções específicas
     * @param contentArea área central que recebe o conteúdo renderizado
     */
    private void configurePrimaryMenu(
            ListView<PrimaryMenuOption> primaryMenu,
            ListView<SecondaryMenuOption> secondaryMenu,
            StackPane contentArea
    ) {
        primaryMenu.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            if (selected == null) {
                secondaryMenu.getItems().clear();
                contentArea.getChildren().clear();
                return;
            }

            secondaryMenu.getSelectionModel().clearSelection();
            secondaryMenu.getItems().setAll(selected.secondaryOptions());
            if (selected.secondaryOptions().isEmpty()) {
                showContent(contentArea, MenuSelection.withoutSecondary(selected));
                return;
            }

            secondaryMenu.getSelectionModel().selectFirst();
        });
    }

    /**
     * Configura o menu secundário.
     *
     * Observa a seleção do segundo menu lateral e renderiza o conteúdo central
     * para a combinação formada pela opção geral atual e pela opção específica
     * selecionada.
     *
     * @param primaryMenu menu de opções gerais
     * @param secondaryMenu menu de opções específicas
     * @param contentArea área central que recebe o conteúdo renderizado
     */
    private void configureSecondaryMenu(
            ListView<PrimaryMenuOption> primaryMenu,
            ListView<SecondaryMenuOption> secondaryMenu,
            StackPane contentArea
    ) {
        secondaryMenu.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            PrimaryMenuOption primary = primaryMenu.getSelectionModel().getSelectedItem();
            if (primary == null || selected == null) {
                return;
            }

            showContent(contentArea, MenuSelection.withSecondary(primary, selected));
        });
    }

    /**
     * Mostra o conteúdo correspondente à seleção.
     *
     * Solicita à subclasse o nó central apropriado e substitui o conteúdo atual da
     * área central por esse novo nó. A casca da tela e os menus permanecem
     * preservados.
     *
     * @param contentArea área central que recebe o conteúdo renderizado
     * @param selection seleção usada para decidir o conteúdo
     */
    private void showContent(StackPane contentArea, MenuSelection selection) {
        contentArea.getChildren().setAll(renderContent(selection));
    }
}
