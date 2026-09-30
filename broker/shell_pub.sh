#!/bin/bash

USER="admin"
PASS="admin"
TOPIC="mqttchat/v1/control/groups"
# MESSAGE="{\"teste\":\"Ola,_otário5!\"}"
# MESSAGE="{\"type\":\"group_join_request\",\"requestId\":\"6d99e670-14bb-4b80-8659-a9e4ef23bb11\",\"from\":\"00000000-0000-0000-0000-000000000002\",\"data\":{\"groupId\":\"00000000-0000-0000-0000-000000000003\"}}"
MESSAGE="[{\"groupName\":\"redes\",\"groupId\":\"11111111-1111-1111-1111-111111111111\",\"leaderId\":\"00000000-0000-0000-0000-000000000001\",\"membersId\":[\"00000000-0000-0000-0000-000000000001\"]}]"

# Publicar mensagem 
docker exec -it mqtt5 mosquitto_pub -h localhost \
    -t $TOPIC \
    -m $MESSAGE \
    -u $USER -P $PASS \
    -i "00000000-0000-0000-0000-000000000004" \
    -c -q 1 \
    -r 
