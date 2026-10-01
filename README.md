# mqtt-chat

> Este doc descreve o objetivo completo do projeto. Como este ainda está sendo implementado, algumas partes descritas neste documento ainda não existem.

`mqtt-chat` é um projeto acadêmico desenvolvido com o objetivo de explorar, na prática, o protocolo MQTT e o modelo de comunicação Publish/Subscribe na construção de um sistema distribuído de mensageria em tempo real. A aplicação é inspirada conceitualmente em serviços como WhatsApp e Facebook Messenger, porém possui um escopo reduzido e direcionado ao estudo de comunicação assíncrona, mensageria, segurança e arquitetura de software.

O projeto busca utilizar o MQTT como parte central da arquitetura, e não apenas como um mecanismo auxiliar para transporte de mensagens. Além das próprias conversas entre usuários, operações como autenticação, registro, descoberta de usuários, consulta de chaves públicas e gerenciamento de grupos também são realizadas através do broker. Dessa forma, o sistema explora tanto a natureza Publish/Subscribe do protocolo quanto padrões de comunicação request/response construídos sobre MQTT 5.

## Objetivos

O principal objetivo do trabalho é estudar como um sistema de mensageria pode ser construído sobre MQTT, explorando seus recursos nativos e entendendo as responsabilidades que permanecem no nível da aplicação.

Entre os principais conceitos investigados estão comunicação assíncrona, roteamento por tópicos, diferentes níveis de QoS, sessões persistentes, entrega de mensagens para clientes temporariamente desconectados, retained messages, Last Will, presença de usuários, Response Topic, Correlation Data e gerenciamento de permissões de acesso aos tópicos.

O projeto também possui como objetivo a implementação de criptografia ponta-a-ponta para as mensagens. O conteúdo de uma conversa privada deve ser criptografado pelo cliente antes de ser publicado no broker e descriptografado somente pelo destinatário. Dessa maneira, o Eclipse Mosquitto atua exclusivamente como intermediário da comunicação e não possui acesso ao conteúdo original das mensagens.

Outro objetivo importante é utilizar o trabalho como oportunidade de estudar componentes que normalmente são abstraídos por frameworks. Por esse motivo, o serviço central da aplicação é desenvolvido em Java sem Spring Boot, utilizando diretamente Eclipse Paho, JDBC e PostgreSQL. O roteamento das requisições recebidas via MQTT será realizado por um dispatcher implementado especificamente para o projeto, permitindo estudar conceitos como dispatch, handlers, correlação entre requisições e respostas, tratamento de concorrência e separação de responsabilidades.

## Arquitetura

A aplicação é composta por clientes desktop desenvolvidos em Java com interface em JavaFX e um broker central Eclipse Mosquitto.

Cada instância da aplicação desktop é um cliente MQTT independente e se conecta diretamente ao broker utilizando Eclipse Paho com MQTT 5. 

Os clientes são responsáveis pela interface gráfica, pela conexão MQTT e por todo o gerenciamento da comunicação. 

Por simplificação, não existe banco de dados central. Logo, cada cliente conhece as informações básicas de todos os outros. 

O Mosquitto é o ponto central de comunicação do sistema. As mensagens de chat passam diretamente do cliente remetente para o broker e do broker para o destinatário.

O Mosquitto é executado através de Docker Compose. Os clientes JavaFX permanecem fora de containers e são executados diretamente no sistema operacional, preservando a experiência natural de uma aplicação desktop.



## Comunicação através de MQTT

A árvore de tópicos da aplicação é versionada e utiliza um namespace comum, inicialmente baseado em `mqtt-chat/v1/`. Para descrição completa dos tópicos, bem como suas regras e funcionamento, acesse `docs/topicos.md`

Operações de controle possuem tópicos específicos para funções como registro, login, pesquisa de usuários, consulta de chaves e gerenciamento de grupos. O próprio tópico possui significado dentro do protocolo da aplicação e é utilizado pelo dispatcher do servidor para identificar a operação solicitada.

Como o projeto é desenvolvido em ambiente acadêmico e com escopo limitado, a primeira versão não utiliza TLS nem criptografia específica para as credenciais de autenticação. O foco de segurança do MVP está na criptografia ponta-a-ponta das mensagens trocadas entre usuários. Logo, o conteúdo de texto enviado fica seguro, mas a comunicação com o broker ainda fica visível publicamente. Essa limitação é consciente e não é uma recomendação para ambientes de produção.

## Mensagens privadas

Cada usuário possui uma forma de receber mensagens através de um tópico privado de inbox. O remetente publica uma mensagem nesse tópico e o destinatário mantém uma subscription correspondente.

As mensagens privadas utilizam QoS 1, fornecendo semântica de entrega "at least once". Como isso permite a existência de mensagens duplicadas, cada mensagem possui um identificador próprio no nível da aplicação, permitindo que o cliente realize deduplicação quando necessário.

A aplicação também procura aproveitar as sessões persistentes do MQTT para oferecer suporte básico a usuários temporariamente offline. Caso o destinatário esteja desconectado, o broker pode manter mensagens QoS 1 associadas à sua sessão e entregá-las quando ele retornar. 

Esse mecanismo é utilizado como uma solução simples de entrega temporária no MVP e não deve ser interpretado como armazenamento definitivo de histórico.

## Criptografia ponta-a-ponta

A criptografia das mensagens acontece completamente no cliente.

Cada dispositivo mantém sua chave criptografica privada localmente, e cada usuário conhece as chaves publicas de todos os outros.

A partir dessas informações, os clientes tem o material necessário para proteger a conversa. O objetivo deste trabalho não é o estudo aprofundado de técnicas de criptografia, logo, as implementações são feitas usando primitivas existentes fornecidas pelo ecossistema Java.

O resultado esperado é que somente remetente e destinatário tenham acesso ao conteúdo original de uma mensagem. O broker Mosquitto e qualquer outro componente intermediário devem ser capazes de observar apenas o conteúdo criptografado.

O objetivo da primeira versão não é reproduzir protocolos avançados como o Signal Protocol ou Double Ratchet, apenas implementar uma base de E2EE suficientemente clara para demonstrar os princípios fundamentais da troca segura de mensagens.


## Presença e recursos do MQTT 5

O projeto procura utilizar funcionalidades nativas do MQTT5 sempre que possível.

A presença de usuários, por exemplo, pode ser representada através de retained messages, permitindo que um novo subscriber descubra imediatamente o último estado conhecido de um contato. Last Will pode ser utilizado para indicar automaticamente que um cliente ficou offline quando sua conexão é encerrada de maneira inesperada.

Session Expiry e Message Expiry também fazem parte dos recursos estudados para controlar a duração de sessões e mensagens temporariamente mantidas pelo broker.

Esses mecanismos permitem que parte dos requisitos de um sistema de mensageria seja resolvida diretamente pelo protocolo, reduzindo a necessidade de criar soluções paralelas a nível da aplicação.

## Grupos

O sistema também prevê suporte a conversas em grupo.

No MVP, mensagens de grupo podem utilizar QoS 0 e não precisam ser mantidas para usuários desconectados. Essa decisão mantém a implementação inicial simples e permite concentrar a persistência temporária nas mensagens privadas.

Criptografia dos grupos deverá utilizar um mecanismo simplificado de chave compartilhada entre os membros, preservando o requisito de que o broker não tenha acesso ao conteúdo das mensagens. Esse compartilhamento deve ser feito de forma segura no momento da inserção de um usuário no grupo.

## Organização do projeto

O repositório é planejado como um projeto Java modular, com separação entre cliente, infraestrutura e documentação.

O cliente contém a aplicação JavaFX, integração com Paho, gerenciamento das conversas e funcionalidades criptográficas. Além disso, cada um deles funciona como seu próprio "servidor", executando o papel de dispatcher, handler e repository.  

<!-- O servidor contém o dispatcher, handlers, serviços de aplicação, repositories e integrações com MQTT e PostgreSQL. Um módulo comum pode concentrar os contratos compartilhados entre cliente e servidor, como DTOs e estruturas do protocolo. -->

Essa organização busca manter separação entre tecnologias utilizadas para comunicação e persistência.

## Evolução futura

Embora o MVP utilize uma infraestrutura pequena, a arquitetura é projetada de forma que possa evoluir posteriormente.

Futuramente, pode ser adicionado um servidor central responsável por registro de usuários, persistir chaves públicas, mensagens, etc.

O armazenamento permanente e distribuído de mensagens poderá ser introduzido através de bancos de dados como o Apache Cassandra. Como as mensagens já são criptografadas antes de chegar à infraestrutura, o Cassandra poderá armazenar o ciphertext sem precisar conhecer o conteúdo das conversas.

Também estão previstas como possíveis evoluções a utilização de TLS no Mosquitto, autenticação mais robusta de dispositivos, múltiplos dispositivos por usuário, persistência completa de histórico e estratégias de escalabilidade do broker.

## Escopo do MVP

A primeira versão tem como prioridade entregar um sistema funcional e compreensível que contenha uma lista fixa de usuários, estabelecimento de comunicação privada, trocar mensagens criptografadas, utilização de sessões MQTT para entrega temporária offline, representar presença e criar conversas em grupo.

O objetivo é construir uma base que permita compreender como os componentes de um sistema de mensageria.