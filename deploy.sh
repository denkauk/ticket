#!/bin/bash

set -e

test $# -gt 0 || (echo 'Param required'; exit 1)

HOST="leta"
FILENAME="LetaBilling.jar"
DIR_PATH=$(dirname $(realpath $0))
FROM="build/libs"
TO="build"

FROM_DOCKER="docker"
FILENAME_DOCKER="docker-compose.yml"
NEW_FILENAME_DOCKER="docker-compose2.yml"

function docker {
	scp ${DIR_PATH}/${FROM_DOCKER}/${FILENAME_DOCKER} ${HOST}:${TO}/${NEW_FILENAME_DOCKER}
}

function copy {
	scp ${DIR_PATH}/${FROM}/${FILENAME} ${HOST}:${TO}
}

function start {
    ssh ${HOST} "cd "${TO}"; docker-compose -f docker-compose2.yml --project-name billing start"
}

function stop {
    ssh ${HOST} "cd "${TO}"; docker-compose -f docker-compose2.yml --project-name billing stop"
}

function backup {
    ssh ${HOST} "docker exec billing-db bash -c 'pg_dump -U postgres -Fc letabilling > /backup/billing_$(date +%Y-%m-%d_%H:%M:%S).dump'"
}

function deploy {
	  ssh ${HOST} "cd "${TO}"; docker-compose -f docker-compose2.yml --project-name billing build"
    ssh ${HOST} "cd "${TO}"; docker-compose -f docker-compose2.yml --project-name billing up -d"
}

function down {
	  ssh ${HOST} "cd "${TO}"; docker-compose -f docker-compose2.yml --project-name billing down"
}

cd ./docker

if [[ $1 == docker ]]; then
    docker
elif [[ $1 == copy ]]; then
    copy
elif [[ $1 == start ]]; then
    start
elif [[ $1 == stop ]]; then
    stop
elif [[ $1 == backup ]]; then
    backup
elif [[ $1 == deploy ]]; then
    deploy
elif [[ $1 == down ]]; then
    down
else
    echo "Unknown command: $1"
    exit 1
fi