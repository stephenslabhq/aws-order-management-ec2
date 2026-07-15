#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
ENV_FILE="${ENV_FILE:-$PROJECT_ROOT/.env}"

pass() {
  printf 'PASS: %s\n' "$1"
}

fail() {
  printf 'FAIL: %s\n' "$1" >&2
  exit 1
}

load_env_file() {
  [[ -f "$ENV_FILE" ]] || return 0

  while IFS='=' read -r key value || [[ -n "$key" ]]; do
    key="${key%$'\r'}"
    value="${value%$'\r'}"
    [[ -z "$key" || "$key" == \#* ]] && continue

    case "$key" in
      BASE_URL|SERVER_PORT|LOCAL_ADMIN_USERNAME|LOCAL_ADMIN_PASSWORD|LOCAL_OPERATOR_PASSWORD)
        if [[ -z "${!key+x}" ]]; then
          if [[ "$value" == \"*\" && "$value" == *\" ]]; then
            value="${value:1:${#value}-2}"
          elif [[ "$value" == \'*\' && "$value" == *\' ]]; then
            value="${value:1:${#value}-2}"
          fi
          printf -v "$key" '%s' "$value"
          export "$key"
        fi
        ;;
    esac
  done < "$ENV_FILE"
}

require_safe_value() {
  local variable_name="$1"
  local value="${!variable_name:-}"

  [[ -n "${value//[[:space:]]/}" ]] || fail "$variable_name is required"
  [[ "${value,,}" != *replace-with* ]] || fail "$variable_name still uses a public placeholder"
}

json_escape() {
  local value="$1"
  value="${value//\\/\\\\}"
  value="${value//\"/\\\"}"
  value="${value//$'\n'/\\n}"
  value="${value//$'\r'/\\r}"
  value="${value//$'\t'/\\t}"
  printf '%s' "$value"
}

json_string() {
  local key="$1"
  local file="$2"
  local match

  match="$(grep -oE "\"${key}\"[[:space:]]*:[[:space:]]*\"[^\"]*\"" "$file" | sed -n '1p')"
  [[ -n "$match" ]] || return 1
  match="${match#*:}"
  match="${match#\"}"
  match="${match%\"}"
  printf '%s' "$match"
}

header_value() {
  local header_name="$1"
  local file="$2"

  awk -F': ' -v expected="${header_name,,}" '
    tolower($1) == expected {
      gsub("\\r", "", $2)
      value = $2
    }
    END { print value }
  ' "$file"
}

expect_body() {
  local expression="$1"
  local description="$2"

  grep -Eq "$expression" "$BODY_FILE" || fail "$description"
}

expect_error_contract() {
  local expected_code="$1"

  expect_body "\"code\"[[:space:]]*:[[:space:]]*\"${expected_code}\"" \
    "expected ApiError code $expected_code"
  expect_body "\"timestamp\"[[:space:]]*:[[:space:]]*\"[^\"]+\"" \
    "ApiError timestamp is missing"
  expect_body "\"path\"[[:space:]]*:[[:space:]]*\"[^\"]+\"" \
    "ApiError path is missing"
  expect_body "\"correlationId\"[[:space:]]*:[[:space:]]*\"${CORRELATION_ID}\"" \
    "ApiError correlationId was not propagated"
  expect_body "\"fieldErrors\"[[:space:]]*:[[:space:]]*\{" \
    "ApiError fieldErrors is missing"
}

request() {
  local label="$1"
  local method="$2"
  local path="$3"
  local expected_status="$4"
  local token="${5:-}"
  local content_type="${6:-}"
  local data="${7:-}"
  local status_code
  local response_correlation_id
  local -a curl_args=(
    --silent
    --show-error
    --connect-timeout 5
    --max-time "${SMOKE_TIMEOUT_SECONDS:-30}"
    --request "$method"
    --header "X-Correlation-ID: $CORRELATION_ID"
    --dump-header "$HEADER_FILE"
    --output "$BODY_FILE"
    --write-out '%{http_code}'
  )

  [[ -z "$token" ]] || curl_args+=(--header "Authorization: Bearer $token")
  [[ -z "$content_type" ]] || curl_args+=(--header "Content-Type: $content_type")
  [[ -z "$data" ]] || curl_args+=(--data "$data")

  if ! status_code="$(curl "${curl_args[@]}" "$BASE_URL$path")"; then
    fail "$label request could not reach the API"
  fi
  [[ "$status_code" == "$expected_status" ]] \
    || fail "$label expected HTTP $expected_status but received HTTP $status_code"

  response_correlation_id="$(header_value "X-Correlation-ID" "$HEADER_FILE")"
  [[ "$response_correlation_id" == "$CORRELATION_ID" ]] \
    || fail "$label did not propagate X-Correlation-ID"

  pass "$label -> HTTP $status_code"
}

load_env_file

LOCAL_ADMIN_USERNAME="${LOCAL_ADMIN_USERNAME:-admin}"
BASE_URL="${BASE_URL:-http://localhost:${SERVER_PORT:-8080}}"
BASE_URL="${BASE_URL%/}"

require_safe_value LOCAL_ADMIN_PASSWORD
require_safe_value LOCAL_OPERATOR_PASSWORD
[[ ${#LOCAL_OPERATOR_PASSWORD} -ge 12 && ${#LOCAL_OPERATOR_PASSWORD} -le 72 ]] \
  || fail "LOCAL_OPERATOR_PASSWORD must contain between 12 and 72 characters"

command -v curl >/dev/null 2>&1 || fail "curl is required"

RUN_ID="$(date +%s)-$$"
OPERATOR_USERNAME="operator-smoke-$RUN_ID"
CUSTOMER_EMAIL="aurora.$RUN_ID@example.test"
FIRST_SKU="NOTE-$RUN_ID"
SECOND_SKU="PEN-$RUN_ID"
MAXIMUM_SKU="MAX-$RUN_ID"
OVER_LIMIT_SKU="OVER-$RUN_ID"
DENIED_SKU="DENIED-$RUN_ID"
CORRELATION_ID="cham-orders-smoke-$RUN_ID"

TMP_DIR="$(mktemp -d)"
BODY_FILE="$TMP_DIR/body.json"
HEADER_FILE="$TMP_DIR/headers.txt"
trap 'rm -rf "$TMP_DIR"' EXIT

ADMIN_USERNAME_JSON="$(json_escape "$LOCAL_ADMIN_USERNAME")"
ADMIN_PASSWORD_JSON="$(json_escape "$LOCAL_ADMIN_PASSWORD")"
OPERATOR_PASSWORD_JSON="$(json_escape "$LOCAL_OPERATOR_PASSWORD")"

printf '===== CHAM ORDERS RELEASE-CANDIDATE SMOKE TEST =====\n'

printf -v payload '{"username":"%s","password":"%s"}' \
  "$ADMIN_USERNAME_JSON" "$ADMIN_PASSWORD_JSON"
request "Login ADMIN" POST "/api/v1/auth/login" 200 "" "application/json" "$payload"
ADMIN_TOKEN="$(json_string accessToken "$BODY_FILE")" || fail "ADMIN login did not return an access token"

printf -v payload '{"username":"%s","password":"%s","role":"OPERATOR"}' \
  "$OPERATOR_USERNAME" "$OPERATOR_PASSWORD_JSON"
request "Create synthetic OPERATOR" POST "/api/v1/users" 201 "$ADMIN_TOKEN" "application/json" "$payload"

printf -v payload '{"username":"%s","password":"%s"}' \
  "$OPERATOR_USERNAME" "$OPERATOR_PASSWORD_JSON"
request "Login OPERATOR" POST "/api/v1/auth/login" 200 "" "application/json" "$payload"
OPERATOR_TOKEN="$(json_string accessToken "$BODY_FILE")" || fail "OPERATOR login did not return an access token"

printf -v payload '{"name":"Aurora Example","email":"%s","phone":"+57 300 000 0001"}' \
  "$CUSTOMER_EMAIL"
request "Create customer" POST "/api/v1/customers" 201 "$ADMIN_TOKEN" "application/json" "$payload"
CUSTOMER_ID="$(json_string id "$BODY_FILE")" || fail "customer response did not contain an id"

printf -v payload '{"sku":"%s","name":"Synthetic Notebook","description":"Portfolio demonstration product","price":24.90}' \
  "$FIRST_SKU"
request "Create product 1" POST "/api/v1/products" 201 "$ADMIN_TOKEN" "application/json" "$payload"
FIRST_PRODUCT_ID="$(json_string id "$BODY_FILE")" || fail "first product response did not contain an id"

printf -v payload '{"sku":"%s","name":"Synthetic Pen","description":"Second portfolio product","price":3.35}' \
  "$SECOND_SKU"
request "Create product 2" POST "/api/v1/products" 201 "$ADMIN_TOKEN" "application/json" "$payload"
SECOND_PRODUCT_ID="$(json_string id "$BODY_FILE")" || fail "second product response did not contain an id"

printf -v payload '{"customerId":"%s","items":[{"productId":"%s","quantity":2},{"productId":"%s","quantity":3}]}' \
  "$CUSTOMER_ID" "$FIRST_PRODUCT_ID" "$SECOND_PRODUCT_ID"
request "Create two-item order" POST "/api/v1/orders" 201 "$OPERATOR_TOKEN" "application/json" "$payload"
ORDER_ID="$(json_string id "$BODY_FILE")" || fail "order response did not contain an id"
expect_body '"total"[[:space:]]*:[[:space:]]*59\.85([^0-9]|$)' "server total is not 59.85"
pass "Server-calculated total = 59.85"

printf -v payload '{"name":"Updated Synthetic Notebook","description":"Updated after order creation","price":99.99}'
request "Update product after order" PUT "/api/v1/products/$FIRST_PRODUCT_ID" 200 "$ADMIN_TOKEN" "application/json" "$payload"

request "Read historical order snapshot" GET "/api/v1/orders/$ORDER_ID" 200 "$OPERATOR_TOKEN"
expect_body '"productName"[[:space:]]*:[[:space:]]*"Synthetic Notebook"' \
  "historical product name snapshot was not preserved"
expect_body '"productSku"[[:space:]]*:[[:space:]]*"'"$FIRST_SKU"'"' \
  "historical SKU snapshot was not preserved"
expect_body '"unitPrice"[[:space:]]*:[[:space:]]*24\.9(0)?([^0-9]|$)' \
  "historical unit-price snapshot was not preserved"
pass "Historical name, SKU and price snapshot"

request "Confirm PENDING order" PATCH "/api/v1/orders/$ORDER_ID/status" 200 "$OPERATOR_TOKEN" \
  "application/json" '{"status":"CONFIRMED"}'
expect_body '"status"[[:space:]]*:[[:space:]]*"CONFIRMED"' "order was not confirmed"

request "Reject invalid terminal transition" PATCH "/api/v1/orders/$ORDER_ID/status" 422 "$OPERATOR_TOKEN" \
  "application/json" '{"status":"CANCELLED"}'
expect_error_contract "INVALID_ORDER_STATUS_TRANSITION"

request "Paginated filtered query" GET \
  "/api/v1/orders?page=0&size=20&status=CONFIRMED&customerId=$CUSTOMER_ID" 200 "$OPERATOR_TOKEN"
expect_body "\"id\"[[:space:]]*:[[:space:]]*\"$ORDER_ID\"" "filtered page does not contain the order"

request "OPERATOR reads products" GET "/api/v1/products?page=0&size=20" 200 "$OPERATOR_TOKEN"

printf -v payload '{"sku":"%s","name":"Must Not Be Created","price":1.00}' "$DENIED_SKU"
request "Reject OPERATOR product creation" POST "/api/v1/products" 403 "$OPERATOR_TOKEN" \
  "application/json" "$payload"
expect_error_contract "FORBIDDEN"

request "Reject OPERATOR user listing" GET "/api/v1/users" 403 "$OPERATOR_TOKEN"
expect_error_contract "FORBIDDEN"
request "Allow ADMIN user listing" GET "/api/v1/users" 200 "$ADMIN_TOKEN"

printf -v payload '{"sku":"%s","name":"Maximum Price Product","price":999999999999.99}' "$MAXIMUM_SKU"
request "Accept maximum product price" POST "/api/v1/products" 201 "$ADMIN_TOKEN" "application/json" "$payload"
MAXIMUM_PRODUCT_ID="$(json_string id "$BODY_FILE")" || fail "maximum-price product response did not contain an id"

printf -v payload '{"sku":"%s","name":"Excessive Price Product","price":1000000000000.00}' "$OVER_LIMIT_SKU"
request "Reject price above maximum" POST "/api/v1/products" 400 "$ADMIN_TOKEN" "application/json" "$payload"
expect_error_contract "VALIDATION_ERROR"
expect_body '"price"[[:space:]]*:' "price validation field error is missing"

printf -v payload '{"customerId":"%s","items":[{"productId":"%s","quantity":1001}]}' \
  "$CUSTOMER_ID" "$MAXIMUM_PRODUCT_ID"
request "Reject quantity 1001" POST "/api/v1/orders" 400 "$OPERATOR_TOKEN" "application/json" "$payload"
expect_error_contract "VALIDATION_ERROR"
expect_body '"([^"]*\.)?quantity"[[:space:]]*:' "quantity validation field error is missing"

request "Unknown route" GET "/api/v1/does-not-exist" 404 "$OPERATOR_TOKEN"
expect_error_contract "ROUTE_NOT_FOUND"

request "Unsupported HTTP method" PUT "/api/v1/products" 405 "$ADMIN_TOKEN" "application/json" '{}'
expect_error_contract "METHOD_NOT_ALLOWED"

request "Unsupported Content-Type" POST "/api/v1/products" 415 "$ADMIN_TOKEN" "text/plain" "not-json"
expect_error_contract "UNSUPPORTED_MEDIA_TYPE"

printf '===== ALL SMOKE CHECKS PASSED =====\n'
