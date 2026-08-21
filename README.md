# mqtt-chat

`mqtt-chat` é um projeto acadêmico desenvolvido com o objetivo de explorar, na prática, o protocolo MQTT e o modelo de comunicação Publish/Subscribe na construção de um sistema distribuído de mensageria em tempo real. A aplicação é inspirada conceitualmente em serviços como WhatsApp e Facebook Messenger, porém possui um escopo reduzido e direcionado ao estudo de comunicação assíncrona, mensageria, segurança e arquitetura de software.

O projeto busca utilizar o MQTT como parte central da arquitetura, e não apenas como um mecanismo auxiliar para transporte de mensagens. Além das próprias conversas entre usuários, operações como autenticação, registro, descoberta de usuários, consulta de chaves públicas e gerenciamento de grupos também são realizadas através do broker. Dessa forma, o sistema explora tanto a natureza Publish/Subscribe do protocolo quanto padrões de comunicação request/response construídos sobre MQTT 5.

## Objetivos

O principal objetivo do trabalho é estudar como um sistema de mensageria pode ser construído sobre MQTT, explorando seus recursos nativos e entendendo as responsabilidades que permanecem no nível da aplicação.

Entre os principais conceitos investigados estão comunicação assíncrona, roteamento por tópicos, diferentes níveis de QoS, sessões persistentes, entrega de mensagens para clientes temporariamente desconectados, retained messages, Last Will, presença de usuários, Response Topic, Correlation Data e gerenciamento de permissões de acesso aos tópicos.

O projeto também possui como objetivo a implementação de criptografia ponta-a-ponta para as mensagens. O conteúdo de uma conversa privada deve ser criptografado pelo cliente antes de ser publicado no broker e descriptografado somente pelo destinatário. Dessa maneira, o Eclipse Mosquitto atua exclusivamente como intermediário da comunicação e não possui acesso ao conteúdo original das mensagens.

Outro objetivo importante é utilizar o trabalho como oportunidade de estudar componentes que normalmente são abstraídos por frameworks. Por esse motivo, o serviço central da aplicação é desenvolvido em Java sem Spring Boot, utilizando diretamente Eclipse Paho, JDBC e PostgreSQL. O roteamento das requisições recebidas via MQTT será realizado por um dispatcher implementado especificamente para o projeto, permitindo estudar conceitos como dispatch, handlers, correlação entre requisições e respostas, tratamento de concorrência e separação de responsabilidades.

## Arquitetura

A aplicação é composta por clientes desktop desenvolvidos em Java com JavaFX, um broker Eclipse Mosquitto, um serviço central escrito em Java e um banco PostgreSQL.

Cada instância da aplicação desktop é um cliente MQTT independente e se conecta diretamente ao broker utilizando Eclipse Paho com MQTT 5. O cliente é responsável pela interface gráfica, pela conexão MQTT, pelo gerenciamento das conversas e pela criptografia e descriptografia das mensagens.

O Mosquitto é o ponto central de comunicação do sistema. As mensagens de chat passam diretamente do cliente remetente para o broker e do broker para o destinatário, sem precisar atravessar o serviço Java central. Essa decisão mantém o modelo Publish/Subscribe como parte efetiva da arquitetura e evita transformar o MQTT apenas em um protocolo interno de um backend tradicional.

O serviço `mqtt-chat-server` também atua como um cliente MQTT. Sua função é atender operações que exigem uma autoridade central, como registro, autenticação, pesquisa de usuários, gerenciamento de grupos e armazenamento ou consulta de chaves públicas. As requisições são recebidas através de tópicos específicos e encaminhadas internamente pelo dispatcher para os handlers responsáveis por cada operação.

O PostgreSQL é utilizado somente para dados estruturados e duráveis da aplicação, como usuários, dispositivos, grupos e relacionamentos entre usuários e grupos. O banco não é utilizado como armazenamento de histórico de mensagens no MVP.

Mosquitto, PostgreSQL e `mqtt-chat-server` são executados através de Docker Compose. Os clientes JavaFX permanecem fora dos containers e são executados diretamente no sistema operacional, preservando a experiência natural de uma aplicação desktop.

## Comunicação através de MQTT

A árvore de tópicos da aplicação é versionada e utiliza um namespace comum, inicialmente baseado em `mqtt-chat/v1/`.

Operações de controle possuem tópicos específicos para funções como registro, login, pesquisa de usuários, consulta de chaves e gerenciamento de grupos. O próprio tópico possui significado dentro do protocolo da aplicação e é utilizado pelo dispatcher do servidor para identificar a operação solicitada.

Operações que exigem uma resposta utilizam recursos do MQTT 5, principalmente Response Topic e Correlation Data. Com isso, um cliente pode publicar uma requisição, indicar o tópico no qual deseja receber a resposta e relacionar essa resposta à chamada original. Essa abordagem permite implementar uma abstração semelhante a request/response ou RPC sem introduzir uma API HTTP adicional.

O sistema utiliza listeners distintos para o processo inicial de autenticação e para a comunicação normal da aplicação. O listener de autenticação permite acesso não autenticado somente aos tópicos necessários para registro e login. Após a autenticação, o cliente passa a utilizar o listener principal, no qual o acesso aos tópicos é controlado através da identidade MQTT e de ACLs.

Como o projeto é desenvolvido em ambiente acadêmico e com escopo limitado, a primeira versão não utiliza TLS nem criptografia específica para as credenciais de autenticação. Essa limitação é consciente e não representa uma recomendação para ambientes de produção. O foco de segurança do MVP está na criptografia ponta-a-ponta das mensagens trocadas entre usuários.

## Mensagens privadas

Cada usuário possui uma forma de receber mensagens através de um tópico privado de inbox. O remetente publica uma mensagem criptografada nesse tópico e o destinatário mantém uma subscription correspondente.

As mensagens privadas utilizam QoS 1, fornecendo semântica de entrega "at least once". Como isso permite a existência de mensagens duplicadas, cada mensagem possui um identificador próprio no nível da aplicação, permitindo que o cliente realize deduplicação quando necessário.

A aplicação também procura aproveitar as sessões persistentes do MQTT para oferecer suporte básico a usuários temporariamente offline. Caso o destinatário esteja desconectado, o broker pode manter mensagens QoS 1 associadas à sua sessão e entregá-las quando ele retornar. Esse mecanismo é utilizado como uma solução simples de entrega temporária no MVP e não deve ser interpretado como armazenamento definitivo de histórico.

## Criptografia ponta-a-ponta

A criptografia das mensagens acontece completamente no cliente.

Cada dispositivo mantém seu material criptográfico privado localmente e registra apenas as informações públicas necessárias no serviço central. Quando um usuário deseja iniciar uma comunicação, o cliente pode consultar a chave pública correspondente através de uma requisição MQTT ao servidor.

A partir dessas informações, os clientes estabelecem o material criptográfico necessário para proteger a conversa. A implementação deverá utilizar primitivas criptográficas existentes e auditadas fornecidas pelo ecossistema Java, em vez de implementar algoritmos criptográficos manualmente.

O resultado esperado é que somente remetente e destinatário tenham acesso ao conteúdo original de uma mensagem. O Mosquitto, o servidor e qualquer componente intermediário devem observar apenas o conteúdo criptografado.

O objetivo da primeira versão não é reproduzir protocolos avançados como o Signal Protocol ou Double Ratchet, mas implementar uma base de E2EE suficientemente clara para demonstrar os princípios fundamentais de troca de chaves, derivação de segredos e criptografia autenticada.

## Presença e recursos do MQTT 5

O projeto procura utilizar funcionalidades nativas do MQTT sempre que elas se encaixam naturalmente no problema.

A presença de usuários, por exemplo, pode ser representada através de retained messages, permitindo que um novo subscriber descubra imediatamente o último estado conhecido de um contato. Last Will pode ser utilizado para indicar automaticamente que um cliente ficou offline quando sua conexão é encerrada de maneira inesperada.

Session Expiry e Message Expiry também fazem parte dos recursos estudados para controlar a duração de sessões e mensagens temporariamente mantidas pelo broker.

Esses mecanismos permitem que parte dos requisitos de um sistema de mensageria seja resolvida diretamente pelo protocolo, reduzindo a necessidade de criar soluções paralelas no nível da aplicação.

## Grupos

O sistema também prevê suporte a conversas em grupo.

A criação e o gerenciamento dos membros são operações centralizadas no `mqtt-chat-server`, enquanto a distribuição das mensagens ocorre através de um tópico específico para cada grupo.

No MVP, mensagens de grupo podem utilizar QoS 0 e não precisam ser mantidas para usuários desconectados. Essa decisão mantém a implementação inicial simples e permite concentrar a persistência temporária nas mensagens privadas.

A criptografia dos grupos deverá utilizar um mecanismo simplificado de chave compartilhada entre os membros, preservando o requisito de que o broker não tenha acesso ao conteúdo das mensagens.

## Organização do projeto

O repositório é planejado como um projeto Java modular, com separação entre cliente, servidor, protocolo compartilhado, infraestrutura e documentação.

O cliente contém a aplicação JavaFX, integração com Paho, gerenciamento das conversas e funcionalidades criptográficas. O servidor contém o dispatcher, handlers, serviços de aplicação, repositories e integrações com MQTT e PostgreSQL. Um módulo comum pode concentrar os contratos compartilhados entre cliente e servidor, como DTOs e estruturas do protocolo.

Essa organização busca manter regras de negócio separadas das tecnologias utilizadas para comunicação e persistência. O objetivo é que conceitos como usuários, grupos, mensagens e chaves não dependam diretamente de classes do Eclipse Paho ou JDBC.

## Evolução futura

Embora o MVP utilize uma infraestrutura pequena, a arquitetura é projetada de forma que possa evoluir posteriormente.

O armazenamento permanente e distribuído de mensagens poderá ser introduzido através do Apache Cassandra. Como as mensagens já são criptografadas antes de chegar à infraestrutura, o Cassandra poderá armazenar o ciphertext sem precisar conhecer o conteúdo das conversas.

O Redis poderá ser adicionado para manter e consultar estados efêmeros de presença em uma arquitetura com múltiplas instâncias de serviços. Eventos de presença já produzidos através do MQTT poderão alimentar essa representação sem exigir uma alteração fundamental no protocolo utilizado pelos clientes.

Arquivos de mídia poderão ser armazenados futuramente em Blob Storage, mantendo no MQTT apenas referências e metadados necessários para a transferência.

Também estão previstas como possíveis evoluções a utilização de TLS no Mosquitto, autenticação mais robusta de dispositivos, múltiplos dispositivos por usuário, persistência completa de histórico e estratégias de escalabilidade do broker.

## Escopo do MVP

A primeira versão tem como prioridade entregar um sistema funcional e compreensível que permita cadastrar e autenticar usuários, pesquisar contatos, estabelecer comunicação privada, trocar mensagens criptografadas, utilizar sessões MQTT para entrega temporária offline, representar presença e criar conversas em grupo.

Mais do que produzir uma aplicação de chat visualmente sofisticada, o objetivo é construir uma base que permita compreender como os componentes de um sistema de mensageria distribuído realmente interagem.

O `mqtt-chat` é, portanto, tanto uma aplicação quanto um laboratório para estudar MQTT, sistemas distribuídos, segurança, concorrência, protocolos de aplicação e arquitetura de software em um sistema pequeno o suficiente para que suas principais partes possam ser implementadas e compreendidas diretamente.
