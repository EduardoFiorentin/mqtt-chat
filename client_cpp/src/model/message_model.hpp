#pragma once 

#include <string>
#include <vector>

class Message {
private:
    std::string text_;

public: 

    Message(std::string t) : text_(t) {}

    std::string text() const {
        return text_;
    }
};
