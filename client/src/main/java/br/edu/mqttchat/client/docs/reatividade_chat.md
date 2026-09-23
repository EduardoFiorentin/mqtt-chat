**1. Fonte de Dados Observável (ObservableList)**
No arquivo `ConversationModel.java`, a lista de mensagens é declarada e exposta como uma coleção observável para permitir que a interface reaja às suas mutações.

```java
private final ObservableList<MessageModel> messages = FXCollections.observableArrayList();

public ObservableList<MessageModel> messages() {
    return messages;
}

```

**2. Despacho para a Thread da UI (Thread Safety para Push)**
No arquivo `ChatService.java`, a inclusão da mensagem na lista é envelopada para rodar exclusivamente na Application Thread do JavaFX, garantindo segurança ao receber chamadas assíncronas de redes.

```java
public void addMessage(ConversationModel conversation, String text) {
    final MessageModel message = new MessageModel(text);
    Platform.runLater(() -> conversation.addMessage(message));
}

```

**3. Listener de Rolagem Automática (Auto-Scroll)**
No arquivo `ChatPanel.java`, um `ListChangeListener` é instanciado para iterar sobre as mudanças, verificar se mensagens foram adicionadas (`wasAdded()`) e rolar a `messageList` para o último índice.

```java
private final ListChangeListener<MessageModel> autoScrollListener = change -> {
    while (change.next()) {
        if (change.wasAdded()) {
            final int lastIndex = messageList.getItems().size() - 1;
            if (lastIndex >= 0) {
                messageList.scrollTo(lastIndex);
            }
        }
    }
};

```

**4. Data Binding Direto e Gerenciamento de Ciclo de Vida do Listener**
Dentro do método `configureConversationList()` no `ChatPanel.java`, ocorre o monitoramento reativo da seleção atual.

* A implementação previne vazamentos de memória removendo o `autoScrollListener` da conversa anterior.


* A lista visual e os dados são sincronizados sem cópias utilizando a chamada nativa `setItems(selected.messages())`.


* O listener de rolagem é finalmente atrelado apenas às mensagens da conversa em foco.



```java
conversationList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
    if (oldValue != null) {
        oldValue.messages().removeListener(autoScrollListener);
    }

    if (selected == null) {
        conversationTitle.setText("");
        messageList.setItems(FXCollections.emptyObservableList());
        return;
    }

    conversationTitle.setText(selected.name());
    messageList.setItems(selected.messages());
    selected.messages().addListener(autoScrollListener);
});

```

**5. Envio Desacoplado da Renderização**
O método `sendMessage()` no `ChatPanel.java` valida o formulário e entrega os dados para o `ChatService`, contando que a lista visual reagirá autonomamente à alteração observável.

* A interface não utiliza sincronização imperativa após adicionar a mensagem.


* O campo de texto é limpo logo em seguida.



```java
private void sendMessage() {
    final ConversationModel selected = conversationList.getSelectionModel().getSelectedItem();
    final String text = messageInput.getText().trim();
    if (selected == null || text.isEmpty()) {
        return;
    }

    service.addMessage(selected, text);
    messageInput.clear();
}

```
