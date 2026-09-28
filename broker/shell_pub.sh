#!/bin/bash

USER="admin"
PASS="admin"
TOPIC="mqttchat/v1/control/123"
# MESSAGE="{\"teste\":\"Ola,_otário5!\"}"
MESSAGE="{\"type\":\"group_join_request\",\"requestId\":\"6d99e670-14bb-4b80-8659-a9e4ef23bb11\",\"from\":\"alice\",\"data\":{\"groupName\":\"redes\"}}"


# Publicar mensagem 
docker exec -it mqtt5 mosquitto_pub -h localhost \
    -t $TOPIC \
    -m $MESSAGE \
    -u $USER -P $PASS \
    -i "cliente-unico-pub" \
    -c -q 1