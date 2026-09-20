package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.service.ChatService;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Inicia o cliente desktop do mqtt-chat.
 *
 * Esta classe é o ponto de entrada JavaFX da aplicação. Ela cria o modelo de
 * dados inicial, prepara o navegador de telas e exibe a primeira janela para o
 * usuário interagir com o cliente.
 *
 * @see Application
 * @see SceneNavigator
 * @see ChatService
 * @since 0.1.0
 */
public final class MqttChatClientApp extends Application {
    /**
     * Monta a janela principal da aplicação.
     *
     * O JavaFX chama este método depois de inicializar o runtime gráfico. A
     * implementação cria um {@link ChatService}, conecta esse modelo ao
     * {@link SceneNavigator}, posiciona a tela principal e exibe o {@link Stage}.
     *
     * @param stage janela principal criada pelo JavaFX para a aplicação
     * @see SceneNavigator#showMain()
     */
    @Override
    public void start(Stage stage) {
        ChatService chatModel = new ChatService();

        SceneNavigator navigator = new SceneNavigator(stage, chatModel);
        navigator.showMain();
        stage.show();
    }

    /**
     * Executa a aplicação pela linha de comando.
     *
     * Encaminha os argumentos recebidos para {@link Application#launch(String...)}
     * para que o JavaFX inicialize o ciclo de vida da aplicação e chame
     * {@link #start(Stage)} no momento apropriado.
     *
     * @param args argumentos informados ao iniciar o programa
     */
    public static void main(String[] args) {
        launch(args);
    }
}
