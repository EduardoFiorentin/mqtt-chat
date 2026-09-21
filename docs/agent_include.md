# Tópicos 

Começar sempre com: 
`mqttchat/v1/`


Principais subtopicos: 
    - solicitações                  `.../request/...`
    - resposta à solicitações       `.../response/...`
    - conversação                   `.../chat/`

    Em: 
    - grupo     `.../group/...`
    - pessoal   `.../personal/...`


Separação:

- solicitação
    - conversa (1x1)
    - entrar em grupo



Pontos de adição: 

- Controle
    - Solicita              `mqttchat/v1/request/enter-group`
    - aceita/rejeita        ``

- Conversa 1x1
    - solicita              `mqttchat/v1/request/chat`
    - aceite/rejeite        `mqttchat/v1/response/chat`
    - tópico de conversa    `mqttchat/v1/chat/personal/<id_user_a>/<id_user_b>`      (vem dentro do payload do response)

- grupos 
    - criar                 `mqttchat/v1/chat/group/create`
    - solicitar entrada     `mqttchat/v1/chat/group/<group_id>/enter`  (ou publicar no controll do adm?)
    - tópico de conversa    `mqttchat/v1/chat/group/<group_id>/conversation`