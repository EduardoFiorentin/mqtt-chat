#include <ftxui/ftxui.hpp>

#include "model/chat_model.hpp"
#include "ui/screens/chat_screen.hpp"

int main() {
    ChatModel model;
    ChatScreen chat(model);

    auto app = ftxui::App::Fullscreen();

    app.Loop(chat.component());
}