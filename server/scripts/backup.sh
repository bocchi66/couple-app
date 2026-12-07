#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SERVER_DIR="$(dirname "$SCRIPT_DIR")"
PB_DATA_DIR="${SERVER_DIR}/pb_data"
BACKUP_DIR="${SERVER_DIR}/backups"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
TMP_DIR="$(mktemp -d)"
ARCHIVE_PATH="${BACKUP_DIR}/pb_backup_${TIMESTAMP}.tar.gz"

mkdir -p "$BACKUP_DIR"

if [ ! -f "${PB_DATA_DIR}/data.db" ]; then
  echo "未找到 ${PB_DATA_DIR}/data.db，跳过备份。"
  rm -rf "$TMP_DIR"
  exit 0
fi

# 使用 sqlite3 .backup 进行一致性热备（若容器外无 sqlite3，则回退直接复制）
if command -v sqlite3 >/dev/null 2>&1; then
  sqlite3 "${PB_DATA_DIR}/data.db" ".backup '${TMP_DIR}/data.db'"
else
  cp "${PB_DATA_DIR}/data.db" "${TMP_DIR}/data.db"
fi

if [ -f "${PB_DATA_DIR}/auxiliary.db" ]; then
  if command -v sqlite3 >/dev/null 2>&1; then
    sqlite3 "${PB_DATA_DIR}/auxiliary.db" ".backup '${TMP_DIR}/auxiliary.db'"
  else
    cp "${PB_DATA_DIR}/auxiliary.db" "${TMP_DIR}/auxiliary.db"
  fi
fi

if [ -d "${PB_DATA_DIR}/storage" ]; then
  cp -a "${PB_DATA_DIR}/storage" "${TMP_DIR}/storage"
fi

tar -czf "$ARCHIVE_PATH" -C "$TMP_DIR" .
rm -rf "$TMP_DIR"

echo "备份完成: ${ARCHIVE_PATH}"

# 保留最近 30 天本地备份
find "$BACKUP_DIR" -name "pb_backup_*.tar.gz" -type f -mtime +30 -delete

# 可选：上传到腾讯云 COS（配置好 coscli 后取消注释）
# coscli cp "$ARCHIVE_PATH" "cos://${COS_BUCKET}/backups/pb_backup_${TIMESTAMP}.tar.gz"
