#pragma once

#include <cstddef>
#include <string>
#include <utility>
#include <vector>

#include "conversation_model.hpp"

class ChatModel {
public:
    const std::vector<Conversation>& conversations() const {
        return conversations_;
    }

    // usado size_t para indicar índice 
    // pode haver um overload futuramente para acesso pelo nome ou id da pessoa

    void addMessage(std::size_t conversation, std::string text) {
        conversations_[conversation].messages.push_back(Message(text));
    }

private:
    std::vector<Conversation> conversations_ = {
        {"João", {}},
        {"Maria", {}},
        {"Grupo MQTT", {}},
    };
};
