# mqtt-chat client Java

Cliente desktop JavaFX para o projeto `mqtt-chat`, com estrutura base equivalente ao `client_cpp`.

## Requisitos

- JDK 21 ou superior
- Maven 3.8 ou superior

## Estrutura

```txt
client/
├── pom.xml
├── Makefile
├── scripts/
│   ├── build.sh
│   ├── run.sh
│   └── clean.sh
└── src/
    └── main/
        ├── java/br/edu/mqttchat/client/
        │   ├── app/
        │   ├── model/
        │   └── ui/
        │       ├── navigation/
        │       ├── panels/
        │       └── screens/
```

## Dependências

As bibliotecas ficam declaradas no `pom.xml`:

- JavaFX Controls e FXML
- Eclipse Paho MQTT v5 Client

Durante a primeira compilação, o Maven baixa as dependências para o cache local. O alvo `build` também copia as libs de runtime para `target/lib`.

A dependência do Paho fica disponível para a próxima etapa do estudo, mas o cliente ainda não implementa conexão, publicação ou assinatura MQTT.

## Compilar

Via Makefile:

```sh
cd client
make
```

Ou via script:

```sh
cd client
./scripts/build.sh
```

## Executar

Via Makefile:

```sh
cd client
make run
```

Ou via script:

```sh
cd client
./scripts/run.sh
```

## Limpar e recompilar

```sh
cd client
make clean
make rebuild
```

Os scripts equivalentes são:

```sh
./scripts/clean.sh
./scripts/build.sh
```
