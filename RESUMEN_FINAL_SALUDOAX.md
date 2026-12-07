# RESUMEN FINAL — SaludOAX (estado verificado del código y de la base de datos)

## 0. Alcance, método y convenciones

- **Fuente**: rama de trabajo actual del repositorio (árbol limpio, sin cambios locales). Se leyó el 100 % del código de producción Java (81 archivos), las 11 migraciones Flyway, los 45 archivos JS/JSX del frontend, los archivos de configuración, `deploy/`, `README.md`, `backend/README.md`, `docs/DTO_CONTRACT.md`, `db/backup.sql` y la colección Bruno.
- **Ejecución real** (fecha de la ejecución: 2026-11-29, equipo local Linux, AMD Ryzen 5 3500U de 8 hilos, 6,2 GiB de RAM, OpenJDK 21.0.13, Maven 3.9.9, Node 24.18.0, Docker):
  - `mvn test` del backend.
  - Construcción del JAR (`mvn clean package -DskipTests`) y arranque contra **un contenedor MySQL 8.0 desechable creado solo para esta verificación** (puerto 127.0.0.1:3310). Flyway aplicó V1–V11 sobre la base vacía y `DataSeeder` cargó los datos de prueba. El contenedor se eliminó al terminar. No se tocó la base de desarrollo existente.
  - El backend se ejecutó **sin perfil** y con todas las propiedades sensibles sobrescritas por línea de comandos con valores desechables: `jwt.secret` aleatorio, `app.ia.api-url` apuntando a un puerto local cerrado (la IA real **no** se invocó, para no enviar datos ni usar la clave del proyecto), SMTP apuntando a un puerto local cerrado y credenciales de Twilio vacías.
  - Colección Bruno con `@usebruno/cli` 4.4.0.
  - Script propio de sondas HTTP (Python, biblioteca estándar) para verificar reglas de negocio y seguridad.
  - Script propio de rendimiento (50 repeticiones medidas por operación).
  - `vite build` del frontend (salida a un directorio temporal, no se sobrescribió `frontend/dist`).
- **Etiquetas**: **VERIFICADO (ejecución)** = observado al ejecutar; **VERIFICADO (código)** = leído en el código fuente sin ejecutar esa ruta; **NO VERIFICADO** = no se pudo comprobar, con el motivo; **NO EXISTE** = no hay implementación.
- No se incluyen valores de secretos ni de variables de entorno, ni contraseñas de las cuentas sembradas (están en `README.md` y en `config/DataSeeder.java`).

---

## 1. Stack y versiones exactas

### 1.1 Backend (`backend/pom.xml`; versiones resueltas con `mvn dependency:list`)

| Elemento | Versión | Observación |
|---|---|---|
| Lenguaje | Java 21 (`<java.version>21</java.version>`) | Ejecutado con OpenJDK 21.0.13 |
| Framework | Spring Boot 3.3.2 (`spring-boot-starter-parent`) | Spring MVC 6.1.11, Spring Security 6.3.1 |
| Servidor web embebido | Apache Tomcat 10.1.26 (`spring-boot-starter-tomcat`) | |
| `spring-boot-starter-web` | 3.3.2 | REST |
| `spring-boot-starter-data-jpa` | 3.3.2 | Hibernate ORM 6.5.2.Final |
| `spring-boot-starter-security` | 3.3.2 | |
| `spring-boot-starter-validation` | 3.3.2 | Hibernate Validator 8.0.1.Final |
| `spring-boot-starter-mail` | 3.3.2 | Jakarta Mail (Angus) 2.0.3 |
| `mysql-connector-j` | 8.3.0 (runtime) | |
| `flyway-core` / `flyway-mysql` | 10.10.0 | Migraciones |
| `jjwt-api` / `jjwt-impl` / `jjwt-jackson` | 0.12.5 | JWT |
| `com.twilio.sdk:twilio` | 10.4.1 | **Sigue declarada** (ver 1.4) |
| Jackson databind | 2.17.2 | |
| `spring-boot-starter-test` (test) | 3.3.2 | JUnit Jupiter 5.10.3, Mockito 5.11.0 |
| `spring-security-test` (test) | gestionada por Boot 3.3.2 | |
| Plugin de construcción | `spring-boot-maven-plugin` | Genera `target/backend-0.1.0.jar` |
| Maven | 3.9.9 (Maven Wrapper, `.mvn/wrapper/maven-wrapper.properties`) | |

### 1.2 Frontend (`frontend/package.json`; versiones instaladas con `npm ls`)

| Paquete | Rango declarado | Versión instalada |
|---|---|---|
| react | ^18.3.1 | 18.3.1 |
| react-dom | ^18.3.1 | 18.3.1 |
| react-router-dom | ^6.26.0 | 6.30.4 |
| axios | ^1.7.4 | 1.18.1 |
| lucide-react | ^1.27.0 | 1.27.0 |
| tailwindcss | ^4.3.3 | 4.3.3 |
| @tailwindcss/vite | ^4.3.3 | 4.3.3 |
| vite (dev) | ^5.4.1 | 5.4.21 |
| @vitejs/plugin-react (dev) | ^4.3.1 | 4.7.0 |

Scripts npm: `dev` (vite), `build` (vite build), `preview` (vite preview). **No existe** script `test` ni dependencia de pruebas.

### 1.3 Base de datos, migraciones, pruebas, despliegue

| Aspecto | Valor | Evidencia |
|---|---|---|
| SGBD | MySQL 8.0 (imagen `mysql:8.0`), `utf8mb4` / `utf8mb4_unicode_ci` | `docker-compose.yml`, `deploy/docker-compose.prod.yml`; `db/backup.sql` declara servidor 8.0.46 |
| Migraciones | Flyway 10.10.0, V1–V11 en `backend/src/main/resources/db/migration` | Aplicadas correctamente en la ejecución |
| Validación de esquema | `spring.jpa.hibernate.ddl-auto=validate` | `application.properties.example` |
| Pruebas automatizadas backend | **NO EXISTEN** (no hay `src/test`) | `mvn test` → "No tests to run." |
| Pruebas de API | Bruno (colección `backend/bruno/`, 14 solicitudes) | Sección 9b |
| Pruebas frontend | **NO EXISTEN** | Sección 9c |
| Cobertura (JaCoCo u otra) | **NO EXISTE** | Sin plugin en `pom.xml` |
| Servidor web de producción | Nginx (proxy inverso `/api/` → 127.0.0.1:8095 y archivos estáticos) | `deploy/nginx-saludoax.conf.snippet` |
| Certificados | Let's Encrypt gestionado por Certbot (bloque "managed by Certbot") | `deploy/nginx-saludoax.conf.snippet`, `deploy/README.md` |
| Servicio | systemd `saludoax-backend.service` (`java -jar backend.jar`, perfil `prod`, `TZ=America/Mexico_City`) | `deploy/saludoax-backend.service` |
| BD en producción | Contenedor Docker MySQL 8.0 en `127.0.0.1:3307` | `deploy/docker-compose.prod.yml` |
| Hospedaje | VPS (Azure, Ubuntu 24.04) según `deploy/README.md` | **NO VERIFICADO** en el servidor (no se accedió) |

### 1.4 Integraciones externas

| Integración | ¿Existe? | Detalle |
|---|---|---|
| IA (Groq, API compatible OpenAI) | **Sí** | `service/GroqEstimacionService.java`. Propiedades `app.ia.api-url`, `app.ia.api-key`, `app.ia.model`. Valores por defecto en `application-prod.properties`: URL de Groq chat completions y modelo `llama-3.3-70b-versatile`. Ruta con IA real **NO VERIFICADA en ejecución** (se forzó la falla para no enviar datos); ruta de respaldo **VERIFICADA**. |
| Correo (SMTP) | **Sí** | `service/EmailService.java` con `JavaMailSender`; solo para recuperación de contraseña. Propiedades `spring.mail.*` (prod: `GMAIL_HOST`, `GMAIL_PORT`, `GMAIL_USER`, `GMAIL_PASS`). Envío real **NO VERIFICADO** (SMTP no disponible en la prueba; con SMTP caído la API responde 500, ver 9b/12). |
| WhatsApp (Twilio) | **Sí, en código** | `service/WhatsappNotificacionService.java` invocado desde `SalaEsperaService.finalizar` (tras commit, `@Async`). Si faltan credenciales, solo registra un aviso y no envía. En la ejecución se registró: `Twilio sin configurar, se omite la notificacion de turno de ...`. |
| SMS | **NO EXISTE** en código | Solo existe la propiedad `twilio.sms-from` (no la lee ninguna clase). |
| Mensajería genérica / colas / push | **NO EXISTE** | |

**Rastros de Twilio / WhatsApp (búsqueda `git grep -i "twilio|whatsapp|sms"`, excluyendo `package-lock.json`)** — quedan rastros activos, no solo residuales:

| Ubicación | Rastro |
|---|---|
| `backend/pom.xml` líneas 23, 83–88 | Propiedad `twilio.version` 10.4.1 y dependencia `com.twilio.sdk:twilio` |
| `backend/src/main/java/com/saludoax/backend/service/WhatsappNotificacionService.java` | Clase completa que usa `com.twilio.Twilio`, `Message`, `PhoneNumber`; mensaje "SaludOAX: Es su turno. Por favor, pase al consultorio del Dr. …" |
| `backend/src/main/java/com/saludoax/backend/service/SalaEsperaService.java` líneas 26–31, 72–90 | Inyección de `WhatsappNotificacionService`, método `notificarSiguienteEnFila` y `notificarTrasCommit` |
| `backend/src/main/java/com/saludoax/backend/repository/TurnoSalaEsperaProjection.java` / `TurnoSalaEsperaRepository.java` | Columna proyectada `pacienteTelefono` (usada solo para WhatsApp) |
| `backend/src/main/resources/application-prod.properties` líneas 26–29 | `twilio.account-sid`, `twilio.auth-token`, `twilio.whatsapp-from`, `twilio.sms-from` (variables `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_WHATSAPP_FROM`, `TWILIO_SMS_FROM`) |
| `backend/src/main/resources/application.properties.example` líneas 42–46 | Bloque "TWILIO (WhatsApp / SMS)" con marcadores |
| `README.md` línea 33 | "Comunicación: Postfix (correo SMTP), Twilio (SMS y WhatsApp)" |
| `BackendApplication.java` | `@EnableAsync` (usado únicamente por el envío de WhatsApp) |
| Base de datos | **No hay** columnas ni tablas específicas de Twilio/WhatsApp; la columna `pacientes.telefono` existe y es la que se usaría como destino |
| Frontend | **Sin rastros** de Twilio/WhatsApp/SMS |

---

## 2. Estructura del proyecto

### 2.1 Árbol relevante

```
SaludOAX-App-Web/
├── README.md                         Documentación general, API, ER (mermaid), instalación
├── docker-compose.yml                MySQL 8.0 de desarrollo (puerto 3306)
├── .env.example                      Nombres de variables para docker-compose
├── db/backup.sql                     Volcado mysqldump (datos de prueba; incompleto, ver 12)
├── docs/DTO_CONTRACT.md              Contrato inicial de DTOs (desactualizado: usa peso/presion texto)
├── deploy/
│   ├── README.md                     Descripción del despliegue en VPS
│   ├── docker-compose.prod.yml       MySQL 8.0 de producción en 127.0.0.1:3307
│   ├── nginx-saludoax.conf.snippet   Bloque Nginx: estáticos + proxy /api/ → 127.0.0.1:8095
│   └── saludoax-backend.service      Unidad systemd del backend
├── backend/
│   ├── pom.xml, mvnw, mvnw.cmd, .mvn/wrapper/
│   ├── README.md                     README antiguo del backend (desactualizado)
│   ├── bruno/                        Colección Bruno (Auth, Citas, Errores, Medicos, Sala Espera, environments/Local)
│   └── src/main/
│       ├── java/com/saludoax/backend/
│       │   ├── BackendApplication.java   Punto de entrada; @EnableAsync
│       │   ├── config/        (2)   SecurityConfig (cadena de filtros, CORS, BCrypt), DataSeeder (datos de prueba)
│       │   ├── controller/    (6)   AuthController, PacienteController, CitaController, MedicoController, AdminController, EspecialidadController
│       │   ├── dto/          (23)   DTO de entrada/salida (CitaDTO, PacienteDTO, MedicoDTO, PageResponse, …)
│       │   ├── dto/validacion/ (3)  Anotaciones compuestas PesoValido, PresionSistolicaValida, PresionDiastolicaValida
│       │   ├── exception/     (1)   GlobalExceptionHandler (@RestControllerAdvice)
│       │   ├── model/        (14)   Entidades JPA y enums (EstadoCita, EstadoTurno, Gravedad)
│       │   ├── repository/   (12)   Repositorios Spring Data (incluye consulta nativa de triaje)
│       │   ├── security/      (4)   JwtUtil, JwtAuthFilter, CustomUserDetailsService, SaludoaxUserDetails
│       │   └── service/      (15)   Lógica de negocio: citas, pacientes, médicos, admin, auth, correo, estimación IA/respaldo, sala de espera, WhatsApp
│       └── resources/
│           ├── application.properties.example   Plantilla de configuración base
│           ├── application-local.properties     Perfil local (versionado; contiene valores literales, ver 5/12)
│           ├── application-prod.properties      Perfil prod (todo por variables de entorno)
│           └── db/migration/V1…V11              Migraciones Flyway
└── frontend/
    ├── package.json, vite.config.js, index.html, .env.example
    ├── public/imagenes/              Logotipo e ilustraciones SVG
    └── src/
        ├── main.jsx, App.jsx         Arranque y rutas (React Router)
        ├── index.css                 Tailwind v4 (@theme con colores de marca y de gravedad, clases .btn-*, .input-field, .card, .label)
        ├── api/                      Cliente Axios e funciones por recurso (auth, citas, pacientes, médicos, estimación, sala de espera, especialidades, usuarios*)
        ├── context/AuthContext.jsx   Estado de sesión (usuario, login, register, logout)
        ├── components/               Componentes compartidos (Layout, Sidebar, Header, Pagination, ConfirmModal, EmptyState, badges, spinner)
        ├── componentes/admin/        Modales de alta/edición de usuario y de médico
        ├── componentes/comunes/      SidebarAdmin, HeaderAdmin, LogoMarca, MensajeError, Navbar*
        ├── pages/                    Pantallas de autenticación, paciente y médico
        ├── paginas/                  Pantallas de administración (AdminUsuarios, AdminMedicos)
        └── utilidades/               fechas.js (fecha local ISO), validaciones.js, constantes.js
```
`*` = código presente pero no usado por ninguna pantalla (ver 7.4).

### 2.2 Conteo de código de producción (sin pruebas, sin `node_modules`, sin `target`, archivos versionados)

| Conjunto | Archivos | Líneas totales | Líneas no vacías |
|---|---|---|---|
| Java (`backend/src/main/java/**/*.java`) | 81 | 4 163 | 3 339 |
| JS/JSX (`frontend/src/**/*.js`, `*.jsx`) | 45 (32 `.jsx`, 13 `.js`) | 3 925 | 3 562 |
| SQL de migraciones (V1–V11) | 11 | 195 | — |
| CSS (`frontend/src/index.css`) | 1 | 102 | — |

---

## 3. Base de datos

### 3a) Migraciones Flyway (orden de aplicación verificado en `flyway_schema_history`)

| Versión | Archivo | Propósito |
|---|---|---|
| V1 | `V1__create_roles_table.sql` | Crea `roles` y siembra ADMIN, PACIENTE, MEDICO |
| V2 | `V2__create_usuarios_table.sql` | Crea `usuarios` (email único, hash, rol, activo) e índice `idx_usuarios_email` |
| V3 | `V3__create_pacientes_table.sql` | Crea `pacientes` 1:1 con `usuarios` (peso/presión como texto, luego migrados en V8) |
| V4 | `V4__create_medicos_table.sql` | Crea `medicos` 1:1 con `usuarios` |
| V5 | `V5__create_citas_table.sql` | Crea `citas` con CHECK de estado e índices `idx_citas_medico_fecha`, `idx_citas_paciente` |
| V6 | `V6__create_estimaciones_table.sql` | Crea `estimaciones` 1:1 con `citas`, CHECK de gravedad |
| V7 | `V7__create_especialidades_nm.sql` | Crea `especialidades` (6 valores) y la tabla N:M `medico_especialidades` |
| V8 | `V8__vitales_numericos.sql` | Convierte peso/presión de texto a `peso_kg DECIMAL(5,2)`, `presion_sistolica INT`, `presion_diastolica INT` en `pacientes` y `citas`; agrega `fecha_nacimiento`, `sexo`; elimina columnas de texto; agrega CHECK de rangos y sexo |
| V9 | `V9__auth_seguridad.sql` | Agrega `usuarios.password_changed_at`; crea `token_blacklist` y `password_reset_token` (ON DELETE CASCADE) |
| V10 | `V10__admin_panel.sql` | Agrega `usuarios.nombre` (rellenado desde perfiles), `medicos.cedula` y `medicos.consultorio`; crea `horarios_medico` (ON DELETE CASCADE) |
| V11 | `V11__create_turnos_sala_espera_table.sql` | Crea `turnos_sala_espera` 1:1 con `citas`, CHECK de estado e índice `idx_turnos_estado` |

### 3b) Tablas y columnas (tomado de `SHOW CREATE TABLE` tras aplicar V1–V11; VERIFICADO (ejecución))

Notas generales: todas las tablas son InnoDB, `utf8mb4_unicode_ci`. "BOOLEAN" se materializa como `tinyint(1)`. Ninguna FK declara `ON UPDATE` (MySQL aplica `RESTRICT`/`NO ACTION`); las que no declaran `ON DELETE` también son `RESTRICT`.

**roles** — catálogo de roles de usuario.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| nombre | varchar(30) | NO | — | — | — | — | UNIQUE `nombre` |

**usuarios** — cuenta de acceso (credencial, rol y estado).

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| email | varchar(150) | NO | — | — | — | — | UNIQUE `email`; índice `idx_usuarios_email` (redundante con el UNIQUE) |
| nombre | varchar(150) | NO | — | — | — | — | — |
| password_hash | varchar(255) | NO | — | — | — | — | — |
| password_changed_at | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |
| rol_id | bigint | NO | — | — | roles.id (`fk_usuarios_rol`) | — | índice `fk_usuarios_rol` |
| activo | tinyint(1) | NO | 1 | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**pacientes** — perfil clínico del usuario con rol PACIENTE.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| usuario_id | bigint | NO | — | — | usuarios.id (`fk_pacientes_usuario`) | — | UNIQUE `uq_pacientes_usuario` |
| nombre | varchar(150) | NO | — | — | — | — | — |
| telefono | varchar(20) | SÍ | NULL | — | — | — | — |
| peso_kg | decimal(5,2) | SÍ | NULL | — | — | `chk_pacientes_peso`: NULL o 1–400 | — |
| presion_sistolica | int | SÍ | NULL | — | — | `chk_pacientes_sistolica`: NULL o 50–300 | — |
| presion_diastolica | int | SÍ | NULL | — | — | `chk_pacientes_diastolica`: NULL o 30–200 | — |
| fecha_nacimiento | date | SÍ | NULL | — | — | — | — |
| sexo | varchar(20) | SÍ | NULL | — | — | `chk_pacientes_sexo`: NULL o MASCULINO/FEMENINO/OTRO | — |
| contexto_salud | varchar(500) | SÍ | NULL | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**medicos** — perfil del usuario con rol MEDICO.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| usuario_id | bigint | NO | — | — | usuarios.id (`fk_medicos_usuario`) | — | UNIQUE `uq_medicos_usuario` |
| nombre | varchar(150) | NO | — | — | — | — | — |
| especialidad | varchar(100) | NO | — | — | — | — | — (copia de la primera especialidad N:M, ver 3f) |
| cedula | varchar(20) | SÍ | NULL | — | — | — | **sin UNIQUE** |
| consultorio | varchar(20) | SÍ | NULL | — | — | — | — |
| disponible | tinyint(1) | NO | 1 | — | — | — | — (ningún endpoint la modifica) |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**especialidades** — catálogo de especialidades.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| nombre | varchar(100) | NO | — | — | — | — | UNIQUE `nombre` |

**medico_especialidades** — tabla intermedia N:M médico–especialidad.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| medico_id | bigint | NO | — | Sí (compuesta) | medicos.id (`fk_me_medico`) | — | PK |
| especialidad_id | bigint | NO | — | Sí (compuesta) | especialidades.id (`fk_me_especialidad`) | — | índice `fk_me_especialidad` |

**horarios_medico** — franjas semanales de atención del médico.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| medico_id | bigint | NO | — | — | medicos.id (`fk_horarios_medico`, ON DELETE CASCADE) | — | índice `idx_horarios_medico` |
| dia_semana | varchar(10) | NO | — | — | — | **sin CHECK** (texto libre; el código usa LUNES…DOMINGO sin acento) | — |
| hora_inicio | time | NO | — | — | — | — | — |
| hora_fin | time | NO | — | — | — | **sin CHECK** `hora_fin > hora_inicio` | — |

**citas** — cita médica con signos vitales capturados para esa visita.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| paciente_id | bigint | NO | — | — | pacientes.id (`fk_citas_paciente`) | — | índice `idx_citas_paciente` |
| medico_id | bigint | NO | — | — | medicos.id (`fk_citas_medico`) | — | índice compuesto `idx_citas_medico_fecha (medico_id, fecha_hora)` **no único** |
| fecha_hora | datetime | NO | — | — | — | — | parte de `idx_citas_medico_fecha` |
| estado | varchar(20) | NO | 'PENDIENTE' | — | — | `chk_citas_estado`: PENDIENTE/CONFIRMADA/CANCELADA/ATENDIDA | — |
| peso_kg | decimal(5,2) | SÍ | NULL | — | — | `chk_citas_peso`: NULL o 1–400 | — |
| presion_sistolica | int | SÍ | NULL | — | — | `chk_citas_sistolica`: NULL o 50–300 | — |
| presion_diastolica | int | SÍ | NULL | — | — | `chk_citas_diastolica`: NULL o 30–200 | — |
| contexto_salud | varchar(500) | SÍ | NULL | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**estimaciones** — gravedad y duración estimadas de una cita.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| cita_id | bigint | NO | — | — | citas.id (`fk_estimaciones_cita`) | — | UNIQUE `uq_estimaciones_cita` |
| tiempo_estimado_min | int | NO | — | — | — | **sin CHECK de rango** | — |
| gravedad | varchar(20) | NO | — | — | — | `chk_estimaciones_gravedad`: LEVE/MODERADA/URGENTE | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**turnos_sala_espera** — turno de una cita en la sala de espera.

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| cita_id | bigint | NO | — | — | citas.id (`fk_turnos_cita`) | — | UNIQUE `uq_turnos_cita` |
| estado | varchar(20) | NO | 'ESPERANDO' | — | — | `chk_turnos_estado`: ESPERANDO/EN_CONSULTA/FINALIZADO | índice `idx_turnos_estado` |
| hora_llegada | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**token_blacklist** — JWT invalidados por cierre de sesión (por `jti`).

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| usuario_id | bigint | NO | — | — | usuarios.id (`fk_blacklist_usuario`, ON DELETE CASCADE) | — | índice `fk_blacklist_usuario` |
| token_jti | char(36) | NO | — | — | — | — | UNIQUE `token_jti` |
| fecha_expiracion | datetime | NO | — | — | — | — | índice `idx_blacklist_expiracion` |
| invalidado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**password_reset_token** — tokens de recuperación de contraseña (se guarda el SHA-256, no el token).

| Columna | Tipo | Nulo | Defecto | PK | FK | CHECK | Índice/UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | PK |
| usuario_id | bigint | NO | — | — | usuarios.id (`fk_reset_usuario`, ON DELETE CASCADE) | — | índice `fk_reset_usuario` |
| token_hash | char(64) | NO | — | — | — | — | UNIQUE `token_hash` |
| expira_en | datetime | NO | — | — | — | — | índice `idx_reset_expira` |
| usado | tinyint(1) | NO | 0 | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**flyway_schema_history** — tabla de control de Flyway (no es del dominio).

### 3c) Relaciones

| Relación | Cardinalidad | FK | ON DELETE | ON UPDATE | Mapeo JPA |
|---|---|---|---|---|---|
| roles → usuarios | 1 : N | `usuarios.rol_id` | RESTRICT (implícito) | RESTRICT (implícito) | `Usuario.rol` `@ManyToOne(EAGER)` |
| usuarios → pacientes | 1 : 0..1 | `pacientes.usuario_id` UNIQUE | RESTRICT | RESTRICT | `Paciente.usuario` `@OneToOne(LAZY)` |
| usuarios → medicos | 1 : 0..1 | `medicos.usuario_id` UNIQUE | RESTRICT | RESTRICT | `Medico.usuario` `@OneToOne(LAZY)` |
| usuarios → token_blacklist | 1 : N | `token_blacklist.usuario_id` | **CASCADE** | RESTRICT | Solo `Long usuarioId` (sin relación JPA) |
| usuarios → password_reset_token | 1 : N | `password_reset_token.usuario_id` | **CASCADE** | RESTRICT | Solo `Long usuarioId` (sin relación JPA) |
| medicos ↔ especialidades | N : M (vía `medico_especialidades`) | `medico_id`, `especialidad_id` | RESTRICT | RESTRICT | `Medico.especialidades` `@ManyToMany(LAZY)` |
| medicos → horarios_medico | 1 : N | `horarios_medico.medico_id` | **CASCADE** | RESTRICT | `Medico.horarios` `@OneToMany(cascade=ALL, orphanRemoval=true)` |
| pacientes → citas | 1 : N | `citas.paciente_id` | RESTRICT | RESTRICT | `Cita.paciente` `@ManyToOne(LAZY)` |
| medicos → citas | 1 : N | `citas.medico_id` | RESTRICT | RESTRICT | `Cita.medico` `@ManyToOne(LAZY)` |
| citas → estimaciones | 1 : 0..1 | `estimaciones.cita_id` UNIQUE | RESTRICT | RESTRICT | `Estimacion.cita` `@OneToOne(LAZY)` |
| citas → turnos_sala_espera | 1 : 0..1 | `turnos_sala_espera.cita_id` UNIQUE | RESTRICT | RESTRICT | `TurnoSalaEspera.cita` `@OneToOne(LAZY)` |

### 3d) Catálogos y datos semilla

| Catálogo | Valores | Origen |
|---|---|---|
| Roles (`roles`) | 1 ADMIN, 2 PACIENTE, 3 MEDICO | V1 (INSERT) |
| Especialidades (`especialidades`) | 1 Medicina General, 2 Pediatria, 3 Ginecologia, 4 Cardiologia, 5 Dermatologia, 6 Traumatologia | V7 (INSERT) |
| Estado de cita | PENDIENTE, CONFIRMADA, CANCELADA, ATENDIDA | `model/EstadoCita.java` + `chk_citas_estado` |
| Estado de turno | ESPERANDO, EN_CONSULTA, FINALIZADO | `model/EstadoTurno.java` + `chk_turnos_estado` |
| Gravedad | LEVE, MODERADA, URGENTE | `model/Gravedad.java` + `chk_estimaciones_gravedad` |
| Sexo | MASCULINO, FEMENINO, OTRO | `chk_pacientes_sexo` + `PacienteDTO` `@Pattern` |
| Día de semana | LUNES, MARTES, MIERCOLES, JUEVES, VIERNES (sembrados); el frontend usa además DOMINGO, SABADO | `DataSeeder`, `AgendarCita.jsx`; sin restricción en BD |

**Datos de prueba de `config/DataSeeder.java`** (se ejecuta si `usuarios.count() <= 1`; los horarios si `horarios_medico` está vacía). VERIFICADO (ejecución): tras el arranque había 16 usuarios, 10 pacientes, 5 médicos, 10 citas y 25 horarios.

- 1 administrador: `admin@saludoax.com`.
- 10 pacientes `paciente1@correo.com` … `paciente10@correo.com` (nombre "Paciente de prueba N", teléfono, peso 61–70 kg, presiones y edades fijas, contexto de salud), sexo alterno.
- 5 médicos `medico1@saludoax.com` … `medico5@saludoax.com` ("Dra. Ana Gomez", "Dr. Luis Ramirez", "Dra. Carmen Ruiz", "Dr. Jorge Diaz", "Dra. Sofia Torres"); cada uno con una especialidad tomada de `especialidadRepository.findAll()` (en la ejecución el médico 1 quedó con **Cardiologia**, porque `findAll()` devolvió el catálogo en orden alfabético); `cedula` y `consultorio` quedan NULL.
- 25 horarios: médicos de índice par 08:00–14:00, impar 13:00–19:00, de LUNES a VIERNES.
- 10 citas PENDIENTE para "mañana" + i horas, copiando los vitales del paciente.
- Las contraseñas sembradas no se reproducen aquí (ver `README.md`).
- El nombre de `usuarios.nombre` sembrado es la parte local del correo (p. ej. "paciente1"), distinto de `pacientes.nombre`.

### 3e) DDL completo actual (volcado con `SHOW CREATE TABLE` tras aplicar V1–V11 sobre base vacía; valores AUTO_INCREMENT omitidos)

```sql
CREATE TABLE `citas` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `paciente_id` bigint NOT NULL,
  `medico_id` bigint NOT NULL,
  `fecha_hora` datetime NOT NULL,
  `estado` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDIENTE',
  `peso_kg` decimal(5,2) DEFAULT NULL,
  `presion_sistolica` int DEFAULT NULL,
  `presion_diastolica` int DEFAULT NULL,
  `contexto_salud` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `creado_en` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_citas_medico_fecha` (`medico_id`,`fecha_hora`),
  KEY `idx_citas_paciente` (`paciente_id`),
  CONSTRAINT `fk_citas_medico` FOREIGN KEY (`medico_id`) REFERENCES `medicos` (`id`),
  CONSTRAINT `fk_citas_paciente` FOREIGN KEY (`paciente_id`) REFERENCES `pacientes` (`id`),
  CONSTRAINT `chk_citas_diastolica` CHECK (((`presion_diastolica` is null) or (`presion_diastolica` between 30 and 200))),
  CONSTRAINT `chk_citas_estado` CHECK ((`estado` in (_utf8mb4'PENDIENTE',_utf8mb4'CONFIRMADA',_utf8mb4'CANCELADA',_utf8mb4'ATENDIDA'))),
  CONSTRAINT `chk_citas_peso` CHECK (((`peso_kg` is null) or (`peso_kg` between 1 and 400))),
  CONSTRAINT `chk_citas_sistolica` CHECK (((`presion_sistolica` is null) or (`presion_sistolica` between 50 and 300)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `especialidades` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `nombre` (`nombre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `estimaciones` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cita_id` bigint NOT NULL,
  `tiempo_estimado_min` int NOT NULL,
  `gravedad` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `creado_en` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_estimaciones_cita` (`cita_id`),
  CONSTRAINT `fk_estimaciones_cita` FOREIGN KEY (`cita_id`) REFERENCES `citas` (`id`),
  CONSTRAINT `chk_estimaciones_gravedad` CHECK ((`gravedad` in (_utf8mb4'LEVE',_utf8mb4'MODERADA',_utf8mb4'URGENTE')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `flyway_schema_history` (
  `installed_rank` int NOT NULL,
  `version` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `description` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `script` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `checksum` int DEFAULT NULL,
  `installed_by` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `installed_on` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `execution_time` int NOT NULL,
  `success` tinyint(1) NOT NULL,
  PRIMARY KEY (`installed_rank`),
  KEY `flyway_schema_history_s_idx` (`success`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `horarios_medico` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `medico_id` bigint NOT NULL,
  `dia_semana` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL,
  `hora_inicio` time NOT NULL,
  `hora_fin` time NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_horarios_medico` (`medico_id`),
  CONSTRAINT `fk_horarios_medico` FOREIGN KEY (`medico_id`) REFERENCES `medicos` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `medico_especialidades` (
  `medico_id` bigint NOT NULL,
  `especialidad_id` bigint NOT NULL,
  PRIMARY KEY (`medico_id`,`especialidad_id`),
  KEY `fk_me_especialidad` (`especialidad_id`),
  CONSTRAINT `fk_me_especialidad` FOREIGN KEY (`especialidad_id`) REFERENCES `especialidades` (`id`),
  CONSTRAINT `fk_me_medico` FOREIGN KEY (`medico_id`) REFERENCES `medicos` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `medicos` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `nombre` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `especialidad` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `cedula` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `consultorio` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `disponible` tinyint(1) NOT NULL DEFAULT '1',
  `creado_en` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_medicos_usuario` (`usuario_id`),
  CONSTRAINT `fk_medicos_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `pacientes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `nombre` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `telefono` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `peso_kg` decimal(5,2) DEFAULT NULL,
  `presion_sistolica` int DEFAULT NULL,
  `presion_diastolica` int DEFAULT NULL,
  `fecha_nacimiento` date DEFAULT NULL,
  `sexo` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `contexto_salud` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `creado_en` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_pacientes_usuario` (`usuario_id`),
  CONSTRAINT `fk_pacientes_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`),
  CONSTRAINT `chk_pacientes_diastolica` CHECK (((`presion_diastolica` is null) or (`presion_diastolica` between 30 and 200))),
  CONSTRAINT `chk_pacientes_peso` CHECK (((`peso_kg` is null) or (`peso_kg` between 1 and 400))),
  CONSTRAINT `chk_pacientes_sexo` CHECK (((`sexo` is null) or (`sexo` in (_utf8mb4'MASCULINO',_utf8mb4'FEMENINO',_utf8mb4'OTRO')))),
  CONSTRAINT `chk_pacientes_sistolica` CHECK (((`presion_sistolica` is null) or (`presion_sistolica` between 50 and 300)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `password_reset_token` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `token_hash` char(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `expira_en` datetime NOT NULL,
  `usado` tinyint(1) NOT NULL DEFAULT '0',
  `creado_en` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `token_hash` (`token_hash`),
  KEY `fk_reset_usuario` (`usuario_id`),
  KEY `idx_reset_expira` (`expira_en`),
  CONSTRAINT `fk_reset_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `nombre` (`nombre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `token_blacklist` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `usuario_id` bigint NOT NULL,
  `token_jti` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha_expiracion` datetime NOT NULL,
  `invalidado_en` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `token_jti` (`token_jti`),
  KEY `fk_blacklist_usuario` (`usuario_id`),
  KEY `idx_blacklist_expiracion` (`fecha_expiracion`),
  CONSTRAINT `fk_blacklist_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `turnos_sala_espera` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cita_id` bigint NOT NULL,
  `estado` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ESPERANDO',
  `hora_llegada` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_turnos_cita` (`cita_id`),
  KEY `idx_turnos_estado` (`estado`),
  CONSTRAINT `fk_turnos_cita` FOREIGN KEY (`cita_id`) REFERENCES `citas` (`id`),
  CONSTRAINT `chk_turnos_estado` CHECK ((`estado` in (_utf8mb4'ESPERANDO',_utf8mb4'EN_CONSULTA',_utf8mb4'FINALIZADO')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

CREATE TABLE `usuarios` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `email` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombre` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_changed_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `rol_id` bigint NOT NULL,
  `activo` tinyint(1) NOT NULL DEFAULT '1',
  `creado_en` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `email` (`email`),
  KEY `fk_usuarios_rol` (`rol_id`),
  KEY `idx_usuarios_email` (`email`),
  CONSTRAINT `fk_usuarios_rol` FOREIGN KEY (`rol_id`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
;

```

### 3f) Forma normal y redundancias

- **Dentro de cada tabla** no hay grupos repetidos (1FN), todos los atributos no clave dependen de la clave completa (2FN; la única clave compuesta, `medico_especialidades`, no tiene atributos propios) y no hay dependencias transitivas entre atributos no clave de la misma tabla (3FN). Los únicos determinantes no triviales son las claves primarias y las columnas UNIQUE (`email`, `usuario_id`, `cita_id`, `token_jti`, `token_hash`, `nombre`), que son claves candidatas; por tanto cada tabla, considerada aisladamente, cumple **FNBC**.
- **Redundancias entre tablas que persisten** (el esquema completo no está libre de redundancia):

| Redundancia | Dónde | Cómo se mantiene | Riesgo |
|---|---|---|---|
| `medicos.especialidad` (texto) duplica la primera fila de `medico_especialidades` | `medicos` | `AdminService.sincronizarEspecialidadPrincipal` la reescribe al crear/editar | Es un dato derivado; cualquier cambio directo en `medico_especialidades` la desincroniza. El frontend muestra este campo como "especialidad" del médico. |
| `usuarios.nombre` duplica `pacientes.nombre` / `medicos.nombre` | `usuarios`, `pacientes`, `medicos` | `PacienteService.aplicarCambios`, `AdminService.actualizarUsuario`, `AdminService.actualizarMedico` | En los datos sembrados ya difieren (`usuarios.nombre`="paciente1" vs `pacientes.nombre`="Paciente de prueba 1"). |
| Vitales en `citas` (peso, presiones, contexto) y en `pacientes` | `citas`, `pacientes` | Copia en `DataSeeder`; en la API cada cita recibe sus propios valores | Intencional como instantánea por visita; no es una violación estricta, pero los nombres iguales pueden confundir. |
| Índice `idx_usuarios_email` | `usuarios` | — | Redundante con el índice UNIQUE `email`. |
| `medicos.disponible` | `medicos` | Ningún código la cambia | Atributo sin uso funcional. |

- Restricciones de dominio ausentes: `horarios_medico.dia_semana` sin CHECK, sin CHECK `hora_fin > hora_inicio`, `estimaciones.tiempo_estimado_min` sin rango, `medicos.cedula` sin UNIQUE (la interfaz afirma "única"), y **sin UNIQUE `(medico_id, fecha_hora)` en `citas`** (permite doble reserva).

---

## 4. API REST

Base: `/api`. Todas las rutas excepto `/api/auth/**` requieren `Authorization: Bearer <JWT>` (`SecurityConfig.securityFilterChain`). Los roles se evalúan con `@PreAuthorize`. Paginación con `page`, `size`, `sort` de Spring Data (tamaño por defecto 20; 10 en `/api/admin/*` por `@PageableDefault(size = 10)`). Respuestas paginadas: `PageResponse` = `{contenido[], paginaActual, totalPaginas, totalElementos, tamanoPagina}`.

### 4.1 Formato de errores (`exception/GlobalExceptionHandler.java`)

```json
{ "timestamp": "2026-11-29T20:23:58.278", "status": 422, "error": "Unprocessable Entity",
  "mensaje": "Error de validacion", "detalle": { "fechaHora": "La fecha de la cita debe ser futura" } }
```

| Excepción | Código | `mensaje` |
|---|---|---|
| `MethodArgumentNotValidException` (Bean Validation) | 422 | "Error de validacion" + `detalle` {campo: mensaje} |
| `IllegalArgumentException` (reglas de negocio, valores de enum inválidos) | 400 | Mensaje de la excepción (p. ej. "Cita no encontrada", "No enum constant com.saludoax.backend.model.EstadoCita.XYZ") |
| `BadCredentialsException` | 401 | "Credenciales invalidas" |
| `AccessDeniedException` (de `@PreAuthorize`) | 403 | "No tienes permiso para realizar esta accion" |
| `NoResourceFoundException` | 404 | "Recurso no encontrado" |
| Cualquier otra (`Exception`) | 500 | "Error interno del servidor" (incluye violaciones de FK, `NullPointerException`, `IllegalStateException`, fallas de correo) |

Casos fuera del manejador (VERIFICADO (ejecución)): petición sin token, con token inválido, expirado o en lista negra → **403 con cuerpo vacío** (no hay `AuthenticationEntryPoint` configurado; nunca se devuelve 401 por token). `POST /api/auth/recuperar` con correo inexistente → 404 con cuerpo `{ "mensaje": … }` (sin el resto de campos). **No existe** ningún 409 en la API.

Orden de evaluación (VERIFICADO (ejecución)): la validación del cuerpo (`@Valid`) se ejecuta **antes** de `@PreAuthorize`; un rol sin permiso que envía un cuerpo inválido recibe 422 en lugar de 403 (caso Bruno "403 - Rol Incorrecto").

### 4.2 Endpoints (39)

Leyenda de códigos: los marcados con ✔ se observaron en la ejecución; el resto se deduce del código.

| # | Método | Ruta | Roles / regla `@PreAuthorize` | Cuerpo de solicitud y validaciones | Respuesta | Códigos | Clase.método |
|---|---|---|---|---|---|---|---|
| 1 | POST | /api/auth/register | Público | `RegisterRequest`: `email` @NotBlank @Email; `password` @NotBlank @Pattern `^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$`. Campos extra (p. ej. `rol`) se ignoran; siempre crea PACIENTE | `AuthResponse` {token, email, rol, nombre} | 201✔, 400✔ (email duplicado), 422✔ | `AuthController.register` → `AuthService.register` |
| 2 | POST | /api/auth/login | Público | `LoginRequest`: `email` @NotBlank @Email; `password` @NotBlank | `AuthResponse` | 200✔, 401✔, 422 | `AuthController.login` → `AuthService.login` |
| 3 | POST | /api/auth/logout | Público (ruta permitida), requiere cabecera `Authorization` | — | {mensaje: "Sesion cerrada"} | 200✔; 400 si la cabecera no empieza por "Bearer "; 500 si falta la cabecera (excepción de enlace no manejada) | `AuthController.logout` → `AuthService.logout` |
| 4 | POST | /api/auth/recuperar | Público | `RecuperarRequest`: `email` @NotBlank @Email | {mensaje} | 200 (correo enviado), 404✔ (no existe), 422, 500✔ (falla SMTP) | `AuthController.recuperar` → `AuthService.solicitarRecuperacion` |
| 5 | POST | /api/auth/restablecer | Público | `RestablecerRequest`: `token` @NotBlank; `nuevaPassword` @NotBlank @Size(8,100) @Pattern (misma regla) | {mensaje: "Contrasena restablecida"} | 200, 400✔ (token inválido/expirado/usado), 422 | `AuthController.restablecer` → `AuthService.restablecerPassword` |
| 6 | GET | /api/pacientes?nombre= | `hasAnyRole('ADMIN','MEDICO')` | — | `PageResponse<PacienteDTO>` | 200✔, 403 | `PacienteController.listar` → `PacienteService.listar` |
| 7 | GET | /api/pacientes/{id} | `hasAnyRole('ADMIN','MEDICO') or @pacienteService.esPropietario(#id, authentication.name)` — **cualquier médico puede ver cualquier paciente** | — | `PacienteDTO` {id, nombre, telefono, pesoKg, presionSistolica, presionDiastolica, fechaNacimiento, sexo, contextoSalud} | 200✔, 400, 403✔ | `PacienteController.obtener` |
| 8 | GET | /api/pacientes/mi-perfil | `hasRole('PACIENTE')` | — | `PacienteDTO` | 200✔, 400 ("Perfil de paciente no encontrado") | `PacienteController.miPerfil` → `PacienteService.buscarPorUsuarioId` |
| 9 | GET | /api/pacientes/mi-turno | `hasRole('PACIENTE')` | — | `TurnoResponseDTO` {posicion, minutosEsperaEstimados, medicoNombre, especialidad, horaCita ("h:mm a", es-MX), consultorio, gravedad} | 200✔, 400 ("No tienes citas pendientes") | `PacienteController.miTurno` → `PacienteService.obtenerMiTurno` |
| 10 | GET | /api/pacientes/ultimos-vitales | `hasRole('PACIENTE')` | — | `UltimosVitalesDTO` {pesoKg, presionSistolica, presionDiastolica, contextoSalud, fechaCita, medicoNombre} (todo null si no hay citas) | 200, 400 | `PacienteController.ultimosVitales` → `PacienteService.obtenerUltimosVitales` |
| 11 | POST | /api/pacientes | `hasRole('PACIENTE')` | `PacienteDTO`: `nombre` @NotBlank @Size(max=150); `telefono` @Size(max=20); `pesoKg` @PesoValido (1–400); `presionSistolica` (50–300); `presionDiastolica` (30–200); `fechaNacimiento` @Past; `sexo` @Pattern MASCULINO\|FEMENINO\|OTRO; `contextoSalud` @Size(max=500) | `PacienteDTO` | 201, 400✔ ("Este usuario ya tiene un perfil de paciente"), 422 | `PacienteController.crear` → `PacienteService.crear` |
| 12 | PUT | /api/pacientes/{id} | `hasRole('ADMIN') or @pacienteService.esPropietario(#id, authentication.name)` | `PacienteDTO` (mismas validaciones). Reemplazo total: campos null sobrescriben con null | `PacienteDTO` | 200✔, 400, 403, 422✔ | `PacienteController.actualizar` → `PacienteService.actualizar` |
| 13 | DELETE | /api/pacientes/{id} | `hasRole('ADMIN')` | — | sin cuerpo | 204 (sin citas), 400✔ (no existe), **500✔ si tiene citas** | `PacienteController.eliminar` → `PacienteService.eliminar` |
| 14 | GET | /api/citas?estado= | `hasAnyRole('ADMIN','MEDICO')` — **un médico ve todas las citas** | — | `PageResponse<CitaDTO>` | 200✔, 400✔ (estado inválido) | `CitaController.listar` → `CitaService.listar` |
| 15 | GET | /api/citas/paciente/{pacienteId} | `hasRole('ADMIN') or @pacienteService.esPropietario(#pacienteId, authentication.name)` | — | `PageResponse<CitaDTO>` | 200✔, 403✔ | `CitaController.listarPorPaciente` |
| 16 | GET | /api/citas/medico/{medicoId} | `hasRole('ADMIN') or @medicoService.esPropietario(#medicoId, authentication.name)` | — | `PageResponse<CitaDTO>` | 200, 403✔ | `CitaController.listarPorMedico` |
| 17 | GET | /api/citas/{id} | `hasRole('ADMIN') or @citaService.esParticipante(#id, authentication.name)` | — | `CitaDTO` {id, pacienteId, pacienteNombre, medicoId, fechaHora, estado, pesoKg, presionSistolica, presionDiastolica, contextoSalud} | 200✔, 400✔ (ADMIN, inexistente), 403 | `CitaController.obtener` |
| 18 | POST | /api/citas | `hasRole('ADMIN') or (hasRole('PACIENTE') and (#dto.pacienteId == null or @pacienteService.esPropietario(#dto.pacienteId, authentication.name)))` | `CitaDTO`: `medicoId` @NotNull; `fechaHora` @NotNull @Future; `pesoKg` 1–400; `presionSistolica` 50–300; `presionDiastolica` 30–200; `contextoSalud` sin límite en el DTO (500 en BD). Si `pacienteId` es null se usa el perfil del usuario autenticado. **No valida horario del médico ni ocupación** | `CitaDTO` (estado PENDIENTE) | 201✔, 400 (paciente/médico inexistente, sin perfil), 403✔, 422✔ | `CitaController.crear` → `CitaService.crear` |
| 19 | PATCH | /api/citas/{id}/estado | `hasRole('ADMIN') or @citaService.esParticipante(#id, authentication.name)` | `{"estado": "<PENDIENTE\|CONFIRMADA\|CANCELADA\|ATENDIDA>"}` sin Bean Validation (`Map<String,String>`) | `CitaDTO` | 200✔, 400✔ (valor inválido), 403✔, **500✔ si falta `estado`** | `CitaController.cambiarEstado` → `CitaService.cambiarEstado` |
| 20 | GET | /api/citas/{id}/posicion-fila | `hasRole('ADMIN') or @citaService.esParticipante(...)` | — | {posicion: int} (citas PENDIENTE/CONFIRMADA del mismo médico con fecha anterior; **no usa triaje**) | 200✔, 400, 403 | `CitaController.posicionEnFila` → `CitaService.posicionEnFila` |
| 21 | POST | /api/citas/{id}/estimar | `hasRole('ADMIN') or @citaService.esMedicoDeLaCita(#id, authentication.name)` | — | `EstimacionDTO` {id, citaId, gravedad, tiempoEstimadoMin, creadoEn} | 200✔, 400, 403✔ | `CitaController.estimar` → `EstimacionService.estimar` |
| 22 | GET | /api/citas/{id}/estimacion | `hasRole('ADMIN') or @citaService.esParticipante(...)` | — | `EstimacionDTO` | 200✔, 400 ("Esta cita no tiene estimacion todavia"), 403 | `CitaController.obtenerEstimacion` → `EstimacionService.obtenerPorCita` |
| 23 | POST | /api/citas/{id}/turno/iniciar | `hasRole('ADMIN') or @citaService.esMedicoDeLaCita(...)` | — | sin cuerpo | 200✔, 400✔ ("Turno no encontrado"), 403 | `CitaController.iniciarTurno` → `SalaEsperaService.iniciar` |
| 24 | POST | /api/citas/{id}/turno/finalizar | `hasRole('ADMIN') or @citaService.esMedicoDeLaCita(...)` | — | sin cuerpo | 200✔, 400, 403 | `CitaController.finalizarTurno` → `SalaEsperaService.finalizar` |
| 25 | GET | /api/medicos?busqueda=&especialidadId= | `hasAnyRole('ADMIN','MEDICO','PACIENTE')` | — | `PageResponse<MedicoDTO>` {id, nombre, especialidad, consultorio, disponible, especialidades[{id,nombre}], horarios[{diaSemana,horaInicio,horaFin}]} (incluye médicos desactivados) | 200✔ | `MedicoController.listar` → `MedicoService.listar` |
| 26 | GET | /api/medicos/mi-perfil | `hasRole('MEDICO')` | — | `MedicoDTO` | 200, 400 | `MedicoController.miPerfil` → `MedicoService.obtenerPorUsuarioId` |
| 27 | GET | /api/medicos/{id} | `hasAnyRole('ADMIN','MEDICO','PACIENTE')` | — | `MedicoDTO` | 200✔, 400 | `MedicoController.obtener` |
| 28 | GET | /api/medicos/{id}/sala-espera | `hasRole('ADMIN') or @medicoService.esPropietario(#id, authentication.name)` | — | `List<TurnoSalaEsperaDTO>` {citaId, pacienteNombre, posicion, estado, gravedad, minutosEsperaEstimados, horaLlegada} | 200✔, 403✔ | `MedicoController.salaEspera` → `SalaEsperaService.listarPorMedico` |
| 29 | GET | /api/especialidades | Cualquier autenticado | — | `List<EspecialidadSimpleDTO>` {id, nombre} | 200, 403✔ (sin token) | `EspecialidadController.listarEspecialidades` |
| 30 | GET | /api/admin/usuarios?busqueda=&rol=&activo= | `hasRole('ADMIN')` (nivel de clase) | — | `PageResponse<UsuarioAdminDTO>` {id, email, nombre, rol, activo} | 200✔, 403 | `AdminController.listarUsuarios` → `AdminService.listarUsuarios` |
| 31 | POST | /api/admin/usuarios | ADMIN | `CrearUsuarioRequest`: `nombre` @NotBlank @Size(150); `email` @NotBlank @Email; `password` @Pattern (null no lo rechaza la validación; falla al codificar → 400); `rol` @NotBlank (ADMIN\|MEDICO\|PACIENTE); `cedula`, `consultorio` opcionales. Crea el perfil de médico (especialidad "Medicina General") o de paciente en la misma transacción | `UsuarioAdminDTO` | 201, 400 (email duplicado, rol inválido), 422 | `AdminController.crearUsuario` → `AdminService.crearUsuario` |
| 32 | PUT | /api/admin/usuarios/{id} | ADMIN | `ActualizarUsuarioRequest`: `nombre` @NotBlank @Size(150); `email` @NotBlank @Email; `password` opcional @Pattern. **No permite cambiar el rol** | `UsuarioAdminDTO` | 200, 400, 422 | `AdminController.actualizarUsuario` → `AdminService.actualizarUsuario` |
| 33 | PATCH | /api/admin/usuarios/{id}/desactivar | ADMIN | — | {mensaje: "Usuario desactivado"} | 200✔, 400✔ ("No puedes desactivar tu propia cuenta", no encontrado) | `AdminController.desactivarUsuario` → `AdminService.desactivarUsuario` |
| 34 | PATCH | /api/admin/usuarios/{id}/reactivar | ADMIN | — | {mensaje: "Usuario reactivado"} | 200✔, 400 | `AdminController.reactivarUsuario` |
| 35 | GET | /api/admin/medicos?busqueda=&especialidad= | ADMIN | — | `PageResponse<MedicoAdminDTO>` {id, nombre, email, cedula, consultorio, especialidad, especialidadesAdicionales[], horarios[], activo} | 200, 403 | `AdminController.listarMedicos` → `AdminService.listarMedicos` |
| 36 | POST | /api/admin/medicos | ADMIN | `CrearMedicoRequest`: `nombre` @NotBlank; `email` @NotBlank @Email; `password` @NotBlank @Pattern; `cedula` @NotBlank; `consultorio` @NotBlank; `especialidades` [ids]; `horarios` [{diaSemana, horaInicio "HH:mm", horaFin}] (las anotaciones de `HorarioInputDTO` **no se aplican**: la lista no lleva `@Valid`; una hora mal formada produce 500) | `MedicoAdminDTO` | 201, 400, 403, 422✔ | `AdminController.crearMedico` → `AdminService.crearMedico` |
| 37 | PUT | /api/admin/medicos/{id} | ADMIN | `ActualizarMedicoRequest`: igual que crear pero `password` opcional; `email` es obligatorio **pero no se guarda** (`AdminService.actualizarMedico` no lo aplica). Si llegan, especialidades y horarios se reemplazan completos | `MedicoAdminDTO` | 200, 400, 422 | `AdminController.actualizarMedico` → `AdminService.actualizarMedico` |
| 38 | PATCH | /api/admin/medicos/{id}/desactivar | ADMIN | — | {mensaje: "Médico desactivado"} | 200✔, 400 | `AdminController.desactivarMedico` |
| 39 | PATCH | /api/admin/medicos/{id}/reactivar | ADMIN | — | {mensaje: "Médico reactivado"} | 200✔, 400 | `AdminController.reactivarMedico` |

**NO EXISTEN** (aunque el frontend o la documentación los mencionen): `PATCH /api/citas/{id}/vitales` (llamado por `frontend/src/api/citaService.js` `actualizarVitalesCita`, función sin uso), `POST /api/especialidades` (`especialidadService.crearEspecialidad`, sin uso), `/api/usuarios*` (`usuariosService.js`, sin uso), endpoints para confirmar/corregir una estimación, para reordenar la fila, para cambiar el rol de un usuario, para borrar usuarios o médicos, y para administrar el catálogo de especialidades.

---

## 5. Seguridad

### 5.1 Autenticación JWT (`security/JwtUtil.java`, `security/JwtAuthFilter.java`, `config/SecurityConfig.java`)

| Aspecto | Implementación | Estado |
|---|---|---|
| Algoritmo | HS256 (`SignatureAlgorithm.HS256`), clave `Keys.hmacShaKeyFor(jwt.secret.getBytes())` | VERIFICADO (código y ejecución; cabecera `{"alg":"HS256"}`) |
| Expiración | `jwt.expiration-ms`; valor en la plantilla y por defecto en prod: 1 800 000 ms = **30 min** (`JWT_EXPIRATION_MS`) | VERIFICADO (código) |
| Claims | `rol` (personalizado), `jti` (UUID aleatorio), `sub` (email), `iat`, `exp` | VERIFICADO (ejecución) |
| Sesión | `SessionCreationPolicy.STATELESS`; CSRF deshabilitado | VERIFICADO (código) |
| Lista negra por `jti` | `POST /api/auth/logout` guarda `jti`, `usuario_id` y expiración en `token_blacklist`; `JwtAuthFilter` consulta `existsByTokenJti` en cada petición y, si está, no autentica | VERIFICADO (ejecución: token reutilizado tras logout → 403) |
| Invalidación por cambio de contraseña | `JwtAuthFilter.issuedAfterPasswordChange`: se rechaza un token con `iat` anterior a `usuarios.password_changed_at` | VERIFICADO (código) |
| Limpieza de la lista negra | **NO EXISTE** tarea que borre filas expiradas (hay índice `idx_blacklist_expiracion`, sin uso) | — |
| Respuesta a token ausente/inválido | 403 con cuerpo vacío (no 401) | VERIFICADO (ejecución) |
| Renovación de token (refresh) | **NO EXISTE** | — |

### 5.2 Contraseñas

- Hash: `BCryptPasswordEncoder` con fuerza por defecto (10); hashes `$2a$10$…`. VERIFICADO.
- Política: mínimo 8 caracteres, una mayúscula, un número y un carácter especial (regex en `RegisterRequest`, `RestablecerRequest`, `CrearUsuarioRequest`, `CrearMedicoRequest`, `Actualizar*Request` y en el frontend).

### 5.3 Recuperación de contraseña (`AuthService.solicitarRecuperacion`, `AuthService.restablecerPassword`, `EmailService.enviarCorreoReset`)

- Token: 32 bytes de `SecureRandom` en Base64 URL sin relleno; en BD se guarda solo su **SHA-256 hexadecimal** (`password_reset_token.token_hash`).
- Vigencia: **15 minutos** (`RESET_TOKEN_TTL_MIN = 15`); un solo uso (`marcarUsado` con `UPDATE … WHERE usado = false`, comprobando filas afectadas).
- Canal: **correo electrónico SMTP** con enlace `{app.frontend-url}/restablecer/{token}`.
- Al restablecer se actualiza `password_changed_at`, lo que invalida todos los JWT anteriores.
- Observaciones: la respuesta distingue correo existente (200) de inexistente (404), por lo que **permite enumerar cuentas** (el README afirma lo contrario); solicitudes previas no se invalidan; si el SMTP falla la API responde 500 (VERIFICADO (ejecución)) y el token ya quedó guardado.

### 5.4 CORS (`SecurityConfig.corsConfigurationSource`)

Orígenes: `http://localhost:5173`, `http://127.0.0.1:5173`, `https://saludoax.me`, `https://www.saludoax.me`. Métodos: GET, POST, PUT, PATCH, DELETE, OPTIONS. Cabeceras: todas. Credenciales: permitidas. Cabecera expuesta: `Authorization`.

### 5.5 Autorización por rol

- Rutas: `/api/auth/**` público; resto autenticado. Reglas finas con `@PreAuthorize` (tabla 4.2) y comprobaciones de propiedad `PacienteService.esPropietario`, `MedicoService.esPropietario`, `CitaService.esParticipante`, `CitaService.esMedicoDeLaCita` (consultas `existsByIdAnd…UsuarioEmail`).
- VERIFICADO (ejecución): paciente no puede ver citas/perfil de otro paciente (403), ni agendar con `pacienteId` ajeno (403), ni cambiar el estado de citas ajenas (403); médico no puede ver la agenda ni la sala de otro médico, estimar citas ajenas ni cambiar su estado (403); médico no puede agendar (403).
- Excepciones abiertas (VERIFICADO (ejecución)): **un médico puede listar y consultar a todos los pacientes** (`GET /api/pacientes`, `GET /api/pacientes/{id}`) y **listar todas las citas** (`GET /api/citas`).
- Frontend: `PrivateRoute` en `App.jsx` redirige si el rol no coincide (solo protección de navegación).

### 5.6 Usuario dado de baja

`AdminService.desactivarUsuario` / `desactivarMedico` solo ponen `usuarios.activo = false`. `CustomUserDetailsService` construye el usuario con el constructor de `User` que fija `enabled = true` y **no lee `activo`**; `JwtAuthFilter` tampoco lo comprueba.
**Resultado VERIFICADO (ejecución): un paciente y un médico desactivados inician sesión con 200, y un token emitido antes de la baja sigue funcionando (200).** Los textos de la interfaz de administración ("pierde acceso inmediato (token en blacklist)") no corresponden al comportamiento real.

### 5.7 Protección de datos sensibles de pacientes

| Medida | Estado |
|---|---|
| DTOs sin `passwordHash` ni entidades JPA expuestas | Sí (VERIFICADO (código)) |
| Control de acceso por propiedad para pacientes | Sí, con la excepción de que cualquier MEDICO lee todos los pacientes y citas |
| TLS en tránsito | Configurado en Nginx con Certbot según `deploy/` — **NO VERIFICADO** en el servidor |
| BD de producción solo en `127.0.0.1:3307` | Sí según `deploy/docker-compose.prod.yml`; el `docker-compose.yml` de desarrollo publica 3306 en todas las interfaces |
| Cifrado en reposo / de columnas | **NO EXISTE** |
| Envío a terceros | El prompt a la IA incluye edad, sexo, peso, presión, antecedentes y motivo de consulta (no el nombre) — `GroqEstimacionService.construirPromptUsuario` |
| Registros (logs) | `EmailService` registra direcciones de correo; `WhatsappNotificacionService` registra nombres de pacientes |
| Secretos en el repositorio | `application.properties` y `.env` están en `.gitignore`; **pero `application-local.properties` está versionado con valores literales de `jwt.secret` y de usuario/contraseña de la BD**, y `db/backup.sql` contiene hashes BCrypt y datos de prueba |

---

## 6. Reglas de negocio

### 6a) Ciclo de vida de la cita

- Estados: `PENDIENTE` (inicial, `CitaService.crear`), `CONFIRMADA`, `CANCELADA`, `ATENDIDA`.
- Transiciones: `CitaService.cambiarEstado` asigna **cualquier** estado a partir de **cualquier** estado; **no hay máquina de estados**. VERIFICADO (ejecución): un paciente cambió su propia cita PENDIENTE→ATENDIDA→PENDIENTE→CANCELADA→CONFIRMADA, todas con 200.
- Quién: ADMIN (cualquier cita) y los participantes de la cita (el paciente dueño y el médico asignado), vía `PATCH /api/citas/{id}/estado`. Además `SalaEsperaService.finalizar` pone la cita en `ATENDIDA`.
- En la interfaz: el paciente solo ve "Cancelar" en citas PENDIENTE (`MisCitas.jsx`); el médico no tiene botón de cambio de estado (solo "Finalizar consulta" en la sala, que lleva a ATENDIDA); no hay botón para CONFIRMADA.
- Cancelar no toca la estimación ni el turno: una cita cancelada con turno ESPERANDO sigue apareciendo en la sala de espera.

### 6b) Validación de horarios

**NO EXISTE** validación de horario ni de ocupación, ni en el servicio ni en la base de datos:
- `CitaService.crear` solo comprueba que existan paciente y médico; `CitaDTO` solo exige `@Future`.
- El índice `idx_citas_medico_fecha (medico_id, fecha_hora)` **no es UNIQUE**.
- VERIFICADO (ejecución): dos pacientes reservaron al mismo médico a la misma hora (201 y 201); una cita en domingo a las 03:00, fuera del horario del médico, se aceptó (201); una cita con un médico desactivado se aceptó (201). La colección Bruno además crea una cita a las 02:22 (la hora se construye en UTC) y se acepta.
- No se devuelve ningún error de ocupación (no existe 409).
- En el frontend, `AgendarCita.jsx` (`generarSlots`) ofrece franjas de 30 min dentro de los `horarios` del médico y omite horas pasadas de hoy, pero **no excluye franjas ya ocupadas** (no hay endpoint de disponibilidad).

### 6c) Ciclo de vida del turno en sala de espera

| Paso | Disparador | Efecto | Clase.método |
|---|---|---|---|
| Alta | Al guardar una estimación (`POST /api/citas/{id}/estimar`) | Si la cita no tiene turno, crea uno `ESPERANDO` con `hora_llegada = now()`. La "llegada" es el momento de la estimación; no hay registro de llegada independiente | `EstimacionDatosService.guardarResultado` → `SalaEsperaService.registrarLlegada` |
| Iniciar | `POST /api/citas/{id}/turno/iniciar` | `estado = EN_CONSULTA` (sin comprobar el estado previo: un turno FINALIZADO vuelve a EN_CONSULTA, VERIFICADO (ejecución); sin impedir dos consultas simultáneas) | `SalaEsperaService.iniciar` |
| Finalizar | `POST /api/citas/{id}/turno/finalizar` | `estado = FINALIZADO`, cita → `ATENDIDA`; tras el commit intenta notificar por WhatsApp al primer paciente ESPERANDO del médico | `SalaEsperaService.finalizar`, `notificarSiguienteEnFila`, `notificarTrasCommit` |

- Relación con la cita: 1:0..1 (`uq_turnos_cita`). No hay filtro por fecha: la fila del médico incluye turnos de citas de cualquier día que hayan sido estimadas. La interfaz (`SalaEspera.jsx`) solo habilita "Llamar" para la posición 1 y si no hay consulta en curso.

### 6d) Algoritmo de triaje (`repository/TurnoSalaEsperaRepository.java`, consulta nativa)

- Orden: gravedad `URGENTE` (0) → `MODERADA` (1) → `LEVE` (2) → sin estimación (3); a igual gravedad, `hora_llegada` ascendente.
- Posición: `ROW_NUMBER()` sobre ese orden.
- Tiempo estimado de espera: suma acumulada de `tiempo_estimado_min` de los turnos **anteriores** (`ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING`), con 15 min por defecto si un turno no tiene estimación; 0 para el primero.
- Estados considerados en listados y en la posición del paciente: `ESPERANDO` y `EN_CONSULTA` (`SalaEsperaService.ESTADOS_ACTIVOS`), por lo que un paciente en consulta ocupa una posición y suma su duración. Para la notificación solo se usa `ESPERANDO`.
- Consulta SQL completa del listado (`listarConTriageYPosicion`), tal como la arma la constante `SELECT_TURNOS_CON_TRIAGE` + cláusula:

```sql
SELECT t.cita_id AS citaId, p.nombre AS pacienteNombre, p.telefono AS pacienteTelefono,
       t.estado AS estado, e.gravedad AS gravedad,
       ROW_NUMBER() OVER (ORDER BY CASE e.gravedad WHEN 'URGENTE' THEN 0 WHEN 'MODERADA' THEN 1 WHEN 'LEVE' THEN 2 ELSE 3 END, t.hora_llegada) AS posicion,
       CAST(COALESCE(SUM(COALESCE(e.tiempo_estimado_min, 15)) OVER (ORDER BY CASE e.gravedad WHEN 'URGENTE' THEN 0 WHEN 'MODERADA' THEN 1 WHEN 'LEVE' THEN 2 ELSE 3 END, t.hora_llegada
            ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING), 0) AS SIGNED) AS minutosEsperaEstimados,
       t.hora_llegada AS horaLlegada
FROM turnos_sala_espera t
JOIN citas c ON c.id = t.cita_id
JOIN pacientes p ON p.id = c.paciente_id
LEFT JOIN estimaciones e ON e.cita_id = t.cita_id
WHERE c.medico_id = :medicoId AND t.estado IN (:estados)
ORDER BY posicion
```

- Consulta de la posición de una cita (`buscarConTriageYPosicion`, usada por `GET /api/pacientes/mi-turno`):

```sql
SELECT sub.* FROM (
  SELECT t.cita_id AS citaId, p.nombre AS pacienteNombre, p.telefono AS pacienteTelefono,
         t.estado AS estado, e.gravedad AS gravedad,
         ROW_NUMBER() OVER (ORDER BY CASE e.gravedad WHEN 'URGENTE' THEN 0 WHEN 'MODERADA' THEN 1 WHEN 'LEVE' THEN 2 ELSE 3 END, t.hora_llegada) AS posicion,
         CAST(COALESCE(SUM(COALESCE(e.tiempo_estimado_min, 15)) OVER (ORDER BY CASE e.gravedad WHEN 'URGENTE' THEN 0 WHEN 'MODERADA' THEN 1 WHEN 'LEVE' THEN 2 ELSE 3 END, t.hora_llegada
              ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING), 0) AS SIGNED) AS minutosEsperaEstimados,
         t.hora_llegada AS horaLlegada
  FROM turnos_sala_espera t
  JOIN citas c ON c.id = t.cita_id
  JOIN pacientes p ON p.id = c.paciente_id
  LEFT JOIN estimaciones e ON e.cita_id = t.cita_id
  WHERE c.medico_id = (SELECT c2.medico_id FROM citas c2 WHERE c2.id = :citaId)
    AND t.estado IN (:estados)
) sub WHERE sub.citaId = :citaId
```

- `PacienteService.obtenerMiTurno` toma la cita PENDIENTE/CONFIRMADA más próxima del paciente (`findFirstByPacienteIdAndEstadoInOrderByFechaHoraAsc`); si esa cita no tiene turno activo devuelve `posicion = 0`, `minutosEsperaEstimados = 0`, `gravedad = null`.
- VERIFICADO (ejecución): con dos turnos del médico 1 (cita URGENTE de 40 min y cita LEVE), la URGENTE quedó en posición 1 con 0 min y el paciente de la LEVE recibió `posicion = 2`, `minutosEsperaEstimados = 40`.
- `GET /api/citas/{id}/posicion-fila` es un cálculo distinto y anterior (cuenta citas PENDIENTE/CONFIRMADA del médico con `fecha_hora` menor, `CitaRepository.findCitasAntesEnFila`); no usa triaje y no lo consume el frontend.

### 6e) Estimación de gravedad y duración

Flujo (`EstimacionService.estimar`):
1. `EstimacionDatosService.obtenerCitaConPaciente` (JPQL `SELECT c FROM Cita c JOIN FETCH c.paciente WHERE c.id = :id`).
2. `GroqEstimacionService.estimar`: `POST` a `app.ia.api-url` con cabecera `Authorization: Bearer {app.ia.api-key}` y cuerpo `{model, temperature: 0.2, response_format: {type: "json_object"}, messages: [system, user]}`.
   - Prompt de sistema: "Eres un asistente clinico de triage. Responde unicamente JSON con las claves "gravedad" (LEVE, MODERADA o URGENTE) y "tiempoEstimadoMin" (entero, minutos de consulta estimados)."
   - Prompt de usuario: edad (de `pacientes.fecha_nacimiento`), sexo, peso y presión **de la cita**, antecedentes (`pacientes.contexto_salud`) y motivo (`citas.contexto_salud`).
   - **Timeouts**: conexión 2 s (`CONEXION_TIMEOUT`), lectura 6 s (`RESPUESTA_TIMEOUT`) con `JdkClientHttpRequestFactory`. No hay reintentos.
   - Interpretación: `choices[0].message.content` → JSON; `gravedad` con `Gravedad.valueOf(...toUpperCase())`; `tiempoEstimadoMin` con `asInt()` (si falta, vale 0; **no se valida rango**). Cualquier error de interpretación → `IllegalStateException`.
3. `EstimacionValidadorClinico.validar`: calcula la gravedad mínima determinista (`FallbackEstimacionService.calcularGravedad`); si la gravedad de la IA es **menor** (por ordinal LEVE < MODERADA < URGENTE) descarta el resultado completo de la IA y devuelve el determinista (gravedad y minutos). Si es igual o mayor, acepta el resultado de la IA tal cual (incluido el tiempo). Umbrales: los mismos del determinista (abajo).
4. Respaldo: `ResourceAccessException` (red/timeout), `HttpClientErrorException.Unauthorized` (clave inválida), otros `RestClientException`, `IllegalStateException` (respuesta no interpretable) o cualquier `Exception` → `FallbackEstimacionService.estimar`. Se registra un aviso en el log.
5. `EstimacionDatosService.guardarResultado`: crea o **sobrescribe** la estimación de la cita (`creado_en` no se actualiza al recalcular) y registra el turno (6c).

Alternativa determinista (`FallbackEstimacionService`), reglas exactas:

| Regla | Condición | Resultado |
|---|---|---|
| Crisis hipertensiva | sistólica ≥ 180 **o** diastólica ≥ 120 | URGENTE |
| Presión anormal (si no hubo crisis) | sistólica ≥ 140 **o** diastólica ≥ 90 (hipertensión) **o** sistólica < 90 (hipotensión) | MODERADA |
| Resto (incluye vitales nulos) | — | LEVE |
| Edad de riesgo | edad ≥ 65 años (`Period.between(fecha_nacimiento, hoy)`) y gravedad ≠ URGENTE | sube un nivel (LEVE→MODERADA, MODERADA→URGENTE) |
| Duración | LEVE / MODERADA / URGENTE | 15 / 25 / 40 min |

Los vitales que usa son los de la **cita** (`cita.getPresionSistolica()`, `cita.getPresionDiastolica()`), no los del perfil. El origen del resultado (IA o respaldo) **no se persiste** (no existe columna; la constante `ORIGENES` del frontend no se usa).

VERIFICADO (ejecución, con la IA forzada a fallar): cita con 190/125 → `URGENTE`, 40 min (log: "IA de estimacion no respondio a tiempo o hubo un problema de red, usando fallback determinista"); cita con 118/76 de paciente de 34 años → `LEVE`, 15 min. La ruta con IA real y el validador clínico con una respuesta real de la IA: **NO VERIFICADO** (no se invocó al proveedor externo).

### 6f) Confirmación o corrección de la estimación por el médico

**NO EXISTE.** El médico (o ADMIN) solo puede ejecutar `POST /api/citas/{id}/estimar` (botón "Estimar con IA" / "Recalcular estimación" en `AgendaMedico.jsx`). No hay endpoint ni pantalla para aceptar, modificar gravedad o duración; no hay columnas para valor sugerido vs. valor confirmado, ni de quién confirmó. Recalcular sobrescribe el valor anterior; **no se conserva el valor sugerido**.

### 6g) Eliminar o desactivar con citas

| Acción | Comportamiento | Código |
|---|---|---|
| `DELETE /api/pacientes/{id}` con citas | `pacienteRepository.deleteById` → violación de `fk_citas_paciente` → `DataIntegrityViolationException` no manejada | **500** "Error interno del servidor" (VERIFICADO (ejecución)) |
| `DELETE /api/pacientes/{id}` sin citas | Borra el perfil; la fila de `usuarios` permanece (rol PACIENTE sin perfil) | 204 (código) |
| Desactivar usuario / médico | Solo `activo = false`; citas, turnos y estimaciones intactos; el médico sigue listado en `/api/medicos` y se le pueden agendar citas; el usuario puede iniciar sesión | 200 (VERIFICADO (ejecución)) |
| Borrar usuario o médico | **NO EXISTE** endpoint | — |

### 6h) Notificaciones

- El paciente conoce su turno **en pantalla**: `MiEspera.jsx` consulta `GET /api/pacientes/mi-turno` al montar y luego con `setInterval(cargar, 15000)` → **sondeo cada 15 segundos**. La sala del médico (`SalaEspera.jsx`) también sondea cada 15 s.
- Canal externo: **sí existe en el código** un envío por **WhatsApp mediante Twilio** al finalizar una consulta, dirigido al primer paciente ESPERANDO del mismo médico (6c). Solo se envía si `twilio.account-sid`, `twilio.auth-token` y `twilio.whatsapp-from` tienen valor y el paciente tiene teléfono; si no, se omite con un aviso en el log (VERIFICADO (ejecución): "Twilio sin configurar, se omite …"). Si en producción están configuradas esas variables: **NO VERIFICADO**.
- Correo: solo para recuperación de contraseña. SMS, push, WebSocket/SSE: **NO EXISTEN**.

---

## 7. Frontend

### 7.1 Rutas (`frontend/src/App.jsx`)

| Path | Rol | Componente | Qué muestra | Acciones | Endpoints | Responsiva (código, no probada en navegador) |
|---|---|---|---|---|---|---|
| `/login` | Público (redirige a `/` si hay sesión) | `pages/Login.jsx` | Tarjeta centrada con logo, correo, contraseña con botón mostrar/ocultar, enlace "¿Olvidó su contraseña?", enlace a registro | Iniciar sesión (validación de formato y regla de contraseña en cliente) | `POST /auth/login` | Sí (`max-w-md`, `p-4`) |
| `/register` | Público | `pages/Register.jsx` | Correo, contraseña con lista de reglas ✓/✕ en vivo, confirmación | Crear cuenta de paciente | `POST /auth/register` | Sí |
| `/recuperar` | Público | `pages/RecuperarPassword.jsx` | Campo de correo y mensajes de éxito/error | Solicitar enlace | `POST /auth/recuperar` | Sí |
| `/restablecer/:token` | Público | `pages/RestablecerPassword.jsx` | Nueva contraseña con reglas y confirmación | Restablecer y volver a login | `POST /auth/restablecer` | Sí |
| `/` | Autenticado | `HomeRedirect` | — | Redirige: ADMIN→`/admin/usuarios`, MEDICO→`/medico/agenda`, PACIENTE→`/mis-citas` | — | — |
| `/mis-citas` | PACIENTE | `pages/MisCitas.jsx` | Lista paginada (5 por página) de citas con fecha, hora y badge de estado; estado vacío "No tienes citas registradas" | Nueva cita, cancelar cita PENDIENTE con modal de confirmación | `GET /pacientes/mi-perfil`, `GET /citas/paciente/{id}?page&size=5`, `PATCH /citas/{id}/estado` | Parcial (sidebar fijo de 256 px, ver 7.5) |
| `/agendar-cita` | PACIENTE | `pages/AgendarCita.jsx` | Select de médico (nombre y especialidad), fecha (mínimo hoy), select de hora con franjas de 30 min del horario del médico | Agendar (envía solo `medicoId` y `fechaHora`) | `GET /medicos` (solo la primera página de 10), `GET /pacientes/mi-perfil`, `POST /citas` | Parcial |
| `/mi-espera` | PACIENTE | `pages/MiEspera.jsx` | Panel grande con posición y tiempo estimado; datos de la cita (médico, especialidad, hora, consultorio, gravedad); tarjetas informativas | Ninguna (actualización automática cada 15 s) | `GET /pacientes/mi-turno` | Parcial |
| `/salud` | PACIENTE | `pages/RegistroSalud.jsx` | Datos personales (nombre, teléfono, fecha de nacimiento, sexo), últimos signos vitales (solo lectura), contexto de salud (500 caracteres) | Guardar / actualizar perfil (envía `pesoKg`, `presionSistolica`, `presionDiastolica` como `null`, ver 12) | `GET /pacientes/mi-perfil`, `GET /pacientes/ultimos-vitales`, `POST /pacientes` o `PUT /pacientes/{id}` | Parcial |
| `/medico/agenda` | MEDICO | `pages/AgendaMedico.jsx` | Tabla paginada (10) de citas del médico con buscador por paciente, filtro de estado y de fecha (por defecto hoy, filtrado en cliente sobre la página actual); panel de detalle con contexto, vitales (solo lectura) y estimación | Seleccionar cita, "Estimar con IA" / "Recalcular estimación" | `GET /medicos/mi-perfil`, `GET /citas/medico/{id}?page`, `POST /citas/{id}/estimar` | Parcial |
| `/medico/sala-espera` | MEDICO | `pages/SalaEspera.jsx` | Tabla de la fila (posición, paciente, hora de llegada, gravedad, espera); tarjeta "Consulta en curso"; conteo en espera, espera del último, reparto por gravedad, criterio de orden | "Llamar" (solo posición 1 y sin consulta en curso), "Finalizar consulta"; actualización cada 15 s | `GET /medicos/mi-perfil`, `GET /medicos/{id}/sala-espera`, `POST /citas/{id}/turno/iniciar`, `POST /citas/{id}/turno/finalizar` | Parcial |
| `/admin/usuarios` | ADMIN | `paginas/AdminUsuarios.jsx` | Tabla paginada (10) con avatar, rol y estado; filtros por texto, rol y estado; panel "Usuarios por rol" (cuenta solo la página actual) y "Reglas de negocio" | Nuevo usuario, editar, desactivar, reactivar | `GET /admin/usuarios`, `PATCH /admin/usuarios/{id}/desactivar\|reactivar`, `POST/PUT /admin/usuarios` (modal) | No (`grid-cols-12` sin puntos de quiebre) |
| `/admin/medicos` | ADMIN | `paginas/AdminMedicos.jsx` | Tabla paginada (10) de médicos con especialidades y consultorio; filtros por texto y especialidad; panel "Médicos por especialidad" y "Reglas de negocio" | Nuevo médico (con especialidades y franjas horarias), editar, desactivar, reactivar | `GET /admin/medicos`, `GET /especialidades`, `PATCH /admin/medicos/{id}/desactivar\|reactivar`, `POST/PUT /admin/medicos` (modal) | No |

No existe ruta comodín (404): una ruta desconocida no renderiza contenido.

### 7.2 Componentes compartidos

| Componente | Uso |
|---|---|
| `components/Layout.jsx` | Estructura de paciente y médico: `Sidebar` + `Header` + `<main>` |
| `components/Sidebar.jsx` | Barra lateral fija (`w-64`) con menú por rol |
| `components/Header.jsx` | Título, subtítulo o fecha, iniciales, nombre y correo, botón "Cerrar sesión" |
| `components/Pagination.jsx` | Paginador (no se muestra si hay una página) |
| `components/ConfirmModal.jsx` | Modal de confirmación (cancelar cita, desactivar médico) |
| `components/EmptyState.jsx`, `LoadingSpinner.jsx` | Estados vacío y de carga |
| `components/EstadoCitaBadge.jsx`, `GravedadBadge.jsx` | Badges de estado de cita y gravedad (colores `moderada`, `info`, `leve`, `neutro`, `urgente`) |
| `componentes/comunes/SidebarAdmin.jsx`, `HeaderAdmin.jsx` | Estructura de las pantallas de administración |
| `componentes/comunes/LogoMarca.jsx` | Logotipo en pantallas de acceso |
| `componentes/admin/ModalNuevoUsuario.jsx`, `ModalNuevoMedico.jsx` | Alta/edición de usuario y de médico |
| `componentes/comunes/MensajeError.jsx` | Importado en `MiEspera.jsx` pero no renderizado |

### 7.3 Cliente HTTP, sesión y estado

- `api/axiosClient.js`: `baseURL = VITE_API_BASE_URL` o `http://localhost:8080/api`. Interceptor de solicitud: agrega `Authorization: Bearer` con `localStorage.saludoax_token`. Interceptor de respuesta: **solo maneja 401** (borra `saludoax_token` y `saludoax_user` y hace `window.location.href = '/login'`). **No hay manejo global de 403 ni de 409.** Como el backend responde 403 (no 401) a tokens expirados o inválidos, ese interceptor solo se activa con credenciales incorrectas en el login.
- Sesión: `context/AuthContext.jsx` guarda `{email, rol, nombre}`; `authService.getCurrentUser` decodifica el `exp` del JWT **solo al cargar la aplicación** y borra la sesión si expiró. `logout` llama a `POST /auth/logout` y limpia `localStorage` aunque falle.
- No hay librería de estado global (solo Context y estado local de React).

### 7.4 Código del frontend sin uso

`api/usuariosService.js` (apunta a `/usuarios`, inexistente), `api/constants.js`, `components/ErrorMessage.jsx`, `componentes/comunes/Navbar.jsx`, y las funciones `actualizarVitalesCita`, `obtenerPosicionEnFila`, `obtenerEstimacion`, `obtenerPaciente`, `obtenerMedico`, `crearEspecialidad` (VERIFICADO por búsqueda de importaciones).

### 7.5 Estilos y respuesta a tamaños de pantalla

Tailwind CSS 4.3.3 vía `@tailwindcss/vite`; tema propio en `src/index.css` (`@theme` con `brand-*`, `ink`, `muted`, `line`, `canvas`, `subtle`, `leve`, `moderada`, `urgente`, `info`, `neutro`) y clases `.btn-primary`, `.btn-secondary`, `.btn-danger`, `.input-field`, `.card`, `.label`. Íconos `lucide-react`.
Las pantallas de acceso son responsivas. Las de paciente y médico usan `lg:grid-cols-12` (las columnas se apilan en pantallas pequeñas) pero el `Sidebar` de 256 px está siempre visible y no hay menú colapsable, por lo que en móvil el contenido queda muy estrecho. Las de administración usan `grid-cols-12`/`col-span-8` sin puntos de quiebre. Las tablas tienen `overflow-x-auto`. Evaluación por lectura de código; **no se probó en navegador**.

Construcción VERIFICADA: `vite build` → 1 890 módulos, `index.js` 334,55 kB (95,61 kB gzip), `index.css` 37,72 kB (6,98 kB gzip), sin errores.

---

## 8. Configuración y despliegue

### 8.1 Perfiles y archivos

| Archivo | Versionado | Contenido (solo nombres) |
|---|---|---|
| `application.properties` | No (`.gitignore`) | Base real; plantilla en `application.properties.example`: `spring.application.name`, `server.port`, `spring.jpa.hibernate.ddl-auto`, `spring.jpa.open-in-view`, `spring.jpa.properties.hibernate.default_batch_fetch_size`, `spring.flyway.enabled`, `spring.datasource.url/driver-class-name/username/password`, `jwt.secret`, `jwt.expiration-ms`, `app.ia.api-key`, `app.ia.api-url`, `app.ia.model`, `spring.mail.host/port/username/password`, `spring.mail.properties.mail.smtp.auth`, `spring.mail.properties.mail.smtp.starttls.enable`, `app.frontend-url`, `twilio.account-sid`, `twilio.auth-token`, `twilio.whatsapp-from`, `twilio.sms-from` |
| `application-local.properties` (perfil `local`) | **Sí** | `spring.datasource.url/driver-class-name/username/password`, `spring.flyway.validate-on-migrate=false`, `default_batch_fetch_size`, `jwt.secret` — con valores literales |
| `application-prod.properties` (perfil `prod`) | Sí | `server.port=${SERVER_PORT:8095}` y todo lo demás por variables de entorno |

Variables de entorno de `prod`: `SERVER_PORT`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `APP_IA_API_KEY`, `APP_IA_API_URL`, `APP_IA_MODEL`, `GMAIL_HOST`, `GMAIL_PORT`, `GMAIL_USER`, `GMAIL_PASS`, `APP_FRONTEND_URL`, `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_WHATSAPP_FROM`, `TWILIO_SMS_FROM`.
Docker Compose: `MYSQL_ROOT_PASSWORD`, `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` (`.env.example` incluye además `GMAIL_USER`, `GMAIL_PASS`, que el compose no usa). Frontend: `VITE_API_BASE_URL`. systemd: `SPRING_PROFILES_ACTIVE=prod`, `TZ=America/Mexico_City`.

### 8.2 Puertos

| Componente | Puerto |
|---|---|
| Backend local (plantilla) | 8080 |
| Backend producción | 8095 (solo 127.0.0.1, detrás de Nginx) |
| Frontend dev (Vite) | 5173 |
| MySQL desarrollo | 3306 (publicado en todas las interfaces) |
| MySQL producción | 127.0.0.1:3307 → 3306 del contenedor |
| Nginx | HTTPS (443) del vhost con Certbot |

### 8.3 Despliegue (según `deploy/` y `README.md`; **NO VERIFICADO** en el servidor)

1. MySQL 8.0 en Docker (`deploy/docker-compose.prod.yml`) con `.env` no versionado.
2. Backend: `./mvnw package -DskipTests`, copia de `backend-*.jar` como `backend.jar` al VPS; servicio systemd `saludoax-backend.service` (`Restart=on-failure`, `RestartSec=5`, `EnvironmentFile=…/app.env`, `SPRING_PROFILES_ACTIVE=prod`, `TZ=America/Mexico_City`).
3. Frontend: `VITE_API_BASE_URL=/api npx vite build`; copia de `dist/*` a `/var/www/saludoax` (propietario `www-data`).
4. Nginx: `root /var/www/saludoax`; `location /api/ { proxy_pass http://127.0.0.1:8095; … X-Forwarded-* }`; `location / { try_files $uri $uri/ /index.html; }`; certificados de Let's Encrypt administrados por Certbot.

### 8.4 Instalación y ejecución local reproducibles

```bash
# 1. Base de datos
cp .env.example .env            # completar las 4 variables MYSQL_*
docker compose up -d            # MySQL 8.0 en :3306, base saludoax

# 2. Backend (Java 21)
cd backend
cp src/main/resources/application.properties.example src/main/resources/application.properties
# completar datasource, jwt.secret (>= 32 bytes para HS256), app.ia.*, spring.mail.*
./mvnw spring-boot:run -Dspring-boot.run.profiles=local     # o: ./mvnw clean package -DskipTests && java -jar target/backend-0.1.0.jar
# Flyway aplica V1–V11 y DataSeeder carga los datos de prueba

# 3. Frontend (Node 18+)
cd ../frontend
cp .env.example .env            # VITE_API_BASE_URL=http://localhost:8080/api
npm install
npm run dev                     # http://localhost:5173
```

Orden obligatorio (README): copiar `application.properties` antes de compilar; sin él la aplicación aborta con `Could not resolve placeholder 'jwt.expiration-ms'`. Alternativa usada en esta verificación: ejecutar el JAR sin perfil pasando todas las propiedades como argumentos `--clave=valor`.

---

## 9. Pruebas (ejecutadas)

### 9a) Pruebas automatizadas del backend (`mvn -B test`)

Salida real (resumen):
```
[INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ backend ---
[INFO] No sources to compile
[INFO] --- surefire:3.2.5:test (default-test) @ backend ---
[INFO] No tests to run.
[INFO] BUILD SUCCESS
```

| Métrica | Valor |
|---|---|
| Clases de prueba | **0** (no existe `backend/src/test`) |
| Pruebas | 0 |
| Aprobadas / fallidas / omitidas | 0 / 0 / 0 |

Lista de clases y casos de prueba: **NO EXISTE**. Las dependencias `spring-boot-starter-test` y `spring-security-test` están declaradas pero sin uso.

### 9b) Colección Bruno (`bru run --env Local --env-var baseUrl=http://localhost:8099 -r`)

Ejecutada con `@usebruno/cli` 4.4.0 contra el backend local recién migrado y sembrado. Resultado: **14 solicitudes, 13 aprobadas, 1 fallida; 25/27 aserciones**; duración 5 886 ms.

| # | Solicitud | Método | Ruta | Código esperado | Código obtenido | Resultado |
|---|---|---|---|---|---|---|
| 1 | Auth/Login Admin | POST | /api/auth/login | 200 | 200 | Aprobada |
| 2 | Auth/Login Paciente | POST | /api/auth/login | 200 | 200 | Aprobada |
| 3 | Auth/Login Medico | POST | /api/auth/login | 200 | 200 | Aprobada |
| 4 | Citas/Crear Cita | POST | /api/citas | 201 | 201 | Aprobada (cita creada a las 02:22, fuera de horario, aceptada) |
| 5 | Citas/Estimar Cita | POST | /api/citas/{citaId}/estimar | 200 | 200 | Aprobada (URGENTE, 40 min por respaldo) |
| 6 | Citas/Obtener Estimacion | GET | /api/citas/{citaId}/estimacion | 200 | 200 | Aprobada |
| 7 | Errores/400 - Cita Inexistente | GET | /api/citas/999999 | 400 | 400 | Aprobada |
| 8 | Errores/401 - Credenciales Invalidas | POST | /api/auth/login | 401 | 401 | Aprobada |
| 9 | Errores/403 - Rol Incorrecto | POST | /api/admin/medicos (token PACIENTE) | 403 | **422** | **Fallida**: el cuerpo no trae `password` y la validación se ejecuta antes de la autorización |
| 10 | Errores/404 - Ruta Inexistente | GET | /api/no-existe | 404 | 404 | Aprobada |
| 11 | Errores/422 - Validacion Bean Validation | POST | /api/auth/register | 422 | 422 | Aprobada |
| 12 | Medicos/Listar Medicos | GET | /api/medicos | 200 | 200 | Aprobada |
| 13 | Medicos/Obtener Medico | GET | /api/medicos/1 | 200 | 200 | Aprobada |
| 14 | Sala Espera/Sala Espera Medico | GET | /api/medicos/1/sala-espera | 200 | 200 | Aprobada |

**Sondas adicionales de reglas de negocio y seguridad** (script Python propio, misma instancia; resultados reales):

| Escenario | Esperado por requerimiento | Obtenido |
|---|---|---|
| Dos pacientes reservan mismo médico y hora | 2.ª rechazada | **201 y 201** |
| Cita en domingo 03:00 (fuera de horario) | Rechazada | **201** |
| Cita con fecha pasada | 422 | 422 |
| Paciente agenda con `pacienteId` ajeno | 403 | 403 |
| Médico intenta agendar | 403 | 403 |
| Paciente cambia su cita ATENDIDA→PENDIENTE y CANCELADA→CONFIRMADA | Rechazado | **200** |
| `PATCH estado` con valor "XYZ" | 400 | 400 |
| `PATCH estado` sin campo `estado` | 400/422 | **500** |
| Paciente cambia estado de cita ajena / médico de cita de otro médico | 403 | 403 / 403 |
| Médico 2 consulta paciente que no es suyo (`GET /pacientes/5`) | 403 | **200** (con datos clínicos) |
| Médico 2 lista todos los pacientes / todas las citas | Restringido | **200** (10 pacientes, 14 citas) |
| Médico 2 agenda, sala o estimación de médico 1 | 403 | 403 |
| Paciente consulta citas o perfil de otro paciente | 403 | 403 |
| Iniciar turno de cita sin estimación | Error | 400 "Turno no encontrado" |
| Re-iniciar un turno FINALIZADO | Rechazado | **200** |
| `DELETE /pacientes/1` con citas | Error controlado | **500** |
| Login de paciente desactivado | Rechazado | **200** |
| Token previo de paciente desactivado | Rechazado | **200** |
| Login de médico desactivado / agendar con él | Rechazado | **200 / 201** |
| Admin se desactiva a sí mismo | 400 | 400 |
| Reuso de token tras logout | 401 | 403 (rechazado) |
| Token inválido / sin token | 401 | 403 (cuerpo vacío) |
| Recuperar con correo inexistente | Respuesta neutra | 404 "Usuario no encontrado en el sistema" |
| Recuperar con correo existente sin SMTP disponible | — | 500 |
| Restablecer con token inválido | 400 | 400 |
| Registro intentando `rol: ADMIN` | Crea PACIENTE | 201, rol PACIENTE |
| Registro duplicado | 400 | 400 |
| Guardar perfil con el cuerpo que envía `RegistroSalud.jsx` | Conservar vitales | **Vitales del perfil quedan en null** |

### 9c) Pruebas del frontend

**NO EXISTEN** (no hay script `test`, ni Vitest/Jest/Testing Library/Cypress/Playwright). Solo se verificó la compilación (`vite build`, sin errores; 7.5).

### 9d) Rendimiento

- **Datos de muestra** (cargados con SQL directo sobre la base desechable, después de la semilla): 202 pacientes, 20 médicos, 223 usuarios, 2 015 citas (estados repartidos en partes iguales), 302 estimaciones y 302 turnos ESPERANDO, de los cuales **102 turnos activos del médico 1**.
- **Entorno**: backend (JAR, sin perfil, IA deshabilitada) y MySQL 8.0 (Docker) en el mismo equipo (Ryzen 5 3500U, 6,2 GiB). Cliente secuencial (una petición a la vez, sin concurrencia), `urllib` de Python con conexión nueva por petición; tiempo medido de extremo a extremo con `time.perf_counter`. 5 peticiones de calentamiento descartadas y **50 medidas** por operación.
- **Comando**: `python3 -I perf.py` (script incluido en el Apéndice A).

| Operación | Mín (ms) | Promedio (ms) | p95 (ms) | Máx (ms) | Códigos |
|---|---|---|---|---|---|
| `POST /api/auth/login` (BCrypt) | 113,3 | 122,8 | 139,4 | 139,7 | 200 |
| `GET /api/citas?page=0&size=10` (ADMIN, 2 015 citas) | 21,3 | 27,9 | 32,1 | 42,6 | 200 |
| `GET /api/medicos/1/sala-espera` (MEDICO, 102 turnos, triaje) | 22,8 | 36,1 | 62,7 | 79,2 | 200 |
| `POST /api/citas` (PACIENTE) | 23,2 | 28,1 | 33,3 | 34,5 | 201 |

No se midió carga concurrente. El tiempo de `POST /api/citas/{id}/estimar` con IA real depende del proveedor (hasta 2 s + 6 s de timeouts): **NO VERIFICADO**.

### 9e) Cobertura

**NO EXISTE** herramienta configurada (no hay JaCoCo ni equivalente en `pom.xml`; sin pruebas frontend). Cobertura de pruebas automatizadas: 0 %.

---

## 10. Verificación de requerimientos

### 10.1 Requerimientos funcionales

| ID | Requerimiento | Estado | Archivos / clases | Justificación |
|---|---|---|---|---|
| RF-01 | Registrar cuenta de paciente con datos validados | Cumplido | `AuthController.register`, `AuthService.register`, `RegisterRequest`, `pages/Register.jsx` | Correo y contraseña validados en cliente y servidor; siempre crea rol PACIENTE y perfil (nombre derivado del correo; datos personales se capturan después en `/salud`). |
| RF-02 | Iniciar y cerrar sesión con JWT de vigencia limitada | Cumplido | `AuthService.login/logout`, `JwtUtil`, `JwtAuthFilter`, `token_blacklist` | HS256, 30 min por defecto, logout con lista negra por `jti` (verificado). |
| RF-03 | Recuperar y restablecer contraseña | Cumplido (envío de correo NO VERIFICADO) | `AuthService.solicitarRecuperacion/restablecerPassword`, `EmailService`, `password_reset_token`, `RecuperarPassword.jsx`, `RestablecerPassword.jsx` | Token aleatorio de 15 min, hash SHA-256, un uso; con SMTP caído responde 500; permite enumerar correos. |
| RF-04 | Registrar, consultar, modificar y dar de baja pacientes | Parcial | `PacienteController`, `PacienteService`, `AdminService.crearUsuario/desactivarUsuario` | API completa, pero sin pantalla de gestión de pacientes para ADMIN/MEDICO; `DELETE` con citas → 500; la baja lógica no impide el acceso. |
| RF-05 | Capturar y consultar perfil de salud y signos vitales | Parcial | `PacienteDTO`, `PacienteService`, `RegistroSalud.jsx`, `AgendaMedico.jsx` | La API acepta vitales; la interfaz no permite capturarlos (ni en perfil, ni al agendar, ni el médico) y al guardar el perfil los pone en null; `PATCH /citas/{id}/vitales` no existe. |
| RF-06 | Agendar una cita con un médico | Cumplido | `CitaController.crear`, `CitaService.crear`, `AgendarCita.jsx` | Funciona (verificado); el selector solo carga los primeros 10 médicos. |
| RF-07 | Impedir reservar un horario ya ocupado | Pendiente | `CitaService.crear`, `idx_citas_medico_fecha` (no único) | No existe validación ni restricción; doble reserva aceptada (verificado). |
| RF-08 | Cancelar una cita y liberar el horario | Parcial | `CitaService.cambiarEstado`, `MisCitas.jsx` | Cancela (CANCELADA); no hay concepto de horario reservado que liberar y el turno de sala no se retira. |
| RF-09 | Consultar citas según el rol | Cumplido | `CitaController.listar/listarPorPaciente/listarPorMedico`, `MisCitas.jsx`, `AgendaMedico.jsx` | Paciente ve las suyas, médico su agenda, admin todas; observación: un médico puede listar todas por `GET /api/citas`. |
| RF-10 | Cambiar el estado de la cita | Parcial | `CitaService.cambiarEstado`, `SalaEsperaService.finalizar` | Endpoint funcional pero sin reglas de transición; estado ausente → 500; la UI solo permite cancelar y finalizar. |
| RF-11 | Estimar gravedad y duración con confirmación o modificación del médico | Parcial | `EstimacionService`, `GroqEstimacionService`, `EstimacionValidadorClinico`, `AgendaMedico.jsx` | Estimación IA + validador + respaldo implementados; confirmación/modificación por el médico **no existe**. |
| RF-12 | Aplicar cálculo determinista de respaldo | Cumplido | `FallbackEstimacionService`, `EstimacionService.obtenerResultado` | Verificado con la IA caída (URGENTE/40, LEVE/15). |
| RF-13 | Mostrar al paciente su posición y tiempo estimado | Cumplido | `PacienteService.obtenerMiTurno`, `TurnoSalaEsperaRepository.buscarConTriageYPosicion`, `MiEspera.jsx` | Verificado (posición 2, 40 min); sondeo cada 15 s. |
| RF-14 | Ordenar los turnos por prioridad y reordenarlos | Parcial | `TurnoSalaEsperaRepository.listarConTriageYPosicion`, `SalaEspera.jsx` | Orden automático por gravedad y llegada (verificado); reordenamiento manual no existe. |
| RF-15 | Gestionar usuarios y asignar roles | Parcial | `AdminController`, `AdminService`, `AdminUsuarios.jsx`, `ModalNuevoUsuario.jsx` | Alta con rol, edición, desactivar/reactivar con paginación y filtros; no se puede cambiar el rol de un usuario existente; la desactivación no bloquea el acceso. |
| RF-16 | Gestionar médicos, especialidades y horarios con paginación | Parcial | `AdminService.crearMedico/actualizarMedico/listarMedicos`, `AdminMedicos.jsx`, `ModalNuevoMedico.jsx`, `EspecialidadController` | Médicos con especialidades y horarios, paginados; catálogo de especialidades solo lectura; horarios sin validación; el email del médico no se actualiza. |

### 10.2 Requerimientos no funcionales

| RNF | Estado | Evidencia concreta |
|---|---|---|
| Seguridad — hash | Cumplido | `SecurityConfig.passwordEncoder` (BCrypt, `$2a$10$`) |
| Seguridad — JWT | Cumplido | `JwtUtil` HS256, `exp` 30 min, `jti` con lista negra, invalidación por cambio de contraseña |
| Seguridad — TLS | NO VERIFICADO | Configuración Nginx + Certbot en `deploy/nginx-saludoax.conf.snippet`; no se accedió al servidor |
| Seguridad — secretos fuera del repositorio | Parcial | `.gitignore` excluye `application.properties` y `.env`; `application-prod.properties` usa variables; **`application-local.properties` versionado con `jwt.secret` y credenciales de BD literales** |
| Seguridad — control de acceso | Parcial | Propiedad verificada en citas y perfiles de paciente; usuarios desactivados conservan acceso; médicos leen todos los pacientes |
| Privacidad | Parcial | DTOs sin hash; sin cifrado en reposo; datos clínicos enviados al proveedor de IA (sin nombre); correos y nombres en logs; acceso amplio del rol MEDICO |
| Disponibilidad ante falla de la IA | Cumplido | Timeouts 2 s/6 s y respaldo determinista; verificado con el proveedor inaccesible (200 en `estimar`) |
| Usabilidad | Parcial | Validaciones en línea, estados vacíos y de carga, modales de confirmación, mensajes del servidor; no adaptada a móvil (sidebar fijo, admin sin puntos de quiebre); sin pruebas con usuarios |
| Rendimiento | Cumplido (en el escenario medido) | p95: login 139 ms, listar citas 32 ms, sala con triaje (102 turnos) 63 ms, crear cita 33 ms; sin prueba de concurrencia |
| Mantenibilidad | Parcial | Capas controller/service/repository, DTOs, Flyway versionado, manejador global de errores; **sin pruebas automatizadas**, código muerto en frontend, carpetas duplicadas (`components`/`componentes`, `pages`/`paginas`), documentación desactualizada (`backend/README.md`, `docs/DTO_CONTRACT.md`) |
| Integridad referencial | Cumplido en BD / Parcial en API | FKs, CHECK y UNIQUE verificados en el DDL; violaciones de FK devueltas como 500; falta UNIQUE `(medico_id, fecha_hora)` |

### 10.3 Casos de uso

| CU | Nombre | Actor(es) | Estado | Evidencia |
|---|---|---|---|---|
| CU-01 | Registrar | Visitante | Cumplido | `/register`, `POST /api/auth/register` |
| CU-02 | Iniciar sesión | Paciente, Médico, Admin | Cumplido (permite a desactivados) | `/login`, `POST /api/auth/login` |
| CU-03 | Cerrar sesión | Paciente, Médico, Admin | Cumplido | `Header`/`HeaderAdmin` → `POST /api/auth/logout` |
| CU-04 | Recuperar contraseña | Usuario registrado | Cumplido (correo NO VERIFICADO) | `/recuperar`, `/restablecer/:token` |
| CU-05 | Gestionar pacientes | Admin (y Paciente sobre su perfil) | Parcial | Solo API para admin; paciente edita su perfil en `/salud` |
| CU-06 | Agendar cita | Paciente (Admin por API) | Parcial | Funciona, pero sin control de ocupación ni de horario en servidor |
| CU-07 | Cancelar cita | Paciente | Cumplido | `MisCitas.jsx` → `PATCH …/estado` CANCELADA |
| CU-08 | Consultar citas | Paciente, Médico, Admin | Parcial | Paciente y médico con pantalla; admin solo por API |
| CU-09 | Cambiar estado de cita | Médico, Admin, Paciente | Parcial | Endpoint sin reglas de transición; en UI solo cancelar y finalizar consulta |
| CU-10 | Estimar gravedad y duración | Médico (Admin por API) | Parcial | Estimación sí; confirmación/corrección no existe |
| CU-11 | Consultar posición en la sala de espera | Paciente | Cumplido | `/mi-espera`, sondeo 15 s |
| CU-12 | Gestionar sala de espera | Médico | Parcial | Llamar y finalizar sí; sin reordenar; sin filtro por día |
| CU-13 | Gestionar usuarios y roles | Admin | Parcial | `/admin/usuarios`; sin cambio de rol; baja no bloquea |
| CU-14 | Gestionar médicos, especialidades y horarios | Admin | Parcial | `/admin/medicos`; especialidades solo lectura |

---

## 11. Código del módulo principal (agendamiento de citas con estimación y sala de espera)

Copiado sin cambios desde el repositorio (generado con `cat` de cada archivo).

### 11.1 `backend/src/main/java/com/saludoax/backend/controller/CitaController.java`

```java
package com.saludoax.backend.controller;

import com.saludoax.backend.dto.CitaDTO;
import com.saludoax.backend.dto.EstimacionDTO;
import com.saludoax.backend.dto.PageResponse;
import com.saludoax.backend.service.CitaService;
import com.saludoax.backend.service.EstimacionService;
import com.saludoax.backend.service.SalaEsperaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/citas")
public class CitaController {

    private final CitaService citaService;
    private final EstimacionService estimacionService;
    private final SalaEsperaService salaEsperaService;

    public CitaController(CitaService citaService, EstimacionService estimacionService, SalaEsperaService salaEsperaService) {
        this.citaService = citaService;
        this.estimacionService = estimacionService;
        this.salaEsperaService = salaEsperaService;
    }

    // GET /api/citas?page=0&size=10&estado=PENDIENTE
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MEDICO')")
    public ResponseEntity<PageResponse<CitaDTO>> listar(
            @RequestParam(required = false) String estado,
            Pageable pageable) {
        return ResponseEntity.ok(new PageResponse<>(citaService.listar(estado, pageable)));
    }

    @GetMapping("/paciente/{pacienteId}")
    @PreAuthorize("hasRole('ADMIN') or @pacienteService.esPropietario(#pacienteId, authentication.name)")
    public ResponseEntity<PageResponse<CitaDTO>> listarPorPaciente(
            @PathVariable Long pacienteId, Pageable pageable) {
        return ResponseEntity.ok(new PageResponse<>(citaService.listarPorPaciente(pacienteId, pageable)));
    }

    @GetMapping("/medico/{medicoId}")
    @PreAuthorize("hasRole('ADMIN') or @medicoService.esPropietario(#medicoId, authentication.name)")
    public ResponseEntity<PageResponse<CitaDTO>> listarPorMedico(
            @PathVariable Long medicoId, Pageable pageable) {
        return ResponseEntity.ok(new PageResponse<>(citaService.listarPorMedico(medicoId, pageable)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @citaService.esParticipante(#id, authentication.name)")
    public ResponseEntity<CitaDTO> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(citaService.obtener(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or (hasRole('PACIENTE') and (#dto.pacienteId == null "
            + "or @pacienteService.esPropietario(#dto.pacienteId, authentication.name)))")
    public ResponseEntity<CitaDTO> crear(@Valid @RequestBody CitaDTO dto, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(citaService.crear(dto, authentication.getName()));
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN') or @citaService.esParticipante(#id, authentication.name)")
    public ResponseEntity<CitaDTO> cambiarEstado(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(citaService.cambiarEstado(id, body.get("estado")));
    }

    // Consumido por el Flujo B para mostrar tiempo estimado de espera
    @GetMapping("/{id}/posicion-fila")
    @PreAuthorize("hasRole('ADMIN') or @citaService.esParticipante(#id, authentication.name)")
    public ResponseEntity<Map<String, Integer>> posicionEnFila(@PathVariable Long id) {
        return ResponseEntity.ok(Map.of("posicion", citaService.posicionEnFila(id)));
    }

    @PostMapping("/{id}/estimar")
    @PreAuthorize("hasRole('ADMIN') or @citaService.esMedicoDeLaCita(#id, authentication.name)")
    public ResponseEntity<EstimacionDTO> estimar(@PathVariable Long id) {
        return ResponseEntity.ok(estimacionService.estimar(id));
    }

    @GetMapping("/{id}/estimacion")
    @PreAuthorize("hasRole('ADMIN') or @citaService.esParticipante(#id, authentication.name)")
    public ResponseEntity<EstimacionDTO> obtenerEstimacion(@PathVariable Long id) {
        return ResponseEntity.ok(estimacionService.obtenerPorCita(id));
    }

    @PostMapping("/{id}/turno/iniciar")
    @PreAuthorize("hasRole('ADMIN') or @citaService.esMedicoDeLaCita(#id, authentication.name)")
    public ResponseEntity<Void> iniciarTurno(@PathVariable Long id) {
        salaEsperaService.iniciar(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/turno/finalizar")
    @PreAuthorize("hasRole('ADMIN') or @citaService.esMedicoDeLaCita(#id, authentication.name)")
    public ResponseEntity<Void> finalizarTurno(@PathVariable Long id) {
        salaEsperaService.finalizar(id);
        return ResponseEntity.ok().build();
    }
}

```

### 11.2 `backend/src/main/java/com/saludoax/backend/service/CitaService.java`

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.CitaDTO;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.MedicoRepository;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CitaService {

    private final CitaRepository citaRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;
    private final UsuarioRepository usuarioRepository;

    public CitaService(CitaRepository citaRepository, PacienteRepository pacienteRepository,
                        MedicoRepository medicoRepository, UsuarioRepository usuarioRepository) {
        this.citaRepository = citaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public Page<CitaDTO> listar(String estado, Pageable pageable) {
        Page<Cita> page = (estado == null || estado.isBlank())
                ? citaRepository.findAll(pageable)
                : citaRepository.findByEstado(EstadoCita.valueOf(estado.toUpperCase()), pageable);
        return page.map(this::toDTO);
    }

    public Page<CitaDTO> listarPorPaciente(Long pacienteId, Pageable pageable) {
        return citaRepository.findByPacienteId(pacienteId, pageable).map(this::toDTO);
    }

    public Page<CitaDTO> listarPorMedico(Long medicoId, Pageable pageable) {
        return citaRepository.findByMedicoId(medicoId, pageable).map(this::toDTO);
    }

    public CitaDTO obtener(Long id) {
        return toDTO(buscarOFallar(id));
    }

    @Transactional
    public CitaDTO crear(CitaDTO dto, String emailAutenticado) {
        if (dto.getPacienteId() == null) {
            Usuario usuario = usuarioRepository.findByEmail(emailAutenticado)
                    .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado"));
            Paciente propio = pacienteRepository.findByUsuarioId(usuario.getId())
                    .orElseThrow(() -> new IllegalArgumentException("No tienes perfil de paciente"));
            dto.setPacienteId(propio.getId());
        }

        Paciente paciente = pacienteRepository.findById(dto.getPacienteId())
                .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado"));
        Medico medico = medicoRepository.findById(dto.getMedicoId())
                .orElseThrow(() -> new IllegalArgumentException("Medico no encontrado"));

        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setMedico(medico);
        cita.setFechaHora(dto.getFechaHora());
        cita.setPesoKg(dto.getPesoKg());
        cita.setPresionSistolica(dto.getPresionSistolica());
        cita.setPresionDiastolica(dto.getPresionDiastolica());
        cita.setContextoSalud(dto.getContextoSalud());
        cita.setEstado(EstadoCita.PENDIENTE);

        citaRepository.save(cita);
        return toDTO(cita);
    }

    @Transactional
    public CitaDTO cambiarEstado(Long id, String nuevoEstado) {
        Cita cita = buscarOFallar(id);
        cita.setEstado(EstadoCita.valueOf(nuevoEstado.toUpperCase()));
        citaRepository.save(cita);
        return toDTO(cita);
    }

    // Usado por el Flujo B: posicion en fila = numero de citas activas antes de esta.
    public int posicionEnFila(Long citaId) {
        Cita cita = buscarOFallar(citaId);
        List<Cita> anteriores = citaRepository.findCitasAntesEnFila(cita.getMedico().getId(), cita.getFechaHora());
        return anteriores.size();
    }

    public boolean esParticipante(Long citaId, String email) {
        if (citaId == null || email == null) return false;
        return citaRepository.existsByIdAndPacienteUsuarioEmail(citaId, email)
                || citaRepository.existsByIdAndMedicoUsuarioEmail(citaId, email);
    }

    public boolean esMedicoDeLaCita(Long citaId, String email) {
        if (citaId == null || email == null) return false;
        return citaRepository.existsByIdAndMedicoUsuarioEmail(citaId, email);
    }

    private Cita buscarOFallar(Long id) {
        return citaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
    }

    private CitaDTO toDTO(Cita c) {
        return new CitaDTO(
                c.getId(),
                c.getPaciente().getId(),
                c.getPaciente().getNombre(),
                c.getMedico().getId(),
                c.getFechaHora(),
                c.getEstado().name(),
                c.getPesoKg(),
                c.getPresionSistolica(),
                c.getPresionDiastolica(),
                c.getContextoSalud()
        );
    }
}

```

### 11.3 `backend/src/main/java/com/saludoax/backend/service/EstimacionService.java`

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionDTO;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Estimacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

@Service
public class EstimacionService {

    private static final Logger log = LoggerFactory.getLogger(EstimacionService.class);

    private final EstimacionDatosService datosService;
    private final GroqEstimacionService groqEstimacionService;
    private final FallbackEstimacionService fallbackEstimacionService;
    private final EstimacionValidadorClinico validadorClinico;

    public EstimacionService(EstimacionDatosService datosService, GroqEstimacionService groqEstimacionService,
                              FallbackEstimacionService fallbackEstimacionService,
                              EstimacionValidadorClinico validadorClinico) {
        this.datosService = datosService;
        this.groqEstimacionService = groqEstimacionService;
        this.fallbackEstimacionService = fallbackEstimacionService;
        this.validadorClinico = validadorClinico;
    }

    public EstimacionDTO estimar(Long citaId) {
        Cita cita = datosService.obtenerCitaConPaciente(citaId);
        EstimacionResultado resultado = obtenerResultado(cita);
        Estimacion estimacion = datosService.guardarResultado(citaId, cita, resultado);
        return toDTO(estimacion);
    }

    private EstimacionResultado obtenerResultado(Cita cita) {
        try {
            EstimacionResultado resultadoIA = groqEstimacionService.estimar(cita);
            return validadorClinico.validar(resultadoIA, cita);
        } catch (ResourceAccessException e) {
            log.warn("IA de estimacion no respondio a tiempo o hubo un problema de red, usando fallback determinista", e);
        } catch (HttpClientErrorException.Unauthorized e) {
            log.error("API key de la IA de estimacion invalida o vencida, usando fallback determinista", e);
        } catch (RestClientException e) {
            log.warn("IA de estimacion devolvio un error HTTP, usando fallback determinista", e);
        } catch (IllegalStateException e) {
            log.warn("No se pudo interpretar la respuesta de la IA de estimacion, usando fallback determinista", e);
        } catch (Exception e) {
            log.error("Fallo inesperado al estimar con IA, usando fallback determinista", e);
        }
        return fallbackEstimacionService.estimar(cita);
    }

    public EstimacionDTO obtenerPorCita(Long citaId) {
        return toDTO(datosService.obtenerEstimacionPorCita(citaId));
    }

    private EstimacionDTO toDTO(Estimacion e) {
        return new EstimacionDTO(
                e.getId(),
                e.getCita().getId(),
                e.getGravedad().name(),
                e.getTiempoEstimadoMin(),
                e.getCreadoEn()
        );
    }
}

```

### 11.4 `backend/src/main/java/com/saludoax/backend/service/EstimacionDatosService.java`

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EstimacionDatosService {

    private final CitaRepository citaRepository;
    private final EstimacionRepository estimacionRepository;
    private final SalaEsperaService salaEsperaService;

    public EstimacionDatosService(CitaRepository citaRepository, EstimacionRepository estimacionRepository,
                                   SalaEsperaService salaEsperaService) {
        this.citaRepository = citaRepository;
        this.estimacionRepository = estimacionRepository;
        this.salaEsperaService = salaEsperaService;
    }

    @Transactional(readOnly = true)
    public Cita obtenerCitaConPaciente(Long citaId) {
        return citaRepository.findByIdConPaciente(citaId)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
    }

    @Transactional(readOnly = true)
    public Estimacion obtenerEstimacionPorCita(Long citaId) {
        return estimacionRepository.findByCitaId(citaId)
                .orElseThrow(() -> new IllegalArgumentException("Esta cita no tiene estimacion todavia"));
    }

    @Transactional
    public Estimacion guardarResultado(Long citaId, Cita cita, EstimacionResultado resultado) {
        Estimacion estimacion = estimacionRepository.findByCitaId(citaId).orElseGet(Estimacion::new);
        estimacion.setCita(cita);
        estimacion.setGravedad(resultado.getGravedad());
        estimacion.setTiempoEstimadoMin(resultado.getTiempoEstimadoMin());
        estimacionRepository.save(estimacion);
        salaEsperaService.registrarLlegada(cita);
        return estimacion;
    }
}

```

### 11.5 `backend/src/main/java/com/saludoax/backend/service/GroqEstimacionService.java`

```java
package com.saludoax.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Map;

@Service
public class GroqEstimacionService implements IAEstimacionService {

    private static final Logger log = LoggerFactory.getLogger(GroqEstimacionService.class);

    private static final Duration CONEXION_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration RESPUESTA_TIMEOUT = Duration.ofSeconds(6);

    private static final String PROMPT_SISTEMA =
            "Eres un asistente clinico de triage. Responde unicamente JSON con las claves " +
            "\"gravedad\" (LEVE, MODERADA o URGENTE) y \"tiempoEstimadoMin\" " +
            "(entero, minutos de consulta estimados).";

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String model;

    public GroqEstimacionService(
            @Value("${app.ia.api-url}") String apiUrl,
            @Value("${app.ia.api-key}") String apiKey,
            @Value("${app.ia.model}") String model
    ) {
        this.apiKey = apiKey;
        this.model = model;

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONEXION_TIMEOUT).build());
        requestFactory.setReadTimeout(RESPUESTA_TIMEOUT);

        this.restClient = RestClient.builder()
                .baseUrl(apiUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public EstimacionResultado estimar(Cita cita) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.2,
                "response_format", Map.of("type", "json_object"),
                "messages", construirMensajes(cita)
        );

        String respuesta = restClient.post()
                .header("Authorization", "Bearer " + apiKey)
                .body(body)
                .retrieve()
                .body(String.class);

        return parsearRespuesta(respuesta);
    }

    private List<Map<String, Object>> construirMensajes(Cita cita) {
        return List.of(
                Map.of("role", "system", "content", PROMPT_SISTEMA),
                Map.of("role", "user", "content", construirPromptUsuario(cita))
        );
    }

    private String construirPromptUsuario(Cita cita) {
        Integer edad = cita.getPaciente().getFechaNacimiento() != null
                ? Period.between(cita.getPaciente().getFechaNacimiento(), LocalDate.now()).getYears()
                : null;
        String notasSalud = cita.getPaciente().getContextoSalud();

        return String.format(
                "Edad: %s. Sexo: %s. Peso: %s kg. Presion arterial: %s/%s. " +
                "Antecedentes y notas de salud del paciente: %s. Motivo de esta consulta: %s.",
                edad != null ? edad : "desconocida",
                cita.getPaciente().getSexo(),
                cita.getPesoKg(),
                cita.getPresionSistolica(),
                cita.getPresionDiastolica(),
                notasSalud != null && !notasSalud.isBlank() ? notasSalud : "sin antecedentes registrados",
                cita.getContextoSalud() != null ? cita.getContextoSalud() : "sin especificar"
        );
    }

    private EstimacionResultado parsearRespuesta(String respuestaCruda) {
        try {
            JsonNode raiz = objectMapper.readTree(respuestaCruda);
            String contenido = raiz.path("choices").get(0).path("message").path("content").asText();
            JsonNode json = objectMapper.readTree(contenido);

            Gravedad gravedad = Gravedad.valueOf(json.path("gravedad").asText().toUpperCase());
            int tiempoEstimadoMin = json.path("tiempoEstimadoMin").asInt();

            return new EstimacionResultado(gravedad, tiempoEstimadoMin);
        } catch (Exception e) {
            log.error("No se pudo interpretar la respuesta de Groq", e);
            throw new IllegalStateException("Respuesta de IA invalida", e);
        }
    }
}

```

### 11.6 `backend/src/main/java/com/saludoax/backend/service/IAEstimacionService.java`

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;

public interface IAEstimacionService {

    EstimacionResultado estimar(Cita cita);
}

```

### 11.7 `backend/src/main/java/com/saludoax/backend/service/EstimacionValidadorClinico.java`

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EstimacionValidadorClinico {

    private static final Logger log = LoggerFactory.getLogger(EstimacionValidadorClinico.class);

    private final FallbackEstimacionService fallbackEstimacionService;

    public EstimacionValidadorClinico(FallbackEstimacionService fallbackEstimacionService) {
        this.fallbackEstimacionService = fallbackEstimacionService;
    }

    public EstimacionResultado validar(EstimacionResultado resultadoIA, Cita cita) {
        Gravedad gravedadMinima = fallbackEstimacionService.calcularGravedad(cita);
        if (resultadoIA.getGravedad().ordinal() < gravedadMinima.ordinal()) {
            log.warn("IA subestimo la gravedad (devolvio {}, criterio clinico exige minimo {}) para la cita {}, " +
                            "se descarta y se aplica el resultado determinista",
                    resultadoIA.getGravedad(), gravedadMinima, cita.getId());
            return fallbackEstimacionService.estimar(cita);
        }
        return resultadoIA;
    }
}

```

### 11.8 `backend/src/main/java/com/saludoax/backend/service/FallbackEstimacionService.java`

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;

@Service
public class FallbackEstimacionService implements IAEstimacionService {

    private static final int EDAD_RIESGO = 65;
    private static final int SISTOLICA_CRISIS = 180;
    private static final int DIASTOLICA_CRISIS = 120;
    private static final int SISTOLICA_ALTA = 140;
    private static final int DIASTOLICA_ALTA = 90;
    private static final int SISTOLICA_BAJA = 90;

    @Override
    public EstimacionResultado estimar(Cita cita) {
        Gravedad gravedad = calcularGravedad(cita);
        int tiempoEstimadoMin = switch (gravedad) {
            case LEVE -> 15;
            case MODERADA -> 25;
            case URGENTE -> 40;
        };
        return new EstimacionResultado(gravedad, tiempoEstimadoMin);
    }


    Gravedad calcularGravedad(Cita cita) {
        Integer sistolica = cita.getPresionSistolica();
        Integer diastolica = cita.getPresionDiastolica();

        Gravedad gravedad = Gravedad.LEVE;

        if (esCrisisHipertensiva(sistolica, diastolica)) {
            gravedad = Gravedad.URGENTE;
        } else if (esPresionAnormal(sistolica, diastolica)) {
            gravedad = Gravedad.MODERADA;
        }

        if (esEdadDeRiesgo(cita) && gravedad != Gravedad.URGENTE) {
            gravedad = gravedad == Gravedad.LEVE ? Gravedad.MODERADA : Gravedad.URGENTE;
        }

        return gravedad;
    }

    private boolean esCrisisHipertensiva(Integer sistolica, Integer diastolica) {
        return (sistolica != null && sistolica >= SISTOLICA_CRISIS)
                || (diastolica != null && diastolica >= DIASTOLICA_CRISIS);
    }

    private boolean esPresionAnormal(Integer sistolica, Integer diastolica) {
        boolean hipertension = (sistolica != null && sistolica >= SISTOLICA_ALTA)
                || (diastolica != null && diastolica >= DIASTOLICA_ALTA);
        boolean hipotension = sistolica != null && sistolica < SISTOLICA_BAJA;
        return hipertension || hipotension;
    }

    private boolean esEdadDeRiesgo(Cita cita) {
        LocalDate fechaNacimiento = cita.getPaciente().getFechaNacimiento();
        if (fechaNacimiento == null) return false;
        return Period.between(fechaNacimiento, LocalDate.now()).getYears() >= EDAD_RIESGO;
    }
}

```

### 11.9 `backend/src/main/java/com/saludoax/backend/service/SalaEsperaService.java`

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.TurnoSalaEsperaDTO;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.EstadoTurno;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.TurnoSalaEspera;
import com.saludoax.backend.repository.TurnoSalaEsperaProjection;
import com.saludoax.backend.repository.TurnoSalaEsperaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SalaEsperaService {

    private static final List<String> ESTADOS_ACTIVOS = List.of(
            EstadoTurno.ESPERANDO.name(), EstadoTurno.EN_CONSULTA.name());

    private final TurnoSalaEsperaRepository turnoRepository;
    private final WhatsappNotificacionService whatsappNotificacionService;

    public SalaEsperaService(TurnoSalaEsperaRepository turnoRepository,
                             WhatsappNotificacionService whatsappNotificacionService) {
        this.turnoRepository = turnoRepository;
        this.whatsappNotificacionService = whatsappNotificacionService;
    }

    public List<TurnoSalaEsperaDTO> listarPorMedico(Long medicoId) {
        return turnoRepository.listarConTriageYPosicion(medicoId, ESTADOS_ACTIVOS).stream()
                .map(this::toDTO)
                .toList();
    }

    public TurnoSalaEsperaDTO obtenerTurnoDeCita(Long citaId) {
        return turnoRepository.buscarConTriageYPosicion(citaId, ESTADOS_ACTIVOS)
                .map(this::toDTO)
                .orElse(null);
    }

    @Transactional
    public void registrarLlegada(Cita cita) {
        if (turnoRepository.findByCitaId(cita.getId()).isPresent()) return;
        TurnoSalaEspera turno = new TurnoSalaEspera();
        turno.setCita(cita);
        turnoRepository.save(turno);
    }

    @Transactional
    public void iniciar(Long citaId) {
        TurnoSalaEspera turno = buscarTurnoOFallar(citaId);
        turno.setEstado(EstadoTurno.EN_CONSULTA);
        turnoRepository.save(turno);
    }

    @Transactional
    public void finalizar(Long citaId) {
        TurnoSalaEspera turno = buscarTurnoOFallar(citaId);
        turno.setEstado(EstadoTurno.FINALIZADO);
        turno.getCita().setEstado(EstadoCita.ATENDIDA);
        turnoRepository.save(turno);
        notificarSiguienteEnFila(turno.getCita().getMedico());
    }

    private void notificarSiguienteEnFila(Medico medico) {
        String medicoNombre = medico.getNombre();
        turnoRepository.listarConTriageYPosicion(medico.getId(), List.of(EstadoTurno.ESPERANDO.name()))
                .stream()
                .findFirst()
                .ifPresent(siguiente -> notificarTrasCommit(
                        siguiente.getPacienteTelefono(),
                        siguiente.getPacienteNombre(),
                        medicoNombre));
    }

    private void notificarTrasCommit(String telefono, String pacienteNombre, String medicoNombre) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                whatsappNotificacionService.notificarTurnoListo(telefono, pacienteNombre, medicoNombre);
            }
        });
    }

    private TurnoSalaEspera buscarTurnoOFallar(Long citaId) {
        return turnoRepository.findByCitaId(citaId)
                .orElseThrow(() -> new IllegalArgumentException("Turno no encontrado"));
    }

    private TurnoSalaEsperaDTO toDTO(TurnoSalaEsperaProjection p) {
        return new TurnoSalaEsperaDTO(
                p.getCitaId(),
                p.getPacienteNombre(),
                p.getPosicion(),
                p.getEstado(),
                p.getGravedad(),
                p.getMinutosEsperaEstimados(),
                p.getHoraLlegada()
        );
    }
}

```

### 11.10 `backend/src/main/java/com/saludoax/backend/service/WhatsappNotificacionService.java`

```java
package com.saludoax.backend.service;

import com.twilio.Twilio;
import com.twilio.exception.ApiException;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class WhatsappNotificacionService {

    private static final Logger log = LoggerFactory.getLogger(WhatsappNotificacionService.class);

    private static final String PREFIJO_WHATSAPP = "whatsapp:";
    private static final String PREFIJO_MOVIL_MEXICO_EN_WHATSAPP = "+521";

    private final String accountSid;
    private final String authToken;
    private final String numeroOrigen;

    public WhatsappNotificacionService(
            @Value("${twilio.account-sid:}") String accountSid,
            @Value("${twilio.auth-token:}") String authToken,
            @Value("${twilio.whatsapp-from:}") String numeroOrigen
    ) {
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.numeroOrigen = numeroOrigen;
    }

    @Async
    public void notificarTurnoListo(String telefonoDestino, String pacienteNombre, String medicoNombre) {
        if (!hayCredenciales()) {
            log.warn("Twilio sin configurar, se omite la notificacion de turno de {}", pacienteNombre);
            return;
        }
        if (telefonoDestino == null || telefonoDestino.isBlank()) {
            log.warn("El paciente {} no tiene telefono registrado, se omite la notificacion de turno", pacienteNombre);
            return;
        }

        String cuerpo = "SaludOAX: Es su turno. Por favor, pase al consultorio del Dr. " + medicoNombre;

        try {
            Twilio.init(accountSid, authToken);
            Message enviado = Message.creator(
                    new PhoneNumber(PREFIJO_WHATSAPP + aFormatoInternacional(telefonoDestino)),
                    new PhoneNumber(PREFIJO_WHATSAPP + aFormatoInternacional(numeroOrigen)),
                    cuerpo
            ).create();
            log.info("Notificacion de turno enviada por WhatsApp a {} (sid {})", pacienteNombre, enviado.getSid());
        } catch (ApiException e) {
            log.error("Twilio rechazo la notificacion de turno de {}: {}", pacienteNombre, e.getMessage(), e);
        } catch (RuntimeException e) {
            log.error("Fallo de red o inesperado al notificar el turno de {}", pacienteNombre, e);
        }
    }

    private boolean hayCredenciales() {
        return !accountSid.isBlank() && !authToken.isBlank() && !numeroOrigen.isBlank();
    }

    private String aFormatoInternacional(String telefono) {
        String limpio = telefono.replaceAll("[^0-9+]", "");
        return limpio.startsWith("+") ? limpio : PREFIJO_MOVIL_MEXICO_EN_WHATSAPP + limpio;
    }
}

```

### 11.11 `backend/src/main/java/com/saludoax/backend/repository/TurnoSalaEsperaRepository.java`

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.TurnoSalaEspera;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TurnoSalaEsperaRepository extends JpaRepository<TurnoSalaEspera, Long> {

    Optional<TurnoSalaEspera> findByCitaId(Long citaId);

    String ORDEN_TRIAGE =
            "CASE e.gravedad WHEN 'URGENTE' THEN 0 WHEN 'MODERADA' THEN 1 WHEN 'LEVE' THEN 2 ELSE 3 END, t.hora_llegada";

    String SELECT_TURNOS_CON_TRIAGE =
            "SELECT t.cita_id AS citaId, p.nombre AS pacienteNombre, p.telefono AS pacienteTelefono, " +
            "t.estado AS estado, e.gravedad AS gravedad, " +
            "ROW_NUMBER() OVER (ORDER BY " + ORDEN_TRIAGE + ") AS posicion, " +
            "CAST(COALESCE(SUM(COALESCE(e.tiempo_estimado_min, 15)) OVER (ORDER BY " + ORDEN_TRIAGE +
            " ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING), 0) AS SIGNED) AS minutosEsperaEstimados, " +
            "t.hora_llegada AS horaLlegada " +
            "FROM turnos_sala_espera t " +
            "JOIN citas c ON c.id = t.cita_id " +
            "JOIN pacientes p ON p.id = c.paciente_id " +
            "LEFT JOIN estimaciones e ON e.cita_id = t.cita_id ";

    @Query(value = SELECT_TURNOS_CON_TRIAGE +
            "WHERE c.medico_id = :medicoId AND t.estado IN (:estados) " +
            "ORDER BY posicion", nativeQuery = true)
    List<TurnoSalaEsperaProjection> listarConTriageYPosicion(@Param("medicoId") Long medicoId,
                                                              @Param("estados") List<String> estados);


    @Query(value = "SELECT sub.* FROM (" + SELECT_TURNOS_CON_TRIAGE +
            "WHERE c.medico_id = (SELECT c2.medico_id FROM citas c2 WHERE c2.id = :citaId) " +
            "AND t.estado IN (:estados)" +
            ") sub WHERE sub.citaId = :citaId", nativeQuery = true)
    Optional<TurnoSalaEsperaProjection> buscarConTriageYPosicion(@Param("citaId") Long citaId,
                                                                  @Param("estados") List<String> estados);
}

```

### 11.12 `backend/src/main/java/com/saludoax/backend/repository/TurnoSalaEsperaProjection.java`

```java
package com.saludoax.backend.repository;

import java.time.LocalDateTime;

public interface TurnoSalaEsperaProjection {
    Long getCitaId();
    String getPacienteNombre();
    String getPacienteTelefono();
    String getEstado();
    String getGravedad();
    Integer getPosicion();
    Integer getMinutosEsperaEstimados();
    LocalDateTime getHoraLlegada();
}

```

### 11.13 `backend/src/main/java/com/saludoax/backend/repository/CitaRepository.java`

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    Page<Cita> findByEstado(EstadoCita estado, Pageable pageable);

    Page<Cita> findByPacienteId(Long pacienteId, Pageable pageable);

    Page<Cita> findByMedicoId(Long medicoId, Pageable pageable);

    @Query("SELECT c FROM Cita c WHERE c.medico.id = :medicoId " +
           "AND c.estado IN ('PENDIENTE','CONFIRMADA') " +
           "AND c.fechaHora < :fechaHora ORDER BY c.fechaHora ASC")
    List<Cita> findCitasAntesEnFila(@Param("medicoId") Long medicoId, @Param("fechaHora") LocalDateTime fechaHora);

    boolean existsByIdAndPacienteUsuarioEmail(Long id, String email);

    boolean existsByIdAndMedicoUsuarioEmail(Long id, String email);

    Optional<Cita> findFirstByPacienteIdAndEstadoInOrderByFechaHoraDesc(Long pacienteId, List<EstadoCita> estados);

    Optional<Cita> findFirstByPacienteIdAndEstadoInOrderByFechaHoraAsc(Long pacienteId, List<EstadoCita> estados);

    @Query("SELECT c FROM Cita c JOIN FETCH c.paciente WHERE c.id = :id")
    Optional<Cita> findByIdConPaciente(@Param("id") Long id);
}

```

### 11.14 `backend/src/main/java/com/saludoax/backend/repository/EstimacionRepository.java`

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.Estimacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EstimacionRepository extends JpaRepository<Estimacion, Long> {

    Optional<Estimacion> findByCitaId(Long citaId);
}

```

### 11.15 `backend/src/main/java/com/saludoax/backend/dto/CitaDTO.java`

```java
package com.saludoax.backend.dto;

import com.saludoax.backend.dto.validacion.PesoValido;
import com.saludoax.backend.dto.validacion.PresionDiastolicaValida;
import com.saludoax.backend.dto.validacion.PresionSistolicaValida;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CitaDTO {

    private Long id;

    private Long pacienteId;

    private String pacienteNombre;

    @NotNull(message = "El medico es obligatorio")
    private Long medicoId;

    @NotNull(message = "La fecha y hora son obligatorias")
    @Future(message = "La fecha de la cita debe ser futura")
    private LocalDateTime fechaHora;

    private String estado;

    @PesoValido
    private BigDecimal pesoKg;

    @PresionSistolicaValida
    private Integer presionSistolica;

    @PresionDiastolicaValida
    private Integer presionDiastolica;

    private String contextoSalud;

    public CitaDTO() {}

    public CitaDTO(Long id, Long pacienteId, String pacienteNombre, Long medicoId,
                   LocalDateTime fechaHora, String estado, BigDecimal pesoKg,
                   Integer presionSistolica, Integer presionDiastolica, String contextoSalud) {
        this.id = id;
        this.pacienteId = pacienteId;
        this.pacienteNombre = pacienteNombre;
        this.medicoId = medicoId;
        this.fechaHora = fechaHora;
        this.estado = estado;
        this.pesoKg = pesoKg;
        this.presionSistolica = presionSistolica;
        this.presionDiastolica = presionDiastolica;
        this.contextoSalud = contextoSalud;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPacienteId() { return pacienteId; }
    public void setPacienteId(Long pacienteId) { this.pacienteId = pacienteId; }

    public String getPacienteNombre() { return pacienteNombre; }
    public void setPacienteNombre(String pacienteNombre) { this.pacienteNombre = pacienteNombre; }

    public Long getMedicoId() { return medicoId; }
    public void setMedicoId(Long medicoId) { this.medicoId = medicoId; }

    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(BigDecimal pesoKg) { this.pesoKg = pesoKg; }

    public Integer getPresionSistolica() { return presionSistolica; }
    public void setPresionSistolica(Integer presionSistolica) { this.presionSistolica = presionSistolica; }

    public Integer getPresionDiastolica() { return presionDiastolica; }
    public void setPresionDiastolica(Integer presionDiastolica) { this.presionDiastolica = presionDiastolica; }

    public String getContextoSalud() { return contextoSalud; }
    public void setContextoSalud(String contextoSalud) { this.contextoSalud = contextoSalud; }
}

```

### 11.16 `backend/src/main/java/com/saludoax/backend/dto/EstimacionResultado.java`

```java
package com.saludoax.backend.dto;

import com.saludoax.backend.model.Gravedad;

public class EstimacionResultado {

    private final Gravedad gravedad;
    private final Integer tiempoEstimadoMin;

    public EstimacionResultado(Gravedad gravedad, Integer tiempoEstimadoMin) {
        this.gravedad = gravedad;
        this.tiempoEstimadoMin = tiempoEstimadoMin;
    }

    public Gravedad getGravedad() { return gravedad; }
    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
}

```

### 11.17 `backend/src/main/java/com/saludoax/backend/dto/EstimacionDTO.java`

```java
package com.saludoax.backend.dto;

import java.time.LocalDateTime;

public class EstimacionDTO {

    private Long id;
    private Long citaId;
    private String gravedad;
    private Integer tiempoEstimadoMin;
    private LocalDateTime creadoEn;

    public EstimacionDTO() {}

    public EstimacionDTO(Long id, Long citaId, String gravedad, Integer tiempoEstimadoMin, LocalDateTime creadoEn) {
        this.id = id;
        this.citaId = citaId;
        this.gravedad = gravedad;
        this.tiempoEstimadoMin = tiempoEstimadoMin;
        this.creadoEn = creadoEn;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCitaId() { return citaId; }
    public void setCitaId(Long citaId) { this.citaId = citaId; }

    public String getGravedad() { return gravedad; }
    public void setGravedad(String gravedad) { this.gravedad = gravedad; }

    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public void setTiempoEstimadoMin(Integer tiempoEstimadoMin) { this.tiempoEstimadoMin = tiempoEstimadoMin; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}

```

### 11.18 `backend/src/main/java/com/saludoax/backend/dto/TurnoSalaEsperaDTO.java`

```java
package com.saludoax.backend.dto;

import java.time.LocalDateTime;

public class TurnoSalaEsperaDTO {

    private Long citaId;
    private String pacienteNombre;
    private int posicion;
    private String estado;
    private String gravedad;
    private int minutosEsperaEstimados;
    private LocalDateTime horaLlegada;

    public TurnoSalaEsperaDTO(Long citaId, String pacienteNombre, int posicion, String estado,
                               String gravedad, int minutosEsperaEstimados, LocalDateTime horaLlegada) {
        this.citaId = citaId;
        this.pacienteNombre = pacienteNombre;
        this.posicion = posicion;
        this.estado = estado;
        this.gravedad = gravedad;
        this.minutosEsperaEstimados = minutosEsperaEstimados;
        this.horaLlegada = horaLlegada;
    }

    public Long getCitaId() { return citaId; }
    public String getPacienteNombre() { return pacienteNombre; }
    public int getPosicion() { return posicion; }
    public String getEstado() { return estado; }
    public String getGravedad() { return gravedad; }
    public int getMinutosEsperaEstimados() { return minutosEsperaEstimados; }
    public LocalDateTime getHoraLlegada() { return horaLlegada; }
}

```

### 11.19 `backend/src/main/java/com/saludoax/backend/model/Cita.java`

```java
package com.saludoax.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "citas")
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medico_id", nullable = false)
    private Medico medico;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCita estado = EstadoCita.PENDIENTE;

    @Column(name = "peso_kg", precision = 5, scale = 2)
    private java.math.BigDecimal pesoKg;

    @Column(name = "presion_sistolica")
    private Integer presionSistolica;

    @Column(name = "presion_diastolica")
    private Integer presionDiastolica;

    @Column(name = "contexto_salud", length = 500)
    private String contextoSalud;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public Cita() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Paciente getPaciente() { return paciente; }
    public void setPaciente(Paciente paciente) { this.paciente = paciente; }

    public Medico getMedico() { return medico; }
    public void setMedico(Medico medico) { this.medico = medico; }

    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }

    public EstadoCita getEstado() { return estado; }
    public void setEstado(EstadoCita estado) { this.estado = estado; }

    public java.math.BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(java.math.BigDecimal pesoKg) { this.pesoKg = pesoKg; }

    public Integer getPresionSistolica() { return presionSistolica; }
    public void setPresionSistolica(Integer presionSistolica) { this.presionSistolica = presionSistolica; }

    public Integer getPresionDiastolica() { return presionDiastolica; }
    public void setPresionDiastolica(Integer presionDiastolica) { this.presionDiastolica = presionDiastolica; }

    public String getContextoSalud() { return contextoSalud; }
    public void setContextoSalud(String contextoSalud) { this.contextoSalud = contextoSalud; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}

```

### 11.20 `backend/src/main/java/com/saludoax/backend/model/Estimacion.java`

```java
package com.saludoax.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "estimaciones")
public class Estimacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cita_id", nullable = false, unique = true)
    private Cita cita;

    @Column(name = "tiempo_estimado_min", nullable = false)
    private Integer tiempoEstimadoMin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Gravedad gravedad;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public Estimacion() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cita getCita() { return cita; }
    public void setCita(Cita cita) { this.cita = cita; }

    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public void setTiempoEstimadoMin(Integer tiempoEstimadoMin) { this.tiempoEstimadoMin = tiempoEstimadoMin; }

    public Gravedad getGravedad() { return gravedad; }
    public void setGravedad(Gravedad gravedad) { this.gravedad = gravedad; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}

```

### 11.21 `backend/src/main/java/com/saludoax/backend/model/TurnoSalaEspera.java`

```java
package com.saludoax.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "turnos_sala_espera")
public class TurnoSalaEspera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cita_id", nullable = false, unique = true)
    private Cita cita;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoTurno estado = EstadoTurno.ESPERANDO;

    @Column(name = "hora_llegada", nullable = false)
    private LocalDateTime horaLlegada = LocalDateTime.now();

    public TurnoSalaEspera() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cita getCita() { return cita; }
    public void setCita(Cita cita) { this.cita = cita; }

    public EstadoTurno getEstado() { return estado; }
    public void setEstado(EstadoTurno estado) { this.estado = estado; }

    public LocalDateTime getHoraLlegada() { return horaLlegada; }
    public void setHoraLlegada(LocalDateTime horaLlegada) { this.horaLlegada = horaLlegada; }
}

```

### 11.22 `backend/src/main/java/com/saludoax/backend/model/Paciente.java`

```java
package com.saludoax.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pacientes")
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(length = 20)
    private String telefono;

    @Column(name = "peso_kg", precision = 5, scale = 2)
    private java.math.BigDecimal pesoKg;

    @Column(name = "presion_sistolica")
    private Integer presionSistolica;

    @Column(name = "presion_diastolica")
    private Integer presionDiastolica;

    @Column(name = "fecha_nacimiento")
    private java.time.LocalDate fechaNacimiento;

    @Column(name = "sexo", length = 20)
    private String sexo;

    @Column(name = "contexto_salud", length = 500)
    private String contextoSalud;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public Paciente() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public java.math.BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(java.math.BigDecimal pesoKg) { this.pesoKg = pesoKg; }

    public Integer getPresionSistolica() { return presionSistolica; }
    public void setPresionSistolica(Integer presionSistolica) { this.presionSistolica = presionSistolica; }

    public Integer getPresionDiastolica() { return presionDiastolica; }
    public void setPresionDiastolica(Integer presionDiastolica) { this.presionDiastolica = presionDiastolica; }

    public java.time.LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(java.time.LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public String getSexo() { return sexo; }
    public void setSexo(String sexo) { this.sexo = sexo; }

    public String getContextoSalud() { return contextoSalud; }
    public void setContextoSalud(String contextoSalud) { this.contextoSalud = contextoSalud; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}

```

### 11.23 `backend/src/main/java/com/saludoax/backend/model/Medico.java`

```java
package com.saludoax.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "medicos")
public class Medico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String especialidad;

    @Column(length = 20)
    private String cedula;

    @Column(length = 20)
    private String consultorio;

    @Column(nullable = false)
    private Boolean disponible = true;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "medico_especialidades",
        joinColumns = @JoinColumn(name = "medico_id"),
        inverseJoinColumns = @JoinColumn(name = "especialidad_id")
    )
    private Set<Especialidad> especialidades = new HashSet<>();

    @OneToMany(mappedBy = "medico", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<HorarioMedico> horarios = new ArrayList<>();

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn = LocalDateTime.now();

    public Medico() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }

    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }

    public String getConsultorio() { return consultorio; }
    public void setConsultorio(String consultorio) { this.consultorio = consultorio; }

    public Boolean getDisponible() { return disponible; }
    public void setDisponible(Boolean disponible) { this.disponible = disponible; }

    public Set<Especialidad> getEspecialidades() { return especialidades; }
    public void setEspecialidades(Set<Especialidad> especialidades) { this.especialidades = especialidades; }

    public List<HorarioMedico> getHorarios() { return horarios; }
    public void setHorarios(List<HorarioMedico> horarios) { this.horarios = horarios; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}

```

### 11.24 `backend/src/main/java/com/saludoax/backend/model/HorarioMedico.java`

```java
package com.saludoax.backend.model;

import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "horarios_medico")
public class HorarioMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medico_id", nullable = false)
    private Medico medico;

    @Column(name = "dia_semana", nullable = false, length = 10)
    private String diaSemana;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    public HorarioMedico() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Medico getMedico() { return medico; }
    public void setMedico(Medico medico) { this.medico = medico; }

    public String getDiaSemana() { return diaSemana; }
    public void setDiaSemana(String diaSemana) { this.diaSemana = diaSemana; }

    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }

    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
}

```

### 11.25 `backend/src/main/java/com/saludoax/backend/model/EstadoCita.java`

```java
package com.saludoax.backend.model;

public enum EstadoCita {
    PENDIENTE,
    CONFIRMADA,
    CANCELADA,
    ATENDIDA
}

```

### 11.26 `backend/src/main/java/com/saludoax/backend/model/EstadoTurno.java`

```java
package com.saludoax.backend.model;

public enum EstadoTurno {
    ESPERANDO,
    EN_CONSULTA,
    FINALIZADO
}

```

### 11.27 `backend/src/main/java/com/saludoax/backend/model/Gravedad.java`

```java
package com.saludoax.backend.model;

public enum Gravedad {
    LEVE,
    MODERADA,
    URGENTE
}

```


---

## 12. Limitaciones y pendientes reales

**Fallas que se esperaba corregidas y que siguen presentes (todas VERIFICADAS en ejecución):**

| # | Falla | Evidencia |
|---|---|---|
| 1 | **Doble reserva de horario**: dos citas del mismo médico a la misma hora se aceptan (201/201); también fuera del horario del médico y con médicos desactivados | `CitaService.crear` sin validación; `idx_citas_medico_fecha` no único |
| 2 | **Usuarios dados de baja inician sesión** y sus tokens previos siguen válidos | `CustomUserDetailsService.loadUserByUsername` no usa `usuarios.activo`; `JwtAuthFilter` tampoco |
| 3 | **Error 500 al borrar un paciente con citas** | `PacienteService.eliminar` → `DataIntegrityViolationException` (`fk_citas_paciente`) sin manejo |
| 4 | **El médico consulta pacientes ajenos**: `GET /api/pacientes/{id}` y `GET /api/pacientes` devuelven cualquier paciente con datos clínicos; `GET /api/citas` devuelve todas las citas | `@PreAuthorize("hasAnyRole('ADMIN','MEDICO') or …")` en `PacienteController.obtener` y `listar`, `CitaController.listar` |

**Otras limitaciones y funcionalidades ausentes:**

| # | Limitación | Evidencia |
|---|---|---|
| 5 | Sin máquina de estados de la cita: cualquier participante pasa de cualquier estado a cualquier otro (incluso el paciente a ATENDIDA) | `CitaService.cambiarEstado`; sondas 9b |
| 6 | `PATCH /api/citas/{id}/estado` sin campo `estado` → 500 | `NullPointerException` en `cambiarEstado` |
| 7 | Confirmación o corrección de la estimación por el médico: no existe; recalcular sobrescribe y no se guarda el valor sugerido ni el origen (IA/respaldo) | Sección 6f |
| 8 | Reordenamiento manual de la fila: no existe | `SalaEsperaService`, `SalaEspera.jsx` |
| 9 | La pantalla de perfil (`RegistroSalud.jsx`) envía `pesoKg`, `presionSistolica` y `presionDiastolica` en `null` y el `PUT` los borra; no hay ninguna pantalla que capture signos vitales; las citas creadas desde la UI no llevan vitales, por lo que la estimación de respaldo solo puede dar LEVE (o MODERADA por edad ≥ 65) | Sonda 9b; `AgendarCita.jsx` envía solo `medicoId` y `fechaHora` |
| 10 | Notificación externa por WhatsApp (Twilio) sigue en el código y en las dependencias | Sección 1.4 |
| 11 | El turno se crea al estimar (no hay registro de llegada real); la fila no se filtra por día; cancelar una cita no retira su turno; iniciar un turno no valida el estado previo ni consultas simultáneas | `SalaEsperaService`, `EstimacionDatosService.guardarResultado` |
| 12 | Tokens inválidos o expirados reciben 403 sin cuerpo (no 401); el frontend solo cierra la sesión ante 401, así que un token expirado durante el uso deja la interfaz mostrando errores hasta recargar | `SecurityConfig` sin `AuthenticationEntryPoint`; `axiosClient.js` |
| 13 | La validación del cuerpo precede a la autorización (422 en lugar de 403 para un rol sin permiso con cuerpo inválido); la prueba Bruno "403 - Rol Incorrecto" falla | 9b |
| 14 | Recuperación de contraseña: revela si el correo existe (404), responde 500 si el SMTP falla, no invalida tokens anteriores | `AuthController.recuperar`, `AuthService` |
| 15 | La lista negra de JWT nunca se depura | Sin tarea programada |
| 16 | Administración: no se puede cambiar el rol de un usuario; no existe CRUD de especialidades; `PUT /api/admin/medicos/{id}` ignora el email; horarios sin validación (hora inválida → 500); `cedula` sin unicidad; `medicos.disponible` sin uso | `AdminService`, DDL |
| 17 | La interfaz de administración afirma reglas que no se cumplen: "pierde acceso inmediato (token en blacklist)", "cédula … única", "Un médico no puede desactivarse a sí mismo"; el contador "Usuarios por rol" cuenta solo la página actual; el botón de desactivar no se deshabilita para la propia cuenta (`u.id === user?.id` y `user` no tiene `id`; el backend sí lo impide) | `AdminUsuarios.jsx`, `AdminMedicos.jsx` |
| 18 | `AgendarCita.jsx` carga solo los primeros 10 médicos y no excluye franjas ocupadas; `AgendaMedico.jsx` filtra por fecha solo dentro de la página actual y las columnas Gravedad/Duración aparecen vacías salvo justo después de estimar (el `CitaDTO` no trae la estimación) | Código de las páginas |
| 19 | Interfaz no adaptada a móvil (sidebar fijo de 256 px; administración sin puntos de quiebre) | Sección 7.5 |
| 20 | Sin pruebas automatizadas (backend y frontend) ni medición de cobertura | Sección 9 |
| 21 | `db/backup.sql` no contiene las tablas `token_blacklist` ni `password_reset_token`, aunque su `flyway_schema_history` registra V1–V11; restaurarlo y arrancar dejaría el esquema incompleto (Flyway no volvería a crearlas y `ddl-auto=validate` fallaría) — la consecuencia en arranque es **NO VERIFICADA** (no se restauró el respaldo) | `grep -c "CREATE TABLE" db/backup.sql` = 11 (incluye `flyway_schema_history`) |
| 22 | `application-local.properties` versionado con secretos literales | Sección 5.7 |
| 23 | Documentación desactualizada respecto al código: `backend/README.md` (registro "rol PACIENTE o MEDICO"), `docs/DTO_CONTRACT.md` (peso/presión como texto), `README.md` (cita "dentro del horario del médico", "respuesta anti-enumeración", "presupuesto de 8 segundos" = 2 s + 6 s, Twilio SMS) | Archivos citados |
| 24 | Código sin uso en frontend: `usuariosService.js`, `constants.js`, `ErrorMessage.jsx`, `Navbar.jsx` y varias funciones de `api/` | Sección 7.4 |
| 25 | No verificados: comportamiento con la IA real, envío de correo real, despliegue en el VPS (TLS, systemd, Nginx), aspecto visual en navegador y en móvil | Sección 0 |

---

## 13. Inventario de pantallas (para capturas)

| # | Ruta | Rol | Descripción visual |
|---|---|---|---|
| 1 | `/login` | Público | Fondo gris claro; tarjeta blanca centrada con logotipo verde azulado y "SaludOAX"; título "Iniciar sesión"; campos "Correo electrónico" y "Contraseña" (botón 👁️/🙈); enlace "¿Olvidó su contraseña?"; botón "Entrar" ("Ingresando..." al enviar); enlace "Crear cuenta de paciente". Error: texto rojo bajo cada campo y mensaje general (p. ej. "Credenciales invalidas"). |
| 2 | `/register` | Público | Tarjeta "Crear cuenta" con nota "El registro público crea siempre una cuenta de paciente."; correo, contraseña con lista de 4 reglas que pasan de ✕ rojo a ✓ verde, confirmación; botón "Crear cuenta". Errores: "Correo inválido.", "La contraseña no cumple los requisitos.", "Las contraseñas no coinciden.", "Ya existe un usuario con ese email". |
| 3 | `/recuperar` | Público | Tarjeta "Recuperar contraseña", campo de correo, botón "Enviar instrucciones"; caja verde con "Correo enviado, revisa tu bandeja de entrada o spam" o caja roja con "Usuario no encontrado en el sistema"; enlace "Volver a iniciar sesión". |
| 4 | `/restablecer/:token` | Público | Tarjeta "Restablecer contraseña", nueva contraseña con 2 reglas ✓/✕, confirmación, botón "Restablecer contraseña"; error "Token invalido o expirado" / "El enlace expiró o no es válido.". |
| 5 | `/mis-citas` | Paciente | Sidebar verde oscuro (Mis citas, Agendar cita, Mi turno, Datos de salud); header con título "Mis citas", iniciales y "Cerrar sesión"; botón "Nueva cita"; lista de tarjetas con fecha larga, hora, badge de estado y botón rojo "Cancelar" en PENDIENTE; modal "Cancelar cita" con confirmación; paginador de 5. Vacío: ícono de calendario, "No tienes citas registradas" y botón "Agendar cita". Error: banda roja "No se pudieron cargar las citas…". |
| 6 | `/agendar-cita` | Paciente | Enlace "Volver a mis citas"; tarjeta con selects "Médico", "Fecha" (deshabilitada hasta elegir médico) y "Hora" (franjas de 30 min; "Sin horarios disponibles ese día"); botones "Agendar cita" y "Cancelar". Éxito: banda verde "Cita agendada correctamente." Error: banda roja con el mensaje del servidor o "No tienes perfil de paciente. Completa tus datos de salud primero.". |
| 7 | `/mi-espera` | Paciente | Panel verde muy oscuro con "Su posición en la fila" y número grande (o "—"), "Tiempo estimado de espera: N min"; tarjeta "Cita de hoy" (médico, especialidad, hora, consultorio, badge de gravedad); columna con "¿Cómo funciona?" y "Mientras espera". Error/sin cita: texto gris "No tienes citas pendientes". |
| 8 | `/salud` | Paciente | Título "Datos de salud"/"Editar datos de salud"; secciones "Datos personales" (nombre, teléfono, fecha de nacimiento, sexo), "Signos vitales — última consulta" (tarjeta de solo lectura con peso, sistólica y diastólica, o caja punteada "Aún no hay registros de consultas anteriores."), "Contexto de salud" (área de texto con contador /500); botón "Guardar datos"/"Actualizar datos"; bandas de éxito/error. |
| 9 | `/medico/agenda` | Médico | Sidebar (Agenda del día, Sala de espera); barra de filtros (buscar paciente, estado, fecha); tabla Hora / Paciente (con motivo) / Gravedad / Duración / Estado; panel derecho "Seleccione una cita…" o detalle (expediente, contexto de salud, signos vitales, botón "Estimar con IA"/"Recalcular estimación" con ícono de rayo, tarjeta "Estimación de consulta" con badge y minutos). Vacío: "Sin citas el <fecha>" y botón "Ver todas las fechas". Error: "No se pudo cargar la agenda del día.". |
| 10 | `/medico/sala-espera` | Médico | Tabla "Fila de hoy" (punto verde, "Se actualiza cada 15 s") con círculo de posición (el 1 resaltado), paciente y hora de llegada, badge de gravedad, espera en minutos y botón "Llamar"; tarjeta azul "Consulta en curso" con botón "Finalizar consulta" o "Ningún paciente en consulta ahora mismo."; tarjetas "Estado de la fila", "Reparto por gravedad", "Criterio de orden". Vacío: "Sin pacientes en espera". Error: "No se pudo cargar la sala de espera.". |
| 11 | `/admin/usuarios` | Admin | SidebarAdmin (Usuarios, Médicos); header "Gestión de usuarios" con botón "Nuevo usuario", correo del admin y "Cerrar sesión"; filtros (correo, rol, estado); tabla Usuario (avatar con iniciales) / Rol / Estado / Acciones (Editar, Desactivar/Reactivar); paginador "Mostrando X–Y de Z usuarios"; panel "Usuarios por rol" y "Reglas de negocio". Modal "Nuevo usuario"/"Editar usuario" (rol, nombre, correo, contraseña, cédula y consultorio si es médico). Vacío: "No se encontraron usuarios con estos filtros.". |
| 12 | `/admin/medicos` | Admin | Header "Gestión de médicos" con "Nuevo médico"; filtros (nombre o cédula, especialidad); tabla Médico / Especialidades (chips) / Consultorio / Acciones; modal de confirmación de desactivación; panel "Médicos por especialidad" y "Reglas de negocio". Modal "Nuevo médico"/"Editar médico" con nombre, correo, contraseña, cédula, consultorio, especialidades y franjas horarias ("+ Agregar franja"). Vacío: "No se encontraron médicos con estos filtros.". |

---

## Apéndice A. Scripts usados en la verificación

Se ejecutaron desde un directorio temporal fuera del repositorio; las contraseñas de las cuentas sembradas se sustituyen aquí por `<contraseña sembrada>`.

**Arranque del backend contra la base desechable** (valores ficticios, IA y SMTP deshabilitados a propósito):
```bash
docker run -d --name saludoax-resumen-tmp -p 127.0.0.1:3310:3306 -e MYSQL_ROOT_PASSWORD=… -e MYSQL_DATABASE=saludoax -e MYSQL_USER=… -e MYSQL_PASSWORD=… mysql:8.0 --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci
cd backend && mvn -B clean package -DskipTests
TZ=America/Mexico_City java -jar target/backend-0.1.0.jar --server.port=8099 \
  --spring.datasource.url='jdbc:mysql://127.0.0.1:3310/saludoax?useSSL=false&allowPublicKeyRetrieval=true' \
  --spring.datasource.username=… --spring.datasource.password=… \
  --jwt.secret=$(openssl rand -hex 48) --jwt.expiration-ms=1800000 \
  --app.ia.api-key=dummy --app.ia.api-url=http://127.0.0.1:9/v1/chat/completions --app.ia.model=dummy \
  --spring.mail.host=127.0.0.1 --spring.mail.port=2599 --spring.mail.username=x --spring.mail.password=x \
  --app.frontend-url=http://localhost:5173 --twilio.account-sid= --twilio.auth-token= --twilio.whatsapp-from= --twilio.sms-from=
```

**Bruno:** `cd backend/bruno && bru run --env Local --env-var baseUrl=http://localhost:8099 -r --reporter-json resultado.json`

**Carga de datos de muestra (`carga.sql`):**
```sql
SET SESSION cte_max_recursion_depth = 10000;
SET @hash = (SELECT password_hash FROM usuarios WHERE email='paciente1@correo.com');
INSERT INTO usuarios (email,nombre,password_hash,rol_id)
WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i+1 FROM n WHERE i<190)
SELECT CONCAT('pacperf',i,'@correo.com'), CONCAT('pacperf',i), @hash, 2 FROM n;
INSERT INTO pacientes (usuario_id,nombre,telefono,peso_kg,presion_sistolica,presion_diastolica,fecha_nacimiento,sexo,contexto_salud)
SELECT id, CONCAT('Paciente carga ',id), '9510000000', 70, 100+MOD(id*7,90), 60+MOD(id*5,60), DATE_SUB(CURDATE(), INTERVAL 5+MOD(id,80) YEAR), 'OTRO', 'Carga de rendimiento'
FROM usuarios WHERE email LIKE 'pacperf%';
INSERT INTO usuarios (email,nombre,password_hash,rol_id)
WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i+1 FROM n WHERE i<15)
SELECT CONCAT('medperf',i,'@saludoax.com'), CONCAT('medperf',i), @hash, 3 FROM n;
INSERT INTO medicos (usuario_id,nombre,especialidad,cedula,consultorio)
SELECT id, CONCAT('Dr. Carga ',id), 'Medicina General', CONCAT('CED-',id), '1' FROM usuarios WHERE email LIKE 'medperf%';
SET @minP=(SELECT MIN(id) FROM pacientes), @nP=(SELECT COUNT(*) FROM pacientes);
SET @minM=(SELECT MIN(id) FROM medicos), @nM=(SELECT COUNT(*) FROM medicos);
INSERT INTO citas (paciente_id,medico_id,fecha_hora,estado,peso_kg,presion_sistolica,presion_diastolica,contexto_salud)
WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i+1 FROM n WHERE i<2000)
SELECT (SELECT id FROM pacientes ORDER BY id LIMIT 1 OFFSET 0)+MOD(i,@nP), @minM+MOD(i,@nM),
       DATE_ADD(NOW(), INTERVAL i*17 MINUTE), ELT(1+MOD(i,4),'PENDIENTE','CONFIRMADA','CANCELADA','ATENDIDA'),
       70, 100+MOD(i*7,90), 60+MOD(i*5,60), 'Carga de rendimiento' FROM n;
-- 100 turnos para medico 1 y 200 repartidos entre los demas medicos
INSERT INTO estimaciones (cita_id,tiempo_estimado_min,gravedad)
SELECT id, ELT(1+MOD(id,3),15,25,40), ELT(1+MOD(id,3),'LEVE','MODERADA','URGENTE') FROM (
  (SELECT c.id FROM citas c LEFT JOIN estimaciones e ON e.cita_id=c.id WHERE c.medico_id=1 AND c.estado IN ('PENDIENTE','CONFIRMADA') AND e.id IS NULL ORDER BY c.id LIMIT 100)
  UNION ALL
  (SELECT c.id FROM citas c LEFT JOIN estimaciones e ON e.cita_id=c.id WHERE c.medico_id<>1 AND c.estado IN ('PENDIENTE','CONFIRMADA') AND e.id IS NULL ORDER BY c.id LIMIT 200)
) x;
INSERT INTO turnos_sala_espera (cita_id,estado,hora_llegada)
SELECT e.cita_id, 'ESPERANDO', DATE_SUB(NOW(), INTERVAL MOD(e.cita_id,120) MINUTE) FROM estimaciones e LEFT JOIN turnos_sala_espera t ON t.cita_id=e.cita_id WHERE t.id IS NULL;
SELECT (SELECT COUNT(*) FROM usuarios) usuarios,(SELECT COUNT(*) FROM pacientes) pacientes,(SELECT COUNT(*) FROM medicos) medicos,(SELECT COUNT(*) FROM citas) citas,(SELECT COUNT(*) FROM estimaciones) estimaciones,(SELECT COUNT(*) FROM turnos_sala_espera) turnos,(SELECT COUNT(*) FROM turnos_sala_espera t JOIN citas c ON c.id=t.cita_id WHERE c.medico_id=1 AND t.estado IN ('ESPERANDO','EN_CONSULTA')) turnos_activos_medico1;
```

**Medición de rendimiento (`perf.py`):**
```python
import json, time, statistics, urllib.request, datetime

B = "http://localhost:8099/api"
N = 50
WARMUP = 5

def call(method, path, body=None, token=None):
    data = json.dumps(body).encode() if body is not None else None
    r = urllib.request.Request(B + path, data=data, method=method)
    if body is not None:
        r.add_header("Content-Type", "application/json")
    if token:
        r.add_header("Authorization", "Bearer " + token)
    t0 = time.perf_counter()
    with urllib.request.urlopen(r) as resp:
        payload = resp.read()
        status = resp.status
    return (time.perf_counter() - t0) * 1000, status, payload

def login(e, p):
    return json.loads(call("POST", "/auth/login", {"email": e, "password": p})[2])["token"]

adm = login("admin@saludoax.com", "<contraseña sembrada>")
med = login("medico1@saludoax.com", "<contraseña sembrada>")
pac = login("paciente1@correo.com", "<contraseña sembrada>")

base = (datetime.datetime.now() + datetime.timedelta(days=400)).replace(second=0, microsecond=0)
contador = {"i": 0}

def crear():
    contador["i"] += 1
    f = (base + datetime.timedelta(minutes=30 * contador["i"])).strftime("%Y-%m-%dT%H:%M:%S")
    return call("POST", "/citas", {"medicoId": 3, "fechaHora": f}, pac)

casos = [
    ("POST /api/auth/login", lambda: call("POST", "/auth/login", {"email": "paciente1@correo.com", "password": "<contraseña sembrada>"}), 200),
    ("GET /api/citas?page=0&size=10 (ADMIN)", lambda: call("GET", "/citas?page=0&size=10", None, adm), 200),
    ("GET /api/medicos/1/sala-espera (MEDICO, 102 turnos activos)", lambda: call("GET", "/medicos/1/sala-espera", None, med), 200),
    ("POST /api/citas (PACIENTE)", crear, 201),
]

def p95(xs):
    s = sorted(xs)
    k = max(0, int(round(0.95 * len(s) + 0.5)) - 1)
    return s[min(k, len(s) - 1)]

print(f"N={N} repeticiones medidas por caso (+{WARMUP} de calentamiento descartadas)")
print("| Operacion | min (ms) | promedio (ms) | p95 (ms) | max (ms) | codigos |")
print("|---|---|---|---|---|---|")
for nombre, fn, esperado in casos:
    for _ in range(WARMUP):
        fn()
    tiempos, codigos = [], set()
    for _ in range(N):
        ms, st, _ = fn()
        tiempos.append(ms)
        codigos.add(st)
    print(f"| {nombre} | {min(tiempos):.1f} | {statistics.mean(tiempos):.1f} | {p95(tiempos):.1f} | {max(tiempos):.1f} | {sorted(codigos)} (esperado {esperado}) |")
```
