#!/usr/bin/env bash
set -euo pipefail

CONTAINER_NAME="cham-orders-api"
HEALTH_URL="http://localhost:8080/v3/api-docs"

echo "Waiting for application health..."

for attempt in $(seq 1 30); do

    if ! docker inspect "$CONTAINER_NAME" >/dev/null 2>&1; then
        echo "Application container does not exist."
        exit 1
    fi

    if [[ "$(docker inspect -f '{{.State.Running}}' "$CONTAINER_NAME")" != "true" ]]; then
        echo "Application container is not running."
        docker logs --tail 100 "$CONTAINER_NAME"
        exit 1
    fi

    if curl --fail --silent --show-error \
        --max-time 5 "$HEALTH_URL" >/dev/null 2>&1; then

        echo "Application health check passed."
        exit 0
    fi

    sleep 10
done

echo "Application health check timed out."
docker logs --tail 100 "$CONTAINER_NAME"
exit 1
