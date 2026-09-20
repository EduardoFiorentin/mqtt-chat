package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.service.ChatService;
import br.edu.mqttchat.client.ui.screens.BaseScreen;
import br.edu.mqttchat.client.ui.screens.MainScreen;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Controla a navegação entre as telas do cliente.
 *
 * Esta classe mantém uma única {@link Scene} associada ao {@link Stage} principal
 * e troca apenas o nó raiz da cena quando a aplicação precisa exibir uma tela
 * principal diferente. Isso concentra a lógica de navegação em um ponto simples,
 * evitando que cada tela precise conhecer detalhes da janela JavaFX.
 *
 * @see MainScreen
 * @see BaseScreen
 * @since 0.1.0
 */
public final class SceneNavigator {
    private final ChatService chatModel;
    private final Scene scene;

    /**
     * Cria o navegador da aplicação.
     *
     * Recebe a janela principal e o modelo compartilhado do chat, cria a cena
     * base com dimensões iniciais e configura propriedades gerais do palco, como
     * título, tamanho mínimo e a cena ativa.
     *
     * @param stage janela principal fornecida pelo JavaFX
     * @param chatModel modelo de dados compartilhado pelas telas do cliente
     */
    public SceneNavigator(Stage stage, ChatService chatModel) {
        this.chatModel = chatModel;
        this.scene = new Scene(new StackPane(), 980, 640);

        stage.setTitle("mqtt-chat");
        stage.setMinWidth(820);
        stage.setMinHeight(560);
        stage.setScene(scene);
    }

    /**
     * Exibe a tela principal.
     *
     * Instancia uma {@link MainScreen} com o modelo compartilhado e delega a troca
     * visual para {@link #setScreen(BaseScreen)}.
     *
     * @see MainScreen
     */
    public void showMain() {
        setScreen(new MainScreen(chatModel));
    }

    /**
     * Substitui o conteúdo atual da cena.
     *
     * Obtém o nó raiz produzido pela tela informada e o define como raiz da
     * {@link Scene}. A janela permanece a mesma; apenas a árvore de componentes
     * visuais é alterada.
     *
     * @param screen tela que deve ocupar a cena principal
     */
    private void setScreen(BaseScreen screen) {
        scene.setRoot(screen.view());
    }
}
