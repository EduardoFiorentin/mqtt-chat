package br.edu.mqttchat.client.ui;

import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.scene.control.Alert;

/** Apresenta falhas sem expor detalhes técnicos ou abrir vários diálogos simultâneos. */
public final class Feedback {
    private static Alert current;

    private Feedback() { }

    public static void error(String title, Throwable failure) {
        while (failure instanceof CompletionException && failure.getCause() != null) {
            failure = failure.getCause();
        }
        String message = failure instanceof IllegalStateException || failure instanceof IllegalArgumentException
            ? failure.getMessage() : "Não foi possível concluir esta operação. Tente novamente.";
        error(title, message);
    }

    public static void error(String title, String message) {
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
