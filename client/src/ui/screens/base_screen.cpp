#include "base_screen.hpp"

BaseScreen::BaseScreen() = default;

ftxui::Component BaseScreen::component() {
    return root_;
}

void BaseScreen::build() {
    root_ = ftxui::Renderer(
        contentComponent(),
        [this] {
            return render();
        }
    );
}

ftxui::Element BaseScreen::render() {
    using namespace ftxui;

    auto header =
        hbox({
            text(" mqtt-chat ") | bold,
            filler(),
        })
        | border
        | size(HEIGHT, EQUAL, 3);

    return vbox({
        header,
        renderContent() | flex,
    }) | flex;
}
