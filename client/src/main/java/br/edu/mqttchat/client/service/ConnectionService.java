package br.edu.mqttchat.client.service;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;

/** Estado de conexão apresentado ao usuário, sem dependência do protocolo. */
public final class ConnectionService {
    private final ReadOnlyBooleanWrapper connected = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyStringWrapper status = new ReadOnlyStringWrapper("Escolha um usuário para conectar.");

    public ReadOnlyBooleanProperty connectedProperty() {
        return connected.getReadOnlyProperty();
    }

    public ReadOnlyStringProperty statusProperty() {
        return status.getReadOnlyProperty();
    }

    public void update(boolean online, String message) {
        Runnable update = () -> {
            connected.set(online);
            status.set(message);
        };
        if (Platform.isFxApplicationThread()) update.run();
        else Platform.runLater(update);
    }
}
