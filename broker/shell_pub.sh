#!/bin/bash

USER="admin"
PASS="admin"
TOPIC="chat/group/"
MESSAGE="{\"teste\":\"Ola,_otário!\"}"


# Publicar mensagem 
docker exec -it mqtt5 mosquitto_pub -h localhost \
    -t $TOPIC \
    -m $MESSAGE \
    -u $USER -P $PASS