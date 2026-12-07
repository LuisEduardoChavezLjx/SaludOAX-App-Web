#!/usr/bin/env bash
set -euo pipefail

SERVIDOR="${SERVIDOR:-malvados_asociados}"
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
TRABAJO="$(mktemp -d)"
trap 'rm -rf "$TRABAJO"' EXIT

echo "== Copia limpia del proyecto (sin archivos ignorados por git)"
cd "$RAIZ"
git ls-files -c -o --exclude-standard -z | xargs -0 cp --parents -t "$TRABAJO"

echo "== Backend"
(cd "$TRABAJO/backend" && ./mvnw -B -q clean package -DskipTests)
if unzip -l "$TRABAJO/backend/target/backend-0.1.0.jar" | grep -qE 'BOOT-INF/classes/application(-local)?\.properties$'; then
  echo "El JAR contiene un archivo de configuracion con secretos; se cancela el despliegue" >&2
  exit 1
fi

echo "== Frontend"
(cd "$TRABAJO/frontend" && npm ci --silent && VITE_API_BASE_URL=/api npx vite build --outDir "$TRABAJO/dist" >/dev/null)

echo "== Subida a $SERVIDOR"
ssh "$SERVIDOR" 'rm -rf /tmp/saludoax_despliegue && mkdir -p /tmp/saludoax_despliegue/frontend'
scp -q "$TRABAJO/backend/target/backend-0.1.0.jar" "$SERVIDOR:/tmp/saludoax_despliegue/backend.jar"
scp -q -r "$TRABAJO/dist/." "$SERVIDOR:/tmp/saludoax_despliegue/frontend/"

echo "== Instalacion y reinicio"
ssh "$SERVIDOR" 'set -e
D=/tmp/saludoax_despliegue
F=$(date +%Y%m%d_%H%M%S)
sudo systemctl start saludoax-respaldo.service
sudo cp -a /opt/saludoax/app/backend.jar /opt/saludoax/app/backend.jar.anterior
sudo install -o root -g saludoax -m 640 $D/backend.jar /opt/saludoax/app/backend.jar
sudo systemctl restart saludoax-backend
for i in $(seq 1 60); do
  curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8095/api/especialidades | grep -q 401 && break
  sleep 2
done
systemctl is-active saludoax-backend
sudo rm -rf /var/www/saludoax.anterior
sudo cp -a /var/www/saludoax /var/www/saludoax.anterior
sudo find /var/www/saludoax -mindepth 1 -delete
sudo cp -r $D/frontend/. /var/www/saludoax/
sudo chown -R root:root /var/www/saludoax
sudo find /var/www/saludoax -type d -exec chmod 755 {} +
sudo find /var/www/saludoax -type f -exec chmod 644 {} +
rm -rf $D
curl -s -o /dev/null -w "https://saludoax.me -> %{http_code}\n" https://saludoax.me/'
echo "== Despliegue terminado"
