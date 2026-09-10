#pragma once

#include "base_screen.hpp"
#include <ftxui/ftxui.hpp>
#include <vector>

class EntryScreen: public BaseScreen {
public: 
    explicit EntryScreen();

    bool startup();


protected:
    ftxui::Element renderContent() override;
    ftxui::Component contentComponent() override;

private:
    bool starting_ = true;
    int selected_menu_opt_ = 0;


    // componentes
    ftxui::Component menu_;
    ftxui::Component container_;
    std::vector<std::string> options_string_ = {
        "Opção A",
        "Opção B",
        "Opção C",
        "Opção D",
    }; 
};