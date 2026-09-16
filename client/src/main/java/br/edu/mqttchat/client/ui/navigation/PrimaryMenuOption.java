package br.edu.mqttchat.client.ui.navigation;

import java.util.List;

/**
 * Representa uma opção do menu geral.
 *
 * Cada valor deste enum descreve uma área principal da aplicação e, quando
 * necessário, informa quais opções devem aparecer no menu secundário. A
 * associação fica concentrada aqui para facilitar a inclusão de novas áreas sem
 * espalhar regras de navegação pela interface.
 *
 * @see SecondaryMenuOption
 * @since 0.1.0
 */
public enum PrimaryMenuOption {
    USERS("Usuários"),
    CONTACTS(
            "Contatos",
            SecondaryMenuOption.CHATS,
            SecondaryMenuOption.RECEIVED_REQUESTS,
            SecondaryMenuOption.SENT_REQUESTS
    ),
    GROUPS(
            "Grupos",
            SecondaryMenuOption.ALL_GROUPS,
            SecondaryMenuOption.CREATE_GROUP
    );

    private final String label;
    private final List<SecondaryMenuOption> secondaryOptions;

    /**
     * Cria uma opção de menu geral.
     *
     * Recebe o texto que será exibido na interface e a lista de opções
     * secundárias associadas a esta área. Quando nenhuma opção secundária é
     * informada, o menu secundário permanece vazio para este item.
     *
     * @param label texto exibido no menu geral
     * @param secondaryOptions opções secundárias ligadas ao item geral
     */
    PrimaryMenuOption(String label, SecondaryMenuOption... secondaryOptions) {
        this.label = label;
        this.secondaryOptions = List.of(secondaryOptions);
    }

    /**
     * Retorna o texto exibido no menu.
     *
     * O rótulo separa a apresentação do nome técnico do enum, permitindo manter
     * nomes internos estáveis mesmo que o texto de tela seja ajustado.
     *
     * @return texto visível do item de menu
     */
    public String label() {
        return label;
    }

    /**
     * Retorna as opções secundárias deste item.
     *
     * A lista define o conteúdo do segundo menu lateral quando esta opção geral
     * está selecionada. Ela é imutável por ser criada a partir de {@link List}.
     *
     * @return opções exibidas no menu secundário
     */
    public List<SecondaryMenuOption> secondaryOptions() {
        return secondaryOptions;
    }

    /**
     * Retorna o rótulo visível da opção.
     *
     * O JavaFX usa este método por padrão ao renderizar itens em listas simples,
     * então sobrescrevê-lo evita a necessidade de uma célula customizada apenas
     * para apresentar texto amigável.
     *
     * @return texto exibido para o usuário
     */
    @Override
    public String toString() {
        return label;
    }
}
