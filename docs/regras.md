Para toda e qualquer implementação, devem ser seguidas à risca as regras descritas abaixo:
Alterar o mínimo de arquivos e linhas possível para cumprir a tarefa; evitar refatorações paralelas fora do escopo.
Respeitar as fronteiras entre camadas:- model: representa estado/conceitos da aplicação; não conhece MQTT, payloads, Jackson ou tópicos.
- protocol: representa o formato das mensagens que trafegam na rede; não contém regra de negócio.
- service: contém regras e operações da aplicação; não conhece JSON, MqttTopic, Paho ou payloads.
- transport/mqtt: adapta MQTT/protocolo para services e services para MQTT.
- ui: consome services/models e não conhece protocolo MQTT.

Nunca desserializar payload de rede diretamente para um model de domínio; converter Payload → dados/model → Service.
Gateways de entrada podem chamar services. Publishers de saída devem receber os dados necessários e não buscar estado em outros services sem necessidade.
Evitar dependências circulares. Se surgirem, preferir separar responsabilidades ou inverter a dependência, sem criar abstrações genéricas desnecessárias.
Não criar models, interfaces, camadas ou abstrações “para o futuro”. Só criar quando houver uma necessidade concreta no código atual.
Preservar comportamento existente e contratos MQTT, salvo quando a tarefa explicitamente exigir mudança.
Não duplicar lógica ou representação sem ganho semântico. Payload e model só devem existir separados quando representam responsabilidades diferentes.
Nunca deixar dívida técnica criada pela própria alteração: sem código antigo comentado, wrappers temporários, TODOs de migração, imports mortos, placeholders ou dois fluxos concorrentes para a mesma responsabilidade.
Manter o código simples, explícito e legível. Preferir soluções específicas e pequenas a frameworks internos, event buses, genéricos complexos ou abstrações excessivas.
Antes de concluir, garantir que o projeto compila e que a alteração não reintroduziu dependências proibidas entre camadas.
Não remover comentários e codigo comentado já existente anteriormente ao início desta tarefa.