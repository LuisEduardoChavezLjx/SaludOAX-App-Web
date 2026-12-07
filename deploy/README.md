# Despliegue — saludoax.me

VPS Ubuntu 24.04 compartido con otro proyecto (horizontesolidario.social). Cada proyecto tiene su
propio usuario de sistema, directorio, servicio y base de datos; el único componente común es
Caddy, que sirve ambos dominios con HTTPS automático (Let's Encrypt).

## Arquitectura

| Componente | Detalle |
|---|---|
| Caddy | `/etc/caddy/Caddyfile` importa `sitios/*.caddy`; el sitio está en `/etc/caddy/sitios/saludoax.caddy` (copia: `Caddyfile.saludoax`). Sirve `/var/www/saludoax` y envía `/api/*` a `127.0.0.1:8095`. `www` redirige al dominio sin `www`. |
| Backend | Servicio systemd `saludoax-backend` (copia: `saludoax-backend.service`), usuario `saludoax`, `java -Xmx512m -jar /opt/saludoax/app/backend.jar`, perfil `prod`, escucha solo en `127.0.0.1:8095`. |
| Configuración | `/opt/saludoax/app/app.env` (root:saludoax, 640). Plantilla: `app.env.example`. |
| Base de datos | MySQL 8.0 en Docker (`/opt/saludoax/db/docker-compose.yml`, proyecto `saludoax`, contenedor `saludoax-mysql`, volumen `saludoax_mysql_datos`), solo en `127.0.0.1:3307`, zona horaria America/Mexico_City, límite de 768 MB. Credenciales en `/opt/saludoax/db/.env` (root, 600). Plantilla: `db.env.example`. |
| Respaldos | `saludoax-respaldo.timer` diario a las 03:30 ejecuta `/opt/saludoax/respaldar_bd.sh`; guarda `mysqldump` comprimido en `/opt/saludoax/respaldos` y conserva 14 días. |
| Administrador inicial | En el perfil `prod` no se cargan datos de demostración. Si no hay ningún ADMIN, el backend crea uno con `APP_ADMIN_EMAIL` y `APP_ADMIN_PASSWORD` (mínimo 12 caracteres, mayúscula, número y carácter especial). |
| Firewall | UFW permite solo 22, 80 y 443; los puertos 8095 y 3307 no son accesibles desde fuera. |

## DNS (Namecheap → Advanced DNS)

| Tipo | Host | Valor | TTL |
|---|---|---|---|
| A | `@` | IP pública del VPS | Automatic |
| A | `www` | IP pública del VPS | Automatic |

Eliminar cualquier otro registro A, AAAA, CNAME o URL Redirect de `@` y `www`. Caddy obtiene el
certificado en cuanto el dominio resuelve a la IP del VPS.

## Actualizar la aplicación

```bash
./deploy/desplegar.sh            # usa el alias SSH malvados_asociados
```

El script compila desde una copia limpia (sin archivos ignorados), se niega a subir un JAR que
contenga `application.properties`, hace un respaldo de la base, conserva la versión anterior
(`backend.jar.anterior`, `/var/www/saludoax.anterior`) y reinicia el servicio.

## Operación

```bash
sudo systemctl status saludoax-backend
sudo journalctl -u saludoax-backend -f
sudo systemctl start saludoax-respaldo.service          # respaldo inmediato
sudo docker compose -p saludoax -f /opt/saludoax/db/docker-compose.yml --env-file /opt/saludoax/db/.env ps
```

Restaurar un respaldo:

```bash
set -a; . /opt/saludoax/db/.env; set +a
zcat /opt/saludoax/respaldos/saludoax_AAAAMMDD_HHMMSS.sql.gz \
  | sudo docker exec -i -e MYSQL_PWD="$MYSQL_PASSWORD" saludoax-mysql mysql -u"$MYSQL_USER" "$MYSQL_DATABASE"
```

## Bases existentes con V12 fallida

`sql/reparar_v12_fallida.sql` repara una base en la que V12 falló por citas activas duplicadas:
cancela las duplicadas (conserva ATENDIDA, luego CONFIRMADA, luego la de menor id), retira sus
turnos en espera, ajusta tiempos fuera de 1–240, quita la columna parcial y borra el registro
fallido de Flyway. Respaldar antes de ejecutarlo.
