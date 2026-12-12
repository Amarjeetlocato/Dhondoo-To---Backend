#!/usr/bin/env bash
set -euo pipefail

ENV_NAME="${1:-dev}"
SUITE="${2:-smoke}"
BASE_URL_OVERRIDE="${BASE_URL_OVERRIDE:-}"

if [[ "$ENV_NAME" != "dev" && "$ENV_NAME" != "prod" ]]; then
  echo "ERROR: Environment must be 'dev' or 'prod'. Got: $ENV_NAME"
  exit 1
fi

if [[ "$ENV_NAME" == "prod" && "$SUITE" != "smoke" ]]; then
  echo "SAFETY BLOCK: Only 'smoke' suite is permitted against production!"
  exit 1
fi

if ! command -v newman >/dev/null 2>&1; then
  echo "ERROR: newman not found. Install with: npm install -g newman newman-reporter-htmlextra"
  exit 1
fi

if ! command -v node >/dev/null 2>&1; then
  echo "ERROR: node not found. Node.js is required to run run-master.js."
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
NODE_ARGS=("$SCRIPT_DIR/run-master.js" "--env" "$ENV_NAME" "--target" "$SUITE")

[[ -n "${USER_EMAIL:-}" ]] && NODE_ARGS+=("--user-email" "$USER_EMAIL")
[[ -n "${USER_PASSWORD:-}" ]] && NODE_ARGS+=("--user-password" "$USER_PASSWORD")
[[ -n "$BASE_URL_OVERRIDE" ]] && NODE_ARGS+=("--base-url" "$BASE_URL_OVERRIDE")

node "${NODE_ARGS[@]}"
