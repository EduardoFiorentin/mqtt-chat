package br.edu.mqttchat.client.service;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;

/** 
 * Representa o estado de conexão com broker dentro do cliente 
 */
public final class ConnectionService {
    
    // ReadOnlyWrappers servem para manter o controle do valor dentro do service, ao mesmo tempo que
    // permitem expor a propriedade read-only de forma que outros componentes possam registrar listners
    // No caso do status, SceneNavigator registra um bind para acompanhar alterações do valor e 
    // refleti-lo de forma reativa em tela
    private final ReadOnlyBooleanWrapper connected = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyStringWrapper status = new ReadOnlyStringWrapper("Escolha um usuário para conectar.");
    // mensagem exibida no canto inferior da tela

    public ReadOnlyBooleanProperty connectedProperty() {
        return connected.getReadOnlyProperty();
    }

    public ReadOnlyStringProperty statusProperty() {
        return status.getReadOnlyProperty();
    }

    public void update(boolean online, String message) {
        
        // Operações que causem alteração de valores exibidos em tela
        // devem acontecer dentro da thread FX
        // Aqui, é verificado pois as solicitações podem vir de threads de usuário, 
        // MQTT ou da própria FX
        Runnable update = () -> {
            connected.set(online);
            status.set(message);
        }; 

        if (Platform.isFxApplicationThread()) update.run();
        else Platform.runLater(update);
    }
}
