package br.edu.mqttchat.client.ui.panels;

import javafx.scene.Node;

/**
 * Define o contrato mínimo dos painéis exibidos na área central da aplicação.
 *
 * Cada implementação mantém sua própria árvore de componentes e fornece um nó
 * raiz pronto para ser inserido em uma tela. O contrato não determina regras de
 * negócio nem ciclo de vida; essas responsabilidades permanecem nos serviços e
 * no componente responsável pela navegação.
 *
 * @since 0.1.0
 */
public interface Panel {
    /**
     * Retorna o nó raiz do painel.
     *
     * Implementações devem reutilizar a mesma instância para preservar o estado
     * visual quando o usuário alternar entre as opções de navegação.
     *
     * @return nó JavaFX que representa o painel
     */
    Node view();
}
