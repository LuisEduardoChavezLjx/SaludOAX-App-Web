#!/usr/bin/env bash
set -euo pipefail

DESTINO=/opt/saludoax/respaldos
CONSERVAR_DIAS=14
ARCHIVO="$DESTINO/saludoax_$(date +%Y%m%d_%H%M%S).sql.gz"

set -a
. /opt/saludoax/db/.env
set +a

mkdir -p "$DESTINO"
docker exec -e MYSQL_PWD="$MYSQL_PASSWORD" saludoax-mysql \
  mysqldump --single-transaction --no-tablespaces --routines -u"$MYSQL_USER" "$MYSQL_DATABASE" \
  | gzip -9 > "$ARCHIVO.tmp"
mv "$ARCHIVO.tmp" "$ARCHIVO"
chmod 600 "$ARCHIVO"
find "$DESTINO" -name 'saludoax_*.sql.gz' -mtime +"$CONSERVAR_DIAS" -delete
echo "Respaldo creado: $ARCHIVO"
