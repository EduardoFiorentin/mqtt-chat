#include <ftxui/ftxui.hpp>

#include "model/chat_model.hpp"
#include "ui/screens/chat_screen.hpp"
#include "ui/screens/entry_screen.hpp"

int main() {
    ChatModel model;
    ChatScreen* chat = new ChatScreen(model);
    EntryScreen* entry = new EntryScreen;

    auto app = ftxui::App::Fullscreen();

    app.Loop(entry->component());
}