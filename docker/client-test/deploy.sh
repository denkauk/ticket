#!/bin/bash

echo JstDIt13 | docker login docker.efumo.lv -u efumo --password-stdin
docker pull docker.efumo.lv/pv-int
docker-compose -f docker-compose-client_test.yml --project-name pv-int stop
docker-compose -f docker-compose-client_test.yml --project-name pv-int up -d
