#!/usr/bin/env bash

set -euo pipefail

cd /home/ubuntu/backend

docker compose -f docker-compose.cert.renew.yaml run --rm certbot
# Reload the existing Nginx container directly; Compose needs ECR_IMAGE to parse the production file.
docker exec backend-nginx-1 nginx -s reload
