
#include "entry_screen.hpp"

using namespace ftxui;

EntryScreen::EntryScreen() {
    starting_ = true;
    this->startup();
    starting_ = false;
}

bool EntryScreen::startup() {
    
    // Start estrutura menu
    menu_ = Menu(&options_string_, &selected_menu_opt_);
    container_ = menu_;

    return true;
}

Component EntryScreen::contentComponent() {
    return container_;
}

Element EntryScreen::renderContent() {
    return vbox({
        text(" Principal ") | bold,
        separator(),
        menu_->Render() | flex,
    })
    | border
    | size(WIDTH, EQUAL, 25);
}
