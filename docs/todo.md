**Tarefas pendentes — MQTT Chat**

Atualizado em 28/10/2026, com base em [progresso_0.0.md](progresso_0.0.md) e nas considerações posteriores do autor.

A lista está em ordem sugerida de execução. **P1** reúne requisitos explícitos ainda incompletos ou que precisam de validação integrada; **P2** reúne consistência, recuperação de casos excepcionais e ajustes menores; **P3** reúne melhorias opcionais. Uma tarefa de validação não significa que a funcionalidade esteja ausente: o chat privado, o chat em grupo, a presença e os menus básicos já estão implementados.

Os nomes atuais dos tópicos serão mantidos. A nomenclatura é uma decisão encerrada e não exige alteração nem confirmação adicional, substituindo a ressalva do relatório anterior. Relatórios, README, LEIAME, revisão dos documentos, preparação do PDF e materiais de submissão ficam fora desta lista. Criptografia e broker público continuam fora do escopo de conclusão obrigatória.

Todas as implementações devem seguir [regras.md](regras.md), preservar os comentários existentes e se limitar ao necessário para cada tarefa.

- [X] **01 — Completar a retomada das conversas após ficar offline — P1**

  Completar a recuperação do contexto mínimo das conversas por usuário: identificar as sessões privadas já estabelecidas, seus participantes e as conversas dos grupos aos quais pertence. Ao reabrir o aplicativo, permitir que o usuário volte a utilizar essas conversas mesmo quando não houver mensagens novas para provocar sua recriação. Aproveitar a recuperação já existente no recebimento de mensagens e o snapshot retained dos grupos, evitando dois mecanismos concorrentes para a mesma responsabilidade.

  Manter as sessões MQTT persistentes, os Client IDs estáveis, o QoS 1 e a persistência do broker já configurados. Garantir que as mensagens pendentes sejam associadas à sessão correta durante a recuperação. Não é necessário armazenar permanentemente todo o histórico de mensagens nem introduzir um backend central.

  **Concluída quando:** fechar e reabrir um cliente preserva o acesso às conversas privadas e de grupo, com ou sem mensagens pendentes, sem criar sessões diferentes para uma conversa já estabelecida.

- [X] **02 — Comprovar a entrega offline no privado e nos grupos — P1**

  Executar o cenário completo com clientes independentes e um broker real. Estabelecer uma conversa privada e um grupo com pelo menos três participantes; fechar um dos clientes; enviar várias mensagens durante sua ausência; reabrir com a mesma identidade antes da expiração da sessão. Verificar conteúdo, remetente, associação à conversa e possibilidade de responder após retornar. Corrigir eventuais falhas no caminho de entrega, aproveitando o que já está configurado.

  A assinatura deve existir antes da desconexão. Este teste não deve exigir recuperação de mensagens publicadas antes de a assinatura existir ou depois de a sessão expirar. A tarefa 01 prepara a retomada do contexto; esta tarefa comprova o requisito explícito de entrega para usuários offline.

  **Concluída quando:** todas as mensagens enviadas durante a ausência são entregues nas conversas corretas, nas duas modalidades, dentro das condições de sessão configuradas.

- [ ] **03 — Restringir a leitura dos canais de controle ao proprietário — P1**

  Ajustar a identificação dos clientes e as permissões do Mosquitto para que cada usuário possa assinar seu próprio canal de controle e os demais possam apenas publicar nele. A aplicação já se comporta dessa forma, mas a credencial administrativa compartilhada e a leitura global por anônimos não impõem essa restrição no broker. Remover essas permissões abrangentes do acesso normal dos clientes, usando a solução mais simples adequada aos usuários conhecidos do projeto.

  Manter a árvore de tópicos atual e preservar o acesso necessário à presença, às informações dos grupos e às conversas. Não ampliar esta tarefa para cadastro de usuários, autenticação avançada ou criptografia.

  **Concluída quando:** um cliente recebe mensagens no próprio controle, consegue enviar pedidos ao controle de outro usuário e não consegue consumir as mensagens de controle desse outro usuário, inclusive por assinatura abrangente.

- [ ] **04 — Validar os fluxos obrigatórios com múltiplos clientes — P1**

  Exercitar em Linux os fluxos já implementados: seleção de identidades distintas, presença na entrada e no encerramento normal, listagem dos usuários, solicitação e aceite/rejeição de conversa, visualização do histórico de solicitações e do tópico aceito, troca privada nos dois sentidos, criação de grupo com o criador como líder, listagem dos membros, solicitação de ingresso e conversa entre os participantes aceitos.

  Conferir que sessões simultâneas não misturam mensagens, que os clientes usam a mesma identidade de conversa do grupo e que um usuário sem participação não recebe acesso ao chat do grupo pela interface. Corrigir apenas falhas efetivamente encontradas nesses fluxos; não reimplementar funcionalidades que já estão presentes. Executar novamente os casos afetados pelas tarefas 01 a 03.

  **Concluída quando:** os fluxos normais exigidos funcionam entre instâncias independentes, com interface e broker reais. A entrega offline é verificada especificamente na tarefa 02.

- [ ] **05 — Recuperar solicitações respondidas enquanto o cliente estava fechado — P2**

  Preservar ou reconstruir os dados necessários para correlacionar respostas de solicitações pendentes depois de reiniciar o cliente. Hoje, o aceite privado procura o pedido apenas na lista em memória; quando ela é perdida, a resposta pode ser consumida sem criar nem assinar a conversa. Estender a recuperação ao estado dos pedidos de ingresso em grupos, aproveitando o mecanismo de contexto adotado na tarefa 01.

  Tratar aceite e rejeição de forma coerente: aplicar a resposta ao pedido correto, preparar a conversa quando necessário e não recriar pedidos já encerrados. Não é preciso guardar indefinidamente todo o histórico de solicitações.

  **Concluída quando:** A envia um pedido, fecha o aplicativo, B responde e A reabre reconhecendo o resultado. No aceite privado, A consegue usar a conversa; em grupos, o estado do pedido acompanha a participação recebida no snapshot.

- [ ] **06 — Recuperar assinaturas e presença após perda de conexão — P2**

  Complementar a reconexão automática do Paho com a recuperação do estado operacional do cliente. Identificar quando a sessão MQTT foi preservada e quando é necessário restaurar assinaturas de controle, presença, grupos e conversas conhecidas. Republicar a presença online quando a conexão estiver pronta para uso, coordenando essa operação com o contexto recuperado pela aplicação.

  Evitar chamadas bloqueantes no callback MQTT e manter as atualizações observáveis na thread JavaFX. A ausência de sessão no broker exige restaurar a operação futura; não implica recuperar mensagens que o broker já descartou.

  **Concluída quando:** após interromper e restabelecer a conexão, o cliente volta a receber e enviar mensagens, com presença coerente, tanto com sessão preservada quanto sem ela.

- [ ] **07 — Evitar a perda da primeira mensagem após o aceite — P2**

  Reproduzir o envio imediato após aceitar uma conversa. Verificar a janela em que o aceitante já está inscrito, mas o solicitante ainda não processou a confirmação nem concluiu sua assinatura. Se houver possibilidade de perda, coordenar a disponibilidade do envio com a preparação dos participantes, usando uma solução pequena e explícita.

  Não considerar apenas a confirmação de publicação pelo broker como prova de que o outro participante já está inscrito. Um evento adicional de prontidão é uma alternativa, não uma implementação obrigatória predeterminada. Considerar também o primeiro envio ao novo participante de um grupo.

  **Concluída quando:** mensagens enviadas assim que o chat é disponibilizado chegam ao destinatário, mesmo com atraso no processamento do aceite ou da assinatura.

- [ ] **08 — Evitar perda de grupos e membros em atualizações concorrentes — P2**

  Reproduzir criações de grupos e aprovações de ingresso realizadas por clientes diferentes em momentos próximos. O snapshot global atual pode ser publicado a partir de uma cópia antiga e substituir alterações de outro cliente. Identificar o caso e ajustar a atualização do catálogo para preservar grupos e membros que não pertencem à alteração em andamento.

  Manter a nomenclatura atual dos tópicos e não adotar uma nova árvore por conveniência. Escolher a menor mudança de sincronização necessária; caso o formato das mensagens precise evoluir, adaptar publishers e gateways em conjunto, dentro desta tarefa, sem manter fluxos incompatíveis em paralelo.

  **Concluída quando:** criações e adesões concorrentes convergem para o mesmo catálogo, sem desaparecimento de grupos ou membros já aceitos.

- [ ] **09 — Validar liderança e origem das respostas — P2**

  Validar nos serviços que apenas o líder do grupo pode aceitar ou rejeitar pedidos de ingresso destinados àquele grupo. Na entrada de respostas, encaminhar os dados necessários do transporte ao serviço para conferir remetente esperado, identificador da solicitação, grupo quando aplicável e estado atual do pedido antes de executar a alteração.

  Preservar o fluxo normal já implementado e impedir que respostas inconsistentes encerrem outro pedido ou alterem participação indevidamente. Essas verificações complementam as permissões da tarefa 03, sem exigir uma infraestrutura nova de autenticação.

  **Concluída quando:** os pedidos legítimos continuam funcionando e operações de usuário sem liderança, respostas de origem inesperada e transições inválidas não modificam o estado da aplicação.

- [ ] **10 — Impedir solicitações duplicadas e pedidos presos em pendente — P2**

  Centralizar no serviço a decisão de permitir novo pedido para o mesmo usuário ou grupo. Fazer a interface refletir esse estado ao reconstruir células ou voltar à tela, em vez de depender apenas do botão que foi desabilitado após o clique. Permitir uma nova tentativa após rejeição quando isso fizer parte do fluxo normal.

  Tornar o processamento do mesmo `requestId` idempotente: uma reentrega não deve criar outro pedido nem reabrir um pedido rejeitado. Conferir que a prevenção de duplicatas no receptor não deixe um novo pedido do remetente indefinidamente pendente.

  **Concluída quando:** cliques repetidos, navegação entre telas e reentrega do mesmo pedido produzem um único fluxo coerente de solicitação e resposta.

- [ ] **11 — Deduplicar mensagens pelo identificador — P2**

  Aproveitar o `messageId` já preservado entre remetente e destinatário para impedir que reentregas da mesma mensagem sejam exibidas novamente. Integrar esse controle ao tratamento do eco do próprio envio, que hoje usa tópico, texto e horário e não cobre a deduplicação geral.

  Manter distintas mensagens que tenham o mesmo conteúdo, mas IDs diferentes. Definir um limite para os IDs mantidos em memória, compatível com o uso do cliente, sem criar um histórico permanente de mensagens apenas para essa finalidade. Considerar separadamente a compatibilidade com mensagens antigas que chegam sem ID.

  **Concluída quando:** a mesma mensagem atual é exibida uma vez apesar de eco ou reentrega, enquanto dois envios legítimos de texto igual continuam aparecendo como duas mensagens.

- [ ] **12 — Tratar indisponibilidade do broker e encerramento com falha — P2**

  Verificar conexão, publicação e encerramento quando o broker estiver indisponível ou responder lentamente. Retirar esperas de rede que bloqueiem a interface nos caminhos afetados, apresentar o resultado da operação de forma coerente e não perder o texto digitado quando o envio falhar.

  Garantir que uma falha ao publicar a presença offline não impeça a tentativa de desconexão e liberação dos recursos. Manter a separação entre transporte e interface e a atualização dos modelos na thread JavaFX.

  **Concluída quando:** falhas de rede não congelam a interface, envios malsucedidos não aparentam sucesso e o aplicativo consegue encerrar seus recursos mesmo sem conseguir publicar offline.

- [ ] **13 — Conferir o tratamento de grupos com nomes repetidos — P2**

  Definir no comportamento da aplicação se nomes iguais representam grupos distintos identificados por UUID ou se o nome deve identificar um grupo já existente. Não impor unicidade de nome como se fosse uma exigência explícita adicional: o ponto a resolver é a ambiguidade da operação de criar ou encontrar um grupo existente.

  Se grupos homônimos forem permitidos, tornar possível distingui-los na seleção, aproveitando informações como líder e identidade do grupo. Se a regra escolhida impedir repetição, validar no serviço e fornecer retorno adequado à interface, sem criar silenciosamente um segundo grupo.

  **Concluída quando:** criar ou selecionar grupos de mesmo nome tem comportamento definido e permite ao usuário identificar o grupo desejado sem confundir participantes e líderes.

- [ ] **14 — Verificar compilação e execução em ambiente Linux limpo — P2**

  Executar o build sem depender do cache de dependências da máquina de desenvolvimento e iniciar o cliente com o broker local. Revisar a URL placeholder `%REPOURL%` no `pom.xml` e corrigir apenas problemas de configuração ou empacotamento que impeçam resolver dependências, gerar os artefatos e executar a aplicação.

  Conferir os comandos já oferecidos pelo Makefile e pelos scripts, incluindo a cópia das dependências de execução. Esta tarefa é técnica; não inclui atualizar instruções, produzir relatório ou montar o pacote de submissão.

  **Concluída quando:** o projeto pode ser compilado e executado em Linux a partir dos fontes e da configuração versionada, sem depender de artefatos antigos da máquina do desenvolvedor.

- [ ] **15 — Publicar presença offline em quedas abruptas — P3, opcional**

  Configurar Last Will para que o broker publique a presença offline quando detectar uma desconexão inesperada. Manter a publicação explícita no encerramento normal e a republicação online na retomada. Avaliar Will Delay apenas se houver necessidade de evitar oscilações de presença em interrupções breves.

  **Concluída quando:** encerrar o processo abruptamente faz os demais clientes receberem offline após a detecção pelo broker, e reconectar restabelece online. O requisito de presença no encerramento normal já existe; esta tarefa cobre um caso adicional.

- [ ] **16 — Expirar eventos antigos nas filas — P3, opcional**

  Avaliar prazos de validade distintos para solicitações e mensagens e, se necessário, configurar Message Expiry no transporte. Separar essa validade da expiração da sessão MQTT já existente. Garantir que um pedido descartado por expiração não deixe a interface indefinidamente em um estado pendente sem possibilidade de nova tentativa.

  Não reduzir acidentalmente o período de entrega offline validado nas tarefas prioritárias. Implementar somente se houver benefício concreto para o uso do projeto.

  **Concluída quando:** eventos vencidos seguem a política escolhida e o cliente mantém estados utilizáveis após sua expiração, preservando a entrega de mensagens ainda válidas.

As demais extensões mencionadas nos documentos — histórico permanente, exclusão de grupos, propriedades avançadas de MQTT, backend central, novos bancos de dados e reformulação visual — não entram como trabalho necessário para concluir esta etapa. Ajustes cosméticos podem ser tratados depois das pendências funcionais, se surgir uma necessidade concreta.
