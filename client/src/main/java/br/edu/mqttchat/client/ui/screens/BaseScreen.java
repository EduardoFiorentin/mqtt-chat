package br.edu.mqttchat.client.ui.screens;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * Define a estrutura comum das telas.
 *
 * A classe monta um contêiner base com cabeçalho fixo e uma área central
 * fornecida pelas subclasses. Esse contrato evita repetição entre telas e
 * mantém a navegação trabalhando sempre com um {@link Parent} pronto para ser
 * colocado na cena.
 *
 * @see Parent
 * @see Node
 * @since 0.1.0
 */
public abstract class BaseScreen {
    /**
     * Monta a visualização completa da tela.
     *
     * Cria o contêiner principal, adiciona o cabeçalho comum e injeta o conteúdo
     * específico retornado pela implementação de {@link #renderContent()}.
     *
     * @return nó raiz que representa a tela completa
     */
    public Parent view() {
        BorderPane shell = new BorderPane();
        shell.setTop(renderHeader());
        shell.setCenter(renderContent());
        return shell;
    }

    /**
     * Renderiza o conteúdo específico da tela.
     *
     * Subclasses implementam este método para fornecer a parte central da
     * interface, enquanto a estrutura comum continua sendo montada por
     * {@link #view()}.
     *
     * @return nó JavaFX que ocupa a área central da tela
     */
    protected abstract Node renderContent();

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
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }
}
