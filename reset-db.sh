#!/usr/bin/env bash
# Remove o banco SQLite (e arquivos auxiliares) para recomeçar do zero.
# Uso: ./reset-db.sh [caminho-do-banco]
set -euo pipefail

cd "$(dirname "$0")"

if pgrep -f '[A]utoEletricaAiAgentApplication' >/dev/null 2>&1; then
  echo "A aplicação está rodando. Pare-a (Ctrl+C) antes de resetar o banco." >&2
  exit 1
fi

if [[ -f .env ]]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi

DB="${1:-${SQLITE_DB_PATH:-./data/md_auto_eletrica.db}}"
rm -f "$DB" "$DB-shm" "$DB-wal" "$DB-journal"

echo "Banco removido: $DB"
echo "O banco e o seed da base de conhecimento serão recriados no próximo start."
