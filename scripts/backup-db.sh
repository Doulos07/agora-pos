#!/usr/bin/env bash
set -euo pipefail

# Genera un backup en formato custom de PostgreSQL desde el servicio Docker "db"
# y elimina archivos más antiguos que RETENTION_DAYS (default: 14).

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
BACKUP_DIR="${BACKUP_DIR:-${REPO_ROOT}/backups}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"

if [[ -f "${REPO_ROOT}/.env" ]]; then
  set -a
  # shellcheck disable=SC1091
  source "${REPO_ROOT}/.env"
  set +a
fi

DB_NAME="${DB_NAME:-agora_db}"
DB_USER="${DB_USER:-postgres}"

mkdir -p "${BACKUP_DIR}"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
TARGET="${BACKUP_DIR}/${DB_NAME}_${TIMESTAMP}.dump"

echo "Generando backup de ${DB_NAME} en ${TARGET}..."
docker compose -f "${REPO_ROOT}/docker-compose.yml" exec -T db \
  pg_dump -U "${DB_USER}" -d "${DB_NAME}" --format=custom --no-owner --no-acl > "${TARGET}"

if [[ ! -s "${TARGET}" ]]; then
  echo "Error: el backup generado está vacío." >&2
  rm -f "${TARGET}"
  exit 1
fi

echo "Backup generado correctamente ($(du -h "${TARGET}" | cut -f1))."

# Rotación por antigüedad
find "${BACKUP_DIR}" -type f -name "${DB_NAME}_*.dump" -mtime "+${RETENTION_DAYS}" -print -delete || true
