# Arquivo usado para anotações durante pesquisas para desenvolvimento da TUI (Text User Interface)

Estudo sobre a lib FTXUI
fontes: 
- https://arthursonzogni.com/FTXUI/doc/
- chatGPT


## Base

Elementos básicos: 
- **ftxui/screen** defines a **ftxui::Screen**, a grid of **ftxui::Pixel**.
- ftxui/dom is the main module. It defines a hierarchical set of **ftxui::Element**. An element draws something on the **ftxui::Screen**. It is responsive to the size of its container.
- **ftxui/component** The module is required if your program needs to respond to user input. It defines a set of **ftxui::Component**. These components can be utilized to navigate using the arrow keys and/or cursor. There are several builtin widgets like checkbox/inputbox/etc to interact with. You can combine them, or even define your own custom components.

Resumo: 
- Tudo fica em Element
- Componentes visuais ficam como Components - interativos

`screen` é a camada de baixo nível que conhece terminal, células, caracteres, cores e pixels; `dom` descreve o que deve ser desenhado e como os elementos são organizados; `component` adiciona interação, eventos, foco e o loop da aplicação.

`Element`   -> Aparencia/Layout
`Component` -> Interações com usuários

## Screen

Elemento visual, que guarda tudo o que é desenhado em tela. 
Permite manipular cada "pixel" - caractere do terminal.

```cpp
#include <ftxui/screen/screen.hpp>
#include <iostream>
 
int main(void) {
  using namespace ftxui;
  auto screen = Screen::Create(Dimension::Fixed(32), Dimension::Fixed(10));
 
  auto& pixel = screen.PixelAt(9,9);
  pixel.character = U'A';
  pixel.bold = true;
  pixel.foreground_color = Color::Blue;
 
  std::cout << screen.ToString();
  return EXIT_SUCCESS;
}
```

## DOM

Set de `ftxui::Element`s com hierarquia. Cada elemento consegue manipular o layout e ser responsivo.


## Organiza básica - `Element`

A DOM é montada com elementos. 
Cada elemento possui sua estrutura e parâmetros que pode receber com `|`.
```cpp
Element elemento =
    text("mqtt-chat")
    | bold
    | center
    | border;
```

OBS: A ordem das props importa porque gera arvores dom diferentes. 

### Componentes básicos
- text: `text("mqtt-chat") | border | center`
- vbox: Container que recebe elementos
    ```cpp
    auto elemento = vbox({
        text("João"),
        text("Maria"),
        text("Pedro"),
    });
    ```
    Obs: vbox - vertical, hbox - horizontal

- separator() - monta uma linha de separação entre componentes
    ```cpp
    auto sidebar =
    vbox({
        text("Conversas") | bold,
        separator(),
        text("João"),
        text("Maria"),
        text("Grupo MQTT"),
    })
    | border;
    ```
- filler() - preenche todo o espaço que não seria ocupado pelos demais componentes à sua volta.
    ```cpp
        hbox({
            text("oi"),
            filler(),
        })
        // oi......................................

        hbox({
            filler(),
            text("oi"),
        })
        // ......................................oi
    ```

### Propriedades básicas
- flex: faz o componente que o recebe ocupar todo o espaço disponivel
    ```cpp
        hbox({
        text("sidebar") | border,
        text("chat") | border | flex,
    })
    // ┌───────┐┌───────────────────────────────────┐
    // │sidebar││chat                               │
    // └───────┘└───────────────────────────────────┘
    ```

- size() - define um tamanho fixo do componente
    ```cpp
        hbox({
            sidebar | size(WIDTH, EQUAL, 25),
            chat | flex,
        });
    ```



## Organiza básica - `Component` e `App`

São os elementos que permitem interatividade de todo tipo - detecção de clique, seleção, hover, etc.

O `Component` é meio que uma junção de um `Element` que é gerado para mostrar em tela o campo, junto com um `Event` que é usado para gerar interatividade.

Exs: 
```cpp
std::string value;
auto input = Input(&value, "Digite algo");
```

Com os `Component`s, aparece outro monstro, o `Renderer`. 
Este faz a ponte entre o `Component` e a DOM onde será desenhado.

Agora, como temos interatividade, quem controla as renderizações em tela passa a ser o `Renderer`. Ele garante que quando haja alteração no `Input`, a mudança seja refletida 
Ex: 
```cpp
std::string name;
auto input = Input(&name, "Seu nome");

auto renderer = Renderer(input, [&] {
    return vbox({
        text("Digite seu nome:"),
        input->Render(),
        separator(),
        text("Olá, " + name),
    })
    | border;
});
```
Separação importante: O primeiro parâmetro é quem recebe os eventos, e a lambda é quem define como a interface se parece.

### Mais componentes juntos 

Quando temos, por exemplo, mais de um componente, precisamos de uma forma de distribuir o evento que chega para todos os componentes. 
Para isso, usamos o `Container`:
```cpp
std::string username;
std::string password;

auto input_username = Input(&username, "Username");
auto input_password = Input(&password, "Password");

// englobamos os componentes que precisam receber input no container
auto container = Container::Vertical({
    input_username,
    input_password,
});

// passamos o container como componente
auto renderer = Renderer(container, [&] {
    return vbox({
        text("Login"),
        separator(),
        input_username->Render(),
        input_password->Render(),
    })
    | border;
});

// a árvore fica: 
// renderer
// └── container
//     ├── input_username
//     └── input_password
```

**IMPORTANTE:**
Os componentes de `Container` organizam também a ordem de interação (foco). Ex: `Vertical` organiza o foco de cima para baixo. Logo, o componente usado para essa organização (`Vertical`) deve estar alinhado com o componente que gera o visual (`vbox`) para que a ordem em que o foco ocorre faça sentido.

### Renderer

O `Renderer` declara qual o ciclo de verificação, mas ainda é necessário um componente que faça o ciclo de leitura, dispatch de eventos, render, desenho, ... -> `App`.
Para isso: 
```cpp
auto app = App::Fullscreen();
app.Loop(component);
```

Exemplo de programa interativo: 
```cpp
#include <ftxui/ftxui.hpp>

using namespace ftxui;

int main() {
    std::string message;

    auto input = Input(
        &message,
        "Digite alguma coisa..."
    );

    auto renderer = Renderer(input, [&] {
        return vbox({
            text("mqtt-chat") | bold,
            separator(),
            input->Render(),
            separator(),
            text("Você digitou: " + message),
        })
        | border;
    });

    auto app = App::Fullscreen();

    app.Loop(renderer);

    return 0;
}
```

É importante ter em mente as responsabilidades de cada um: 
- `Renderer` em sí é um component (a função retorna isso). 
- `App` já é de mais baixo nível. Ele é quem mantem a aplicação viva. Ele que fica monitorando quando chega um evento para repassar para a DOM e então atualizar os componentes em que estão em tela quando necessário.