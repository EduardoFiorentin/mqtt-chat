#pragma once

#include <ftxui/ftxui.hpp>

#include <string>
#include <vector>

#include "../../model/chat_model.hpp"
#include "base_screen.hpp"

class ChatScreen : public BaseScreen {
public:
    explicit ChatScreen(ChatModel& model);

protected:
    ftxui::Element renderContent() override;
    ftxui::Component contentComponent() override;

private:
    ftxui::Element renderSidebar();
    ftxui::Element renderMessages();

    void sendMessage();

private:
    ChatModel& model_;

    int selected_conversation_ = 0;
    std::string input_text_;

    std::vector<std::string> conversation_names_;

    ftxui::Component conversation_menu_;
    ftxui::Component message_input_;
    ftxui::Component container_;
};
