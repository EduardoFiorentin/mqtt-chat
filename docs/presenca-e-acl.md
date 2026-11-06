# Presença e permissões MQTT

O cliente registra um Last Will ao conectar. Quando o broker detecta a perda da
conexão, publica no tópico `mqttchat/v1/control/users/<UUID>`:

```json
{"id":"00000000-0000-0000-0000-000000000001","status":false}
```

A mensagem usa QoS 1 e retained, assim como as publicações normais de presença.
Quem se inscrever depois da queda também recebe o estado offline. O keep alive
é de 30 segundos; numa perda silenciosa da rede, a detecção pode levar cerca de
45 segundos desde o último pacote recebido pelo broker. Não há Will Delay
adicional configurado.

O `MqttGateway` tenta conectar em segundo plano e repete as tentativas após
falhas de rede, com intervalo de 3 segundos. A cada conexão, restaura as
assinaturas e publica online para substituir o offline retido. Essa rotina
aguarda os ACKs fora da thread que processa os callbacks e da interface.
Na saída normal, `App.stop()` publica offline antes de enviar DISCONNECT,
pois uma desconexão normal não dispara o Last Will.

## ACL

As contas A, B, C e D estão vinculadas explicitamente aos UUIDs terminados em
`000001`, `000002`, `000003` e `000004`, respectivamente, conforme
`UserService.loadUsers()`. Novos usuários precisam de cadastro no `passwd` e de
um bloco correspondente na ACL.

- Controle privado (`mqttchat/v1/control/<UUID>`): só a conta destinatária lê.
  As demais contas autenticadas podem escrever para enviar solicitações e respostas.
- Presença (`mqttchat/v1/control/users/<UUID>`): todos leem; cada conta escreve
  apenas a própria presença, incluindo o Last Will.
- Grupos (`mqttchat/v1/control/groups`) e conversas (`mqttchat/v1/chat/#`):
  continuam compartilhados entre os usuários autenticados.
- Anônimos: leitura de presença, grupos e conversas, sem acesso aos controles privados.
- `admin`: mantém acesso administrativo completo.

A autorização depende do username autenticado, não do clientId informado pelo
cliente. Usar `%c` para autorizar a leitura permitiria tentar assumir o UUID de
outra pessoa. O `acl_file` controla a entrega de mensagens: uma inscrição ampla
como `#` pode ser aceita, mas não entrega mensagens fora das permissões de leitura.
Isso também protege inscrições já existentes em sessões persistentes.

Referência: [ACL do Mosquitto](https://mosquitto.org/man/mosquitto-conf-5.html).

## Aplicar alterações

Recarregue a ACL sem encerrar as conexões:

```bash
docker kill --signal=HUP mqtt5
```

Recompile o cliente com `bash client/scripts/build.sh` e reinicie as instâncias
abertas. O Last Will é enviado no CONNECT; atualizar o código não altera as
conexões que já estavam abertas.

## Validação realizada

Em um broker temporário, com a ACL do projeto e o transporte Java compilado:

- A, B, C e D recebem apenas seu controle privado, inclusive assinando `control/#`.
- Anônimos e uma conta A com clientId de B não recebem o controle privado de B.
- A não consegue publicar presença de B; grupos e conversas continuam funcionando.
- Encerrar o processo Java à força publica offline e mantém esse estado retido.
- Interromper o socket e permitir reconexão produz online, offline e online,
  substituindo também o estado retido.
- A saída normal com publicação explícita mantém offline retido.
