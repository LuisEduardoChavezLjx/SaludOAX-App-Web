#!/usr/bin/env bash
set +o history
set -euo pipefail
umask 077

ARCHIVO_ENTORNO="${ARCHIVO_ENTORNO:-/opt/saludoax/app/app.env}"
CONTENEDOR_BD="${CONTENEDOR_BD:-saludoax-mysql}"
CORREO_BASE="${CORREO_ADMINISTRADOR:-mauricioraciel.cruz@gmail.com}"
NOMBRE_ADMINISTRADOR="${NOMBRE_ADMINISTRADOR:-Administrador SaludOAX}"
COSTO_BCRYPT=10
LONGITUD_CONTRASENA=20

fallar() {
  echo "ERROR: $*" >&2
  exit 1
}

leer_variable() {
  grep -E "^$1=" "$ARCHIVO_ENTORNO" | tail -n 1 | cut -d= -f2-
}

[ -r "$ARCHIVO_ENTORNO" ] || fallar "No se puede leer $ARCHIVO_ENTORNO (ejecuta con sudo)"
command -v docker >/dev/null || fallar "docker no esta disponible"
command -v python3 >/dev/null || fallar "python3 no esta disponible"
python3 -c 'import bcrypt' 2>/dev/null || fallar "Falta el modulo bcrypt de python3 (apt install python3-bcrypt)"

URL_BD="$(leer_variable SPRING_DATASOURCE_URL)"
USUARIO_BD="$(leer_variable SPRING_DATASOURCE_USERNAME)"
MYSQL_PWD="$(leer_variable SPRING_DATASOURCE_PASSWORD)"
export MYSQL_PWD
NOMBRE_BD="$(printf '%s' "$URL_BD" | sed -E 's#^jdbc:mysql://[^/]+/([A-Za-z0-9_]+).*$#\1#')"
[ -n "$USUARIO_BD" ] && [ -n "$MYSQL_PWD" ] || fallar "Faltan credenciales de base de datos en $ARCHIVO_ENTORNO"
printf '%s' "$NOMBRE_BD" | grep -qE '^[A-Za-z0-9_]+$' || fallar "No se pudo obtener el nombre de la base de datos de SPRING_DATASOURCE_URL"

consultar() {
  docker exec -i -e MYSQL_PWD "$CONTENEDOR_BD" mysql -u"$USUARIO_BD" "$NOMBRE_BD" -N -B
}

echo "== Revision del esquema"
COLUMNAS="$(printf "SELECT GROUP_CONCAT(column_name ORDER BY column_name) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'usuarios' AND column_name IN ('email','nombre','password_hash','rol_id','activo','password_changed_at','creado_en');\n" | consultar)"
[ "$COLUMNAS" = "activo,creado_en,email,nombre,password_changed_at,password_hash,rol_id" ] || fallar "La tabla usuarios no tiene las columnas esperadas: $COLUMNAS"
UNICO_CORREO="$(printf "SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'usuarios' AND column_name = 'email' AND non_unique = 0;\n" | consultar)"
[ "$UNICO_CORREO" -ge 1 ] || fallar "usuarios.email no tiene restriccion de unicidad"
ROL_ADMIN="$(printf "SELECT id FROM roles WHERE nombre = 'ADMIN';\n" | consultar)"
[ -n "$ROL_ADMIN" ] || fallar "No existe el rol ADMIN"
OBLIGATORIAS_SIN_DEFECTO="$(printf "SELECT GROUP_CONCAT(column_name) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'usuarios' AND is_nullable = 'NO' AND column_default IS NULL AND extra NOT LIKE '%%auto_increment%%' AND column_name NOT IN ('email','nombre','password_hash','rol_id');\n" | consultar)"
[ "$OBLIGATORIAS_SIN_DEFECTO" = "NULL" ] || fallar "usuarios tiene columnas obligatorias no contempladas: $OBLIGATORIAS_SIN_DEFECTO"
echo "Esquema compatible (usuarios, roles, correo unico, rol ADMIN)"

rol_de() {
  printf "SELECT r.nombre FROM usuarios u JOIN roles r ON r.id = u.rol_id WHERE LOWER(u.email) = LOWER('%s');\n" "$1" | consultar
}

CORREO="$(printf '%s' "$CORREO_BASE" | tr '[:upper:]' '[:lower:]')"
printf '%s' "$CORREO" | grep -qE '^[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,}$' || fallar "Correo no valido: $CORREO"

ROL_EXISTENTE="$(rol_de "$CORREO")"
if [ "$ROL_EXISTENTE" = "ADMIN" ]; then
  echo "Ya existe un administrador con el correo $CORREO; no se crea otro."
  exit 0
fi
if [ -n "$ROL_EXISTENTE" ]; then
  ALIAS="${CORREO%@*}+admin@${CORREO#*@}"
  echo "AVISO: $CORREO ya pertenece a una cuenta con rol $ROL_EXISTENTE; se usara el alias $ALIAS"
  CORREO="$ALIAS"
  ROL_EXISTENTE="$(rol_de "$CORREO")"
  if [ "$ROL_EXISTENTE" = "ADMIN" ]; then
    echo "Ya existe un administrador con el correo $CORREO; no se crea otro."
    exit 0
  fi
  [ -z "$ROL_EXISTENTE" ] || fallar "$CORREO tambien existe con rol $ROL_EXISTENTE; elige otro correo con CORREO_ADMINISTRADOR"
fi

echo "== Generacion de contrasena y hash BCrypt (costo $COSTO_BCRYPT)"
CONTRASENA="$(python3 - "$LONGITUD_CONTRASENA" <<'PY'
import secrets, string, sys
n = int(sys.argv[1])
simbolos = "!#%+-=?@^_~*"
clases = [string.ascii_uppercase, string.ascii_lowercase, string.digits, simbolos]
todos = "".join(clases)
while True:
    c = "".join(secrets.choice(todos) for _ in range(n))
    if all(any(x in k for x in c) for k in clases):
        print(c)
        break
PY
)"
printf '%s' "$CONTRASENA" | grep -qE '^.{16,}$' || fallar "Contrasena generada demasiado corta"

HASH="$(printf '%s' "$CONTRASENA" | python3 -c '
import sys, bcrypt
p = sys.stdin.buffer.read()
h = bcrypt.hashpw(p, bcrypt.gensalt(rounds=int(sys.argv[1]), prefix=b"2a"))
assert bcrypt.checkpw(p, h)
print(h.decode())
' "$COSTO_BCRYPT")"
printf '%s' "$HASH" | grep -qE '^\$2[ab]\$10\$[./A-Za-z0-9]{53}$' || fallar "El hash no tiene formato BCrypt compatible con Spring Security"

echo "== Insercion en transaccion"
NOMBRE_SQL="$(printf '%s' "$NOMBRE_ADMINISTRADOR" | sed "s/'/''/g")"
INSERTADOS="$(printf "START TRANSACTION;\nINSERT INTO usuarios (email, nombre, password_hash, rol_id, activo) SELECT '%s', '%s', '%s', id, TRUE FROM roles WHERE nombre = 'ADMIN' AND NOT EXISTS (SELECT 1 FROM usuarios WHERE LOWER(email) = LOWER('%s'));\nSELECT ROW_COUNT();\nCOMMIT;\n" "$CORREO" "$NOMBRE_SQL" "$HASH" "$CORREO" | consultar)"
unset HASH MYSQL_PWD
[ "$INSERTADOS" = "1" ] || fallar "No se inserto el administrador (filas: $INSERTADOS)"

echo
echo "Administrador creado."
echo "  Correo:     $CORREO"
echo "  Contrasena: $CONTRASENA"
echo
echo "Se muestra una sola vez; no se guardo en ningun archivo. Guardala en tu gestor de contrasenas y cambiala al entrar."
unset CONTRASENA
