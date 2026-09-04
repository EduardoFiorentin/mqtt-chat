BUILD_DIR := build
APP := mqtt-chat

.PHONY: all configure build run clean rebuild release

all: build

configure:
	cmake -S . -B $(BUILD_DIR) -DCMAKE_BUILD_TYPE=Debug

build: configure
	cmake --build $(BUILD_DIR) --parallel

run: build
	./$(BUILD_DIR)/$(APP)

release:
	cmake -S . -B $(BUILD_DIR) -DCMAKE_BUILD_TYPE=Release
	cmake --build $(BUILD_DIR) --parallel

clean:
	rm -rf $(BUILD_DIR)

rebuild: clean build