#include "chat_screen.hpp"
#include "../../model/chat_model.hpp"


using namespace ftxui;

namespace {

Element makeMessageBubble(const Message& message) {
    return hbox({
        filler(),
        paragraph(message.text())
            | border
            | size(WIDTH, LESS_THAN, 60),
    });
}

}  // namespace

ChatScreen::ChatScreen(ChatModel& model)
    : model_(model) {

    for (const auto& conversation : model_.conversations()) {
        conversation_names_.push_back(conversation.name);
    }

    conversation_menu_ =
        Menu(&conversation_names_, &selected_conversation_);

    InputOption input_options;
    input_options.on_enter = [this] {
        sendMessage();
    };

    message_input_ =
        Input(
            &input_text_,
            "Digite uma mensagem...",
            input_options
        );


    // OBS: Vertical em container só define a ordem de foco.
    // Ordem de renderização em tela é definida em renderContent()
    container_ =
        Container::Vertical({
            conversation_menu_,
            message_input_,
        });

    build();
}

Element ChatScreen::renderContent() {
    return hbox({
        renderSidebar(),
        vbox({
            renderMessages() | flex,
            hbox({
                text(" > "),
                message_input_->Render() | flex,
            })
            | border
            | size(HEIGHT, EQUAL, 3),
        }) | flex,
    });
}

Component ChatScreen::contentComponent() {
    return container_;
}

Element ChatScreen::renderSidebar() {
    return vbox({
        text(" Conversas ") | bold,
        separator(),
        conversation_menu_->Render() | flex,
    })
    | border
    | size(WIDTH, EQUAL, 25);
}

Element ChatScreen::renderMessages() {
    Elements elements;

    const auto& conversations = model_.conversations();
    if (conversations.empty()) {
        return text("Nenhuma conversa");
    }

    const auto& conversation =
        conversations[static_cast<std::size_t>(selected_conversation_)];

    for (const auto& message : conversation.messages) {
        elements.push_back(makeMessageBubble(message));
    }

    if (elements.empty()) {
        elements.push_back(
            text("Nenhuma mensagem ainda.")
                | dim
                | center
        );
    }

    return vbox(std::move(elements));
}

void ChatScreen::sendMessage() {
    if (input_text_.empty()) {
        return;
    }

    model_.addMessage(
        static_cast<std::size_t>(selected_conversation_),
        input_text_
    );

    input_text_.clear();
}
