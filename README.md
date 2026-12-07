# SaludOAX

Sistema de gestión de citas médicas para centros de salud del estado de Oaxaca, con estimación
de tiempo de consulta y clasificación de gravedad asistida por IA.

Resuelve un problema real: en clínicas sin tiempo estimado por consulta, los pacientes no saben
cuánto falta para su turno y pierden su lugar por ausentarse brevemente. SaludOAX calcula una
estimación por cita a partir de los signos vitales y el motivo de consulta, y ordena la sala de
espera por triage clínico en lugar de por orden de llegada.

- **Aplicación:** https://saludoax.me
- **API:** https://saludoax.me/api
- **Tablero Kanban:** _(GitHub Projects — pendiente de enlazar)_
- **Prototipo Figma:** _(pendiente de enlazar)_

## Integrantes

| Integrante | Responsabilidad |
|---|---|
| Cruz Bautista Mauricio Raciel | Flujo B — Médicos, estimación IA y sala de espera |
| Chavez Hernandez Luis Eduardo | Flujo A — Pacientes y agendamiento de citas |

## Tecnologías utilizadas

| Capa | Tecnología |
|---|---|
| Backend | Spring Boot 3.3.2, Java 21, Maven (wrapper incluido) |
| Seguridad | Spring Security, JWT HS256 (30 min, lista negra por `jti`), BCrypt |
| Base de datos | MySQL 8.0 con Flyway (migraciones versionadas V1–V14) |
| Frontend | React 18, Vite 5, JavaScript (JSX), Axios, React Router 6, Tailwind CSS 4, lucide-react, Atkinson Hyperlegible empaquetada (sin CDN) |
| IA | Groq (Llama 3.3 70B) vía `RestClient`, con validador clínico y respaldo determinista |
| Correo | SMTP (solo para recuperación de contraseña) |
| Pruebas | JUnit 5 + Mockito, Testcontainers (MySQL 8.0), MockMvc, JaCoCo, Vitest + Testing Library, Bruno |
| Despliegue | VPS Ubuntu, Caddy (HTTPS automático con Let's Encrypt), systemd, MySQL en Docker, respaldo diario |

Las notificaciones al paciente son únicamente visuales: la pantalla "Mi turno" consulta su posición cada 15 segundos. El sistema no envía mensajes por ningún otro canal.

## Estructura del repositorio

```
SaludOAX-App-Web/
├── backend/
│   ├── bruno/                     → Colección de pruebas de API (entorno Local)
│   ├── mvnw                       → Maven Wrapper
│   └── src/
│       ├── main/java/com/saludoax/backend/   → config, controller, dto, exception, model, repository, security, service
│       ├── main/resources/
│       │   ├── application.properties.example
│       │   ├── application-local.properties.example
│       │   ├── application-prod.properties
│       │   └── db/migration/      → Migraciones Flyway V1–V12
│       └── test/                  → Pruebas unitarias y de integración (Testcontainers)
├── frontend/                      → Aplicación React + Vite (src/api, src/components, src/pages, src/utilidades)
├── deploy/                        → Archivos de despliegue (compose de producción, systemd, Nginx)
├── docker-compose.yml             → MySQL 8 para desarrollo local
└── .env.example                   → Variables de docker-compose
```

## Instrucciones de instalación

Requisitos: **Java 21**, **Node.js 18+** y **Docker** (o una instancia propia de MySQL 8).

### 1. Base de datos

```bash
cp .env.example .env
# edita .env con las credenciales de MySQL
docker compose up -d
```

### 2. Backend

```bash
cd backend
cp src/main/resources/application.properties.example src/main/resources/application.properties
cp src/main/resources/application-local.properties.example src/main/resources/application-local.properties
# edita ambos: credenciales de MySQL, jwt.secret propio, app.ia.api-key y SMTP
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

`application.properties` y `application-local.properties` están en `.gitignore` porque contienen secretos; deben copiarse desde sus `.example` antes de compilar. Flyway crea el esquema (V1 a V14) y `DataSeeder` carga los datos de prueba en el primer arranque: 1 administrador, 10 pacientes, 5 médicos con 25 franjas de horario y 10 citas.

```bash
./mvnw clean package -DskipTests
java -jar target/backend-0.1.0.jar --spring.profiles.active=local
```

### 3. Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev        # http://localhost:5173
```

### 4. Pruebas

```bash
cd backend && ./mvnw test      # unitarias + integración (requiere Docker); reporte JaCoCo en target/site/jacoco
cd frontend && npm test        # verificación de contraste WCAG + Vitest
cd frontend && npm run contraste   # solo la verificación de contraste
```

### 5. Parámetros de negocio configurables

| Propiedad | Valor por defecto | Uso |
|---|---|---|
| `app.zona-horaria` | `America/Mexico_City` | Reloj (`Clock`) inyectado en reglas de fecha y hora |
| `app.citas.minutos-anticipacion-minima` | `15` | Anticipación mínima para agendar; la disponibilidad omite franjas más cercanas |
| `app.citas.horas-cancelacion-automatica` | `24` | Horas tras la cita para cancelar las no atendidas |
| `app.citas.cancelacion-automatica.intervalo` | `PT1H` | Frecuencia de la tarea de cancelación (también corre al arrancar) |

En producción se sobrescriben con `APP_ZONA_HORARIA`, `APP_CITAS_MINUTOS_ANTICIPACION_MINIMA`, `APP_CITAS_HORAS_CANCELACION_AUTOMATICA` y `APP_CITAS_CANCELACION_INTERVALO`.

## Credenciales de prueba (solo desarrollo)

Estas cuentas las crea `DataSeeder` únicamente fuera del perfil `prod`. En producción no hay datos de demostración: el backend crea un solo administrador a partir de `APP_ADMIN_EMAIL` y `APP_ADMIN_PASSWORD` (ver [`deploy/README.md`](deploy/README.md)).

| Rol | Email | Contraseña |
|---|---|---|
| **Administrador (evaluación)** | admin@saludoax.com | `Admin123!` |
| Paciente | paciente1@correo.com | `Paciente123!` |
| Médico | medico1@saludoax.com | `Medico123!` |

Los pacientes van de `paciente1@` a `paciente10@correo.com` y los médicos de `medico1@` a `medico5@saludoax.com`. Las contraseñas se almacenan con BCrypt y deben tener mínimo 8 caracteres, una mayúscula, un número y un carácter especial.

## Roles y niveles de acceso

| Rol | Alcance |
|---|---|
| **ADMIN** | Gestiona usuarios y médicos (alta, edición, baja lógica), consulta todas las citas y pacientes |
| **MEDICO** | Su agenda, su sala de espera, la estimación y su confirmación en sus citas, y los pacientes con los que tiene al menos una cita |
| **PACIENTE** | Su perfil de salud, sus citas (agendar y cancelar) y su posición en la sala de espera |

Una cuenta desactivada no puede iniciar sesión (403 "Cuenta desactivada") y sus tokens vigentes dejan de ser aceptados (401).

## API

URL base: `http://localhost:8080/api` (local) · `https://saludoax.me/api` (producción). Todos los endpoints excepto `/auth/**` requieren `Authorization: Bearer <token>`. Los listados aceptan `page`, `size` y `sort`.

### Autenticación

| Método | Endpoint | Acceso | Descripción |
|---|---|---|---|
| POST | `/auth/register` | Público | Registro de paciente |
| POST | `/auth/login` | Público | Devuelve el JWT (403 si la cuenta está desactivada) |
| POST | `/auth/logout` | Autenticado | Invalida el token (lista negra por `jti`) |
| POST | `/auth/recuperar` | Público | Siempre 200 con mensaje neutro; si el correo existe envía el enlace (vigencia 15 min) e invalida enlaces previos |
| POST | `/auth/restablecer` | Público | Restablece la contraseña con el token |

### Pacientes

| Método | Endpoint | Acceso | Descripción |
|---|---|---|---|
| GET | `/pacientes` | ADMIN | Listado paginado, filtro `?nombre=` |
| GET | `/pacientes/{id}` | ADMIN, el propio paciente, médico con cita con ese paciente | Detalle |
| GET | `/pacientes/mi-perfil` | PACIENTE | Perfil propio |
| GET | `/pacientes/mi-turno` | PACIENTE | Posición y espera estimada |
| GET | `/pacientes/ultimos-vitales` | PACIENTE | Últimos signos vitales registrados en una cita |
| POST | `/pacientes` | PACIENTE | Crea su perfil |
| PUT | `/pacientes/{id}` | ADMIN, propietario | Actualiza el perfil |
| DELETE | `/pacientes/{id}` | ADMIN | Elimina un perfil sin citas (409 si tiene citas) |

### Citas, estimación y sala de espera

| Método | Endpoint | Acceso | Descripción |
|---|---|---|---|
| GET | `/citas` | ADMIN | Listado paginado, filtro `?estado=` |
| GET | `/citas/paciente/{id}` | ADMIN, propietario | Citas del paciente |
| GET | `/citas/medico/{id}` | ADMIN, médico propietario | Agenda del médico |
| GET | `/citas/{id}` | ADMIN, participantes | Detalle con estimación |
| POST | `/citas` | PACIENTE, ADMIN | Agenda: médico activo (400), franja de 30 min de su horario (400), horario libre (409) |
| PATCH | `/citas/{id}/estado` | ADMIN, participantes | Máquina de estados (409 si la transición no está permitida; el paciente solo cancela) |
| POST | `/citas/{id}/estimar` | ADMIN, médico de la cita | Calcula gravedad y duración sugeridas |
| GET | `/citas/{id}/estimacion` | ADMIN, participantes | Estimación (sugerida y final) |
| PUT | `/citas/{id}/estimacion/confirmacion` | ADMIN, médico de la cita | Confirma o corrige gravedad y minutos (1–240) |
| POST | `/citas/{id}/turno/iniciar` | ADMIN, médico de la cita | ESPERANDO → EN_CONSULTA (una consulta a la vez) |
| POST | `/citas/{id}/turno/finalizar` | ADMIN, médico de la cita | EN_CONSULTA → FINALIZADO; la cita pasa a ATENDIDA |

### Médicos y especialidades

| Método | Endpoint | Acceso | Descripción |
|---|---|---|---|
| GET | `/medicos` | Autenticado | Listado paginado, filtros `?busqueda=` y `?especialidadId=` |
| GET | `/medicos/{id}` | Autenticado | Detalle con especialidades y horarios |
| GET | `/medicos/{id}/disponibilidad?fecha=AAAA-MM-DD` | Autenticado | Franjas de 30 min del día con `{hora, disponible}` |
| GET | `/medicos/mi-perfil` | MEDICO | Perfil del médico autenticado |
| GET | `/medicos/{id}/sala-espera` | ADMIN, médico propietario | Sala de espera ordenada por triage |
| GET | `/especialidades` | Autenticado | Catálogo de especialidades |

### Administración

| Método | Endpoint | Acceso | Descripción |
|---|---|---|---|
| GET/POST | `/admin/usuarios` | ADMIN | Listado con filtros y alta con perfil |
| PUT | `/admin/usuarios/{id}` | ADMIN | Edición de nombre, correo y contraseña |
| PATCH | `/admin/usuarios/{id}/desactivar` · `/reactivar` | ADMIN | Baja lógica y reactivación |
| GET/POST | `/admin/medicos` | ADMIN | Listado y alta con especialidades y horarios (cédula única: 409) |
| PUT | `/admin/medicos/{id}` | ADMIN | Edición (incluye correo) |
| PATCH | `/admin/medicos/{id}/desactivar` · `/reactivar` | ADMIN | Baja lógica (sincroniza `disponible`) |

### Manejo de errores

Todas las respuestas de error son JSON con `timestamp`, `status`, `error`, `mensaje` y, en errores de validación, `detalle`.

| Código | Cuándo |
|---|---|
| 400 | Regla de negocio, cuerpo ilegible, cabecera o parámetro faltante |
| 401 | Sin token, token inválido, expirado, en lista negra o de una cuenta desactivada; credenciales incorrectas |
| 403 | Rol sin permiso o cuenta desactivada al iniciar sesión |
| 404 | Ruta inexistente |
| 409 | Horario ocupado, transición no permitida, turno en estado incorrecto, cédula duplicada, violación de integridad |
| 422 | Fallo de Bean Validation |

## Triaje de cinco niveles con IA

`POST /api/citas/{id}/estimar` envía a Groq la edad, el sexo, el peso, la presión de la cita, los antecedentes y el motivo (nunca el nombre). Tiempos de espera: **2 s de conexión y 6 s de lectura**.

| Nivel | Clave | Atención | Duración base |
|---|---|---|---|
| 1 | `ROJO` | Inmediata (valorar traslado a urgencias) | 40 min |
| 2 | `NARANJA` | Muy urgente | 40 min |
| 3 | `AMARILLO` | Urgente | 25 min |
| 4 | `VERDE` | Poco urgente | 15 min |
| 5 | `AZUL` | No urgente (control, receta o trámite) | 10 min |

- **Respaldo determinista** (umbrales **pendientes de validación por personal médico**, en `CriteriosTriaje`): sistólica ≥200, diastólica ≥130 o sistólica <80 → ROJO; ≥180, ≥120 o <90 → NARANJA; ≥140 o ≥90 → AMARILLO; motivo de control, resurtido, receta o trámite → AZUL; en otro caso VERDE. Edad ≥65 sube un nivel (tope ROJO).
- **Validador clínico:** si la IA devuelve un nivel más de un escalón menos grave que el respaldo, o un tiempo fuera de 1–240 min, se usa el respaldo.
- **Confirmación del médico:** se guarda el valor sugerido y su origen (`IA` o `RESPALDO`); el médico confirma o corrige nivel y minutos finales, que ordenan la sala.
- **Migración V13:** `URGENTE → NARANJA`, `MODERADA → AMARILLO`, `LEVE → VERDE`.

La sala se ordena por nivel (ROJO → AZUL) y, a igual nivel, por hora de llegada; posición y espera acumulada se calculan con `ROW_NUMBER()` y `SUM() OVER` en una sola consulta.

## Reglas de agenda

- **Anticipación mínima:** una cita debe agendarse al menos 15 minutos antes de su hora; el servidor lo valida con el reloj inyectado y la pantalla muestra «Ya no hay horarios disponibles para hoy. Seleccione otra fecha.» cuando no quedan franjas.
- **Cancelación automática:** cada hora (y al arrancar) se cancelan en una transacción las citas `PENDIENTE` o `CONFIRMADA` sin turno activo en sala cuya hora pasó hace más de 24 horas. Se guarda `motivo_cancelacion` y `cancelada_en` (V14), se libera el horario y el paciente ve el motivo en «Mis citas».

## Diseño y accesibilidad

- Fuente Atkinson Hyperlegible, base de 18 px y control de tamaño A / A+ / A++ (100 / 115 / 130 %) guardado en el navegador.
- Tokens de color semánticos en `@theme` de `src/index.css`; `npm run contraste` comprueba WCAG 2.2 AA (4.5:1 texto, 3:1 interfaz) de cada pareja, triaje y paleta de especialidades.
- Foco visible, `prefers-reduced-motion`, objetivos táctiles de al menos 44 px, navegación inferior en teléfono y lateral en escritorio; las tablas se vuelven tarjetas por debajo de 768 px.
- Componentes base: `Boton`, `DialogoConfirmacion`, `Modal`, `CampoSeleccion`, `CampoTexto`, `Alerta`, `ContenedorDesplazable`, `EtiquetaEspecialidad`, `InsigniaTriaje`, `LeyendaTriaje`.
- Capturas a 360 px (A y A++) y 1280 px en `docs/capturas-ux/`.

## Base de datos

### Diagrama Entidad-Relación

```mermaid
erDiagram
  ROLES ||--o{ USUARIOS : clasifica
  USUARIOS ||--o| PACIENTES : "perfil de"
  USUARIOS ||--o| MEDICOS : "perfil de"
  USUARIOS ||--o{ TOKEN_BLACKLIST : invalida
  USUARIOS ||--o{ PASSWORD_RESET_TOKEN : solicita
  MEDICOS ||--o{ HORARIOS_MEDICO : atiende_en
  MEDICOS ||--o{ CITAS : atiende
  PACIENTES ||--o{ CITAS : agenda
  CITAS ||--o| ESTIMACIONES : genera
  CITAS ||--o| TURNOS_SALA_ESPERA : ocupa
  MEDICOS ||--o{ ESTIMACIONES : confirma
  MEDICOS ||--o{ MEDICO_ESPECIALIDADES : posee
  ESPECIALIDADES ||--o{ MEDICO_ESPECIALIDADES : agrupa

  ROLES {
    bigint id PK
    varchar nombre UK
  }
  USUARIOS {
    bigint id PK
    varchar email UK
    varchar nombre
    varchar password_hash
    datetime password_changed_at
    bigint rol_id FK
    boolean activo
    datetime creado_en
  }
  PACIENTES {
    bigint id PK
    bigint usuario_id UK,FK
    varchar nombre
    varchar telefono
    decimal peso_kg
    int presion_sistolica
    int presion_diastolica
    date fecha_nacimiento
    varchar sexo
    varchar contexto_salud
    datetime creado_en
  }
  MEDICOS {
    bigint id PK
    bigint usuario_id UK,FK
    varchar nombre
    varchar especialidad
    varchar cedula UK
    varchar consultorio
    boolean disponible
    datetime creado_en
  }
  ESPECIALIDADES {
    bigint id PK
    varchar nombre UK
  }
  MEDICO_ESPECIALIDADES {
    bigint medico_id PK,FK
    bigint especialidad_id PK,FK
  }
  HORARIOS_MEDICO {
    bigint id PK
    bigint medico_id FK
    varchar dia_semana
    time hora_inicio
    time hora_fin
  }
  CITAS {
    bigint id PK
    bigint paciente_id FK
    bigint medico_id FK
    datetime fecha_hora
    varchar estado
    decimal peso_kg
    int presion_sistolica
    int presion_diastolica
    varchar contexto_salud
    datetime creado_en
    datetime fecha_hora_activa "generada"
    varchar motivo_cancelacion
    datetime cancelada_en
  }
  ESTIMACIONES {
    bigint id PK
    bigint cita_id UK,FK
    int tiempo_estimado_min
    varchar gravedad
    varchar gravedad_sugerida
    int tiempo_sugerido_min
    varchar origen
    boolean confirmada
    bigint confirmada_por_medico_id FK
    datetime confirmada_en
    datetime creado_en
  }
  TURNOS_SALA_ESPERA {
    bigint id PK
    bigint cita_id UK,FK
    varchar estado
    datetime hora_llegada
  }
  TOKEN_BLACKLIST {
    bigint id PK
    bigint usuario_id FK
    char token_jti UK
    datetime fecha_expiracion
    datetime invalidado_en
  }
  PASSWORD_RESET_TOKEN {
    bigint id PK
    bigint usuario_id FK
    char token_hash UK
    datetime expira_en
    boolean usado
    datetime creado_en
  }
```

### Normalización

El esquema está en **BCNF**: en cada tabla, todo determinante es superclave. Los atributos
multivaluados se resolvieron con tablas propias en lugar de columnas repetidas o campos de texto
con separadores, por lo que la **4FN** se cumple por construcción.

**Relación N:M:** `medicos` — `especialidades` a través de `medico_especialidades`. Un médico puede
tener varias especialidades y una especialidad puede ser cubierta por varios médicos. La tabla
intermedia tiene clave primaria compuesta y ningún atributo propio.

Los enumerados (`estado`, `gravedad`, `sexo`) se modelaron como `VARCHAR` con restricción `CHECK`
en vez del tipo `ENUM` nativo de MySQL, porque `ENUM` provoca discrepancias con Hibernate al
ejecutar `ddl-auto=validate`.

Integridad reforzada en V12: índice único `(medico_id, fecha_hora_activa)` (impide dos citas activas del mismo médico a la misma hora; una cita cancelada libera el horario), CHECK de días y rango de horarios, CHECK de 1–240 min en estimaciones, cédula única.

## Pruebas de API con Bruno

La colección está en [`backend/bruno/`](backend/bruno) con el entorno `Local`. Incluye el inicio de sesión de los tres roles, médicos, disponibilidad, citas (doble reserva 409, fuera de horario 400), estimación y su confirmación, sala de espera y una carpeta `Errores/` (400, 401, 403, 404, 422, cuenta desactivada). Se ejecuta con `bru run --env Local` sobre una base recién sembrada.
