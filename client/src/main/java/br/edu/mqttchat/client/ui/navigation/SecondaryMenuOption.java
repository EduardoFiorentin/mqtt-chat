package br.edu.mqttchat.client.ui.navigation;

/**
 * Representa uma opção do menu secundário.
 *
 * Cada valor descreve uma visualização específica dentro de uma opção geral do
 * menu principal. O enum mantém o texto de apresentação junto da opção para que
 * a tela consiga renderizar menus sem conhecer detalhes de formatação.
 *
 * @see PrimaryMenuOption
 * @since 0.1.0
 */
public enum SecondaryMenuOption {
    CHATS("Chats"),
    RECEIVED_REQUESTS("Solicitações recebidas"),
    SENT_REQUESTS("Solicitações enviadas"),
    ALL_GROUPS("Todos os grupos"),
    CREATE_GROUP("Criar grupo");

    private final String label;

    /**
     * Cria uma opção de menu secundário.
     *
     * Recebe o texto exibido no segundo menu lateral. O nome do enum permanece
     * voltado ao código, enquanto o rótulo permanece voltado à interface.
     *
     * @param label texto visível do item de menu
     */
    SecondaryMenuOption(String label) {
        this.label = label;
    }

    /**
     * Retorna o texto exibido no menu.
     *
     * A interface usa este valor para apresentar uma descrição humana da opção
     * sem depender do nome técnico definido no enum.
     *
     * @return texto visível do item de menu
     */
    public String label() {
        return label;
    }

    /**
     * Retorna o rótulo visível da opção.
     *
     * O JavaFX usa este método por padrão ao renderizar itens em listas simples,
     * então sobrescrevê-lo mantém a apresentação correta sem célula customizada.
     *
     * @return texto exibido para o usuário
     */
    @Override
    public String toString() {
        return label;
    }
}
