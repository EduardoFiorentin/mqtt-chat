#pragma once

#include <string>
#include <vector>
#include "message_model.hpp"

struct Conversation {
    std::string name;
    std::vector<Message> messages;
};