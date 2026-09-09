#pragma once

/*
A lib FTXUI opera em um event loop contínuo. A BaseScreen fornece uma base para construção de telas, de forma que a complexidade do gerenciamento principal do event loop fique isolada.




*/

#include <ftxui/ftxui.hpp>

class BaseScreen {
public:
    // importante colocar 'virtual' no destrutor para garantir que uma classe filha que seja destruída tenha sua memória completamente liberada
    // Usado quando temos ponteiro genérico: 
    // BaseScreen* telaAtual = new ChatScreen(model);
    // Ao limpar a variável alocada sem virtual, o destrutor libera apenas as estruturas listadas no tipo genérico. 
    // 
    // default manda o compilador ter o comportamento normal de destruição
    virtual ~BaseScreen() = default;

    ftxui::Component component();

protected:
    BaseScreen();

    void build();

    // virtual em métodos - equivalente a abstract
    // declara que o método deve ser implementado
    // =0 - transforma o método em função virtual pura 

    /**
     * Define o que e como é desenhado na tela
     * 
     * Retorna um objeto mudo em termos de iteratividade.
     * Tem como único objetivo a organização do que e como os componentes serão desenhados.
     */
    virtual ftxui::Element renderContent() = 0;

    /**
     * Define a interatividade entre os componentes.
     * 
     * Retorna o objeto capaz de detectar e tratar iteratividade com os componentes em tela.
     */
    virtual ftxui::Component contentComponent() = 0;

private:
    ftxui::Element render();

    ftxui::Component root_;
};
