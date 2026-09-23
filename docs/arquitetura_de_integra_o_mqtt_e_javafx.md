# Arquitetura de Integração: MQTT, Dispatcher e Services

Este documento descreve o padrão arquitetural utilizado para integrar a comunicação assíncrona do broker MQTT (Mosquitto) com a interface gráfica reativa do JavaFX, garantindo a separação de responsabilidades e a segurança no controle de threads.

A camada de comunicação e processamento é dividida em três componentes principais:

## 1. MqttClient / Wrapper (Camada de Infraestrutura)

**O que é:** É o adaptador de baixo nível (o "motor" de rede). Ele encapsula a biblioteca MQTT escolhida (como Eclipse Paho ou HiveMQ) e gerencia o soquete TCP/WebSocket com o broker.

**Responsabilidades:**

* Gerenciar o ciclo de vida da conexão (conectar, desconectar, reconexões automáticas).

* Realizar inscrições (*subscribe*) e cancelamentos (*unsubscribe*) em tópicos de rede.

* Publicar (*publish*) pacotes de bytes ou strings brutas (JSON) enviados pelas camadas superiores.

* Receber *payloads* em *background threads* assim que o broker Mosquitto os envia.

**O que NÃO faz:**

* Não conhece objetos de domínio da aplicação (como `Message` ou `Conversation`).

* Não sabe o que o *payload* significa (não faz parse, não descriptografa).

* Não interage com a interface do usuário (JavaFX).

## 2. Dispatcher (O Roteador)

**O que é:** O maestro de roteamento. Fica posicionado exatamente entre a infraestrutura de rede (MqttClient) e as regras de negócio (Services).

**Responsabilidades:**

* Atuar como o único ouvinte (*listener*) principal de todas as mensagens que chegam do `MqttClient`.

* Analisar o tópico MQTT de origem e/ou os cabeçalhos da mensagem crua.

* Decidir, com base nesse tópico ou metadado, para qual **Service** específico o pacote de dados deve ser encaminhado.

* Garantir um ponto único de interceptação (útil para logs globais, métricas ou tratamento global de erros de rede).

**O que NÃO faz:**

* Não processa a regra de negócio do dado (não aplica criptografia, não transforma em objetos finais).

* Não mantém estado da conexão.

* Não atualiza telas.

## 3. Services (Camada de Domínio e Negócio)

**O que é:** O coração das regras de negócio. Os serviços recebem os dados brutos e já roteados do Dispatcher, transformando-os em informações prontas para o modelo em memória.

**Responsabilidades:**

* Aplicar lógicas específicas do domínio (ex: criptografia/descriptografia ponta a ponta, validação de regras).

* Fazer o *parse* de dados brutos (JSON/Bytes) para registros estruturados da aplicação (modelos).

* Orquestrar chamadas de saída (montar o pacote final e pedir para o Dispatcher/MqttClient enviar).

* **Transição de Thread (Regra de Ouro):** Como recebem execuções originadas em *background threads*, é responsabilidade **exclusiva** do Service usar o `Platform.runLater()` do JavaFX no momento de atualizar o estado do `Model` em memória, garantindo que a tela seja atualizada sem disparar exceções de concorrência.

**O que NÃO faz:**

* Não lida com a conexão direta de rede ou instâncias de biblioteca MQTT.

* Não decide para onde rotear requisições genéricas (isso é papel do Dispatcher).

## Resumo das Diferenças (Fluxo de Entrada)

Para fixar a fronteira entre eles, imagine o ciclo de vida de uma mensagem chegando:

1. **MqttClient:** "Chegou um pacote no tópico X com estes bytes na thread 44." -> *Repassa para o Dispatcher.*

2. **Dispatcher:** "Analisando o tópico X, vejo que isso se trata de uma requisição de domínio Y. Vou repassar esses bytes para o Service encarregado do domínio Y."

3. **Service (Domínio Y):** "Recebi os bytes. Vou descriptografar, transformar em um objeto de domínio e usar o `Platform.runLater()` para avisar o Model visual que temos novos dados."