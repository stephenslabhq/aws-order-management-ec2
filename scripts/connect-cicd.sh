#!/usr/bin/env bash

set -Eeuo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TERRAFORM_DIR="$PROJECT_ROOT/terraform/environments/dev"

AWS_PROFILE="${AWS_PROFILE:-Logik}"
AWS_REGION="${AWS_REGION:-eu-west-2}"

LOG_DIR="/tmp/aws-order-management-tunnels"
PORTS=(8080 9000 8081)
SESSION_PIDS=()

cleanup() {
    trap - EXIT INT TERM

    echo
    echo "Closing AWS service tunnels..."

    for pid in "${SESSION_PIDS[@]}"; do
        kill -TERM -- "-$pid" 2>/dev/null || true
    done

    for pid in "${SESSION_PIDS[@]}"; do
        wait "$pid" 2>/dev/null || true
    done

    sleep 2

    for port in "${PORTS[@]}"; do
        if ss -lnt | grep -qE ":${port}[[:space:]]"; then
            echo "WARNING: Port $port is still listening."
        else
            echo "Port $port released."
        fi
    done

    echo "Tunnel cleanup finished."
}

trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

echo "Checking dependencies..."

for cmd in aws terraform ss setsid; do
    command -v "$cmd" >/dev/null || {
        echo "Missing dependency: $cmd"
        exit 1
    }
done

echo "Checking AWS authentication..."

aws sts get-caller-identity \
    --profile "$AWS_PROFILE" \
    --region "$AWS_REGION" >/dev/null

echo "Retrieving Jenkins instance ID..."

JENKINS_ID="$(
    terraform -chdir="$TERRAFORM_DIR" state show module.cicd.aws_instance.jenkins |
    awk -F'"' '/^[[:space:]]*id[[:space:]]*=/ {print $2; exit}'
)"

[[ -n "$JENKINS_ID" ]] || {
    echo "Could not retrieve Jenkins instance ID."
    exit 1
}

echo "Jenkins instance: $JENKINS_ID"

echo "Checking SSM connectivity..."

PING_STATUS="$(
    aws ssm describe-instance-information \
        --filters "Key=InstanceIds,Values=$JENKINS_ID" \
        --query 'InstanceInformationList[0].PingStatus' \
        --output text \
        --profile "$AWS_PROFILE" \
        --region "$AWS_REGION"
)"

[[ "$PING_STATUS" == "Online" ]] || {
    echo "Jenkins instance is not online in SSM."
    exit 1
}

echo "Checking local ports..."

for port in "${PORTS[@]}"; do
    if ss -lnt | grep -qE ":${port}[[:space:]]"; then
        echo "Port $port is already occupied. Aborting."
        exit 1
    fi
done

mkdir -p "$LOG_DIR"

start_tunnel() {
    local service="$1"
    local local_port="$2"
    local remote_port="$3"

    echo "Starting $service tunnel..."

    setsid aws ssm start-session \
        --target "$JENKINS_ID" \
        --document-name AWS-StartPortForwardingSession \
        --parameters "{\"portNumber\":[\"$remote_port\"],\"localPortNumber\":[\"$local_port\"]}" \
        --profile "$AWS_PROFILE" \
        --region "$AWS_REGION" \
        >"$LOG_DIR/${service,,}.log" 2>&1 &

    SESSION_PIDS+=("$!")
}

wait_for_tunnel() {
    local service="$1"
    local port="$2"
    local pid="$3"

    for attempt in {1..30}; do
        if ss -lnt | grep -qE ":${port}[[:space:]]"; then
            echo "$service is ready."
            return 0
        fi

        kill -0 "$pid" 2>/dev/null || {
            cat "$LOG_DIR/${service,,}.log"
            return 1
        }

        sleep 1
    done

    echo "$service tunnel timed out."
    cat "$LOG_DIR/${service,,}.log"
    return 1
}

start_tunnel "Jenkins" 8080 8080
start_tunnel "SonarQube" 9000 9000
start_tunnel "Nexus" 8081 8081

wait_for_tunnel "Jenkins" 8080 "${SESSION_PIDS[0]}"
wait_for_tunnel "SonarQube" 9000 "${SESSION_PIDS[1]}"
wait_for_tunnel "Nexus" 8081 "${SESSION_PIDS[2]}"

echo
echo "======================================"
echo " AWS CI/CD SERVICES ARE ACCESSIBLE"
echo "======================================"
echo "Jenkins:   http://localhost:8080"
echo "SonarQube: http://localhost:9000"
echo "Nexus:     http://localhost:8081"
echo
echo "Press Ctrl+C to disconnect."
echo "======================================"

wait