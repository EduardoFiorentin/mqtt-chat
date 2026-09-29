package br.edu.mqttchat.client.protocol.models.requests;

import java.util.UUID;

// Alvo: 
// {
//   "type": "group_join_request",
//   "request_id": "6d99e670-14bb-4b80-8659-a9e4ef23bb11",
//   "from": "00000000-0000-0000-0000-000000000002",
//   "data": {
//     "groupId": "00000000-0000-0000-0000-000000000003"
//   }
// }

public sealed interface RequestBaseInterface
    permits ChatRequestPayload,
            ChatAcceptPayload,
            ChatRejectPayload,
            GroupJoinRequestPayload,
            GroupJoinAcceptPayload,
            GroupJoinRejectPayload {

    String type();
    UUID requestId();
    UUID from();
}
