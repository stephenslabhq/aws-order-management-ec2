#!/usr/bin/env bash
set -euo pipefail

REGION="eu-west-2"
ACCOUNT_ID="081210442423"
REPOSITORY="aws-order-management-ec2/dev"
SECRET_NAME="aws-order-management-ec2/dev/application"

CONTAINER_NAME="cham-orders-api"
DEPLOYMENT_DIR="/opt/cham-orders/deployment"
IMAGE_TAG_FILE="${DEPLOYMENT_DIR}/image-tag"

ECR_REGISTRY="${ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com"

echo "===== APPLICATION DEPLOYMENT STARTED ====="

# 1. Read and validate image tag
if [[ ! -f "$IMAGE_TAG_FILE" ]]; then
    echo "ERROR: Image tag file not found."
    exit 1
fi

IMAGE_TAG="$(tr -d '[:space:]' < "$IMAGE_TAG_FILE")"

if [[ ! "$IMAGE_TAG" =~ ^build-[0-9]+$ ]]; then
    echo "ERROR: Invalid image tag."
    exit 1
fi

IMAGE_URI="${ECR_REGISTRY}/${REPOSITORY}:${IMAGE_TAG}"

echo "Deploying image: ${IMAGE_URI}"

# 2. Retrieve runtime configuration
echo "Retrieving application configuration from Secrets Manager."

SECRET_JSON="$(aws secretsmanager get-secret-value \
    --secret-id "$SECRET_NAME" \
    --region "$REGION" \
    --query SecretString \
    --output text)"

DB_URL="$(jq -er '.DB_URL' <<< "$SECRET_JSON")"
DB_USERNAME="$(jq -er '.DB_USERNAME' <<< "$SECRET_JSON")"
DB_PASSWORD="$(jq -er '.DB_PASSWORD' <<< "$SECRET_JSON")"
JWT_SECRET="$(jq -er '.JWT_SECRET' <<< "$SECRET_JSON")"

unset SECRET_JSON

if [[ ${#JWT_SECRET} -lt 32 ]]; then
    echo "ERROR: JWT secret does not meet minimum length."
    exit 1
fi

# 3. Authenticate with ECR
echo "Authenticating with Amazon ECR."

aws ecr get-login-password --region "$REGION" |
    docker login \
        --username AWS \
        --password-stdin "$ECR_REGISTRY"

# 4. Pull new image BEFORE stopping existing container
echo "Pulling application image."

docker pull "$IMAGE_URI"

# 5. Create protected runtime environment file
ENV_FILE="/opt/cham-orders/${CONTAINER_NAME}.env"

umask 077

cat > "$ENV_FILE" <<EOF
DB_URL=${DB_URL}
DB_USERNAME=${DB_USERNAME}
DB_PASSWORD=${DB_PASSWORD}
JWT_SECRET=${JWT_SECRET}
JWT_EXPIRATION_SECONDS=3600
EOF

chmod 600 "$ENV_FILE"

unset DB_URL DB_USERNAME DB_PASSWORD JWT_SECRET

# 6. Replace existing application container
echo "Replacing application container."

docker rm -f "$CONTAINER_NAME" 2>/dev/null || true

docker run -d \
    --name "$CONTAINER_NAME" \
    --restart unless-stopped \
    --user 10001:10001 \
    --publish 8080:8080 \
    --env-file "$ENV_FILE" \
    "$IMAGE_URI"

echo "Application container started."
echo "===== APPLICATION DEPLOYMENT STARTED SUCCESSFULLY ====="
