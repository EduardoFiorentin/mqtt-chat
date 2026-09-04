#include <ftxui/ftxui.hpp>

using namespace ftxui;

int main() {
    std::string message;

    auto input = Input(
        &message,
        "Digite alguma coisa..."
    );

    auto renderer = Renderer(input, [&] {
        return vbox({
            text("mqtt-chat") | bold,
            separator(),
            input->Render(),
            separator(),
            text("Você digitou: " + message),
        })
        | border;
    });

    auto app = App::Fullscreen();

    app.Loop(renderer);

    return 0;
}