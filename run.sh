#!/usr/bin/env bash
# Sobe a API carregando o .env e repassa argumentos extras ao Maven.
set -euo pipefail

cd "$(dirname "$0")"

if [[ -f .env ]]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi

exec mvn spring-boot:run "$@"
