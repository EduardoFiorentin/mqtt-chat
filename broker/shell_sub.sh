#!/bin/bash

# Inscrever e monitorar todos os tópicos do broker 
docker exec -it mqtt5 mosquitto_sub \
    -h localhost \
    -t "#" \
    -v --id "00000000-0000-0000-0000-000000000003" \
    -c -q 1
