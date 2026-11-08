package br.edu.mqttchat.client.ui;

import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.scene.control.Alert;

/** 
 * Apresenta falhas de sistema 
*/
public final class Feedback {
    private static Alert current;

    private Feedback() { }

    /**
     * Recebe uma exceção, extrai mensagem e exibe popup com mensagem de erro
     */
    public static void error(String title, Throwable failure) {

        // quando se usa operação assíncrona, o java pode encapsular a exceção que ocorreu dentro
        // de CompletionException - while desencapsula e pega a mensagem de erro original
        while (failure instanceof CompletionException && failure.getCause() != null) {
            failure = failure.getCause();
        }

        String message = failure instanceof IllegalStateException || failure instanceof IllegalArgumentException ? 
        failure.getMessage() : "Não foi possível concluir esta operação.";
        
        error(title, message);
    }

    /**
     * Cria um popup na tela com o erro
     */
    public static void error(String title, String message) {
        // garante criação na thread FX 
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> error(title, message));
            return;
        }

        if (current != null && current.isShowing()) return;
        
        current = new Alert(Alert.AlertType.WARNING);
        current.setTitle("Chat MQTT");
        current.setHeaderText(title);
        current.setContentText(message);
        current.getDialogPane().setMinWidth(440);
        current.setOnHidden(event -> current = null);
        current.show();
    }
}
