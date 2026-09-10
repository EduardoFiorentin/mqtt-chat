## Fluxo

O fluxo normal de uso do make fica:

para compilar:
```sh
make
```

para compilar e executar.
```sh
make run
```

Também deixei:
```sh
make clean
make rebuild
make release
```

---

## Ordem de execução

A primeira execução de make baixa o FTXUI. Nas seguintes ele reutiliza o conteúdo em `build/_deps`, então não recompila/download tudo do zero sem necessidade.