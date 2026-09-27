package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

// Alvo: 
// {
//   "type": "group_join_request",
//   "request_id": "6d99e670-14bb-4b80-8659-a9e4ef23bb11",
//   "from": "alice",
//   "data": {
//     "group_name": "redes"
//   }
// }

public sealed interface RequestBaseInterface permits 
    GroupJoinRequestPayload
{
    // declara os tipos gerais que toda mensagem de
    // request deve ter 
    EControlMessageType type();
    UUID requestId();
    String from();
} 

