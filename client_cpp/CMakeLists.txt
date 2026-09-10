cmake_minimum_required(VERSION 3.20)

project(mqtt_chat_client
    VERSION 0.1.0
    LANGUAGES CXX
)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

include(FetchContent)

FetchContent_Declare(
    ftxui
    GIT_REPOSITORY https://github.com/ArthurSonzogni/FTXUI.git
    GIT_TAG v7.0.3
    GIT_SHALLOW TRUE
)

set(FTXUI_BUILD_DOCS OFF CACHE BOOL "" FORCE)
set(FTXUI_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(FTXUI_BUILD_TESTS OFF CACHE BOOL "" FORCE)

FetchContent_MakeAvailable(ftxui)

add_executable(mqtt-chat
    src/main.cpp
    src/ui/screens/base_screen.cpp
    src/ui/screens/chat_screen.cpp
    src/ui/screens/entry_screen.cpp
)

target_link_libraries(mqtt-chat PRIVATE
    ftxui::ftxui
)

if(CMAKE_CXX_COMPILER_ID MATCHES "GNU|Clang")
    target_compile_options(mqtt-chat PRIVATE
        -Wall
        -Wextra
        -Wpedantic
    )
endif()
