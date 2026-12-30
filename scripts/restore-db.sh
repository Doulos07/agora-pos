#!/usr/bin/env bash
set -euo pipefail

# Restaura un backup en formato custom generado por scripts/backup-db.sh.
# Uso: ./scripts/restore-db.sh backups/agora_db_YYYYMMDD_HHMMSS.dump
#      FORCE=1 ./scripts/restore-db.sh <archivo.dump>

if [[ $# -lt 1 ]]; then
  echo "Uso: $0 <ruta-al-archivo.dump>" >&2
  exit 1
fi

DUMP_FILE="$1"
if [[ ! -s "${DUMP_FILE}" ]]; then
  echo "Error: no se encontró el archivo o está vacío: ${DUMP_FILE}" >&2
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

if [[ -f "${REPO_ROOT}/.env" ]]; then
  set -a
  # shellcheck disable=SC1091
  source "${REPO_ROOT}/.env"
  set +a
fi

DB_NAME="${DB_NAME:-agora_db}"
DB_USER="${DB_USER:-postgres}"

if [[ "${FORCE:-0}" != "1" ]]; then
  read -r -p "Esto va a reemplazar todos los datos de '${DB_NAME}'. ¿Continuar? [s/N] " confirm
  if [[ "${confirm}" != "s" && "${confirm}" != "S" ]]; then
    echo "Restauración cancelada."
    exit 0
  fi
fi

echo "Restaurando ${DUMP_FILE} en ${DB_NAME}..."
docker compose -f "${REPO_ROOT}/docker-compose.yml" exec -T db \
  pg_restore -U "${DB_USER}" -d "${DB_NAME}" --clean --if-exists --no-owner --no-acl < "${DUMP_FILE}"

echo "Restauración finalizada."
