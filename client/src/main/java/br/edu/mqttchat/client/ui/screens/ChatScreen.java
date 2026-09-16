package br.edu.mqttchat.client.ui.screens;

import br.edu.mqttchat.client.model.ChatModel;
import br.edu.mqttchat.client.model.Conversation;
import br.edu.mqttchat.client.model.Message;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Exibe a tela principal de conversa.
 *
 * A tela combina a lista de conversas, o histórico de mensagens da conversa
 * selecionada e o campo de composição. Ela usa o {@link ChatModel} para ler e
 * atualizar os dados exibidos, mantendo a navegação de saída em um callback.
 *
 * @see ChatModel
 * @see Conversation
 * @see Message
 * @since 0.1.0
 */
public final class ChatScreen extends BaseScreen {
    private static final DateTimeFormatter MESSAGE_TIME = DateTimeFormatter.ofPattern("HH:mm")
            .withZone(ZoneId.systemDefault());

    private final ChatModel model;
    private final Runnable backToEntry;
    private final ListView<Conversation> conversationList;
    private final ListView<Message> messageList = new ListView<>();
    private final TextField messageInput = new TextField();

    /**
     * Cria a tela de chat.
     *
     * Recebe o modelo de dados que será exibido e a ação de retorno para a tela
     * inicial. Durante a criação, prepara as listas de conversas e mensagens para
     * mostrar os itens com células customizadas.
     *
     * @param model modelo que fornece conversas e recebe novas mensagens
     * @param backToEntry ação chamada para voltar à tela inicial
     */
    public ChatScreen(ChatModel model, Runnable backToEntry) {
        this.model = model;
        this.backToEntry = backToEntry;
        this.conversationList = new ListView<>(FXCollections.observableArrayList(model.conversations()));

        configureConversationList();
        configureMessageList();
    }

    /**
     * Renderiza o conteúdo completo do chat.
     *
     * Organiza a tela em três regiões: barra lateral de conversas, área central de
     * mensagens e compositor inferior. O resultado é colocado na área central
     * definida por {@link BaseScreen}.
     *
     * @return nó JavaFX com a estrutura visual do chat
     * @see BaseScreen#renderContent()
     */
    @Override
    protected Node renderContent() {
        BorderPane chat = new BorderPane();
        chat.setLeft(renderSidebar());
        chat.setCenter(renderMessages());
        chat.setBottom(renderComposer());
        BorderPane.setMargin(chat.getBottom(), new Insets(12, 18, 18, 18));
        return chat;
    }

    /**
     * Renderiza a barra lateral de conversas.
     *
     * Cria o título da seção, reaproveita a lista de conversas configurada no
     * construtor e adiciona o botão que aciona o retorno para a tela inicial.
     *
     * @return nó JavaFX que representa a barra lateral
     */
    private Node renderSidebar() {
        Label title = new Label("Conversas");

        Button disconnect = new Button("Sair");
        disconnect.setOnAction(event -> backToEntry.run());

        VBox sidebar = new VBox(12, title, conversationList, disconnect);
        sidebar.setPadding(new Insets(18));
        sidebar.setPrefWidth(260);
        VBox.setVgrow(conversationList, Priority.ALWAYS);
        return sidebar;
    }

    /**
     * Renderiza a área de mensagens.
     *
     * Mantém o título sincronizado com a conversa selecionada, atualiza o histórico
     * sempre que a seleção muda e prepara a lista que exibirá cada mensagem.
     *
     * @return nó JavaFX com título da conversa e lista de mensagens
     */
    private Node renderMessages() {
        Label title = new Label();

        conversationList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            title.setText(selected == null ? "" : selected.name());
            refreshMessages(selected);
        });

        Conversation selected = conversationList.getSelectionModel().getSelectedItem();
        if (selected != null) {
            title.setText(selected.name());
            refreshMessages(selected);
        }

        VBox content = new VBox(10, title, messageList);
        content.setPadding(new Insets(18, 18, 0, 18));
        VBox.setVgrow(messageList, Priority.ALWAYS);
        return content;
    }

    /**
     * Renderiza o compositor de mensagens.
     *
     * Configura o campo de texto para enviar com Enter, cria o botão de envio e
     * organiza ambos em uma linha que cresce junto com a largura disponível.
     *
     * @return nó JavaFX com campo de texto e botão de envio
     */
    private Node renderComposer() {
        messageInput.setPromptText("Digite uma mensagem...");
        messageInput.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                sendMessage();
            }
        });

        Button send = new Button("Enviar");
        send.setOnAction(event -> sendMessage());

        HBox composer = new HBox(12, messageInput, send);
        composer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(messageInput, Priority.ALWAYS);
        return composer;
    }

    /**
     * Configura a lista de conversas.
     *
     * Seleciona a primeira conversa como padrão e define uma fábrica de células
     * que exibe apenas o nome de cada conversa, mantendo a renderização da lista
     * simples e previsível.
     */
    private void configureConversationList() {
        conversationList.getSelectionModel().selectFirst();
        conversationList.setCellFactory(list -> new ListCell<>() {
            /**
             * Atualiza a célula de conversa.
             *
             * O JavaFX chama este método ao reutilizar células da lista. Quando a
             * célula está vazia, o texto é limpo; quando há conversa, o nome dela
             * passa a ser exibido.
             *
             * @param conversation conversa associada à célula atual
             * @param empty indica se a célula está vazia
             */
            @Override
            protected void updateItem(Conversation conversation, boolean empty) {
                super.updateItem(conversation, empty);
                if (empty || conversation == null) {
                    setText(null);
                    return;
                }
                setText(conversation.name());
            }
        });
    }

    /**
     * Configura a lista de mensagens.
     *
     * Define o texto mostrado quando não há mensagens e cria uma fábrica de
     * células que monta a representação visual de cada mensagem com horário e
     * conteúdo textual.
     */
    private void configureMessageList() {
        messageList.setPlaceholder(new Label("Nenhuma mensagem ainda."));
        messageList.setCellFactory(list -> new ListCell<>() {
            /**
             * Atualiza a célula de mensagem.
             *
             * O JavaFX chama este método quando uma célula precisa representar uma
             * mensagem diferente. A implementação limpa células vazias e monta um
             * bloco com horário e texto para mensagens válidas.
             *
             * @param message mensagem associada à célula atual
             * @param empty indica se a célula está vazia
             */
            @Override
            protected void updateItem(Message message, boolean empty) {
                super.updateItem(message, empty);
                if (empty || message == null) {
                    setGraphic(null);
                    return;
                }

                Label meta = new Label(MESSAGE_TIME.format(message.createdAt()));

                Label text = new Label(message.text());
                text.setWrapText(true);

                VBox bubble = new VBox(4, meta, text);

                setText(null);
                setGraphic(bubble);
            }
        });
    }

    /**
     * Envia a mensagem digitada.
     *
     * Lê a conversa selecionada e o texto do campo de entrada. Caso ambos sejam
     * válidos, delega a criação da mensagem ao modelo, atualiza a lista exibida e
     * limpa o campo para a próxima digitação.
     */
    private void sendMessage() {
        Conversation selected = conversationList.getSelectionModel().getSelectedItem();
        String text = messageInput.getText().trim();
        if (selected == null || text.isEmpty()) {
            return;
        }

        model.addMessage(selected, text);
        refreshMessages(selected);
        messageInput.clear();
    }

    /**
     * Atualiza as mensagens exibidas.
     *
     * Sincroniza a lista visual com o histórico da conversa informada. Quando não
     * há conversa selecionada, a lista é limpa; quando há mensagens, a visualização
     * rola até o item mais recente.
     *
     * @param conversation conversa cujas mensagens devem ser exibidas
     */
    private void refreshMessages(Conversation conversation) {
        if (conversation == null) {
            messageList.getItems().clear();
            return;
        }

        messageList.getItems().setAll(conversation.messages());
        int lastIndex = messageList.getItems().size() - 1;
        if (lastIndex >= 0) {
            messageList.scrollTo(lastIndex);
        }
    }
}
