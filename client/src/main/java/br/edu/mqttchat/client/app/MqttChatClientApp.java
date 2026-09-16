package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.model.ChatModel;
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
 * @see ChatModel
 * @since 0.1.0
 */
public final class MqttChatClientApp extends Application {
    /**
     * Monta a janela principal da aplicação.
     *
     * O JavaFX chama este método depois de inicializar o runtime gráfico. A
     * implementação cria um {@link ChatModel}, conecta esse modelo ao
     * {@link SceneNavigator}, posiciona a tela inicial e exibe o {@link Stage}.
     *
     * @param stage janela principal criada pelo JavaFX para a aplicação
     * @see SceneNavigator#showEntry()
     */
    @Override
    public void start(Stage stage) {

        /*
        Stage - equivalente à janela do SO
        objeto usado para comunicação com a camada inferior do JavaFX

        Stage        - janela
        Scene        - conteúdo da janela
        root Node    - nodo principal
        Node         - formam uma árvore de nodos que montam os componentes 

        A lógica seguida é: 
        - Criar uma cena principal que vai para dentro do Stage (SceneNavigator)
        - Alterar os componentes da cena criada (evita criar uma janela nova ao mudar de tela)
            - A troca acontece apenas mudando o root Node na Cena
        
        Existe um set dentro de SceneNavigator para cada tela possível. 
        Usamos eles para fazer a troca entre cenas. 
        */

        ChatModel chatModel = new ChatModel();

        SceneNavigator navigator = new SceneNavigator(stage, chatModel);
        navigator.showEntry();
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
