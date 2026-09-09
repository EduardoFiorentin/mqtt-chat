```txt
mqtt-chat-client/
├── CMakeLists.txt
├── Makefile
├── README.md
├── .gitignore
│
├── docs/
│   ├── architecture/
│   └── protocol/
│
├── config/
│
├── src/
│   ├── main.cpp
│   │
│   ├── app/
│   │   ├── bootstrap.hpp
│   │   └── bootstrap.cpp
│   │
│   ├── domain/
│   │   ├── model/
│   │   │   ├── user.hpp
│   │   │   ├── group.hpp
│   │   │   ├── conversation.hpp
│   │   │   ├── chat_message.hpp
│   │   │   └── presence.hpp
│   │   │
│   │   └── types/
│   │       ├── user_id.hpp
│   │       ├── group_id.hpp
│   │       ├── message_id.hpp
│   │       └── conversation_id.hpp
│   │
│   ├── application/
│   │   ├── use_cases/
│   │   │   ├── send_message.hpp
│   │   │   ├── request_conversation.hpp
│   │   │   ├── accept_conversation.hpp
│   │   │   ├── create_group.hpp
│   │   │   └── join_group.hpp
│   │   │
│   │   ├── ports/
│   │   │   ├── messaging_port.hpp
│   │   │   ├── persistence_port.hpp
│   │   │   └── crypto_port.hpp
│   │   │
│   │   └── state/
│   │       ├── user_state.hpp
│   │       ├── conversation_state.hpp
│   │       └── group_state.hpp
│   │
│   ├── protocol/
│   │   ├── messages/
│   │   │   ├── conversation_request.hpp
│   │   │   ├── conversation_accept.hpp
│   │   │   ├── group_join_request.hpp
│   │   │   ├── user_status.hpp
│   │   │   └── chat_payload.hpp
│   │   │
│   │   ├── topics/
│   │   │   ├── topic.hpp
│   │   │   └── topic_resolver.hpp
│   │   │
│   │   ├── codec/
│   │   │   ├── encoder.hpp
│   │   │   └── decoder.hpp
│   │   │
│   │   └── version.hpp
│   │
│   ├── transport/
│   │   └── dispatcher/
│   │       ├── dispatcher.hpp
│   │       ├── dispatcher.cpp
│   │       ├── handler.hpp
│   │       └── handlers/
│   │           ├── conversation_request_handler.hpp
│   │           ├── conversation_accept_handler.hpp
│   │           ├── user_status_handler.hpp
│   │           ├── group_update_handler.hpp
│   │           └── chat_message_handler.hpp
│   │
│   ├── infrastructure/
│   │   ├── mqtt/
│   │   │   ├── mqtt_client.hpp
│   │   │   ├── paho_mqtt_client.cpp
│   │   │   ├── mqtt_publisher.hpp
│   │   │   └── mqtt_subscription_manager.hpp
│   │   │
│   │   ├── persistence/
│   │   │   └── ...
│   │   │
│   │   └── crypto/
│   │       └── ...
│   │
│   └── ui/
│       ├── application.hpp
│       ├── application.cpp
│       │
│       ├── screens/
│       │   ├── home_screen.hpp
│       │   ├── chat_screen.hpp
│       │   ├── users_screen.hpp
│       │   └── groups_screen.hpp
│       │
│       ├── components/
│       │   ├── message_list.hpp
│       │   ├── message_input.hpp
│       │   ├── user_list.hpp
│       │   ├── group_list.hpp
│       │   └── status_bar.hpp
│       │
│       └── view_models/
│           ├── chat_view_model.hpp
│           ├── user_view_model.hpp
│           └── group_view_model.hpp
│
└── tests/
    ├── unit/
    └── integration/
```


Basicamente, o objetivo é criar uma arquitetura com inversão de dependência: 
```txt
                UI
                 │
                 ▼
            Application
                 │
                 ▼
              Domain
                 ▲
                 │
      ┌──────────┴───────────┐
      │                      │
 Transport/Dispatcher   Infrastructure
      │                  MQTT / Files / Crypto
      │
   Protocol
```