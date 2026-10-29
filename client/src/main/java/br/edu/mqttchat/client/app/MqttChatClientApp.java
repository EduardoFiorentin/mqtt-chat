package br.edu.mqttchat.client.app;

import java.io.File;

import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Inicia o cliente desktop do mqtt-chat.
 *
 * Esta classe é o ponto de entrada JavaFX da aplicação. A composição dos
 * serviços e da infraestrutura de comunicação fica em {@link App}; aqui são
 * controlados apenas o ciclo de vida do JavaFX e a janela principal.
 *
 * @see Application
 * @see SceneNavigator
 * @since 0.1.0
 */
public final class MqttChatClientApp extends Application {
    private App app;

    
    /**
     * Monta a janela principal da aplicação.
     *
     * O JavaFX chama este método depois de inicializar o runtime gráfico. A
     * implementação conecta os serviços da {@link App} ao
     * {@link SceneNavigator}, posiciona a tela principal e exibe o {@link Stage}.
     *
     * @param stage janela principal criada pelo JavaFX para a aplicação
     * @see SceneNavigator#showUserSelection()
     */
    @Override
    public void init() {
        app = new App();
        app.runBeforeUserLogin();   // roda comandos antes de carregar a tela de seleção de usuários
    }

    @Override
    public void start(Stage stage) {
        final SceneNavigator navigator = new SceneNavigator(
            stage,
            app.chatService(),
            app.userService(),
            app.requestsService(),
            app.groupService()
            // app::requestGroupJoin
        );
        navigator.showUserSelection(() -> {
            app.runAfterUserLogin();
            navigator.showMain();
        });
        stage.show();
    }

    @Override
    public void stop() {
        if (app != null) {
            app.stop();
        }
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
    // public static void main(String[] args) {
    //     File arquivo = new File("/home/eduardo/projetos/mqtt-chat/client/src/main/java/br/edu/mqttchat/client/app/dados.txt");
    //     if (arquivo.exists()) {
    //         System.out.println("Arquivo encontrado! Tamanho: " + arquivo.length() + " bytes");
    //     } else {
    //         System.out.println("Arquivo não encontrado.");
    //     }
    // }
}
