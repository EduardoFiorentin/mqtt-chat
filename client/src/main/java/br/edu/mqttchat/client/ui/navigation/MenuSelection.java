package br.edu.mqttchat.client.ui.navigation;

import java.util.Objects;
import java.util.Optional;

/**
 * Representa a seleção atual dos menus laterais.
 *
 * O registro combina a opção geral selecionada e, quando existir, a opção
 * específica selecionada no menu secundário. Usar um objeto próprio para isso
 * deixa a comunicação entre a casca da tela e o conteúdo central mais explícita.
 *
 * @param primary opção geral selecionada
 * @param secondary opção secundária selecionada, quando a opção geral possuir uma
 *        opção específica
 * @see PrimaryMenuOption
 * @see SecondaryMenuOption
 * @since 0.1.0
 */
public record MenuSelection(PrimaryMenuOption primary, Optional<SecondaryMenuOption> secondary) {
    /**
     * Cria uma seleção de menu.
     *
     * Garante que a opção geral e o contêiner da opção secundária nunca sejam
     * nulos. Uma seleção sem opção específica deve usar {@link Optional#empty()}.
     *
     * @param primary opção geral selecionada
     * @param secondary opção secundária selecionada ou vazia
     */
    public MenuSelection {
        Objects.requireNonNull(primary, "primary");
        Objects.requireNonNull(secondary, "secondary");
    }

    /**
     * Cria uma seleção sem opção secundária.
     *
     * Deve ser usada por áreas gerais que não possuem submenu, como a opção de
     * usuários. A ausência fica explícita por meio de {@link Optional#empty()}.
     *
     * @param primary opção geral selecionada
     * @return seleção contendo apenas a opção geral
     */
    public static MenuSelection withoutSecondary(PrimaryMenuOption primary) {
        return new MenuSelection(primary, Optional.empty());
    }

    /**
     * Cria uma seleção com opção secundária.
     *
     * Deve ser usada quando uma área geral possui uma opção específica ativa no
     * segundo menu lateral, como chats ou criação de grupos.
     *
     * @param primary opção geral selecionada
     * @param secondary opção secundária selecionada
     * @return seleção contendo opção geral e específica
     */
    public static MenuSelection withSecondary(PrimaryMenuOption primary, SecondaryMenuOption secondary) {
        return new MenuSelection(primary, Optional.of(secondary));
    }
}
