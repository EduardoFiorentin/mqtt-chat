package br.edu.mqttchat.client.app;

import br.edu.mqttchat.client.model.ChatModel;
import javafx.application.Application;
import javafx.stage.Stage;

public final class MqttChatClientApp extends Application {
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

    public static void main(String[] args) {
        launch(args);
    }
}
