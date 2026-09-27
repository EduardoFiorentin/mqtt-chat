#!/bin/bash

USER="admin"
PASS="admin"
TOPIC="test/retain"
MESSAGE="{\"teste\":\"Ola,_otário5!\"}"


# Publicar mensagem 
docker exec -it mqtt5 mosquitto_pub -h localhost \
    -t $TOPIC \
    -m $MESSAGE \
    -u $USER -P $PASS \
    -i "cliente-unico-pub" \
    -c -q 1