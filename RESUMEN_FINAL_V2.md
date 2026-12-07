# RESUMEN FINAL V2 — SaludOAX (estado final verificado)

## 0. Alcance, método y convenciones

- **Fuente:** árbol de trabajo de la rama `feature/flujo-estimacion` después de aplicar los cambios A1–A10 y B1–B6 (sin commit). El diff completo está en `cambios_finales.patch` (140 archivos: 49 nuevos, 70 modificados, 21 borrados; 6 204 inserciones y 2 700 eliminaciones según `git diff --shortstat`).
- **Ejecución real** (2026-12-02, Linux, AMD Ryzen 5 3500U de 8 hilos, 6,2 GiB RAM, OpenJDK 21.0.13, Maven 3.9.9, Node 24.18.0, Docker 29.10.0 (API 1.57, mínima 1.40)):
  - `mvn test` con JUnit 5 + Mockito, Testcontainers (MySQL 8.0 real con Flyway V1–V12) y JaCoCo.
  - `npm test` (Vitest 2.1.9 + Testing Library) y `vite build`.
  - Colección Bruno con `@usebruno/cli` 4.4.0 contra el JAR recién construido y un contenedor MySQL 8.0 desechable (127.0.0.1:3310) con migraciones V1–V12 y datos sembrados.
  - Medición de rendimiento con el mismo método y la misma carga que la verificación anterior.
- Toda base de datos usada fue desechable (Testcontainers o contenedor `saludoax-resumen-tmp`, eliminado al terminar). No se tocó la base de desarrollo (`saludoax-mysql`).
- El backend se ejecutó con todas las propiedades sensibles sobrescritas por valores ficticios; la IA real **no** se invocó (URL a un puerto local cerrado) y el SMTP apuntó a un puerto cerrado.
- **Etiquetas:** VERIFICADO (ejecución), VERIFICADO (código), NO VERIFICADO (con motivo), NO EXISTE.
- No se incluyen valores de secretos. Las contraseñas públicas de las cuentas de prueba sembradas solo aparecen dentro del código pegado en la sección 11 (pruebas, colección Bruno y `README.md`, que ya las publicaba).

---

## 1. Stack y versiones exactas

### 1.1 Backend (`backend/pom.xml`)

| Elemento | Versión |
|---|---|
| Java | 21 |
| Spring Boot (parent) | 3.3.2 (Spring MVC 6.1.11, Spring Security 6.3.1, Tomcat 10.1.26) |
| Spring Data JPA / Hibernate ORM | 3.3.2 / 6.5.2.Final |
| Bean Validation / Hibernate Validator | 3.3.2 / 8.0.1.Final |
| Spring Mail (Jakarta Mail Angus) | 3.3.2 (2.0.3) |
| mysql-connector-j | 8.3.0 (runtime) |
| Flyway core / mysql | 10.10.0 |
| jjwt api / impl / jackson | 0.12.5 |
| Pruebas | spring-boot-starter-test 3.3.2 (JUnit Jupiter 5.10.3, Mockito 5.11.0, AssertJ), spring-security-test, **spring-boot-testcontainers**, **Testcontainers 1.21.3** (`junit-jupiter`, `mysql`) |
| Cobertura | **jacoco-maven-plugin 0.8.12** (`prepare-agent` + `report` en la fase `test`) |
| Maven | 3.9.9 (wrapper) |

Cambio de dependencias respecto a la versión anterior: se eliminó por completo el SDK del proveedor de mensajería externo y su propiedad de versión; se agregaron Testcontainers y JaCoCo. El JAR resultante bajó de 64 443 899 a 55 271 796 bytes.

### 1.2 Frontend (`frontend/package.json`, versiones instaladas)

| Paquete | Versión |
|---|---|
| react / react-dom | 18.3.1 |
| react-router-dom | 6.30.4 |
| axios | 1.18.1 |
| lucide-react | 1.27.0 |
| tailwindcss / @tailwindcss/vite | 4.3.3 |
| vite / @vitejs/plugin-react (dev) | 5.4.21 / 4.7.0 |
| **vitest** (dev) | 2.1.9 |
| **jsdom** (dev) | 25.0.1 |
| **@testing-library/react / dom / jest-dom / user-event** (dev) | 16.3.3 / 10.4.2 / 6.9.1 / 14.6.14 |

Scripts: `dev`, `build`, `preview`, **`test` (`vitest run`)**.

### 1.3 Base de datos, pruebas y despliegue

| Aspecto | Valor |
|---|---|
| SGBD | MySQL 8.0, `utf8mb4_unicode_ci` |
| Migraciones | Flyway V1–**V12** (VERIFICADO: "Successfully applied 12 migrations … now at version v12") |
| Validación de esquema | `spring.jpa.hibernate.ddl-auto=validate` (pasa con V12) |
| Pruebas backend | 118 casos (unitarios + integración), todos aprobados |
| Pruebas frontend | 36 casos en 6 archivos, todos aprobados |
| Pruebas de API | Bruno, 23 solicitudes / 46 aserciones, todas aprobadas |
| Cobertura | JaCoCo: 70,0 % de líneas global, 65,5 % en `service/` |
| Producción | Nginx (proxy `/api/` → 127.0.0.1:8095), Certbot, systemd, MySQL en Docker 127.0.0.1:3307 (según `deploy/`; NO VERIFICADO en el servidor) |

### 1.4 Integraciones externas

| Integración | Estado |
|---|---|
| IA (Groq, compatible OpenAI) | Existe. Timeouts 2 s de conexión + 6 s de lectura. Ruta con IA real NO VERIFICADA (no se envió información al proveedor); respaldo VERIFICADO. |
| Correo SMTP | Existe, solo para recuperación de contraseña. Envío real NO VERIFICADO. Una falla de SMTP ya no rompe la respuesta (VERIFICADO). |
| Mensajería externa (proveedor de mensajes, chat o texto) | **NO EXISTE.** Se eliminaron la dependencia, la clase de notificación, la lógica en `SalaEsperaService`, la columna proyectada del teléfono, las propiedades, las variables de entorno y las menciones en el README. `@EnableAsync` se reemplazó por `@EnableScheduling`. |

Verificación del retiro (VERIFICADO, ejecución): `git grep -ciE "t[w]ilio|w[h]atsapp|s[m]s" -- . ':!*package-lock.json'` (expresión equivalente a la búsqueda pedida) devuelve **0 coincidencias** y código de salida 1 sobre los archivos versionados y los nuevos marcados con `git add -N`. Única excepción conocida: el informe anterior `RESUMEN_FINAL_SALUDOAX.md`, que no está versionado y no se agregó al índice, sí menciona ese proveedor porque describe el estado previo.

Notificación al paciente: únicamente visual. `MiEspera.jsx` consulta `GET /api/pacientes/mi-turno` al montarse y cada 15 000 ms (`setInterval(cargar, 15000)`).

---

## 2. Estructura del proyecto

```
SaludOAX-App-Web/
├── README.md                          Documentación actualizada (sin mensajería externa, V1–V12, pruebas)
├── .gitignore                         Ahora ignora db/backup.sql, application-local.properties y cambios_finales.patch
├── docker-compose.yml, .env.example   MySQL de desarrollo
├── deploy/                            Compose de producción, unidad systemd, bloque Nginx
├── backend/
│   ├── pom.xml                        Sin SDK de mensajería; Testcontainers y JaCoCo
│   ├── bruno/                         Auth, Citas (crear, doble reserva, fuera de horario, estimar, confirmar), Errores, Medicos (disponibilidad), Sala Espera
│   └── src/
│       ├── main/java/com/saludoax/backend/
│       │   ├── config/      (3)  SecurityConfig (401/403 JSON), DataSeeder, LimpiezaTokensTarea (@Scheduled)
│       │   ├── controller/  (6)  Auth, Paciente, Cita (+confirmación), Medico (+disponibilidad), Admin, Especialidad
│       │   ├── dto/        (26)  incluye CambioEstadoRequest, ConfirmacionEstimacionRequest, FranjaDisponibleDTO y dto/validacion (3)
│       │   ├── exception/   (2)  GlobalExceptionHandler, ConflictoException
│       │   ├── model/      (15)  entidades y enums, incluye OrigenEstimacion
│       │   ├── repository/ (12)  Spring Data + consulta nativa de triaje
│       │   ├── security/    (5)  JwtUtil, JwtAuthFilter, CustomUserDetailsService, SaludoaxUserDetails, RespuestaSeguridadJson
│       │   └── service/    (14)  Cita, Paciente, Medico, Admin, Auth, Email, Especialidad, Estimacion*, Fallback, Groq, IAEstimacionService, SalaEspera
│       ├── main/resources/
│       │   ├── application.properties.example, application-local.properties.example (nuevo), application-prod.properties
│       │   └── db/migration/V1…V12
│       └── test/
│           ├── java/…/service, security, exception   Pruebas unitarias
│           ├── java/…/integracion                    Pruebas con Testcontainers + MockMvc
│           └── resources/application.properties, docker-java.properties
└── frontend/
    ├── vite.config.js                 Incluye configuración de Vitest (jsdom)
    └── src/
        ├── api/          (8)   axiosClient (401/403/409), auth, cita, especialidad, estimacion, medico (+disponibilidad), paciente, salaEspera
        ├── components/  (13)   Layout, Sidebar (colapsable), Header (botón de menú), AvisoGlobal, modales de administración, badges, paginación…
        ├── pages/       (12)   Todas las pantallas (incluye AdminUsuarios y AdminMedicos movidas desde paginas/)
        ├── utilidades/   (3)   fechas.js, franjas.js (nuevo), validaciones.js (signos vitales)
        └── pruebas/      (7)   configuración de Vitest y 6 archivos de prueba
```

Carpetas eliminadas: `frontend/src/componentes/` y `frontend/src/paginas/` (unificadas), `docs/`. Archivos eliminados: `backend/README.md`, `docs/DTO_CONTRACT.md`, la clase de notificación por mensajería, `usuariosService.js`, `constants.js`, `ErrorMessage.jsx`, `Navbar.jsx`, `MensajeError.jsx`, `SidebarAdmin.jsx`, `HeaderAdmin.jsx`, `utilidades/constantes.js` y tres SVG sin uso. `db/backup.sql` y `application-local.properties` dejaron de estar versionados (`git rm --cached`; las copias locales se conservan y quedan ignoradas).

| Conjunto | Archivos | Líneas | No vacías |
|---|---|---|---|
| Java producción | 87 | 4 713 | 3 802 |
| Java pruebas | 15 | 1 720 | 1 418 |
| JS/JSX producción | 39 | 3 849 | 3 505 |
| JS/JSX pruebas | 7 | 360 | 317 |
| SQL de migraciones (V1–V12) | 12 | 231 | — |

---

## 3. Base de datos

### 3a) Migraciones

| Versión | Propósito |
|---|---|
| V1–V11 | Sin cambios (roles, usuarios, pacientes, médicos, citas, estimaciones, especialidades N:M, vitales numéricos, seguridad de autenticación, panel de administración, turnos de sala de espera) |
| **V12** `V12__reglas_integridad_final.sql` | Columna generada `citas.fecha_hora_activa` + UNIQUE `uq_citas_medico_horario_activo`; CHECK de día y de rango en `horarios_medico`; CHECK de 1–240 min y columnas de sugerencia, origen y confirmación en `estimaciones` (rellenadas con los valores existentes); UNIQUE `uq_medicos_cedula`; elimina `idx_usuarios_email` |

### 3b) Tablas y columnas (extraído de `information_schema` de una base recién migrada a V12; VERIFICADO, ejecución)

MySQL informa `NO ACTION` para las FK sin acción explícita; en InnoDB equivale a `RESTRICT`.

**citas**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| paciente_id | bigint | NO | — | — | pacientes.id (`fk_citas_paciente`, NO ACTION / NO ACTION) | — | índice `idx_citas_paciente` |
| medico_id | bigint | NO | — | — | medicos.id (`fk_citas_medico`, NO ACTION / NO ACTION) | — | índice `idx_citas_medico_fecha`, UNIQUE `uq_citas_medico_horario_activo` |
| fecha_hora | datetime | NO | — | — | — | — | índice `idx_citas_medico_fecha` |
| estado | varchar(20) | NO | PENDIENTE | — | — | `chk_citas_estado` | — |
| peso_kg | decimal(5,2) | SÍ | NULL | — | — | `chk_citas_peso` | — |
| presion_sistolica | int | SÍ | NULL | — | — | `chk_citas_sistolica` | — |
| presion_diastolica | int | SÍ | NULL | — | — | `chk_citas_diastolica` | — |
| contexto_salud | varchar(500) | SÍ | NULL | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |
| fecha_hora_activa | datetime GENERADA STORED: (case when (estado = 'CANCELADA') then NULL else fecha_hora end) | SÍ | NULL | — | — | — | UNIQUE `uq_citas_medico_horario_activo` |

CHECK de la tabla: `chk_citas_diastolica`: ((presion_diastolica is null) or (presion_diastolica between 30 and 200)); `chk_citas_estado`: (estado in ('PENDIENTE','CONFIRMADA','CANCELADA','ATENDIDA')); `chk_citas_peso`: ((peso_kg is null) or (peso_kg between 1 and 400)); `chk_citas_sistolica`: ((presion_sistolica is null) or (presion_sistolica between 50 and 300))

**especialidades**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| nombre | varchar(100) | NO | — | — | — | — | UNIQUE `nombre` |

**estimaciones**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| cita_id | bigint | NO | — | — | citas.id (`fk_estimaciones_cita`, NO ACTION / NO ACTION) | — | UNIQUE `uq_estimaciones_cita` |
| tiempo_estimado_min | int | NO | — | — | — | `chk_estimaciones_tiempo` | — |
| gravedad | varchar(20) | NO | — | — | — | `chk_estimaciones_gravedad` | — |
| gravedad_sugerida | varchar(20) | SÍ | NULL | — | — | `chk_estimaciones_gravedad_sugerida` | — |
| tiempo_sugerido_min | int | SÍ | NULL | — | — | — | — |
| origen | varchar(10) | NO | RESPALDO | — | — | `chk_estimaciones_origen` | — |
| confirmada | tinyint(1) | NO | 0 | — | — | — | — |
| confirmada_por_medico_id | bigint | SÍ | NULL | — | medicos.id (`fk_estimaciones_confirmada_por`, NO ACTION / NO ACTION) | — | índice `fk_estimaciones_confirmada_por` |
| confirmada_en | datetime | SÍ | NULL | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

CHECK de la tabla: `chk_estimaciones_gravedad`: (gravedad in ('LEVE','MODERADA','URGENTE')); `chk_estimaciones_tiempo`: (tiempo_estimado_min between 1 and 240); `chk_estimaciones_gravedad_sugerida`: ((gravedad_sugerida is null) or (gravedad_sugerida in ('LEVE','MODERADA','URGENTE'))); `chk_estimaciones_origen`: (origen in ('IA','RESPALDO'))

**horarios_medico**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| medico_id | bigint | NO | — | — | medicos.id (`fk_horarios_medico`, CASCADE / NO ACTION) | — | índice `idx_horarios_medico` |
| dia_semana | varchar(10) | NO | — | — | — | `chk_horarios_dia_semana` | — |
| hora_inicio | time | NO | — | — | — | `chk_horarios_rango` | — |
| hora_fin | time | NO | — | — | — | `chk_horarios_rango` | — |

CHECK de la tabla: `chk_horarios_dia_semana`: (dia_semana in ('LUNES','MARTES','MIERCOLES','JUEVES','VIERNES','SABADO','DOMINGO')); `chk_horarios_rango`: (hora_fin > hora_inicio)

**medico_especialidades**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| medico_id | bigint | NO | — | Sí | medicos.id (`fk_me_medico`, NO ACTION / NO ACTION) | — | — |
| especialidad_id | bigint | NO | — | Sí | especialidades.id (`fk_me_especialidad`, NO ACTION / NO ACTION) | — | índice `fk_me_especialidad` |

**medicos**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| usuario_id | bigint | NO | — | — | usuarios.id (`fk_medicos_usuario`, NO ACTION / NO ACTION) | — | UNIQUE `uq_medicos_usuario` |
| nombre | varchar(150) | NO | — | — | — | — | — |
| especialidad | varchar(100) | NO | — | — | — | — | — |
| cedula | varchar(20) | SÍ | NULL | — | — | — | UNIQUE `uq_medicos_cedula` |
| consultorio | varchar(20) | SÍ | NULL | — | — | — | — |
| disponible | tinyint(1) | NO | 1 | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**pacientes**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| usuario_id | bigint | NO | — | — | usuarios.id (`fk_pacientes_usuario`, NO ACTION / NO ACTION) | — | UNIQUE `uq_pacientes_usuario` |
| nombre | varchar(150) | NO | — | — | — | — | — |
| telefono | varchar(20) | SÍ | NULL | — | — | — | — |
| peso_kg | decimal(5,2) | SÍ | NULL | — | — | `chk_pacientes_peso` | — |
| presion_sistolica | int | SÍ | NULL | — | — | `chk_pacientes_sistolica` | — |
| presion_diastolica | int | SÍ | NULL | — | — | `chk_pacientes_diastolica` | — |
| fecha_nacimiento | date | SÍ | NULL | — | — | — | — |
| sexo | varchar(20) | SÍ | NULL | — | — | `chk_pacientes_sexo` | — |
| contexto_salud | varchar(500) | SÍ | NULL | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

CHECK de la tabla: `chk_pacientes_peso`: ((peso_kg is null) or (peso_kg between 1 and 400)); `chk_pacientes_sistolica`: ((presion_sistolica is null) or (presion_sistolica between 50 and 300)); `chk_pacientes_diastolica`: ((presion_diastolica is null) or (presion_diastolica between 30 and 200)); `chk_pacientes_sexo`: ((sexo is null) or (sexo in ('MASCULINO','FEMENINO','OTRO')))

**password_reset_token**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| usuario_id | bigint | NO | — | — | usuarios.id (`fk_reset_usuario`, CASCADE / NO ACTION) | — | índice `fk_reset_usuario` |
| token_hash | char(64) | NO | — | — | — | — | UNIQUE `token_hash` |
| expira_en | datetime | NO | — | — | — | — | índice `idx_reset_expira` |
| usado | tinyint(1) | NO | 0 | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**roles**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| nombre | varchar(30) | NO | — | — | — | — | UNIQUE `nombre` |

**token_blacklist**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| usuario_id | bigint | NO | — | — | usuarios.id (`fk_blacklist_usuario`, CASCADE / NO ACTION) | — | índice `fk_blacklist_usuario` |
| token_jti | char(36) | NO | — | — | — | — | UNIQUE `token_jti` |
| fecha_expiracion | datetime | NO | — | — | — | — | índice `idx_blacklist_expiracion` |
| invalidado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

**turnos_sala_espera**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| cita_id | bigint | NO | — | — | citas.id (`fk_turnos_cita`, NO ACTION / NO ACTION) | — | UNIQUE `uq_turnos_cita` |
| estado | varchar(20) | NO | ESPERANDO | — | — | `chk_turnos_estado` | índice `idx_turnos_estado` |
| hora_llegada | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |

CHECK de la tabla: `chk_turnos_estado`: (estado in ('ESPERANDO','EN_CONSULTA','FINALIZADO'))

**usuarios**

| Columna | Tipo | Nulo | Defecto | PK | FK (ON DELETE / ON UPDATE) | CHECK | Índice / UNIQUE |
|---|---|---|---|---|---|---|---|
| id | bigint AUTO_INCREMENT | NO | — | Sí | — | — | — |
| email | varchar(150) | NO | — | — | — | — | UNIQUE `email` |
| nombre | varchar(150) | NO | — | — | — | — | — |
| password_hash | varchar(255) | NO | — | — | — | — | — |
| password_changed_at | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |
| rol_id | bigint | NO | — | — | roles.id (`fk_usuarios_rol`, NO ACTION / NO ACTION) | — | índice `fk_usuarios_rol` |
| activo | tinyint(1) | NO | 1 | — | — | — | — |
| creado_en | datetime | NO | CURRENT_TIMESTAMP | — | — | — | — |


### 3c) Relaciones

| Relación | Cardinalidad | FK | ON DELETE / ON UPDATE |
|---|---|---|---|
| roles → usuarios | 1 : N | `usuarios.rol_id` | RESTRICT / RESTRICT |
| usuarios → pacientes | 1 : 0..1 | `pacientes.usuario_id` (UNIQUE) | RESTRICT / RESTRICT |
| usuarios → medicos | 1 : 0..1 | `medicos.usuario_id` (UNIQUE) | RESTRICT / RESTRICT |
| usuarios → token_blacklist | 1 : N | `token_blacklist.usuario_id` | CASCADE / RESTRICT |
| usuarios → password_reset_token | 1 : N | `password_reset_token.usuario_id` | CASCADE / RESTRICT |
| medicos ↔ especialidades | N : M (`medico_especialidades`) | `medico_id`, `especialidad_id` | RESTRICT / RESTRICT |
| medicos → horarios_medico | 1 : N | `horarios_medico.medico_id` | CASCADE / RESTRICT |
| pacientes → citas | 1 : N | `citas.paciente_id` | RESTRICT / RESTRICT |
| medicos → citas | 1 : N | `citas.medico_id` (con UNIQUE `(medico_id, fecha_hora_activa)`: a lo más una cita activa por médico y hora) | RESTRICT / RESTRICT |
| citas → estimaciones | 1 : 0..1 | `estimaciones.cita_id` (UNIQUE) | RESTRICT / RESTRICT |
| **medicos → estimaciones (confirmación)** | 1 : N (opcional) | `estimaciones.confirmada_por_medico_id` | RESTRICT / RESTRICT |
| citas → turnos_sala_espera | 1 : 0..1 | `turnos_sala_espera.cita_id` (UNIQUE) | RESTRICT / RESTRICT |

### 3d) Catálogos y datos semilla (VERIFICADO tras arrancar sobre base vacía)

| Catálogo | Valores |
|---|---|
| Roles | ADMIN, PACIENTE, MEDICO |
| Especialidades | 1 Medicina General, 2 Pediatria, 3 Ginecologia, 4 Cardiologia, 5 Dermatologia, 6 Traumatologia (catálogo fijo, solo lectura) |
| Estado de cita | PENDIENTE, CONFIRMADA, CANCELADA, ATENDIDA |
| Estado de turno | ESPERANDO, EN_CONSULTA, FINALIZADO |
| Gravedad | LEVE, MODERADA, URGENTE |
| **Origen de estimación** | IA, RESPALDO (`model/OrigenEstimacion.java` + `chk_estimaciones_origen`) |
| Sexo | MASCULINO, FEMENINO, OTRO |
| Día de semana | LUNES, MARTES, MIERCOLES, JUEVES, VIERNES, SABADO, DOMINGO (ahora con `chk_horarios_dia_semana`) |

`DataSeeder` (sin cambios): 16 usuarios (1 ADMIN, 10 pacientes, 5 médicos), 25 franjas de horario (médicos de índice par 08:00–14:00, impar 13:00–19:00, lunes a viernes) y 10 citas PENDIENTE.

### 3e) DDL de la migración nueva (V12 completa)

```sql
ALTER TABLE citas
    ADD COLUMN fecha_hora_activa DATETIME
        GENERATED ALWAYS AS (CASE WHEN estado = 'CANCELADA' THEN NULL ELSE fecha_hora END) STORED;

ALTER TABLE citas
    ADD CONSTRAINT uq_citas_medico_horario_activo UNIQUE (medico_id, fecha_hora_activa);

ALTER TABLE horarios_medico
    ADD CONSTRAINT chk_horarios_dia_semana
        CHECK (dia_semana IN ('LUNES','MARTES','MIERCOLES','JUEVES','VIERNES','SABADO','DOMINGO')),
    ADD CONSTRAINT chk_horarios_rango CHECK (hora_fin > hora_inicio);

ALTER TABLE estimaciones
    ADD COLUMN gravedad_sugerida VARCHAR(20) NULL AFTER gravedad,
    ADD COLUMN tiempo_sugerido_min INT NULL AFTER gravedad_sugerida,
    ADD COLUMN origen VARCHAR(10) NOT NULL DEFAULT 'RESPALDO' AFTER tiempo_sugerido_min,
    ADD COLUMN confirmada TINYINT(1) NOT NULL DEFAULT 0 AFTER origen,
    ADD COLUMN confirmada_por_medico_id BIGINT NULL AFTER confirmada,
    ADD COLUMN confirmada_en DATETIME NULL AFTER confirmada_por_medico_id;

UPDATE estimaciones
SET gravedad_sugerida = gravedad,
    tiempo_sugerido_min = tiempo_estimado_min;

ALTER TABLE estimaciones
    ADD CONSTRAINT chk_estimaciones_tiempo CHECK (tiempo_estimado_min BETWEEN 1 AND 240),
    ADD CONSTRAINT chk_estimaciones_gravedad_sugerida
        CHECK (gravedad_sugerida IS NULL OR gravedad_sugerida IN ('LEVE','MODERADA','URGENTE')),
    ADD CONSTRAINT chk_estimaciones_origen CHECK (origen IN ('IA','RESPALDO')),
    ADD CONSTRAINT fk_estimaciones_confirmada_por
        FOREIGN KEY (confirmada_por_medico_id) REFERENCES medicos(id);

ALTER TABLE medicos
    ADD CONSTRAINT uq_medicos_cedula UNIQUE (cedula);

DROP INDEX idx_usuarios_email ON usuarios;
```

Mapeo JPA: `Estimacion` incorpora `gravedadSugerida`, `tiempoSugeridoMin`, `origen` (`OrigenEstimacion`), `confirmada`, `confirmadaPorMedicoId`, `confirmadaEn`; `Medico.cedula` lleva `unique = true`. La columna generada `fecha_hora_activa` no se mapea (Hibernate no la escribe y `validate` no la exige). Con `ddl-auto=validate` la aplicación arranca (VERIFICADO).

### 3f) Forma normal y redundancias

Cada tabla, de forma aislada, cumple FNBC: los únicos determinantes son la clave primaria y las columnas UNIQUE (claves candidatas). Persisten redundancias entre tablas, todas controladas por código:

| Redundancia | Estado |
|---|---|
| `medicos.especialidad` duplica la primera especialidad N:M | Se mantiene sincronizada en `AdminService` |
| `usuarios.nombre` duplica `pacientes.nombre` / `medicos.nombre` | Se sincroniza al editar; los datos sembrados difieren desde origen |
| Vitales en `citas` y en `pacientes` | Intencional: instantánea por visita |
| `citas.fecha_hora_activa` | Columna derivada **a propósito** (generada por el SGBD) para poder expresar la unicidad parcial |
| `medicos.disponible` vs `usuarios.activo` | Ahora se sincronizan al desactivar/reactivar médico o usuario médico |
| `idx_usuarios_email` | **Eliminado** en V12 |

Restricciones de dominio que antes faltaban y ahora existen: día de semana, `hora_fin > hora_inicio`, 1–240 min, cédula única, unicidad de horario activo.

---

## 4. API REST

Base `/api`. Todo excepto `/api/auth/**` exige `Authorization: Bearer <JWT>`. Paginación `page`, `size`, `sort` (20 por defecto; 10 en `/api/admin/*`). Respuestas paginadas: `{contenido[], paginaActual, totalPaginas, totalElementos, tamanoPagina}`.

### 4.1 Formato de errores

Todas las respuestas de error, incluidas las del filtro de seguridad, son JSON: `{timestamp, status, error, mensaje}` y, en 422, `detalle {campo: mensaje}`.

| Origen | Código | `mensaje` |
|---|---|---|
| `MethodArgumentNotValidException` | 422 | "Error de validacion" + `detalle` |
| `IllegalArgumentException` | 400 | Mensaje de negocio (p. ej. "Horario fuera de la agenda del medico", "El medico no esta disponible") |
| `HttpMessageNotReadableException`, `MissingRequestHeaderException`, `MissingServletRequestParameterException`, `MethodArgumentTypeMismatchException` | 400 | "Solicitud invalida o incompleta" |
| `BadCredentialsException` | 401 | "Credenciales invalidas" |
| Sin token, token inválido, expirado, en lista negra o de cuenta desactivada (`RespuestaSeguridadJson` como `AuthenticationEntryPoint`) | 401 | "Debes iniciar sesion para acceder a este recurso" |
| `DisabledException` (login de cuenta desactivada) | 403 | "Cuenta desactivada" |
| `AccessDeniedException` (`@PreAuthorize` o regla de servicio) y `AccessDeniedHandler` | 403 | "No tienes permiso para realizar esta accion" |
| `NoResourceFoundException` | 404 | "Recurso no encontrado" |
| `ConflictoException` | 409 | Mensaje de negocio (horario ocupado, transición no permitida, turno en estado incorrecto, cédula duplicada, paciente con citas) |
| `DataIntegrityViolationException` | 409 | "La operacion viola una restriccion de integridad" |
| Cualquier otra | 500 | "Error interno del servidor" |

Nota: la validación del cuerpo (`@Valid`) sigue ejecutándose antes de `@PreAuthorize`; un rol sin permiso con un cuerpo inválido recibe 422. La prueba Bruno "403 - Rol Incorrecto" ahora envía un cuerpo válido y obtiene 403.

### 4.2 Endpoints (41)

✔ = observado en ejecución (integración o Bruno).

| # | Método | Ruta | Acceso (`@PreAuthorize` / regla) | Solicitud y validaciones | Respuesta | Códigos | Clase.método |
|---|---|---|---|---|---|---|---|
| 1 | POST | /api/auth/register | Público | `email` @NotBlank @Email; `password` @NotBlank @Pattern (8+, mayúscula, número, especial). Siempre crea PACIENTE | `{token, email, rol, nombre}` | 201, 400, 422✔ | `AuthController.register` |
| 2 | POST | /api/auth/login | Público | `email`, `password` | `{token, email, rol, nombre}` | 200✔, 401✔, **403✔ cuenta desactivada**, 422 | `AuthController.login` → `AuthService.login` |
| 3 | POST | /api/auth/logout | Público con cabecera | — | `{mensaje}` | 200, **400✔ sin cabecera** | `AuthController.logout` |
| 4 | POST | /api/auth/recuperar | Público | `email` @NotBlank @Email | `{mensaje: "Si el correo esta registrado, recibiras un enlace para restablecer tu contrasena"}` | **200✔ siempre** (exista o no; aunque falle el SMTP), 422 | `AuthController.recuperar` → `AuthService.solicitarRecuperacion` |
| 5 | POST | /api/auth/restablecer | Público | `token`, `nuevaPassword` (8–100, misma regla) | `{mensaje}` | 200, 400, 422 | `AuthController.restablecer` |
| 6 | GET | /api/pacientes?nombre= | **`hasRole('ADMIN')`** | — | `PageResponse<PacienteDTO>` | 200, **403✔ para MEDICO** | `PacienteController.listar` |
| 7 | GET | /api/pacientes/{id} | `hasRole('ADMIN') or @pacienteService.esPropietario(#id, authentication.name) or (hasRole('MEDICO') and @pacienteService.esPacienteDeMedico(#id, authentication.name))` | — | `PacienteDTO` | 200✔, 400, **403✔ paciente ajeno / médico sin cita** | `PacienteController.obtener` |
| 8 | GET | /api/pacientes/mi-perfil | PACIENTE | — | `PacienteDTO` | 200✔, 401✔ | `PacienteController.miPerfil` |
| 9 | GET | /api/pacientes/mi-turno | PACIENTE | — | `{posicion, minutosEsperaEstimados, medicoNombre, especialidad, horaCita, consultorio, gravedad}` | 200, 400 | `PacienteController.miTurno` |
| 10 | GET | /api/pacientes/ultimos-vitales | PACIENTE | — | `UltimosVitalesDTO` | 200, 400 | `PacienteController.ultimosVitales` |
| 11 | POST | /api/pacientes | PACIENTE | `PacienteDTO` (nombre ≤150, teléfono ≤20, peso 1–400, sistólica 50–300, diastólica 30–200, @Past, sexo, contexto ≤500) | `PacienteDTO` | 201, 400, 422 | `PacienteController.crear` |
| 12 | PUT | /api/pacientes/{id} | ADMIN o propietario | `PacienteDTO` | `PacienteDTO` | 200, 400, 403, 422 | `PacienteController.actualizar` |
| 13 | DELETE | /api/pacientes/{id} | ADMIN | — | — | 204 sin citas, 400, **409✔ con citas** ("El paciente tiene citas registradas y no puede eliminarse") | `PacienteController.eliminar` → `PacienteService.eliminar` |
| 14 | GET | /api/citas?estado= | **`hasRole('ADMIN')`** | — | `PageResponse<CitaDTO>` | 200, **403✔ para MEDICO** | `CitaController.listar` |
| 15 | GET | /api/citas/paciente/{id} | ADMIN o propietario | — | `PageResponse<CitaDTO>` | 200, 403 | `CitaController.listarPorPaciente` |
| 16 | GET | /api/citas/medico/{id} | ADMIN o médico propietario | — | `PageResponse<CitaDTO>` | 200, 403 | `CitaController.listarPorMedico` |
| 17 | GET | /api/citas/{id} | ADMIN o participante | — | `CitaDTO` | 200, 400✔, 403 | `CitaController.obtener` |
| 18 | POST | /api/citas | ADMIN, o PACIENTE con `pacienteId` nulo o propio | `medicoId` @NotNull; `fechaHora` @NotNull @Future; vitales con rango; **`contextoSalud` @Size(max=500)**. Reglas: médico activo (400), franja de 30 min del horario del día (400), horario libre (409; también al chocar con el UNIQUE) | `CitaDTO` PENDIENTE | 201✔, **400✔ fuera de agenda**, 403✔, **409✔ ocupado**, 422✔ | `CitaController.crear` → `CitaService.crear` |
| 19 | PATCH | /api/citas/{id}/estado | ADMIN o participante | **`CambioEstadoRequest {estado @NotNull}`** | `CitaDTO` | 200✔, 400 (valor ilegible), **403✔ paciente que no cancela**, **409✔ transición no permitida**, **422✔ sin estado** | `CitaController.cambiarEstado` → `CitaService.cambiarEstado` |
| 20 | GET | /api/citas/{id}/posicion-fila | ADMIN o participante | — | `{posicion}` | 200 | `CitaController.posicionEnFila` |
| 21 | POST | /api/citas/{id}/estimar | ADMIN o médico de la cita | — | `EstimacionDTO` | 200✔, 400, 403, **409 si la cita está CANCELADA o ATENDIDA** | `CitaController.estimar` → `EstimacionService.estimar` |
| 22 | GET | /api/citas/{id}/estimacion | ADMIN o participante | — | `EstimacionDTO` | 200✔, 400, 403 | `CitaController.obtenerEstimacion` |
| 23 | **PUT** | **/api/citas/{id}/estimacion/confirmacion** | ADMIN o médico de la cita | `ConfirmacionEstimacionRequest {gravedad @NotNull, tiempoEstimadoMin @NotNull 1–240}` | `EstimacionDTO` | 200✔, 400 sin estimación, **403✔ otro médico**, **422✔ 241 min** | `CitaController.confirmarEstimacion` → `EstimacionService.confirmar` |
| 24 | POST | /api/citas/{id}/turno/iniciar | ADMIN o médico de la cita | — | — | 200, 400, **409** (no ESPERANDO o ya hay EN_CONSULTA) | `CitaController.iniciarTurno` → `SalaEsperaService.iniciar` |
| 25 | POST | /api/citas/{id}/turno/finalizar | ADMIN o médico de la cita | — | — | 200, 400, **409** (no EN_CONSULTA) | `CitaController.finalizarTurno` → `SalaEsperaService.finalizar` |
| 26 | GET | /api/medicos?busqueda=&especialidadId= | ADMIN, MEDICO, PACIENTE | — | `PageResponse<MedicoDTO>` (incluye `disponible`) | 200✔ | `MedicoController.listar` |
| 27 | GET | /api/medicos/mi-perfil | MEDICO | — | `MedicoDTO` | 200 | `MedicoController.miPerfil` |
| 28 | GET | /api/medicos/{id} | ADMIN, MEDICO, PACIENTE | — | `MedicoDTO` | 200✔ | `MedicoController.obtener` |
| 29 | **GET** | **/api/medicos/{id}/disponibilidad?fecha=AAAA-MM-DD** | ADMIN, MEDICO, PACIENTE | `fecha` ISO obligatoria | `[{hora "HH:mm", disponible}]` (franjas de 30 min; no disponible si está ocupada, ya pasó o el médico está inactivo) | 200✔, 400 (fecha ausente o inválida) | `MedicoController.disponibilidad` → `CitaService.disponibilidad` |
| 30 | GET | /api/medicos/{id}/sala-espera | ADMIN o médico propietario | — | `[TurnoSalaEsperaDTO]` | 200✔, 403 | `MedicoController.salaEspera` |
| 31 | GET | /api/especialidades | Autenticado | — | `[{id, nombre}]` | 200, 401 | `EspecialidadController.listarEspecialidades` |
| 32 | GET | /api/admin/usuarios | ADMIN | filtros `busqueda`, `rol`, `activo` | `PageResponse<UsuarioAdminDTO>` | 200✔ | `AdminController.listarUsuarios` |
| 33 | POST | /api/admin/usuarios | ADMIN | `CrearUsuarioRequest`; cédula vacía se guarda como NULL; cédula repetida → 409 | `UsuarioAdminDTO` | 201, 400, 409, 422 | `AdminController.crearUsuario` |
| 34 | PUT | /api/admin/usuarios/{id} | ADMIN | nombre, email, password opcional (el rol no se cambia) | `UsuarioAdminDTO` | 200, 400, 422 | `AdminController.actualizarUsuario` |
| 35 | PATCH | /api/admin/usuarios/{id}/desactivar | ADMIN | — | `{mensaje}` | 200✔, 400 (propia cuenta) | `AdminController.desactivarUsuario` (sincroniza `medicos.disponible`) |
| 36 | PATCH | /api/admin/usuarios/{id}/reactivar | ADMIN | — | `{mensaje}` | 200✔ | `AdminController.reactivarUsuario` |
| 37 | GET | /api/admin/medicos | ADMIN | filtros | `PageResponse<MedicoAdminDTO>` | 200 | `AdminController.listarMedicos` |
| 38 | POST | /api/admin/medicos | ADMIN | `CrearMedicoRequest` con **`@Valid` en `horarios`** (día válido, `HH:mm`); fin > inicio (400); cédula única (409) | `MedicoAdminDTO` | 201✔, 400, 403✔, **409✔ cédula**, **422✔ hora mal formada** | `AdminController.crearMedico` |
| 39 | PUT | /api/admin/medicos/{id} | ADMIN | `ActualizarMedicoRequest` (mismas validaciones); **aplica el email** | `MedicoAdminDTO` | 200, 400, 409, 422 | `AdminController.actualizarMedico` |
| 40 | PATCH | /api/admin/medicos/{id}/desactivar | ADMIN | — | `{mensaje}` | 200 (activo=false y disponible=false) | `AdminController.desactivarMedico` |
| 41 | PATCH | /api/admin/medicos/{id}/reactivar | ADMIN | — | `{mensaje}` | 200 (activo=true y disponible=true) | `AdminController.reactivarMedico` |

`CitaDTO` agrega `gravedad`, `tiempoEstimadoMin` (finales), `gravedadSugerida`, `tiempoSugeridoMin`, `origen`, `confirmada`. `EstimacionDTO` agrega `gravedadSugerida`, `tiempoSugeridoMin`, `origen`, `confirmada`, `confirmadaPorMedicoId`, `confirmadaEn`.

---

## 5. Seguridad

| Aspecto | Implementación final | Estado |
|---|---|---|
| JWT | HS256, `sub`=email, `rol`, `jti` UUID, `iat`, `exp`; vigencia `jwt.expiration-ms` (30 min por defecto) | VERIFICADO |
| Lista negra | Logout guarda el `jti`; el filtro rechaza tokens en lista negra (401) | VERIFICADO |
| Cambio de contraseña | Tokens con `iat` anterior a `password_changed_at` se rechazan | VERIFICADO (código) |
| **Cuentas desactivadas** | `CustomUserDetailsService` construye el usuario con `enabled = usuarios.activo`; el login lanza `DisabledException` → **403 "Cuenta desactivada"**; `JwtAuthFilter` exige `isEnabled()` → los tokens previos reciben **401** | VERIFICADO (unitario, integración y Bruno) |
| Respuestas 401/403 del filtro | `RespuestaSeguridadJson` (entry point + access denied handler) con JSON uniforme | VERIFICADO |
| Hash | BCrypt (fuerza 10) | VERIFICADO |
| Recuperación | Token aleatorio de 32 bytes (Base64 URL), se guarda SHA-256, vigencia 15 min, un uso; **respuesta neutra siempre 200**; **invalida tokens previos no usados del usuario**; falla de SMTP solo se registra en el log | VERIFICADO (unitario e integración) |
| Limpieza | `LimpiezaTokensTarea.limpiarExpirados()` con `@Scheduled(cron = "${app.limpieza-tokens.cron:0 0 3 * * *}")` borra `token_blacklist` y `password_reset_token` vencidos | VERIFICADO llamando al método en integración; el disparo por reloj no se observó |
| CORS | localhost:5173, 127.0.0.1:5173, saludoax.me, www.saludoax.me | Sin cambios |
| Acceso del médico | Solo ADMIN lista pacientes y citas; el médico ve un paciente solo si tiene al menos una cita con él (`PacienteService.esPacienteDeMedico`) | VERIFICADO (integración: 403 sin cita, 200 con cita) |
| Propiedad | Paciente y médico solo operan sobre sus recursos; el paciente solo cancela | VERIFICADO |
| Secretos en el repositorio | `application-local.properties` y `db/backup.sql` dejaron de versionarse; existe `application-local.properties.example` con marcadores. **Sus versiones anteriores siguen en el historial de git.** | Ver sección 12 |
| Datos de pacientes | DTOs sin hash; a la IA se envían edad, sexo, peso, presión, antecedentes y motivo (sin nombre); la recuperación ya no registra correos inexistentes en el log | VERIFICADO (código) |
| TLS | Nginx + Certbot según `deploy/` | NO VERIFICADO |

---

## 6. Reglas de negocio

### 6a) Ciclo de vida de la cita (`CitaService.cambiarEstado`)

| Desde \ Hacia | CONFIRMADA | CANCELADA | ATENDIDA | Otro |
|---|---|---|---|---|
| PENDIENTE | ADMIN, médico | ADMIN, médico, paciente | **Solo ADMIN** (o `SalaEsperaService.finalizar`) | 409 |
| CONFIRMADA | 409 | ADMIN, médico, paciente | ADMIN, médico (o finalizar turno) | 409 |
| CANCELADA / ATENDIDA | 409 | 409 | 409 | 409 |

- Paciente que intenta cualquier estado distinto de CANCELADA → 403. Transición fuera de la tabla → 409 "Transicion de estado no permitida". Falta `estado` → 422.
- Al cancelar se borra el turno si está ESPERANDO (`SalaEsperaService.retirarTurnoEnEspera`) y la columna generada `fecha_hora_activa` se vuelve NULL, lo que libera el horario.
- VERIFICADO: 16 combinaciones para ADMIN y 7 casos por rol (unitario); paciente 422/403/200 y ADMIN 409 tras cancelar (integración).

### 6b) Validación de horarios (`CitaService.crear`, `CitaService.disponibilidad`)

1. Médico activo: `medicos.disponible` y `usuarios.activo` → si no, 400 "El medico no esta disponible".
2. `fechaHora` sin segundos, dentro de una franja de `horarios_medico` del día (`LUNES`…`DOMINGO` sin acentos), en múltiplos de 30 min desde `hora_inicio` y con `hora + 30 min ≤ hora_fin` → si no, 400 "Horario fuera de la agenda del medico".
3. Sin otra cita no cancelada del mismo médico a esa hora (`existsByMedicoIdAndFechaHoraAndEstadoNot`) → si no, 409 "El horario seleccionado ya esta ocupado". Si dos solicitudes pasan la verificación al mismo tiempo, el UNIQUE `uq_citas_medico_horario_activo` rechaza la segunda y `saveAndFlush` traduce `DataIntegrityViolationException` al mismo 409.
4. `GET /api/medicos/{id}/disponibilidad` devuelve las franjas del día con `disponible = activo ∧ futura ∧ libre`.
- VERIFICADO: doble reserva 409, fuera de horario 400, reserva tras cancelar 201 (integración y Bruno); UNIQUE en SQL directo (integración).

### 6c) Turno en sala de espera (`SalaEsperaService`)

| Paso | Regla |
|---|---|
| Alta | Al estimar (`EstimacionDatosService.guardarResultado` → `registrarLlegada`), si no existe turno: ESPERANDO con `hora_llegada = ahora` |
| Iniciar | Exige ESPERANDO (409 "El turno no esta en espera") y que el médico no tenga otro EN_CONSULTA (409 "El medico ya tiene una consulta en curso") |
| Finalizar | Exige EN_CONSULTA (409 "El turno no esta en consulta"); turno FINALIZADO y cita ATENDIDA |
| Cancelación de la cita | Borra el turno ESPERANDO |

Ya no hay notificación saliente al finalizar.

### 6d) Triaje (`TurnoSalaEsperaRepository`)

Misma consulta nativa que antes, sin la columna de teléfono: orden `CASE gravedad URGENTE 0, MODERADA 1, LEVE 2, sin estimación 3`, luego `hora_llegada`; `ROW_NUMBER()` da la posición; `SUM(COALESCE(tiempo_estimado_min, 15)) OVER (… ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING)` da la espera acumulada. Usa la **gravedad y el tiempo finales** (los confirmados por el médico si los hay).

```sql
SELECT t.cita_id AS citaId, p.nombre AS pacienteNombre,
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

VERIFICADO (Testcontainers, `TriajeIntegracionTest`): 4 pacientes ESPERANDO (LEVE 08:00 15 min, LEVE 08:05 15 min, MODERADA 08:10 25 min, URGENTE 08:30 40 min) + 1 FINALIZADO excluido → orden URGENTE, MODERADA, LEVE 08:00, LEVE 08:05; posiciones 1–4; esperas 0, 40, 65, 80 min. Tras confirmar la LEVE de 08:05 como URGENTE 30 min, la sala vía API queda: esa cita primero (0), la URGENTE original (30) y la última con 95 min.

### 6e) Estimación

Flujo sin cambios en la consulta a la IA (prompt, `temperature 0.2`, `json_object`, timeouts 2 s + 6 s, sin reintentos), con estos cambios:

- `EstimacionResultado` lleva `origen`: `GroqEstimacionService` → IA; `FallbackEstimacionService` → RESPALDO.
- `EstimacionValidadorClinico` descarta la respuesta de la IA si su gravedad es menor que la mínima determinista **o si el tiempo está fuera de 1–240 min**; en ambos casos devuelve el resultado determinista (origen RESPALDO).
- Cualquier excepción de la IA (red, timeout, 401, otro HTTP, respuesta ilegible, inesperada) → respaldo con origen RESPALDO.
- Estimar una cita CANCELADA o ATENDIDA → 409.
- Respaldo determinista (sin cambios): crisis ≥180 o ≥120 → URGENTE; ≥140 o ≥90 o sistólica <90 → MODERADA; resto LEVE; edad ≥65 sube un nivel salvo URGENTE; 15/25/40 min.
- VERIFICADO: 18 casos del respaldo, 5 del validador, 5 del servicio; con la IA inaccesible, Bruno obtuvo origen RESPALDO.

### 6f) Confirmación por el médico (RF-11)

- Al estimar se guardan `gravedad_sugerida`, `tiempo_sugerido_min` y `origen`, y los valores finales `gravedad`/`tiempo_estimado_min` arrancan iguales; recalcular reinicia `confirmada = false`, `confirmada_por_medico_id = NULL`, `confirmada_en = NULL`.
- `PUT /api/citas/{id}/estimacion/confirmacion` (ADMIN o médico de la cita): fija gravedad y minutos finales (1–240), `confirmada = true`, `confirmada_por_medico_id` (el médico autenticado; NULL si confirma un ADMIN) y `confirmada_en`. **El valor sugerido se conserva.**
- VERIFICADO: unitario (`EstimacionDatosServiceTest`), integración (`TriajeIntegracionTest`: 200, 422 con 241, 403 otro médico) y Bruno.

### 6g) Eliminar o desactivar con citas

| Acción | Resultado |
|---|---|
| `DELETE /api/pacientes/{id}` con citas | **409** "El paciente tiene citas registradas y no puede eliminarse" (VERIFICADO) |
| Desactivar usuario o médico | `activo=false` y, si es médico, `disponible=false`; no puede iniciar sesión (403), sus tokens dejan de valer (401) y no recibe nuevas citas (400) |
| Borrar usuarios o médicos | NO EXISTE (baja lógica) |

### 6h) Notificaciones

Solo visuales: sondeo de 15 s en "Mi turno" (paciente) y en la sala de espera (médico). Correo solo para recuperación de contraseña. **No existe ningún canal de mensajería externo.**

---

## 7. Frontend

### 7.1 Rutas

| Ruta | Rol | Página | Qué cambió | Endpoints |
|---|---|---|---|---|
| `/login`, `/register`, `/recuperar`, `/restablecer/:token` | Público | `pages/Login.jsx`, … | Logotipo desde `components/LogoMarca.jsx`; `/recuperar` muestra el mensaje neutro del servidor | `/auth/*` |
| `/` | Autenticado | `HomeRedirect` | Ruta comodín `*` redirige a `/` | — |
| `/mis-citas` | PACIENTE | `MisCitas.jsx` | Cancelar también en CONFIRMADA; muestra el mensaje del servidor | `GET /pacientes/mi-perfil`, `GET /citas/paciente/{id}`, `PATCH /citas/{id}/estado` |
| `/agendar-cita` | PACIENTE | `AgendarCita.jsx` | Carga hasta 200 médicos y oculta los no disponibles; ofrece solo franjas libres de `/disponibilidad`; captura peso, sistólica, diastólica y motivo (opcionales, con validación de rango) | `GET /medicos?size=200`, `GET /medicos/{id}/disponibilidad`, `GET /pacientes/mi-perfil`, `POST /citas` |
| `/mi-espera` | PACIENTE | `MiEspera.jsx` | Sin cambios funcionales (sondeo 15 s) | `GET /pacientes/mi-turno` |
| `/salud` | PACIENTE | `RegistroSalud.jsx` | Envía los vitales que ya tenía el perfil (ya no los borra) | `GET/POST/PUT /pacientes…`, `GET /pacientes/ultimos-vitales` |
| `/medico/agenda` | MEDICO | `AgendaMedico.jsx` | Columnas Gravedad y Duración desde `CitaDTO`; etiqueta de origen (IA, Respaldo, Confirmada por el médico); botón "Confirmar cita" en PENDIENTE; formulario "Confirmar o corregir estimación" (gravedad + minutos 1–240 + "Confirmar estimación"); muestra el valor sugerido | `GET /medicos/mi-perfil`, `GET /citas/medico/{id}`, `POST /citas/{id}/estimar`, `PUT /citas/{id}/estimacion/confirmacion`, `PATCH /citas/{id}/estado` |
| `/medico/sala-espera` | MEDICO | `SalaEspera.jsx` | Los 409 de iniciar/finalizar se muestran en línea sin romper la pantalla | `GET /medicos/{id}/sala-espera`, `POST /citas/{id}/turno/*` |
| `/admin/usuarios` | ADMIN | `pages/AdminUsuarios.jsx` | Usa `Layout`; `grid-cols-1 lg:grid-cols-12`; panel "Usuarios por rol" reemplazado por el total real (`totalElementos`); textos de reglas corregidos; deshabilita "Desactivar" en la propia cuenta comparando el correo | `/admin/usuarios…` |
| `/admin/medicos` | ADMIN | `pages/AdminMedicos.jsx` | Igual: `Layout`, puntos de quiebre, total real, textos corregidos, catálogo vía `especialidadService` | `/admin/medicos…`, `GET /especialidades` |

Ninguna pantalla usa `GET /api/pacientes`, `GET /api/pacientes/{id}` ni `GET /api/citas` (VERIFICADO por búsqueda en `frontend/src`).

### 7.2 Componentes compartidos

`Layout` (estado del menú), `Sidebar` (fijo en `lg`, panel deslizable con fondo y botón de cierre en pantallas pequeñas), `Header` (botón de menú `lg:hidden`, acción opcional), `AvisoGlobal` (aviso de 6 s para 403/409), `ModalNuevoUsuario` y `ModalNuevoMedico` (rejillas `grid-cols-1 sm:grid-cols-2`, altura máxima con desplazamiento), `Pagination`, `ConfirmModal`, `EmptyState`, `LoadingSpinner`, `EstadoCitaBadge`, `GravedadBadge`, `LogoMarca`.

### 7.3 Cliente HTTP y sesión

`api/axiosClient.js` → `manejarErrorRespuesta`: 401 fuera de `/auth/login` borra la sesión y redirige a `/login`; 403 y 409 (fuera de `/auth/`) con `mensaje` publican el evento `saludoax:aviso` que muestra `AvisoGlobal`. Sesión en `localStorage` (`saludoax_token`, `saludoax_user`) con `AuthContext`.

### 7.4 Código eliminado

`usuariosService.js`, `constants.js`, `ErrorMessage.jsx`, `Navbar.jsx`, `MensajeError.jsx`, `SidebarAdmin.jsx`, `HeaderAdmin.jsx`, `utilidades/constantes.js`, 3 SVG, y las funciones sin uso `actualizarVitalesCita`, `obtenerPosicionEnFila`, `obtenerEstimacion`, `obtenerPaciente`, `obtenerMedico`, `crearMedico`, `actualizarMedico`, `desactivarMedico`, `reactivarMedico`, `crearEspecialidad`, `recuperarPassword`, `restablecerPassword`. Búsqueda final de exportaciones sin referencias: solo `manejarErrorRespuesta` y `RANGOS_VITALES`, que usan las pruebas.

### 7.5 Diseño adaptable

Todas las pantallas autenticadas usan `Layout`: en anchos menores a `lg` (1024 px) el menú se oculta y se abre con el botón de menú; el contenido usa `p-4 sm:p-6 lg:p-8`. Las páginas de administración, agenda, sala y agendar usan rejillas de una columna en móvil. Evaluado por lectura de código y por las pruebas de componente en jsdom; **no se revisó visualmente en un navegador**.

---

## 8. Configuración y despliegue

| Archivo | Versionado | Contenido |
|---|---|---|
| `application.properties.example` | Sí | Sin propiedades del proveedor de mensajería |
| `application-local.properties.example` | **Sí (nuevo)** | Marcadores `CAMBIA_…`; `spring.flyway.validate-on-migrate=true` |
| `application-local.properties` | **No** (ignorado) | Copia local del desarrollador |
| `application-prod.properties` | Sí | Variables: `SERVER_PORT`, `SPRING_DATASOURCE_URL/USERNAME/PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `APP_IA_API_KEY/URL/MODEL`, `GMAIL_HOST/PORT/USER/PASS`, `APP_FRONTEND_URL` (se retiraron las 4 variables del proveedor de mensajería) |
| `src/test/resources/application.properties` | Sí | Configuración de pruebas con valores ficticios (no depende de secretos locales) |
| `src/test/resources/docker-java.properties` | Sí | `api.version=1.44`: necesario porque Docker 29 rechaza la API 1.32 que Testcontainers 1.21.3 usa por defecto |

Propiedad nueva opcional: `app.limpieza-tokens.cron` (por defecto `0 0 3 * * *`). Puertos y despliegue sin cambios (8080 local, 8095 producción tras Nginx, 5173 Vite, 3306 desarrollo, 127.0.0.1:3307 producción).

Instalación local: igual que antes, copiando además `application-local.properties.example`. Pruebas: `cd backend && ./mvnw test` (requiere Docker) y `cd frontend && npm test`.

---

## 9. Pruebas (ejecutadas)

### 9a) Backend — `mvn -B test` (JUnit 5 + Mockito + Testcontainers)

Salida real resumida:

```
[INFO] Tests run: 118, Failures: 0, Errors: 0, Skipped: 0
[INFO] --- jacoco:0.8.12:report (reporte) @ backend ---
[INFO] Loading execution data file /home/bitrot7u7/Documentos/SaludOAX-App-Web/backend/target/jacoco.exec
[INFO] Analyzed bundle 'saludoax-backend' with 71 classes
[INFO] BUILD SUCCESS
[INFO] Total time:  01:47 min
```

| Métrica | Valor |
|---|---|
| Clases de prueba | 13 (10 unitarias sin base de datos, 3 de integración) |
| Casos | **118** (101 unitarios, 17 de integración) |
| Aprobados / fallidos / errores / omitidos | **118 / 0 / 0 / 0** |
| Contenedor de integración | `mysql:8.0` con Testcontainers 1.21.3; Flyway aplicó V1–V12 y `DataSeeder` sembró los datos antes de las pruebas |

Durante la depuración hubo dos fallas reales que se corrigieron antes de esta corrida: (1) Testcontainers no encontraba Docker porque usaba la API 1.32 (se fijó `api.version=1.44`); (2) la prueba de limpieza programada insertaba fechas con `NOW()` de MySQL (UTC) mientras la aplicación compara con la hora local de la JVM (UTC−6); se corrigió la prueba para usar la misma referencia de tiempo que la aplicación. Los registros `MailConnectException` que aparecen en la salida son esperados: prueban que una falla de SMTP no rompe la recuperación.

Casos por clase (nombre del método o fila del caso parametrizado, tomado de los XML de Surefire; "Obtenido" es el resultado real con su duración):

#### `FallbackEstimacionServiceTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 18 casos, 0 fallas, 0 errores, 0 omitidos, 0.36 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | normal adulto joven: 120/80, edad 30 → LEVE, 15 min, origen RESPALDO | Aprobado (0.072 s) |
| 2 | sistolica 140: 140/80, edad 30 → MODERADA, 25 min, origen RESPALDO | Aprobado (0.002 s) |
| 3 | diastolica 90: 120/90, edad 30 → MODERADA, 25 min, origen RESPALDO | Aprobado (0.002 s) |
| 4 | sistolica 85 hipotension: 85/60, edad 30 → MODERADA, 25 min, origen RESPALDO | Aprobado (0.003 s) |
| 5 | sistolica 180 crisis: 180/100, edad 30 → URGENTE, 40 min, origen RESPALDO | Aprobado (0.002 s) |
| 6 | diastolica 120 crisis: 120/120, edad 30 → URGENTE, 40 min, origen RESPALDO | Aprobado (0.003 s) |
| 7 | limite 179/119 sin crisis: 179/119, edad 30 → MODERADA, 25 min, origen RESPALDO | Aprobado (0.002 s) |
| 8 | limite 139/89 normal: 139/89, edad 30 → LEVE, 15 min, origen RESPALDO | Aprobado (0.003 s) |
| 9 | sistolica 90 no es hipotension: 90/60, edad 30 → LEVE, 15 min, origen RESPALDO | Aprobado (0.002 s) |
| 10 | sistolica 89 hipotension: 89/60, edad 30 → MODERADA, 25 min, origen RESPALDO | Aprobado (0.002 s) |
| 11 | edad 65 sube LEVE a MODERADA: 120/80, edad 65 → MODERADA, 25 min, origen RESPALDO | Aprobado (0.003 s) |
| 12 | edad 64 no sube: 120/80, edad 64 → LEVE, 15 min, origen RESPALDO | Aprobado (0.003 s) |
| 13 | edad 70 sube MODERADA a URGENTE: 150/95, edad 70 → URGENTE, 40 min, origen RESPALDO | Aprobado (0.003 s) |
| 14 | edad 80 con crisis sigue URGENTE: 190/130, edad 80 → URGENTE, 40 min, origen RESPALDO | Aprobado (0.003 s) |
| 15 | sin vitales: sin dato/sin dato, edad 30 → LEVE, 15 min, origen RESPALDO | Aprobado (0.002 s) |
| 16 | sin vitales ni edad: sin dato/sin dato, edad sin dato → LEVE, 15 min, origen RESPALDO | Aprobado (0.003 s) |
| 17 | sin vitales y edad 70: sin dato/sin dato, edad 70 → MODERADA, 25 min, origen RESPALDO | Aprobado (0.003 s) |
| 18 | solo diastolica 95: sin dato/95, edad 30 → MODERADA, 25 min, origen RESPALDO | Aprobado (0.003 s) |

#### `EstimacionValidadorClinicoTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 5 casos, 0 fallas, 0 errores, 0 omitidos, 0.02 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | descarta ia con tiempo mayor a 240 | Aprobado (0.002 s) |
| 2 | acepta ia que iguala la gravedad minima | Aprobado (0.002 s) |
| 3 | acepta ia que supera la gravedad minima | Aprobado (0.001 s) |
| 4 | descarta ia con tiempo menor a un minuto | Aprobado (0.003 s) |
| 5 | descarta ia que subestima la gravedad | Aprobado (0.002 s) |

#### `EstimacionServiceTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 5 casos, 0 fallas, 0 errores, 0 omitidos, 0.70 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | respuesta aceptada de ia conserva origen ia | Aprobado (0.585 s) |
| 2 | respuesta ilegible de ia usa respaldo | Aprobado (0.027 s) |
| 3 | no estima citas canceladas | Aprobado (0.043 s) |
| 4 | confirmar devuelve valores finales y sugeridos | Aprobado (0.008 s) |
| 5 | ia caida usa respaldo con origen respaldo | Aprobado (0.017 s) |

#### `EstimacionDatosServiceTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 4 casos, 0 fallas, 0 errores, 0 omitidos, 1.00 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | confirmar por admin no registra medico | Aprobado (0.958 s) |
| 2 | confirmar corrige valores finales y conserva sugeridos | Aprobado (0.013 s) |
| 3 | confirmar sin estimacion falla | Aprobado (0.007 s) |
| 4 | recalcular reinicia la confirmacion | Aprobado (0.011 s) |

#### `CitaServiceTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 34 casos, 0 fallas, 0 errores, 0 omitidos, 0.50 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | confirmar no retira el turno | Aprobado (0.179 s) |
| 2 | rechaza dia sin agenda | Aprobado (0.009 s) |
| 3 | rechaza medico no disponible | Aprobado (0.007 s) |
| 4 | rechaza medico con usuario desactivado | Aprobado (0.009 s) |
| 5 | disponibilidad de medico inactivo no ofrece franjas | Aprobado (0.027 s) |
| 6 | traduce violacion unique a409 | Aprobado (0.007 s) |
| 7 | paciente cancela y se retira su turno | Aprobado (0.006 s) |
| 8 | medico no puede pasar de pendiente a atendida | Aprobado (0.005 s) |
| 9 | rechaza horario ocupado con409 | Aprobado (0.006 s) |
| 10 | medico marca atendida una cita confirmada | Aprobado (0.006 s) |
| 11 | paciente no puede marcar atendida | Aprobado (0.006 s) |
| 12 | disponibilidad marca franjas ocupadas | Aprobado (0.008 s) |
| 13 | crea cita dentro de la agenda | Aprobado (0.006 s) |
| 14 | ADMIN cambia PENDIENTE → CONFIRMADA: permitida (estado actualizado) | Aprobado (0.010 s) |
| 15 | ADMIN cambia PENDIENTE → CANCELADA: permitida (estado actualizado) | Aprobado (0.006 s) |
| 16 | ADMIN cambia PENDIENTE → ATENDIDA: permitida (estado actualizado) | Aprobado (0.008 s) |
| 17 | ADMIN cambia PENDIENTE → PENDIENTE: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.007 s) |
| 18 | ADMIN cambia CONFIRMADA → CANCELADA: permitida (estado actualizado) | Aprobado (0.008 s) |
| 19 | ADMIN cambia CONFIRMADA → ATENDIDA: permitida (estado actualizado) | Aprobado (0.008 s) |
| 20 | ADMIN cambia CONFIRMADA → PENDIENTE: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.007 s) |
| 21 | ADMIN cambia CONFIRMADA → CONFIRMADA: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.009 s) |
| 22 | ADMIN cambia CANCELADA → PENDIENTE: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.007 s) |
| 23 | ADMIN cambia CANCELADA → CONFIRMADA: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.007 s) |
| 24 | ADMIN cambia CANCELADA → ATENDIDA: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.009 s) |
| 25 | ADMIN cambia CANCELADA → CANCELADA: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.008 s) |
| 26 | ADMIN cambia ATENDIDA → PENDIENTE: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.006 s) |
| 27 | ADMIN cambia ATENDIDA → CONFIRMADA: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.005 s) |
| 28 | ADMIN cambia ATENDIDA → CANCELADA: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.006 s) |
| 29 | ADMIN cambia ATENDIDA → ATENDIDA: 409 "Transicion de estado no permitida", estado sin cambio | Aprobado (0.008 s) |
| 30 | rechaza franja que termina despues del cierre | Aprobado (0.007 s) |
| 31 | medico confirma cita pendiente | Aprobado (0.006 s) |
| 32 | rechaza hora que no es multiplo de30 | Aprobado (0.006 s) |
| 33 | paciente no puede confirmar | Aprobado (0.008 s) |
| 34 | acepta ultima franja que termina al cierre | Aprobado (0.006 s) |

#### `SalaEsperaServiceTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 10 casos, 0 fallas, 0 errores, 0 omitidos, 0.21 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | solo una consulta en curso por medico | Aprobado (0.166 s) |
| 2 | no finaliza turno ya finalizado | Aprobado (0.003 s) |
| 3 | retira solo turnos en espera | Aprobado (0.003 s) |
| 4 | no finaliza turno en espera | Aprobado (0.002 s) |
| 5 | finaliza consulta y marca cita atendida | Aprobado (0.003 s) |
| 6 | no retira turno en consulta | Aprobado (0.003 s) |
| 7 | no inicia turno finalizado | Aprobado (0.003 s) |
| 8 | inicia turno en espera | Aprobado (0.003 s) |
| 9 | no inicia turno ya en consulta | Aprobado (0.003 s) |
| 10 | turno inexistente devuelve error | Aprobado (0.003 s) |

#### `AdminServiceTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 11 casos, 0 fallas, 0 errores, 0 omitidos, 1.35 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | desactivar usuario medico tambien lo marca no disponible | Aprobado (0.182 s) |
| 2 | actualizar medico aplica el correo | Aprobado (0.009 s) |
| 3 | desactivar y reactivar medico sincroniza disponible | Aprobado (0.007 s) |
| 4 | admin no puede desactivarse a si mismo | Aprobado (0.005 s) |
| 5 | cedula duplicada al crear devuelve conflicto | Aprobado (0.007 s) |
| 6 | crea medico con horario valido | Aprobado (0.010 s) |
| 7 | hora mal formada en lista anidada es error de validacion | Aprobado (1.084 s) |
| 8 | actualizar medico con correo ocupado devuelve400 | Aprobado (0.008 s) |
| 9 | horario con fin no posterior devuelve400 | Aprobado (0.006 s) |
| 10 | alta de usuario medico normaliza cedula vacia a nula | Aprobado (0.008 s) |
| 11 | actualizar medico con cedula de otro devuelve conflicto | Aprobado (0.005 s) |

#### `CustomUserDetailsServiceTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 3 casos, 0 fallas, 0 errores, 0 omitidos, 0.01 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | usuario activo queda habilitado | Aprobado (0.005 s) |
| 2 | usuario desactivado queda deshabilitado | Aprobado (0.003 s) |
| 3 | usuario inexistente lanza excepcion | Aprobado (0.003 s) |

#### `AuthServiceRecuperacionTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 4 casos, 0 fallas, 0 errores, 0 omitidos, 1.08 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | correo existente invalida previos y envia correo | Aprobado (1.038 s) |
| 2 | correo inexistente no genera token ni correo | Aprobado (0.006 s) |
| 3 | falla smtp no rompe la solicitud | Aprobado (0.016 s) |
| 4 | controlador responde lo mismo exista o no el correo | Aprobado (0.012 s) |

#### `GlobalExceptionHandlerTest` — Unitaria (JUnit 5 + Mockito, sin BD) — 7 casos, 0 fallas, 0 errores, 0 omitidos, 3.06 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | cabecera faltante devuelve400 | Aprobado (0.313 s) |
| 2 | argumento invalido devuelve400 | Aprobado (0.002 s) |
| 3 | cuerpo ilegible devuelve400 | Aprobado (2.385 s) |
| 4 | validacion devuelve422 con detalle | Aprobado (0.043 s) |
| 5 | integridad devuelve409 | Aprobado (0.063 s) |
| 6 | conflicto devuelve409 con mensaje | Aprobado (0.003 s) |
| 7 | cuenta desactivada devuelve403 | Aprobado (0.005 s) |

#### `TriajeIntegracionTest` — Integración (Testcontainers MySQL 8.0) — 1 casos, 0 fallas, 0 errores, 0 omitidos, 0.69 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | ordena por gravedad y llegada con posicion y tiempo acumulado | Aprobado (0.673 s) |

#### `RestriccionesIntegracionTest` — Integración (Testcontainers MySQL 8.0) — 6 casos, 0 fallas, 0 errores, 0 omitidos, 0.25 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | checks de horario medico | Aprobado (0.026 s) |
| 2 | checks de estimaciones | Aprobado (0.058 s) |
| 3 | limpieza programada borra solo tokens expirados | Aprobado (0.061 s) |
| 4 | unique de horario activo rechaza duplicado y permite tras cancelar | Aprobado (0.041 s) |
| 5 | flyway aplico hasta v12 | Aprobado (0.015 s) |
| 6 | cedula unica permite varios nulos | Aprobado (0.025 s) |

#### `SeguridadYReglasApiIntegracionTest` — Integración (Testcontainers MySQL 8.0) — 10 casos, 0 fallas, 0 errores, 0 omitidos, 41.46 s

| # | Caso (escenario → resultado esperado) | Obtenido |
|---|---|---|
| 1 | paciente no ve perfil ajeno | Aprobado (0.996 s) |
| 2 | medico solo ve pacientes con cita propia | Aprobado (0.275 s) |
| 3 | token previo de usuario desactivado devuelve401 | Aprobado (0.190 s) |
| 4 | reserva doble fuera de horario y cancelacion | Aprobado (0.934 s) |
| 5 | sin cabecera devuelve401 en json | Aprobado (0.008 s) |
| 6 | login de usuario desactivado devuelve403 | Aprobado (0.024 s) |
| 7 | alta de medico valida horarios y cedula unica | Aprobado (0.398 s) |
| 8 | borrar paciente con citas devuelve409 | Aprobado (0.163 s) |
| 9 | logout sin cabecera devuelve400 | Aprobado (0.008 s) |
| 10 | recuperar responde igual exista o no el correo | Aprobado (0.183 s) |

Total de casos en los XML de Surefire: 118.

### 9b) Colección Bruno — `bru run --env Local --env-var baseUrl=http://localhost:8099 -r`

Ejecutada con `@usebruno/cli` 4.4.0 contra el JAR final y un MySQL 8.0 desechable recién migrado (V1–V12) y sembrado. Resumen real:

```
│ Status        │     ✓ PASS     │
│ Requests      │ 23 (23 Passed) │
│ Tests         │     46/46      │
│ Duration (ms) │      8279      │
```

Cambios en la colección: "Crear Cita" genera un lunes futuro aleatorio y una franja de 30 min entre 08:00 y 13:30 en hora local (dentro de la agenda del médico 1) para que la colección pueda repetirse; "403 - Rol Incorrecto" envía un cuerpo válido; nuevas solicitudes "Doble Reserva 409", "Fuera de Horario 400", "Confirmar Estimacion", "Disponibilidad", "401 - Sin Token" y la secuencia buscar → desactivar → "403 - Login Cuenta Desactivada" → reactivar.

| # | Solicitud | Metodo | Ruta | Obtenido | Aserciones | Resultado |
|---|---|---|---|---|---|---|
| 1 | Auth/Login Admin | POST | /api/auth/login | 200 | 2/2 | Aprobada |
| 2 | Auth/Login Paciente | POST | /api/auth/login | 200 | 2/2 | Aprobada |
| 3 | Auth/Login Medico | POST | /api/auth/login | 200 | 2/2 | Aprobada |
| 4 | Citas/Crear Cita | POST | /api/citas | 201 | 2/2 | Aprobada |
| 5 | Citas/Doble Reserva 409 | POST | /api/citas | 409 | 2/2 | Aprobada |
| 6 | Citas/Fuera de Horario 400 | POST | /api/citas | 400 | 2/2 | Aprobada |
| 7 | Citas/Estimar Cita | POST | /api/citas/11/estimar | 200 | 3/3 | Aprobada |
| 8 | Citas/Confirmar Estimacion | PUT | /api/citas/11/estimacion/confirmacion | 200 | 2/2 | Aprobada |
| 9 | Citas/Obtener Estimacion | GET | /api/citas/11/estimacion | 200 | 3/3 | Aprobada |
| 10 | Errores/400 - Cita Inexistente | GET | /api/citas/999999 | 400 | 2/2 | Aprobada |
| 11 | Errores/401 - Credenciales Invalidas | POST | /api/auth/login | 401 | 2/2 | Aprobada |
| 12 | Errores/403 - Rol Incorrecto | POST | /api/admin/medicos | 403 | 2/2 | Aprobada |
| 13 | Errores/404 - Ruta Inexistente | GET | /api/no-existe | 404 | 1/1 | Aprobada |
| 14 | Errores/422 - Validacion Bean Validation | POST | /api/auth/register | 422 | 2/2 | Aprobada |
| 15 | Errores/401 - Sin Token | GET | /api/pacientes/mi-perfil | 401 | 2/2 | Aprobada |
| 16 | Errores/Buscar Usuario a Desactivar | GET | /api/admin/usuarios?busqueda=paciente10@correo.com | 200 | 2/2 | Aprobada |
| 17 | Errores/Desactivar Usuario | PATCH | /api/admin/usuarios/11/desactivar | 200 | 1/1 | Aprobada |
| 18 | Errores/403 - Login Cuenta Desactivada | POST | /api/auth/login | 403 | 2/2 | Aprobada |
| 19 | Errores/Reactivar Usuario | PATCH | /api/admin/usuarios/11/reactivar | 200 | 1/1 | Aprobada |
| 20 | Medicos/Listar Medicos | GET | /api/medicos | 200 | 2/2 | Aprobada |
| 21 | Medicos/Obtener Medico | GET | /api/medicos/1 | 200 | 2/2 | Aprobada |
| 22 | Medicos/Disponibilidad | GET | /api/medicos/1/disponibilidad?fecha=2027-03-15 | 200 | 3/3 | Aprobada |
| 23 | Sala Espera/Sala Espera Medico | GET | /api/medicos/1/sala-espera | 200 | 2/2 | Aprobada |

"Obtenido" es el código HTTP real; "Aserciones" son las pruebas internas de cada solicitud que pasaron. Las 23 solicitudes esperaban exactamente el código obtenido.

### 9c) Frontend — `npm test` (Vitest 2.1.9 + Testing Library) y `vite build`

Salida real resumida de `npx vitest run --reporter=verbose`:

```
 Test Files  6 passed (6)
      Tests  36 passed (36)
   Duration  4.13s (transform 493ms, setup 1.60s, collect 1.47s, tests 2.51s, environment 6.90s, prepare 997ms)
```

La salida incluye avisos no bloqueantes: "Not implemented: navigation" de jsdom (la prueba del 401 asigna `window.location.href`) y avisos de banderas futuras de React Router v7.

| # | Archivo | Grupo › caso | Obtenido |
|---|---|---|---|
| 1 | `franjas.test.js` | franjasLibres › ofrece solo las franjas disponibles en una fecha futura | Aprobado |
| 2 | `franjas.test.js` | franjasLibres › descarta las franjas que ya pasaron cuando la fecha es hoy | Aprobado |
| 3 | `franjas.test.js` | franjasLibres › devuelve lista vacia si no hay franjas | Aprobado |
| 4 | `franjas.test.js` | construirFechaHora › arma la fecha y hora local que espera la API | Aprobado |
| 5 | `franjas.test.js` | etiquetaOrigen › describe el origen de la estimacion | Aprobado |
| 6 | `validaciones.test.js` | validarFormularioAcceso › exige correo y contrasena | Aprobado |
| 7 | `validaciones.test.js` | validarFormularioAcceso › rechaza correo con formato invalido | Aprobado |
| 8 | `validaciones.test.js` | validarFormularioAcceso › rechaza contrasena debil | Aprobado |
| 9 | `validaciones.test.js` | validarFormularioAcceso › acepta datos validos | Aprobado |
| 10 | `validaciones.test.js` | validarSignosVitales › acepta campos vacios porque son opcionales | Aprobado |
| 11 | `validaciones.test.js` | validarSignosVitales › acepta valores dentro de rango | Aprobado |
| 12 | `validaciones.test.js` | validarSignosVitales › rechaza pesoKg = 0 | Aprobado |
| 13 | `validaciones.test.js` | validarSignosVitales › rechaza pesoKg = 401 | Aprobado |
| 14 | `validaciones.test.js` | validarSignosVitales › rechaza presionSistolica = 49 | Aprobado |
| 15 | `validaciones.test.js` | validarSignosVitales › rechaza presionSistolica = 301 | Aprobado |
| 16 | `validaciones.test.js` | validarSignosVitales › rechaza presionDiastolica = 29 | Aprobado |
| 17 | `validaciones.test.js` | validarSignosVitales › rechaza presionDiastolica = 201 | Aprobado |
| 18 | `validaciones.test.js` | validarSignosVitales › rechaza pesoKg = abc | Aprobado |
| 19 | `validaciones.test.js` | validarSignosVitales › exige diastolica menor que sistolica | Aprobado |
| 20 | `validaciones.test.js` | validarSignosVitales › limita el motivo a 500 caracteres | Aprobado |
| 21 | `validaciones.test.js` | numeroOpcional › convierte vacio en null y texto numerico en numero | Aprobado |
| 22 | `fechas.test.js` | fechaLocalISO › usa la fecha local con ceros a la izquierda | Aprobado |
| 23 | `fechas.test.js` | fechaLocalISO › no se recorre al dia siguiente por zona horaria a medianoche local | Aprobado |
| 24 | `fechas.test.js` | formatoFechaLarga › formatea en espanol de Mexico sin desfase de zona horaria | Aprobado |
| 25 | `axiosClient.test.js` | manejarErrorRespuesta › cierra la sesion ante un 401 fuera del login | Aprobado |
| 26 | `axiosClient.test.js` | manejarErrorRespuesta › no cierra la sesion por un 401 del propio login | Aprobado |
| 27 | `axiosClient.test.js` | manejarErrorRespuesta › publica el mensaje del servidor ante 409 y 403 | Aprobado |
| 28 | `Login.test.jsx` | formulario de inicio de sesion › muestra errores de campos vacios sin llamar a la API | Aprobado |
| 29 | `Login.test.jsx` | formulario de inicio de sesion › valida el formato del correo | Aprobado |
| 30 | `AgendarCita.test.jsx` | AgendarCita › carga hasta 200 medicos y oculta los no disponibles | Aprobado (313 ms) |
| 31 | `Login.test.jsx` | formulario de inicio de sesion › envia las credenciales con el correo recortado | Aprobado |
| 32 | `AgendarCita.test.jsx` | AgendarCita › ofrece solo las franjas libres que devuelve la disponibilidad | Aprobado |
| 33 | `Login.test.jsx` | formulario de inicio de sesion › muestra el mensaje del servidor cuando la cuenta esta desactivada | Aprobado |
| 34 | `AgendarCita.test.jsx` | AgendarCita › valida rangos de signos vitales antes de enviar | Aprobado (302 ms) |
| 35 | `AgendarCita.test.jsx` | AgendarCita › envia la cita con signos vitales y motivo | Aprobado (429 ms) |
| 36 | `AgendarCita.test.jsx` | AgendarCita › muestra el conflicto del servidor si otro paciente tomo el horario | Aprobado |

`vite build` (salida real):

```
✓ 1890 modules transformed.
dist/index.html                   0.39 kB │ gzip:  0.26 kB
dist/assets/index-DeJGzdhV.css   39.66 kB │ gzip:  7.24 kB
dist/assets/index-DtQ_nb8Q.js   341.17 kB │ gzip: 97.62 kB
✓ built in 3.58s
```

### 9d) Rendimiento

- **Carga** (misma que la verificación anterior, comprobada con conteo SQL tras cargarla): 223 usuarios, **202 pacientes, 20 médicos, 2 015 citas**, 302 estimaciones, 302 turnos y **102 turnos activos del médico 1**. Para llegar a las mismas cifras se ajustaron tres cantidades del script de carga porque la base partía de 11 citas (10 sembradas + 1 de Bruno) y 1 turno: 192 pacientes nuevos (antes 190), 2 004 citas nuevas (antes 2 000) y 101 turnos nuevos del médico 1 (antes 100).
- **Entorno y método**: mismo equipo, JAR sin perfil con la IA deshabilitada, MySQL 8.0 en Docker local, cliente secuencial `urllib` con conexión nueva por petición, `time.perf_counter`, **5 calentamientos descartados y 50 medidas** por operación.
- **Diferencia obligada del script**: `POST /api/citas` ya no acepta horas fuera de agenda, así que la función `crear()` genera franjas válidas consecutivas (lunes a viernes 08:00–13:30, médico 3) en lugar de horas arbitrarias. Se añadió la medición de `GET /api/medicos/1/disponibilidad`.

| Operación | Mín (ms) | Promedio (ms) | p95 (ms) | Máx (ms) | Códigos | p95 anterior (ms) |
|---|---|---|---|---|---|---|
| `POST /api/auth/login` | 114,7 | 120,8 | 137,9 | 145,0 | 200 | 139,4 |
| `GET /api/citas?page=0&size=10` (ADMIN) | 28,0 | 34,4 | 41,2 | 42,9 | 200 | 32,1 |
| `GET /api/medicos/1/sala-espera` (MEDICO, 102 turnos) | 24,9 | 35,1 | 43,0 | 48,4 | 200 | 62,7 |
| `POST /api/citas` (PACIENTE) | 31,6 | 38,8 | 44,7 | 49,0 | 201 | 33,3 |
| **`GET /api/medicos/1/disponibilidad?fecha=2026-12-03`** (PACIENTE) | 17,9 | 23,9 | 27,7 | 36,5 | 200 | — |

`GET /api/citas` y `POST /api/citas` hacen ahora trabajo adicional (carga por lotes de estimaciones para la página; consulta de horario, verificación de ocupación y `saveAndFlush`), lo que explica el aumento de unos 9–11 ms en su p95. No se midió concurrencia.

### 9e) Cobertura — JaCoCo 0.8.12 (`target/site/jacoco/jacoco.csv`)

| Paquete | Líneas cubiertas | Líneas totales | % líneas | % ramas |
|---|---|---|---|---|
| `(raiz)` | 1 | 3 | 33.3 % | 0.0 % |
| `.config` | 148 | 149 | 99.3 % | 78.1 % |
| `.controller` | 42 | 95 | 44.2 % | 0.0 % |
| `.dto` | 225 | 347 | 64.8 % | 0.0 % |
| `.exception` | 22 | 26 | 84.6 % | 100.0 % |
| `.model` | 155 | 207 | 74.9 % | 0.0 % |
| `.security` | 88 | 96 | 91.7 % | 56.7 % |
| `.service` | 500 | 763 | 65.5 % | 60.0 % |
| **Global** | 1181 | 1686 | **70.0 %** | 60.2 % |

| Clase de `service/` | Líneas cubiertas / totales | % líneas |
|---|---|---|
| `AdminService` | 131/174 | 75.3 % |
| `AuthService` | 42/95 | 44.2 % |
| `CitaService` | 121/145 | 83.4 % |
| `EmailService` | 17/24 | 70.8 % |
| `EspecialidadService` | 3/6 | 50.0 % |
| `EstimacionDatosService` | 31/33 | 93.9 % |
| `EstimacionService` | 33/40 | 82.5 % |
| `EstimacionValidadorClinico` | 15/15 | 100.0 % |
| `FallbackEstimacionService` | 26/26 | 100.0 % |
| `GroqEstimacionService` | 16/52 | 30.8 % |
| `MedicoService` | 5/20 | 25.0 % |
| `PacienteService` | 22/87 | 25.3 % |
| `SalaEsperaService` | 38/46 | 82.6 % |

El reporte HTML queda en `backend/target/site/jacoco/index.html` (no versionado). Las clases con menor cobertura son `MedicoService`, `PacienteService` y `GroqEstimacionService`, cuya llamada HTTP real a la IA no se ejecuta en las pruebas.

---

## 10. Verificación de requerimientos

### 10.1 Funcionales

| ID | Requerimiento | Estado | Evidencia | Justificación |
|---|---|---|---|---|
| RF-01 | Registrar cuenta de paciente con datos validados | Cumplido | `AuthController.register`, `RegisterRequest`, `Register.jsx`; Bruno 422 | Correo y contraseña validados en cliente y servidor; siempre crea PACIENTE |
| RF-02 | Iniciar y cerrar sesión con JWT de vigencia limitada | Cumplido | `JwtUtil`, `JwtAuthFilter`, `token_blacklist`; integración 401/403 | HS256 30 min, lista negra, cuentas desactivadas bloqueadas |
| RF-03 | Recuperar y restablecer contraseña | Cumplido (envío real NO VERIFICADO) | `AuthService.solicitarRecuperacion/restablecerPassword`, `AuthServiceRecuperacionTest` | Respuesta neutra, invalida tokens previos, tolera SMTP caído; no se probó con un servidor SMTP real |
| RF-04 | Registrar, consultar, modificar y dar de baja pacientes | Cumplido | `PacienteController`, `AdminController` (alta, edición y baja lógica de la cuenta), `PacienteService.eliminar` (409 con citas) | El perfil clínico lo edita el propio paciente o un ADMIN por API; la administración gestiona la cuenta |
| RF-05 | Capturar y consultar perfil de salud y signos vitales | Cumplido | `RegistroSalud.jsx` (conserva vitales), `AgendarCita.jsx` (captura vitales y motivo), `AgendaMedico.jsx` (los muestra), `ultimos-vitales` | Los vitales se capturan por cita y ya no se borran del perfil |
| RF-06 | Agendar cita con un médico | Cumplido | `CitaService.crear`, `AgendarCita.jsx`; Bruno 201 | Hasta 200 médicos disponibles, franjas libres de `/disponibilidad` |
| RF-07 | Impedir reservar un horario ya ocupado | Cumplido | `CitaService.crear` + UNIQUE `uq_citas_medico_horario_activo`; integración y Bruno 409 | Doble verificación servicio + base de datos |
| RF-08 | Cancelar una cita y liberar el horario | Cumplido | `fecha_hora_activa` NULL al cancelar; `retirarTurnoEnEspera`; integración: reserva tras cancelar 201 | El horario queda libre y se retira el turno en espera |
| RF-09 | Consultar citas según el rol | Cumplido | `/citas/paciente/{id}`, `/citas/medico/{id}`, `/citas` solo ADMIN; integración 403 | Cada rol ve solo lo suyo |
| RF-10 | Cambiar el estado de la cita | Cumplido | `CitaService.cambiarEstado` (tabla de transiciones); 23 casos unitarios + integración | Transiciones controladas, 409/403/422 |
| RF-11 | Estimar gravedad y duración con confirmación o modificación del médico | Cumplido (IA real NO VERIFICADA) | `EstimacionService`, `EstimacionDatosService.confirmar`, `PUT …/confirmacion`, `AgendaMedico.jsx` | Sugerencia con origen y confirmación que conserva el valor sugerido |
| RF-12 | Cálculo determinista de respaldo | Cumplido | `FallbackEstimacionService` (18 casos), `EstimacionServiceTest` | Se usa ante cualquier falla o descarte de la IA |
| RF-13 | Mostrar al paciente su posición y tiempo estimado | Cumplido | `obtenerMiTurno`, `buscarConTriageYPosicion`, `MiEspera.jsx` (15 s) | Consulta probada con MySQL real |
| RF-14 | Ordenar los turnos por prioridad y reordenarlos | Cumplido | `TriajeIntegracionTest` | Orden automático; el médico reordena confirmando o corrigiendo la gravedad y los minutos (no hay arrastre manual) |
| RF-15 | Gestionar usuarios y asignar roles | Parcial | `AdminController`, `AdminUsuarios.jsx` | El rol se asigna en el alta; **no existe** cambiar el rol de un usuario ya creado |
| RF-16 | Gestionar médicos, especialidades y horarios con paginación | Parcial | `AdminService`, `AdminMedicos.jsx`, `ModalNuevoMedico.jsx` | Médicos, asignación de especialidades y horarios validados con paginación; **no existe** alta/edición del catálogo de especialidades (fijo desde V7) |

### 10.2 No funcionales

| RNF | Estado | Evidencia |
|---|---|---|
| Seguridad — hash | Cumplido | BCrypt |
| Seguridad — JWT | Cumplido | HS256, 30 min, lista negra, invalidación por cambio de contraseña y por baja de la cuenta |
| Seguridad — TLS | NO VERIFICADO | Configuración de Nginx + Certbot en `deploy/` |
| Seguridad — secretos fuera del repositorio | Cumplido en el árbol actual; pendiente en el historial | `.gitignore`, `.example`; los valores antiguos siguen en commits previos (ver 12) |
| Privacidad | Cumplido | El médico solo accede a pacientes con cita propia; solo ADMIN lista pacientes y citas; la recuperación no revela si el correo existe |
| Disponibilidad ante falla de la IA | Cumplido | Timeouts 2 s + 6 s, respaldo determinista con origen RESPALDO (unitario y Bruno) |
| Usabilidad | Cumplido (sin prueba con usuarios ni revisión visual en navegador) | Menú adaptable, validaciones en línea, avisos de 403/409, estados vacíos |
| Rendimiento | Cumplido en el escenario medido | p95 ≤ 138 ms en las 5 operaciones (login incluye BCrypt) |
| Mantenibilidad | Cumplido | 118 pruebas backend + 36 frontend, cobertura 70,0 %, carpetas unificadas, código muerto eliminado, documentación actualizada |
| Integridad referencial | Cumplido | FK, CHECK y UNIQUE nuevos probados en MySQL real; violaciones → 409 |

### 10.3 Casos de uso

| CU | Nombre | Actor | Estado |
|---|---|---|---|
| CU-01 | Registrar | Visitante | Cumplido |
| CU-02 | Iniciar sesión | Paciente, Médico, Admin | Cumplido (las cuentas desactivadas reciben 403) |
| CU-03 | Cerrar sesión | Paciente, Médico, Admin | Cumplido |
| CU-04 | Recuperar contraseña | Usuario registrado | Cumplido (correo real NO VERIFICADO) |
| CU-05 | Gestionar pacientes | Admin, Paciente | Cumplido |
| CU-06 | Agendar cita | Paciente (Admin por API) | Cumplido |
| CU-07 | Cancelar cita | Paciente, Médico, Admin | Cumplido |
| CU-08 | Consultar citas | Paciente, Médico, Admin | Cumplido (Admin por API) |
| CU-09 | Cambiar estado de cita | Médico, Admin (Paciente solo cancela) | Cumplido |
| CU-10 | Estimar gravedad y duración | Médico, Admin | Cumplido (IA real NO VERIFICADA) |
| CU-11 | Consultar posición en la sala de espera | Paciente | Cumplido |
| CU-12 | Gestionar sala de espera | Médico | Cumplido |
| CU-13 | Gestionar usuarios y roles | Admin | Parcial (sin cambio de rol posterior al alta) |
| CU-14 | Gestionar médicos, especialidades y horarios | Admin | Parcial (catálogo de especialidades fijo) |

---

## 11. Código nuevo o modificado

Se pegan sin cambios los 118 archivos nuevos o modificados del árbol final (49 nuevos y 69 modificados), en orden: `pom.xml`, código Java de producción, recursos, pruebas, colección Bruno, frontend y archivos raíz. Se omite `frontend/package-lock.json` (modificado por `npm install`; archivo generado). Los archivos movidos de `componentes/` y `paginas/` aparecen como NUEVOS en su ruta final porque el diff se generó sin detección de renombres. Los 21 borrados se listan en las secciones 2 y 7.4 y aparecen en `cambios_finales.patch`.

### 11.1 `backend/pom.xml` (MODIFICADO)

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.2</version>
        <relativePath/>
    </parent>

    <groupId>com.saludoax</groupId>
    <artifactId>backend</artifactId>
    <version>0.1.0</version>
    <name>saludoax-backend</name>
    <description>Backend de saludOax - gestion de citas medicas con estimacion por IA</description>

    <properties>
        <java.version>21</java.version>
        <jjwt.version>0.12.5</jjwt.version>
        <testcontainers.version>1.21.3</testcontainers.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-mail</artifactId>
        </dependency>

        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>

        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-mysql</artifactId>
        </dependency>

        <!-- JWT -->
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
            <version>${jjwt.version}</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-testcontainers</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>mysql</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.jacoco</groupId>
                <artifactId>jacoco-maven-plugin</artifactId>
                <version>0.8.12</version>
                <executions>
                    <execution>
                        <id>preparar-agente</id>
                        <goals>
                            <goal>prepare-agent</goal>
                        </goals>
                    </execution>
                    <execution>
                        <id>reporte</id>
                        <phase>test</phase>
                        <goals>
                            <goal>report</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

### 11.2 `backend/src/main/java/com/saludoax/backend/BackendApplication.java` (MODIFICADO)

```java
package com.saludoax.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }
}
```

### 11.3 `backend/src/main/java/com/saludoax/backend/config/LimpiezaTokensTarea.java` (NUEVO)

```java
package com.saludoax.backend.config;

import com.saludoax.backend.repository.PasswordResetTokenRepository;
import com.saludoax.backend.repository.TokenBlacklistRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class LimpiezaTokensTarea {

    private static final Logger log = LoggerFactory.getLogger(LimpiezaTokensTarea.class);

    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    public LimpiezaTokensTarea(TokenBlacklistRepository tokenBlacklistRepository,
                               PasswordResetTokenRepository passwordResetTokenRepository) {
        this.tokenBlacklistRepository = tokenBlacklistRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    @Scheduled(cron = "${app.limpieza-tokens.cron:0 0 3 * * *}")
    @Transactional
    public void limpiarExpirados() {
        LocalDateTime ahora = LocalDateTime.now();
        int listaNegra = tokenBlacklistRepository.eliminarExpirados(ahora);
        int recuperacion = passwordResetTokenRepository.eliminarExpirados(ahora);
        log.info("Limpieza de tokens expirados: {} de lista negra, {} de recuperacion", listaNegra, recuperacion);
    }
}
```

### 11.4 `backend/src/main/java/com/saludoax/backend/config/SecurityConfig.java` (MODIFICADO)

```java
package com.saludoax.backend.config;

import com.saludoax.backend.security.CustomUserDetailsService;
import com.saludoax.backend.security.JwtAuthFilter;
import com.saludoax.backend.security.RespuestaSeguridadJson;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthFilter jwtAuthFilter;
    private final RespuestaSeguridadJson respuestaSeguridadJson;

    public SecurityConfig(CustomUserDetailsService userDetailsService, JwtAuthFilter jwtAuthFilter,
                          RespuestaSeguridadJson respuestaSeguridadJson) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthFilter = jwtAuthFilter;
        this.respuestaSeguridadJson = respuestaSeguridadJson;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://127.0.0.1:5173",
                "https://saludoax.me", "https://www.saludoax.me"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setExposedHeaders(List.of("Authorization"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(respuestaSeguridadJson)
                .accessDeniedHandler(respuestaSeguridadJson)
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

### 11.5 `backend/src/main/java/com/saludoax/backend/controller/AuthController.java` (MODIFICADO)

```java
package com.saludoax.backend.controller;

import com.saludoax.backend.dto.AuthResponse;
import com.saludoax.backend.dto.LoginRequest;
import com.saludoax.backend.dto.RecuperarRequest;
import com.saludoax.backend.dto.RegisterRequest;
import com.saludoax.backend.dto.RestablecerRequest;
import com.saludoax.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final String MENSAJE_RECUPERACION =
            "Si el correo esta registrado, recibiras un enlace para restablecer tu contrasena";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String bearerToken) {
        authService.logout(bearerToken);
        return ResponseEntity.ok(Map.of("mensaje", "Sesion cerrada"));
    }

    @PostMapping("/recuperar")
    public ResponseEntity<Map<String, String>> recuperar(@Valid @RequestBody RecuperarRequest request) {
        authService.solicitarRecuperacion(request.getEmail());
        return ResponseEntity.ok(Map.of("mensaje", MENSAJE_RECUPERACION));
    }

    @PostMapping("/restablecer")
    public ResponseEntity<Map<String, String>> restablecer(@Valid @RequestBody RestablecerRequest request) {
        authService.restablecerPassword(request.getToken(), request.getNuevaPassword());
        return ResponseEntity.ok(Map.of("mensaje", "Contrasena restablecida"));
    }
}
```

### 11.6 `backend/src/main/java/com/saludoax/backend/controller/CitaController.java` (MODIFICADO)

```java
package com.saludoax.backend.controller;

import com.saludoax.backend.dto.CambioEstadoRequest;
import com.saludoax.backend.dto.CitaDTO;
import com.saludoax.backend.dto.ConfirmacionEstimacionRequest;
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
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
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
    public ResponseEntity<CitaDTO> cambiarEstado(@PathVariable Long id,
                                                 @Valid @RequestBody CambioEstadoRequest request,
                                                 Authentication authentication) {
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        return ResponseEntity.ok(citaService.cambiarEstado(id, request.getEstado(), roles));
    }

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

    @PutMapping("/{id}/estimacion/confirmacion")
    @PreAuthorize("hasRole('ADMIN') or @citaService.esMedicoDeLaCita(#id, authentication.name)")
    public ResponseEntity<EstimacionDTO> confirmarEstimacion(@PathVariable Long id,
                                                             @Valid @RequestBody ConfirmacionEstimacionRequest request,
                                                             Authentication authentication) {
        return ResponseEntity.ok(estimacionService.confirmar(id, request, authentication.getName()));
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

### 11.7 `backend/src/main/java/com/saludoax/backend/controller/MedicoController.java` (MODIFICADO)

```java
package com.saludoax.backend.controller;

import com.saludoax.backend.dto.FranjaDisponibleDTO;
import com.saludoax.backend.dto.MedicoDTO;
import com.saludoax.backend.dto.PageResponse;
import com.saludoax.backend.dto.TurnoSalaEsperaDTO;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.UsuarioRepository;
import com.saludoax.backend.service.CitaService;
import com.saludoax.backend.service.MedicoService;
import com.saludoax.backend.service.SalaEsperaService;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/medicos")
public class MedicoController {

    private final MedicoService medicoService;
    private final SalaEsperaService salaEsperaService;
    private final UsuarioRepository usuarioRepository;
    private final CitaService citaService;

    public MedicoController(MedicoService medicoService, SalaEsperaService salaEsperaService,
                            UsuarioRepository usuarioRepository, CitaService citaService) {
        this.medicoService = medicoService;
        this.salaEsperaService = salaEsperaService;
        this.usuarioRepository = usuarioRepository;
        this.citaService = citaService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MEDICO','PACIENTE')")
    public ResponseEntity<PageResponse<MedicoDTO>> listar(
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Long especialidadId,
            Pageable pageable) {
        return ResponseEntity.ok(new PageResponse<>(medicoService.listar(busqueda, especialidadId, pageable)));
    }

    @GetMapping("/mi-perfil")
    @PreAuthorize("hasRole('MEDICO')")
    public ResponseEntity<MedicoDTO> miPerfil(Authentication auth) {
        Usuario usuario = usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        return ResponseEntity.ok(medicoService.obtenerPorUsuarioId(usuario.getId()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MEDICO','PACIENTE')")
    public ResponseEntity<MedicoDTO> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(medicoService.obtener(id));
    }

    @GetMapping("/{id}/disponibilidad")
    @PreAuthorize("hasAnyRole('ADMIN','MEDICO','PACIENTE')")
    public ResponseEntity<List<FranjaDisponibleDTO>> disponibilidad(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(citaService.disponibilidad(id, fecha));
    }

    @GetMapping("/{id}/sala-espera")
    @PreAuthorize("hasRole('ADMIN') or @medicoService.esPropietario(#id, authentication.name)")
    public ResponseEntity<List<TurnoSalaEsperaDTO>> salaEspera(@PathVariable Long id) {
        return ResponseEntity.ok(salaEsperaService.listarPorMedico(id));
    }
}
```

### 11.8 `backend/src/main/java/com/saludoax/backend/controller/PacienteController.java` (MODIFICADO)

```java
package com.saludoax.backend.controller;

import com.saludoax.backend.dto.PageResponse;
import com.saludoax.backend.dto.PacienteDTO;
import com.saludoax.backend.dto.TurnoResponseDTO;
import com.saludoax.backend.dto.UltimosVitalesDTO;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.UsuarioRepository;
import com.saludoax.backend.service.PacienteService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pacientes")
public class PacienteController {

    private final PacienteService pacienteService;
    private final UsuarioRepository usuarioRepository;

    public PacienteController(PacienteService pacienteService, UsuarioRepository usuarioRepository) {
        this.pacienteService = pacienteService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<PacienteDTO>> listar(
            @RequestParam(required = false) String nombre,
            Pageable pageable) {
        return ResponseEntity.ok(new PageResponse<>(pacienteService.listar(nombre, pageable)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @pacienteService.esPropietario(#id, authentication.name) "
            + "or (hasRole('MEDICO') and @pacienteService.esPacienteDeMedico(#id, authentication.name))")
    public ResponseEntity<PacienteDTO> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(pacienteService.obtener(id));
    }

    @GetMapping("/mi-perfil")
    @PreAuthorize("hasRole('PACIENTE')")
    public ResponseEntity<PacienteDTO> miPerfil(Authentication auth) {
        Usuario usuario = usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        return ResponseEntity.ok(pacienteService.buscarPorUsuarioId(usuario.getId()));
    }

    @GetMapping("/mi-turno")
    @PreAuthorize("hasRole('PACIENTE')")
    public ResponseEntity<TurnoResponseDTO> miTurno(Authentication auth) {
        Usuario usuario = usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        return ResponseEntity.ok(pacienteService.obtenerMiTurno(usuario.getId()));
    }

    @GetMapping("/ultimos-vitales")
    @PreAuthorize("hasRole('PACIENTE')")
    public ResponseEntity<UltimosVitalesDTO> ultimosVitales(Authentication auth) {
        Usuario usuario = usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        return ResponseEntity.ok(pacienteService.obtenerUltimosVitales(usuario.getId()));
    }

    @PostMapping
    @PreAuthorize("hasRole('PACIENTE')")
    public ResponseEntity<PacienteDTO> crear(@Valid @RequestBody PacienteDTO dto, Authentication auth) {
        PacienteDTO creado = pacienteService.crear(auth.getName(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @pacienteService.esPropietario(#id, authentication.name)")
    public ResponseEntity<PacienteDTO> actualizar(@PathVariable Long id, @Valid @RequestBody PacienteDTO dto) {
        return ResponseEntity.ok(pacienteService.actualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        pacienteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
```

### 11.9 `backend/src/main/java/com/saludoax/backend/dto/ActualizarMedicoRequest.java` (MODIFICADO)

```java
package com.saludoax.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public class ActualizarMedicoRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(message = "El email es obligatorio")
    @Email
    private String email;

    @Pattern(regexp = "^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$",
             message = "La contraseña debe tener al menos 8 caracteres, una mayúscula, un número y un carácter especial")
    private String password;

    @NotBlank(message = "La cédula es obligatoria")
    private String cedula;

    @NotBlank(message = "El consultorio es obligatorio")
    private String consultorio;

    private List<Long> especialidades;
    @Valid
    private List<HorarioInputDTO> horarios;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }

    public void setPassword(String password) {
        this.password = password == null || password.isBlank() ? null : password;
    }

    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }

    public String getConsultorio() { return consultorio; }
    public void setConsultorio(String consultorio) { this.consultorio = consultorio; }

    public List<Long> getEspecialidades() { return especialidades; }
    public void setEspecialidades(List<Long> especialidades) { this.especialidades = especialidades; }

    public List<HorarioInputDTO> getHorarios() { return horarios; }
    public void setHorarios(List<HorarioInputDTO> horarios) { this.horarios = horarios; }
}
```

### 11.10 `backend/src/main/java/com/saludoax/backend/dto/CambioEstadoRequest.java` (NUEVO)

```java
package com.saludoax.backend.dto;

import com.saludoax.backend.model.EstadoCita;
import jakarta.validation.constraints.NotNull;

public class CambioEstadoRequest {

    @NotNull(message = "El estado es obligatorio")
    private EstadoCita estado;

    public CambioEstadoRequest() {}

    public CambioEstadoRequest(EstadoCita estado) {
        this.estado = estado;
    }

    public EstadoCita getEstado() { return estado; }
    public void setEstado(EstadoCita estado) { this.estado = estado; }
}
```

### 11.11 `backend/src/main/java/com/saludoax/backend/dto/CitaDTO.java` (MODIFICADO)

```java
package com.saludoax.backend.dto;

import com.saludoax.backend.dto.validacion.PesoValido;
import com.saludoax.backend.dto.validacion.PresionDiastolicaValida;
import com.saludoax.backend.dto.validacion.PresionSistolicaValida;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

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

    @Size(max = 500, message = "El motivo de consulta no puede superar 500 caracteres")
    private String contextoSalud;

    private String gravedad;
    private Integer tiempoEstimadoMin;
    private String gravedadSugerida;
    private Integer tiempoSugeridoMin;
    private String origen;
    private Boolean confirmada;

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

    public String getGravedad() { return gravedad; }
    public void setGravedad(String gravedad) { this.gravedad = gravedad; }

    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public void setTiempoEstimadoMin(Integer tiempoEstimadoMin) { this.tiempoEstimadoMin = tiempoEstimadoMin; }

    public String getGravedadSugerida() { return gravedadSugerida; }
    public void setGravedadSugerida(String gravedadSugerida) { this.gravedadSugerida = gravedadSugerida; }

    public Integer getTiempoSugeridoMin() { return tiempoSugeridoMin; }
    public void setTiempoSugeridoMin(Integer tiempoSugeridoMin) { this.tiempoSugeridoMin = tiempoSugeridoMin; }

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }

    public Boolean getConfirmada() { return confirmada; }
    public void setConfirmada(Boolean confirmada) { this.confirmada = confirmada; }
}
```

### 11.12 `backend/src/main/java/com/saludoax/backend/dto/ConfirmacionEstimacionRequest.java` (NUEVO)

```java
package com.saludoax.backend.dto;

import com.saludoax.backend.model.Gravedad;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ConfirmacionEstimacionRequest {

    @NotNull(message = "La gravedad es obligatoria")
    private Gravedad gravedad;

    @NotNull(message = "El tiempo estimado es obligatorio")
    @Min(value = 1, message = "El tiempo estimado debe estar entre 1 y 240 minutos")
    @Max(value = 240, message = "El tiempo estimado debe estar entre 1 y 240 minutos")
    private Integer tiempoEstimadoMin;

    public ConfirmacionEstimacionRequest() {}

    public ConfirmacionEstimacionRequest(Gravedad gravedad, Integer tiempoEstimadoMin) {
        this.gravedad = gravedad;
        this.tiempoEstimadoMin = tiempoEstimadoMin;
    }

    public Gravedad getGravedad() { return gravedad; }
    public void setGravedad(Gravedad gravedad) { this.gravedad = gravedad; }

    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public void setTiempoEstimadoMin(Integer tiempoEstimadoMin) { this.tiempoEstimadoMin = tiempoEstimadoMin; }
}
```

### 11.13 `backend/src/main/java/com/saludoax/backend/dto/CrearMedicoRequest.java` (MODIFICADO)

```java
package com.saludoax.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public class CrearMedicoRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(message = "El email es obligatorio")
    @Email
    private String email;

    @NotBlank(message = "La contraseña inicial es obligatoria")
    @Pattern(regexp = "^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$",
             message = "La contraseña debe tener al menos 8 caracteres, una mayúscula, un número y un carácter especial")
    private String password;

    @NotBlank(message = "La cédula es obligatoria")
    private String cedula;

    @NotBlank(message = "El consultorio es obligatorio")
    private String consultorio;

    private List<Long> especialidades;
    @Valid
    private List<HorarioInputDTO> horarios;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }

    public String getConsultorio() { return consultorio; }
    public void setConsultorio(String consultorio) { this.consultorio = consultorio; }

    public List<Long> getEspecialidades() { return especialidades; }
    public void setEspecialidades(List<Long> especialidades) { this.especialidades = especialidades; }

    public List<HorarioInputDTO> getHorarios() { return horarios; }
    public void setHorarios(List<HorarioInputDTO> horarios) { this.horarios = horarios; }
}
```

### 11.14 `backend/src/main/java/com/saludoax/backend/dto/EstimacionDTO.java` (MODIFICADO)

```java
package com.saludoax.backend.dto;

import java.time.LocalDateTime;

public class EstimacionDTO {

    private Long id;
    private Long citaId;
    private String gravedad;
    private Integer tiempoEstimadoMin;
    private String gravedadSugerida;
    private Integer tiempoSugeridoMin;
    private String origen;
    private boolean confirmada;
    private Long confirmadaPorMedicoId;
    private LocalDateTime confirmadaEn;
    private LocalDateTime creadoEn;

    public EstimacionDTO() {}

    public EstimacionDTO(Long id, Long citaId, String gravedad, Integer tiempoEstimadoMin,
                         String gravedadSugerida, Integer tiempoSugeridoMin, String origen,
                         boolean confirmada, Long confirmadaPorMedicoId, LocalDateTime confirmadaEn,
                         LocalDateTime creadoEn) {
        this.id = id;
        this.citaId = citaId;
        this.gravedad = gravedad;
        this.tiempoEstimadoMin = tiempoEstimadoMin;
        this.gravedadSugerida = gravedadSugerida;
        this.tiempoSugeridoMin = tiempoSugeridoMin;
        this.origen = origen;
        this.confirmada = confirmada;
        this.confirmadaPorMedicoId = confirmadaPorMedicoId;
        this.confirmadaEn = confirmadaEn;
        this.creadoEn = creadoEn;
    }

    public Long getId() { return id; }
    public Long getCitaId() { return citaId; }
    public String getGravedad() { return gravedad; }
    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public String getGravedadSugerida() { return gravedadSugerida; }
    public Integer getTiempoSugeridoMin() { return tiempoSugeridoMin; }
    public String getOrigen() { return origen; }
    public boolean isConfirmada() { return confirmada; }
    public Long getConfirmadaPorMedicoId() { return confirmadaPorMedicoId; }
    public LocalDateTime getConfirmadaEn() { return confirmadaEn; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
```

### 11.15 `backend/src/main/java/com/saludoax/backend/dto/EstimacionResultado.java` (MODIFICADO)

```java
package com.saludoax.backend.dto;

import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;

public class EstimacionResultado {

    private final Gravedad gravedad;
    private final Integer tiempoEstimadoMin;
    private final OrigenEstimacion origen;

    public EstimacionResultado(Gravedad gravedad, Integer tiempoEstimadoMin, OrigenEstimacion origen) {
        this.gravedad = gravedad;
        this.tiempoEstimadoMin = tiempoEstimadoMin;
        this.origen = origen;
    }

    public Gravedad getGravedad() { return gravedad; }
    public Integer getTiempoEstimadoMin() { return tiempoEstimadoMin; }
    public OrigenEstimacion getOrigen() { return origen; }
}
```

### 11.16 `backend/src/main/java/com/saludoax/backend/dto/FranjaDisponibleDTO.java` (NUEVO)

```java
package com.saludoax.backend.dto;

public class FranjaDisponibleDTO {

    private final String hora;
    private final boolean disponible;

    public FranjaDisponibleDTO(String hora, boolean disponible) {
        this.hora = hora;
        this.disponible = disponible;
    }

    public String getHora() { return hora; }
    public boolean isDisponible() { return disponible; }
}
```

### 11.17 `backend/src/main/java/com/saludoax/backend/dto/HorarioInputDTO.java` (MODIFICADO)

```java
package com.saludoax.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class HorarioInputDTO {

    @NotBlank(message = "El dia de la semana es obligatorio")
    @Pattern(regexp = "LUNES|MARTES|MIERCOLES|JUEVES|VIERNES|SABADO|DOMINGO",
             message = "El dia de la semana no es valido")
    private String diaSemana;

    @NotBlank(message = "La hora de inicio es obligatoria")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?$", message = "La hora de inicio debe tener formato HH:mm")
    private String horaInicio;

    @NotBlank(message = "La hora de fin es obligatoria")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?$", message = "La hora de fin debe tener formato HH:mm")
    private String horaFin;

    public HorarioInputDTO() {}

    public HorarioInputDTO(String diaSemana, String horaInicio, String horaFin) {
        this.diaSemana = diaSemana;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    public String getDiaSemana() { return diaSemana; }
    public void setDiaSemana(String diaSemana) { this.diaSemana = diaSemana; }

    public String getHoraInicio() { return horaInicio; }
    public void setHoraInicio(String horaInicio) { this.horaInicio = horaInicio; }

    public String getHoraFin() { return horaFin; }
    public void setHoraFin(String horaFin) { this.horaFin = horaFin; }
}
```

### 11.18 `backend/src/main/java/com/saludoax/backend/exception/ConflictoException.java` (NUEVO)

```java
package com.saludoax.backend.exception;

public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
```

### 11.19 `backend/src/main/java/com/saludoax/backend/exception/GlobalExceptionHandler.java` (MODIFICADO)

```java
package com.saludoax.backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(err ->
                errores.put(err.getField(), err.getDefaultMessage()));

        return respuesta(HttpStatus.UNPROCESSABLE_ENTITY, "Error de validacion", errores);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, ex.getMessage(), null);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingRequestHeaderException.class,
            MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, Object>> handleSolicitudInvalida(Exception ex) {
        return respuesta(HttpStatus.BAD_REQUEST, "Solicitud invalida o incompleta", null);
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<Map<String, Object>> handleConflicto(ConflictoException ex) {
        return respuesta(HttpStatus.CONFLICT, ex.getMessage(), null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleIntegridad(DataIntegrityViolationException ex) {
        log.warn("Violacion de integridad: {}", ex.getMostSpecificCause().getMessage());
        return respuesta(HttpStatus.CONFLICT, "La operacion viola una restriccion de integridad", null);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException ex) {
        return respuesta(HttpStatus.UNAUTHORIZED, "Credenciales invalidas", null);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<Map<String, Object>> handleCuentaDesactivada(DisabledException ex) {
        return respuesta(HttpStatus.FORBIDDEN, "Cuenta desactivada", null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        return respuesta(HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta accion", null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResourceFound(NoResourceFoundException ex) {
        return respuesta(HttpStatus.NOT_FOUND, "Recurso no encontrado", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        log.error("Excepcion no manejada", ex);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", null);
    }

    private ResponseEntity<Map<String, Object>> respuesta(HttpStatus status, String mensaje, Object detalle) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("mensaje", mensaje);
        if (detalle != null) body.put("detalle", detalle);
        return ResponseEntity.status(status).body(body);
    }
}
```

### 11.20 `backend/src/main/java/com/saludoax/backend/model/Estimacion.java` (MODIFICADO)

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

    @Enumerated(EnumType.STRING)
    @Column(name = "gravedad_sugerida", length = 20)
    private Gravedad gravedadSugerida;

    @Column(name = "tiempo_sugerido_min")
    private Integer tiempoSugeridoMin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OrigenEstimacion origen = OrigenEstimacion.RESPALDO;

    @Column(nullable = false)
    private Boolean confirmada = false;

    @Column(name = "confirmada_por_medico_id")
    private Long confirmadaPorMedicoId;

    @Column(name = "confirmada_en")
    private LocalDateTime confirmadaEn;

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

    public Gravedad getGravedadSugerida() { return gravedadSugerida; }
    public void setGravedadSugerida(Gravedad gravedadSugerida) { this.gravedadSugerida = gravedadSugerida; }

    public Integer getTiempoSugeridoMin() { return tiempoSugeridoMin; }
    public void setTiempoSugeridoMin(Integer tiempoSugeridoMin) { this.tiempoSugeridoMin = tiempoSugeridoMin; }

    public OrigenEstimacion getOrigen() { return origen; }
    public void setOrigen(OrigenEstimacion origen) { this.origen = origen; }

    public Boolean getConfirmada() { return confirmada; }
    public void setConfirmada(Boolean confirmada) { this.confirmada = confirmada; }

    public Long getConfirmadaPorMedicoId() { return confirmadaPorMedicoId; }
    public void setConfirmadaPorMedicoId(Long confirmadaPorMedicoId) { this.confirmadaPorMedicoId = confirmadaPorMedicoId; }

    public LocalDateTime getConfirmadaEn() { return confirmadaEn; }
    public void setConfirmadaEn(LocalDateTime confirmadaEn) { this.confirmadaEn = confirmadaEn; }

    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
}
```

### 11.21 `backend/src/main/java/com/saludoax/backend/model/Medico.java` (MODIFICADO)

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

    @Column(length = 20, unique = true)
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

### 11.22 `backend/src/main/java/com/saludoax/backend/model/OrigenEstimacion.java` (NUEVO)

```java
package com.saludoax.backend.model;

public enum OrigenEstimacion {
    IA,
    RESPALDO
}
```

### 11.23 `backend/src/main/java/com/saludoax/backend/repository/CitaRepository.java` (MODIFICADO)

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

    boolean existsByMedicoIdAndFechaHoraAndEstadoNot(Long medicoId, LocalDateTime fechaHora, EstadoCita estado);

    List<Cita> findByMedicoIdAndFechaHoraBetweenAndEstadoNot(Long medicoId, LocalDateTime desde,
                                                              LocalDateTime hasta, EstadoCita estado);

    boolean existsByPacienteIdAndMedicoUsuarioEmail(Long pacienteId, String email);

    boolean existsByPacienteId(Long pacienteId);

    @Query("SELECT c FROM Cita c JOIN FETCH c.paciente WHERE c.id = :id")
    Optional<Cita> findByIdConPaciente(@Param("id") Long id);
}
```

### 11.24 `backend/src/main/java/com/saludoax/backend/repository/EstimacionRepository.java` (MODIFICADO)

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.Estimacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EstimacionRepository extends JpaRepository<Estimacion, Long> {

    Optional<Estimacion> findByCitaId(Long citaId);

    List<Estimacion> findByCitaIdIn(Collection<Long> citaIds);
}
```

### 11.25 `backend/src/main/java/com/saludoax/backend/repository/HorarioMedicoRepository.java` (MODIFICADO)

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.HorarioMedico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HorarioMedicoRepository extends JpaRepository<HorarioMedico, Long> {

    List<HorarioMedico> findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(Long medicoId, String diaSemana);
}
```

### 11.26 `backend/src/main/java/com/saludoax/backend/repository/MedicoRepository.java` (MODIFICADO)

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.Medico;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MedicoRepository extends JpaRepository<Medico, Long> {
    Optional<Medico> findByUsuarioId(Long usuarioId);

    Optional<Medico> findByUsuarioEmail(String email);

    boolean existsByIdAndUsuarioEmail(Long id, String email);

    boolean existsByCedula(String cedula);

    boolean existsByCedulaAndIdNot(String cedula, Long id);

    @Query("SELECT m FROM Medico m WHERE " +
           "(:busqueda IS NULL OR m.nombre LIKE %:busqueda% OR m.cedula LIKE %:busqueda%) AND " +
           "(:especialidadId IS NULL OR EXISTS (SELECT 1 FROM m.especialidades e WHERE e.id = :especialidadId))")
    Page<Medico> buscarMedicos(@Param("busqueda") String busqueda,
                               @Param("especialidadId") Long especialidadId,
                               Pageable pageable);
}
```

### 11.27 `backend/src/main/java/com/saludoax/backend/repository/PasswordResetTokenRepository.java` (MODIFICADO)

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE PasswordResetToken t SET t.usado = true WHERE t.id = ?1 AND t.usado = false")
    int marcarUsado(Long id);

    @Modifying
    @Query("UPDATE PasswordResetToken t SET t.usado = true WHERE t.usuarioId = ?1 AND t.usado = false")
    int invalidarPendientes(Long usuarioId);

    @Modifying
    @Query("DELETE FROM PasswordResetToken t WHERE t.expiraEn < ?1")
    int eliminarExpirados(LocalDateTime limite);
}
```

### 11.28 `backend/src/main/java/com/saludoax/backend/repository/TokenBlacklistRepository.java` (MODIFICADO)

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.TokenBlacklist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;

public interface TokenBlacklistRepository extends JpaRepository<TokenBlacklist, Long> {

    boolean existsByTokenJti(String tokenJti);

    @Modifying
    @Query("DELETE FROM TokenBlacklist t WHERE t.fechaExpiracion < ?1")
    int eliminarExpirados(LocalDateTime limite);
}
```

### 11.29 `backend/src/main/java/com/saludoax/backend/repository/TurnoSalaEsperaProjection.java` (MODIFICADO)

```java
package com.saludoax.backend.repository;

import java.time.LocalDateTime;

public interface TurnoSalaEsperaProjection {
    Long getCitaId();
    String getPacienteNombre();
    String getEstado();
    String getGravedad();
    Integer getPosicion();
    Integer getMinutosEsperaEstimados();
    LocalDateTime getHoraLlegada();
}
```

### 11.30 `backend/src/main/java/com/saludoax/backend/repository/TurnoSalaEsperaRepository.java` (MODIFICADO)

```java
package com.saludoax.backend.repository;

import com.saludoax.backend.model.EstadoTurno;
import com.saludoax.backend.model.TurnoSalaEspera;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TurnoSalaEsperaRepository extends JpaRepository<TurnoSalaEspera, Long> {

    Optional<TurnoSalaEspera> findByCitaId(Long citaId);

    boolean existsByCitaMedicoIdAndEstado(Long medicoId, EstadoTurno estado);

    String ORDEN_TRIAGE =
            "CASE e.gravedad WHEN 'URGENTE' THEN 0 WHEN 'MODERADA' THEN 1 WHEN 'LEVE' THEN 2 ELSE 3 END, t.hora_llegada";

    String SELECT_TURNOS_CON_TRIAGE =
            "SELECT t.cita_id AS citaId, p.nombre AS pacienteNombre, " +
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

### 11.31 `backend/src/main/java/com/saludoax/backend/security/CustomUserDetailsService.java` (MODIFICADO)

```java
package com.saludoax.backend.security;

import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.UsuarioRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));

        return new SaludoaxUserDetails(
                usuario.getEmail(),
                usuario.getPasswordHash(),
                Boolean.TRUE.equals(usuario.getActivo()),
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().getNombre())),
                usuario.getId(),
                usuario.getPasswordChangedAt()
        );
    }
}
```

### 11.32 `backend/src/main/java/com/saludoax/backend/security/JwtAuthFilter.java` (MODIFICADO)

```java
package com.saludoax.backend.security;

import com.saludoax.backend.repository.TokenBlacklistRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.ZoneId;
import java.util.Date;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final TokenBlacklistRepository tokenBlacklistRepository;

    public JwtAuthFilter(JwtUtil jwtUtil,
                         CustomUserDetailsService userDetailsService,
                         TokenBlacklistRepository tokenBlacklistRepository) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
        this.tokenBlacklistRepository = tokenBlacklistRepository;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        try {
            String email = jwtUtil.extractEmail(token);
            String jti = jwtUtil.extractJti(token);

            if (jti != null && tokenBlacklistRepository.existsByTokenJti(jti)) {
                filterChain.doFilter(request, response);
                return;
            }

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(email);

                if (userDetails instanceof SaludoaxUserDetails detalles
                        && detalles.isEnabled()
                        && jwtUtil.isTokenValid(token, email)
                        && issuedAfterPasswordChange(token, detalles)) {

                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception e) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private boolean issuedAfterPasswordChange(String token, SaludoaxUserDetails detalles) {
        Date iat = jwtUtil.extractIssuedAt(token);
        if (iat == null || detalles.getPasswordChangedAt() == null) return true;
        Date passwordChangedAt = Date.from(
                detalles.getPasswordChangedAt().atZone(ZoneId.systemDefault()).toInstant());
        return !iat.before(passwordChangedAt);
    }
}
```

### 11.33 `backend/src/main/java/com/saludoax/backend/security/RespuestaSeguridadJson.java` (NUEVO)

```java
package com.saludoax.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class RespuestaSeguridadJson implements AuthenticationEntryPoint, AccessDeniedHandler {

    public static final String MENSAJE_NO_AUTENTICADO = "Debes iniciar sesion para acceder a este recurso";
    public static final String MENSAJE_SIN_PERMISO = "No tienes permiso para realizar esta accion";

    private final ObjectMapper objectMapper;

    public RespuestaSeguridadJson(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        escribir(response, HttpStatus.UNAUTHORIZED, MENSAJE_NO_AUTENTICADO);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        escribir(response, HttpStatus.FORBIDDEN, MENSAJE_SIN_PERMISO);
    }

    private void escribir(HttpServletResponse response, HttpStatus estado, String mensaje) throws IOException {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("timestamp", LocalDateTime.now().toString());
        cuerpo.put("status", estado.value());
        cuerpo.put("error", estado.getReasonPhrase());
        cuerpo.put("mensaje", mensaje);
        response.setStatus(estado.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), cuerpo);
    }
}
```

### 11.34 `backend/src/main/java/com/saludoax/backend/security/SaludoaxUserDetails.java` (MODIFICADO)

```java
package com.saludoax.backend.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.time.LocalDateTime;
import java.util.Collection;

public class SaludoaxUserDetails extends User {

    private final Long usuarioId;
    private final LocalDateTime passwordChangedAt;

    public SaludoaxUserDetails(String username,
                               String password,
                               boolean habilitado,
                               Collection<? extends GrantedAuthority> authorities,
                               Long usuarioId,
                               LocalDateTime passwordChangedAt) {
        super(username, password, habilitado, true, true, true, authorities);
        this.usuarioId = usuarioId;
        this.passwordChangedAt = passwordChangedAt;
    }

    public Long getUsuarioId() { return usuarioId; }
    public LocalDateTime getPasswordChangedAt() { return passwordChangedAt; }
}
```

### 11.35 `backend/src/main/java/com/saludoax/backend/service/AdminService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.*;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.*;
import com.saludoax.backend.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;

@Service
public class AdminService {

    private static final String ESPECIALIDAD_DEFAULT = "Medicina General";

    private final UsuarioRepository usuarioRepository;
    private final MedicoRepository medicoRepository;
    private final PacienteRepository pacienteRepository;
    private final RolRepository rolRepository;
    private final EspecialidadRepository especialidadRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UsuarioRepository usuarioRepository, MedicoRepository medicoRepository,
                        PacienteRepository pacienteRepository, RolRepository rolRepository,
                        EspecialidadRepository especialidadRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.medicoRepository = medicoRepository;
        this.pacienteRepository = pacienteRepository;
        this.rolRepository = rolRepository;
        this.especialidadRepository = especialidadRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Page<UsuarioAdminDTO> listarUsuarios(String busqueda, String rol, Boolean activo, Pageable pageable) {
        return usuarioRepository.buscarUsuarios(busqueda, rol, activo, pageable)
                .map(u -> new UsuarioAdminDTO(u.getId(), u.getEmail(), u.getNombre(),
                        u.getRol().getNombre(), u.getActivo()));
    }

    @Transactional
    public UsuarioAdminDTO crearUsuario(CrearUsuarioRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }

        Rol rol = rolRepository.findByNombre(request.getRol())
                .orElseThrow(() -> new IllegalArgumentException("Rol inválido: " + request.getRol()));
        String cedula = normalizar(request.getCedula());
        if ("MEDICO".equals(request.getRol())) {
            validarCedulaLibre(cedula, null);
        }

        Usuario usuario = new Usuario();
        usuario.setEmail(request.getEmail());
        usuario.setNombre(request.getNombre());
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setRol(rol);
        usuarioRepository.save(usuario);

        switch (request.getRol()) {
            case "MEDICO" -> {
                Medico medico = new Medico();
                medico.setUsuario(usuario);
                medico.setNombre(request.getNombre());
                medico.setEspecialidad(ESPECIALIDAD_DEFAULT);
                medico.setCedula(cedula);
                medico.setConsultorio(normalizar(request.getConsultorio()));
                medicoRepository.save(medico);
            }
            case "PACIENTE" -> {
                Paciente paciente = new Paciente();
                paciente.setUsuario(usuario);
                paciente.setNombre(request.getNombre());
                pacienteRepository.save(paciente);
            }
        }

        return new UsuarioAdminDTO(usuario.getId(), usuario.getEmail(), usuario.getNombre(),
                rol.getNombre(), usuario.getActivo());
    }

    @Transactional
    public void desactivarUsuario(Long id, String emailSolicitante) {
        Usuario solicitante = usuarioRepository.findByEmail(emailSolicitante)
                .orElseThrow(() -> new IllegalStateException("Usuario autenticado no encontrado"));
        if (solicitante.getId().equals(id)) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
        medicoRepository.findByUsuarioId(id).ifPresent(m -> m.setDisponible(false));
    }

    @Transactional
    public void reactivarUsuario(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
        medicoRepository.findByUsuarioId(id).ifPresent(m -> m.setDisponible(true));
    }

    @Transactional
    public UsuarioAdminDTO actualizarUsuario(Long id, ActualizarUsuarioRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (!usuario.getEmail().equalsIgnoreCase(request.getEmail())
                && usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }

        usuario.setNombre(request.getNombre());
        usuario.setEmail(request.getEmail());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        usuarioRepository.save(usuario);

        switch (usuario.getRol().getNombre()) {
            case "MEDICO" -> medicoRepository.findByUsuarioId(usuario.getId())
                    .ifPresent(m -> m.setNombre(request.getNombre()));
            case "PACIENTE" -> pacienteRepository.findByUsuarioId(usuario.getId())
                    .ifPresent(p -> p.setNombre(request.getNombre()));
        }

        return new UsuarioAdminDTO(usuario.getId(), usuario.getEmail(), usuario.getNombre(),
                usuario.getRol().getNombre(), usuario.getActivo());
    }

    @Transactional
    public void desactivarMedico(Long medicoId) {
        Medico medico = medicoRepository.findById(medicoId)
                .orElseThrow(() -> new IllegalArgumentException("Médico no encontrado"));
        medico.getUsuario().setActivo(false);
        medico.setDisponible(false);
        usuarioRepository.save(medico.getUsuario());
        medicoRepository.save(medico);
    }

    @Transactional
    public void reactivarMedico(Long medicoId) {
        Medico medico = medicoRepository.findById(medicoId)
                .orElseThrow(() -> new IllegalArgumentException("Médico no encontrado"));
        medico.getUsuario().setActivo(true);
        medico.setDisponible(true);
        usuarioRepository.save(medico.getUsuario());
        medicoRepository.save(medico);
    }

    @Transactional(readOnly = true)
    public Page<MedicoAdminDTO> listarMedicos(String busqueda, Long especialidadId, Pageable pageable) {
        return medicoRepository.buscarMedicos(busqueda, especialidadId, pageable)
                .map(this::toMedicoAdminDTO);
    }

    @Transactional
    public MedicoAdminDTO crearMedico(CrearMedicoRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }

        String cedula = normalizar(request.getCedula());
        validarCedulaLibre(cedula, null);

        Rol rolMedico = rolRepository.findByNombre("MEDICO")
                .orElseThrow(() -> new IllegalStateException("El rol MEDICO no existe"));

        Usuario usuario = new Usuario();
        usuario.setEmail(request.getEmail());
        usuario.setNombre(request.getNombre());
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setRol(rolMedico);
        usuarioRepository.save(usuario);

        Medico medico = new Medico();
        medico.setUsuario(usuario);
        medico.setNombre(request.getNombre());
        medico.setCedula(cedula);
        medico.setConsultorio(request.getConsultorio());

        List<Especialidad> especialidades = request.getEspecialidades() != null
                ? especialidadRepository.findAllById(request.getEspecialidades())
                : List.of();
        medico.getEspecialidades().addAll(especialidades);
        sincronizarEspecialidadPrincipal(medico, especialidades);

        if (request.getHorarios() != null) {
            request.getHorarios().forEach(h -> medico.getHorarios().add(construirHorario(medico, h)));
        }

        medicoRepository.save(medico);
        return toMedicoAdminDTO(medico);
    }

    @Transactional
    public MedicoAdminDTO actualizarMedico(Long id, ActualizarMedicoRequest request) {
        Medico medico = medicoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Médico no encontrado"));

        Usuario usuario = medico.getUsuario();

        if (request.getEmail() != null && !usuario.getEmail().equalsIgnoreCase(request.getEmail())) {
            if (usuarioRepository.existsByEmail(request.getEmail())) {
                throw new IllegalArgumentException("Ya existe un usuario con ese email");
            }
            usuario.setEmail(request.getEmail());
        }
        if (request.getCedula() != null) {
            String cedula = normalizar(request.getCedula());
            validarCedulaLibre(cedula, medico.getId());
            medico.setCedula(cedula);
        }

        if (request.getNombre() != null) {
            medico.setNombre(request.getNombre());
            usuario.setNombre(request.getNombre());
        }
        if (request.getConsultorio() != null) medico.setConsultorio(request.getConsultorio());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        if (request.getEspecialidades() != null) {
            List<Especialidad> especialidades = especialidadRepository.findAllById(request.getEspecialidades());
            medico.getEspecialidades().clear();
            medico.getEspecialidades().addAll(especialidades);
            sincronizarEspecialidadPrincipal(medico, especialidades);
        }

        if (request.getHorarios() != null) {
            medico.getHorarios().clear();
            request.getHorarios().forEach(h -> medico.getHorarios().add(construirHorario(medico, h)));
        }

        usuarioRepository.save(usuario);
        medicoRepository.save(medico);
        return toMedicoAdminDTO(medico);
    }

    private HorarioMedico construirHorario(Medico medico, HorarioInputDTO h) {
        LocalTime inicio = LocalTime.parse(h.getHoraInicio());
        LocalTime fin = LocalTime.parse(h.getHoraFin());
        if (!fin.isAfter(inicio)) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio");
        }
        HorarioMedico hm = new HorarioMedico();
        hm.setMedico(medico);
        hm.setDiaSemana(h.getDiaSemana());
        hm.setHoraInicio(inicio);
        hm.setHoraFin(fin);
        return hm;
    }

    private void validarCedulaLibre(String cedula, Long medicoId) {
        if (cedula == null) return;
        boolean ocupada = medicoId == null
                ? medicoRepository.existsByCedula(cedula)
                : medicoRepository.existsByCedulaAndIdNot(cedula, medicoId);
        if (ocupada) {
            throw new ConflictoException("Ya existe un medico con esa cedula");
        }
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private void sincronizarEspecialidadPrincipal(Medico medico, List<Especialidad> especialidades) {
        medico.setEspecialidad(especialidades == null || especialidades.isEmpty()
                ? ESPECIALIDAD_DEFAULT
                : especialidades.get(0).getNombre());
    }

    private MedicoAdminDTO toMedicoAdminDTO(Medico m) {
        List<EspecialidadSimpleDTO> adicionales = m.getEspecialidades().stream()
                .map(e -> new EspecialidadSimpleDTO(e.getId(), e.getNombre()))
                .toList();

        List<HorarioDTO> horarios = m.getHorarios().stream()
                .map(h -> new HorarioDTO(h.getDiaSemana(),
                        h.getHoraInicio().toString(),
                        h.getHoraFin().toString()))
                .toList();

        return new MedicoAdminDTO(m.getId(), m.getNombre(), m.getUsuario().getEmail(),
                m.getCedula(), m.getConsultorio(), m.getEspecialidad(),
                adicionales, horarios, m.getUsuario().getActivo());
    }
}
```

### 11.36 `backend/src/main/java/com/saludoax/backend/service/AuthService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.AuthResponse;
import com.saludoax.backend.dto.LoginRequest;
import com.saludoax.backend.dto.RegisterRequest;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.model.PasswordResetToken;
import com.saludoax.backend.model.Rol;
import com.saludoax.backend.model.TokenBlacklist;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.PasswordResetTokenRepository;
import com.saludoax.backend.repository.RolRepository;
import com.saludoax.backend.repository.TokenBlacklistRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import com.saludoax.backend.security.JwtUtil;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String ROL_AUTOREGISTRO = "PACIENTE";
    private static final int RESET_TOKEN_BYTES = 32;
    private static final int RESET_TOKEN_TTL_MIN = 15;

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PacienteRepository pacienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UsuarioRepository usuarioRepository,
                       RolRepository rolRepository,
                       PacienteRepository pacienteRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtUtil jwtUtil,
                       TokenBlacklistRepository tokenBlacklistRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       EmailService emailService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.pacienteRepository = pacienteRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.tokenBlacklistRepository = tokenBlacklistRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }

        Rol rol = rolRepository.findByNombre(ROL_AUTOREGISTRO)
                .orElseThrow(() -> new IllegalStateException("El rol " + ROL_AUTOREGISTRO + " no existe en la base de datos"));

        String nombre = deriveNombreDeEmail(request.getEmail());

        Usuario usuario = new Usuario();
        usuario.setEmail(request.getEmail());
        usuario.setNombre(nombre);
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        usuario.setPasswordChangedAt(LocalDateTime.now());
        usuario.setRol(rol);
        usuarioRepository.save(usuario);

        Paciente paciente = new Paciente();
        paciente.setUsuario(usuario);
        paciente.setNombre(nombre);
        pacienteRepository.save(paciente);

        String token = jwtUtil.generateToken(usuario.getEmail(), rol.getNombre());
        return new AuthResponse(token, usuario.getEmail(), rol.getNombre(), usuario.getNombre());
    }

    private String deriveNombreDeEmail(String email) {
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Credenciales invalidas"));

        String token = jwtUtil.generateToken(usuario.getEmail(), usuario.getRol().getNombre());
        return new AuthResponse(token, usuario.getEmail(), usuario.getRol().getNombre(), usuario.getNombre());
    }

    public void logout(String bearerToken) {
        if (bearerToken == null || !bearerToken.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Token no presente");
        }
        String token = bearerToken.substring(7);
        String jti;
        String email;
        Date expiration;
        try {
            jti = jwtUtil.extractJti(token);
            email = jwtUtil.extractEmail(token);
            expiration = jwtUtil.extractExpiration(token);
        } catch (JwtException e) {
            return;
        }

        if (jti == null || tokenBlacklistRepository.existsByTokenJti(jti)) {
            return;
        }

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        LocalDateTime exp = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(expiration.getTime()), ZoneId.systemDefault());

        tokenBlacklistRepository.save(new TokenBlacklist(usuario.getId(), jti, exp));
    }

    @Transactional
    public void solicitarRecuperacion(String email) {
        Optional<Usuario> encontrado = usuarioRepository.findByEmail(email);
        if (encontrado.isEmpty()) {
            log.info("Solicitud de recuperacion para un correo no registrado");
            return;
        }

        Usuario usuario = encontrado.get();
        passwordResetTokenRepository.invalidarPendientes(usuario.getId());
        byte[] bytes = new byte[RESET_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String tokenClaro = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String tokenHash = sha256Hex(tokenClaro);

        PasswordResetToken registro = new PasswordResetToken(
                usuario.getId(),
                tokenHash,
                LocalDateTime.now().plusMinutes(RESET_TOKEN_TTL_MIN));
        passwordResetTokenRepository.save(registro);

        try {
            emailService.enviarCorreoReset(email, tokenClaro);
        } catch (RuntimeException e) {
            log.error("No se pudo enviar el correo de recuperacion para el usuario {}", usuario.getId(), e);
        }
    }

    @Transactional
    public void restablecerPassword(String tokenClaro, String nuevaPassword) {
        String tokenHash = sha256Hex(tokenClaro);
        PasswordResetToken registro = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("Token invalido o expirado"));

        if (Boolean.TRUE.equals(registro.getUsado())
                || registro.getExpiraEn().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Token invalido o expirado");
        }

        int actualizadas = passwordResetTokenRepository.marcarUsado(registro.getId());
        if (actualizadas == 0) {
            throw new IllegalArgumentException("Token invalido o expirado");
        }

        Usuario usuario = usuarioRepository.findById(registro.getUsuarioId())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        usuario.setPasswordHash(passwordEncoder.encode(nuevaPassword));
        usuario.setPasswordChangedAt(LocalDateTime.now());
        usuarioRepository.save(usuario);
    }

    private String sha256Hex(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
```

### 11.37 `backend/src/main/java/com/saludoax/backend/service/CitaService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.CitaDTO;
import com.saludoax.backend.dto.FranjaDisponibleDTO;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.model.HorarioMedico;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import com.saludoax.backend.repository.HorarioMedicoRepository;
import com.saludoax.backend.repository.MedicoRepository;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CitaService {

    public static final int DURACION_FRANJA_MIN = 30;

    public static final String ROL_ADMIN = "ROLE_ADMIN";
    public static final String ROL_MEDICO = "ROLE_MEDICO";
    public static final String ROL_PACIENTE = "ROLE_PACIENTE";

    private static final Map<EstadoCita, Set<EstadoCita>> TRANSICIONES = new EnumMap<>(Map.of(
            EstadoCita.PENDIENTE, Set.of(EstadoCita.CONFIRMADA, EstadoCita.CANCELADA, EstadoCita.ATENDIDA),
            EstadoCita.CONFIRMADA, Set.of(EstadoCita.CANCELADA, EstadoCita.ATENDIDA),
            EstadoCita.CANCELADA, Set.of(),
            EstadoCita.ATENDIDA, Set.of()
    ));

    private static final Map<DayOfWeek, String> DIAS = new EnumMap<>(Map.of(
            DayOfWeek.MONDAY, "LUNES",
            DayOfWeek.TUESDAY, "MARTES",
            DayOfWeek.WEDNESDAY, "MIERCOLES",
            DayOfWeek.THURSDAY, "JUEVES",
            DayOfWeek.FRIDAY, "VIERNES",
            DayOfWeek.SATURDAY, "SABADO",
            DayOfWeek.SUNDAY, "DOMINGO"
    ));

    private final CitaRepository citaRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;
    private final UsuarioRepository usuarioRepository;
    private final HorarioMedicoRepository horarioMedicoRepository;
    private final EstimacionRepository estimacionRepository;
    private final SalaEsperaService salaEsperaService;

    public CitaService(CitaRepository citaRepository, PacienteRepository pacienteRepository,
                       MedicoRepository medicoRepository, UsuarioRepository usuarioRepository,
                       HorarioMedicoRepository horarioMedicoRepository, EstimacionRepository estimacionRepository,
                       SalaEsperaService salaEsperaService) {
        this.citaRepository = citaRepository;
        this.pacienteRepository = pacienteRepository;
        this.medicoRepository = medicoRepository;
        this.usuarioRepository = usuarioRepository;
        this.horarioMedicoRepository = horarioMedicoRepository;
        this.estimacionRepository = estimacionRepository;
        this.salaEsperaService = salaEsperaService;
    }

    public static String diaSemana(LocalDate fecha) {
        return DIAS.get(fecha.getDayOfWeek());
    }

    public Page<CitaDTO> listar(String estado, Pageable pageable) {
        Page<Cita> page = (estado == null || estado.isBlank())
                ? citaRepository.findAll(pageable)
                : citaRepository.findByEstado(EstadoCita.valueOf(estado.toUpperCase()), pageable);
        return convertirPagina(page);
    }

    public Page<CitaDTO> listarPorPaciente(Long pacienteId, Pageable pageable) {
        return convertirPagina(citaRepository.findByPacienteId(pacienteId, pageable));
    }

    public Page<CitaDTO> listarPorMedico(Long medicoId, Pageable pageable) {
        return convertirPagina(citaRepository.findByMedicoId(medicoId, pageable));
    }

    public CitaDTO obtener(Long id) {
        Cita cita = buscarOFallar(id);
        return toDTO(cita, estimacionRepository.findByCitaId(id).orElse(null));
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

        if (!medicoActivo(medico)) {
            throw new IllegalArgumentException("El medico no esta disponible");
        }
        LocalDateTime fechaHora = dto.getFechaHora();
        if (!dentroDeAgenda(medico.getId(), fechaHora)) {
            throw new IllegalArgumentException("Horario fuera de la agenda del medico");
        }
        if (citaRepository.existsByMedicoIdAndFechaHoraAndEstadoNot(medico.getId(), fechaHora, EstadoCita.CANCELADA)) {
            throw new ConflictoException("El horario seleccionado ya esta ocupado");
        }

        Cita cita = new Cita();
        cita.setPaciente(paciente);
        cita.setMedico(medico);
        cita.setFechaHora(fechaHora);
        cita.setPesoKg(dto.getPesoKg());
        cita.setPresionSistolica(dto.getPresionSistolica());
        cita.setPresionDiastolica(dto.getPresionDiastolica());
        cita.setContextoSalud(dto.getContextoSalud());
        cita.setEstado(EstadoCita.PENDIENTE);

        try {
            citaRepository.saveAndFlush(cita);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("El horario seleccionado ya esta ocupado");
        }
        return toDTO(cita, null);
    }

    public List<FranjaDisponibleDTO> disponibilidad(Long medicoId, LocalDate fecha) {
        Medico medico = medicoRepository.findById(medicoId)
                .orElseThrow(() -> new IllegalArgumentException("Medico no encontrado"));
        boolean activo = medicoActivo(medico);
        List<HorarioMedico> franjas = horarioMedicoRepository
                .findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(medicoId, diaSemana(fecha));
        Set<LocalDateTime> ocupadas = citaRepository.findByMedicoIdAndFechaHoraBetweenAndEstadoNot(
                        medicoId, fecha.atStartOfDay(), fecha.atTime(LocalTime.MAX), EstadoCita.CANCELADA)
                .stream()
                .map(Cita::getFechaHora)
                .collect(Collectors.toSet());
        LocalDateTime ahora = LocalDateTime.now();

        List<FranjaDisponibleDTO> resultado = new ArrayList<>();
        for (HorarioMedico h : franjas) {
            LocalTime hora = h.getHoraInicio();
            while (!hora.plusMinutes(DURACION_FRANJA_MIN).isAfter(h.getHoraFin())
                    && hora.plusMinutes(DURACION_FRANJA_MIN).isAfter(hora)) {
                LocalDateTime inicio = fecha.atTime(hora);
                boolean libre = activo && inicio.isAfter(ahora) && !ocupadas.contains(inicio);
                resultado.add(new FranjaDisponibleDTO(hora.toString(), libre));
                hora = hora.plusMinutes(DURACION_FRANJA_MIN);
            }
        }
        return resultado;
    }

    @Transactional
    public CitaDTO cambiarEstado(Long id, EstadoCita nuevoEstado, Set<String> roles) {
        Cita cita = buscarOFallar(id);
        EstadoCita actual = cita.getEstado();
        boolean esAdmin = roles.contains(ROL_ADMIN);
        boolean esPaciente = roles.contains(ROL_PACIENTE) && !esAdmin;

        if (esPaciente && nuevoEstado != EstadoCita.CANCELADA) {
            throw new AccessDeniedException("El paciente solo puede cancelar sus citas");
        }
        if (!TRANSICIONES.get(actual).contains(nuevoEstado)) {
            throw new ConflictoException("Transicion de estado no permitida");
        }
        if (actual == EstadoCita.PENDIENTE && nuevoEstado == EstadoCita.ATENDIDA && !esAdmin) {
            throw new ConflictoException("Transicion de estado no permitida");
        }

        cita.setEstado(nuevoEstado);
        citaRepository.save(cita);
        if (nuevoEstado == EstadoCita.CANCELADA) {
            salaEsperaService.retirarTurnoEnEspera(id);
        }
        return toDTO(cita, estimacionRepository.findByCitaId(id).orElse(null));
    }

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

    private boolean medicoActivo(Medico medico) {
        return Boolean.TRUE.equals(medico.getDisponible())
                && medico.getUsuario() != null
                && Boolean.TRUE.equals(medico.getUsuario().getActivo());
    }

    private boolean dentroDeAgenda(Long medicoId, LocalDateTime fechaHora) {
        if (fechaHora == null || fechaHora.getSecond() != 0 || fechaHora.getNano() != 0) return false;
        LocalTime hora = fechaHora.toLocalTime();
        return horarioMedicoRepository
                .findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(medicoId, diaSemana(fechaHora.toLocalDate()))
                .stream()
                .anyMatch(h -> !hora.isBefore(h.getHoraInicio())
                        && !hora.plusMinutes(DURACION_FRANJA_MIN).isAfter(h.getHoraFin())
                        && hora.plusMinutes(DURACION_FRANJA_MIN).isAfter(hora)
                        && ChronoUnit.MINUTES.between(h.getHoraInicio(), hora) % DURACION_FRANJA_MIN == 0);
    }

    private Cita buscarOFallar(Long id) {
        return citaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
    }

    private Page<CitaDTO> convertirPagina(Page<Cita> page) {
        List<Long> ids = page.getContent().stream().map(Cita::getId).toList();
        Map<Long, Estimacion> estimaciones = ids.isEmpty()
                ? Map.of()
                : estimacionRepository.findByCitaIdIn(ids).stream()
                        .collect(Collectors.toMap(e -> e.getCita().getId(), Function.identity()));
        return page.map(c -> toDTO(c, estimaciones.get(c.getId())));
    }

    private CitaDTO toDTO(Cita c, Estimacion e) {
        CitaDTO dto = new CitaDTO(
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
        if (e != null) {
            dto.setGravedad(e.getGravedad().name());
            dto.setTiempoEstimadoMin(e.getTiempoEstimadoMin());
            dto.setGravedadSugerida(e.getGravedadSugerida() != null ? e.getGravedadSugerida().name() : null);
            dto.setTiempoSugeridoMin(e.getTiempoSugeridoMin());
            dto.setOrigen(e.getOrigen().name());
            dto.setConfirmada(e.getConfirmada());
        }
        return dto;
    }
}
```

### 11.38 `backend/src/main/java/com/saludoax/backend/service/EstimacionDatosService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.ConfirmacionEstimacionRequest;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import com.saludoax.backend.repository.MedicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class EstimacionDatosService {

    private final CitaRepository citaRepository;
    private final EstimacionRepository estimacionRepository;
    private final MedicoRepository medicoRepository;
    private final SalaEsperaService salaEsperaService;

    public EstimacionDatosService(CitaRepository citaRepository, EstimacionRepository estimacionRepository,
                                  MedicoRepository medicoRepository, SalaEsperaService salaEsperaService) {
        this.citaRepository = citaRepository;
        this.estimacionRepository = estimacionRepository;
        this.medicoRepository = medicoRepository;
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
        estimacion.setGravedadSugerida(resultado.getGravedad());
        estimacion.setTiempoSugeridoMin(resultado.getTiempoEstimadoMin());
        estimacion.setOrigen(resultado.getOrigen());
        estimacion.setConfirmada(false);
        estimacion.setConfirmadaPorMedicoId(null);
        estimacion.setConfirmadaEn(null);
        estimacionRepository.save(estimacion);
        salaEsperaService.registrarLlegada(cita);
        return estimacion;
    }

    @Transactional
    public Estimacion confirmar(Long citaId, ConfirmacionEstimacionRequest request, String emailAutenticado) {
        Estimacion estimacion = obtenerEstimacionPorCita(citaId);
        estimacion.setGravedad(request.getGravedad());
        estimacion.setTiempoEstimadoMin(request.getTiempoEstimadoMin());
        estimacion.setConfirmada(true);
        estimacion.setConfirmadaPorMedicoId(medicoRepository.findByUsuarioEmail(emailAutenticado)
                .map(m -> m.getId())
                .orElse(null));
        estimacion.setConfirmadaEn(LocalDateTime.now());
        estimacionRepository.save(estimacion);
        return estimacion;
    }
}
```

### 11.39 `backend/src/main/java/com/saludoax/backend/service/EstimacionService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.ConfirmacionEstimacionRequest;
import com.saludoax.backend.dto.EstimacionDTO;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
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
        if (cita.getEstado() == EstadoCita.CANCELADA || cita.getEstado() == EstadoCita.ATENDIDA) {
            throw new ConflictoException("Solo se pueden estimar citas pendientes o confirmadas");
        }
        EstimacionResultado resultado = obtenerResultado(cita);
        Estimacion estimacion = datosService.guardarResultado(citaId, cita, resultado);
        return toDTO(estimacion);
    }

    public EstimacionDTO confirmar(Long citaId, ConfirmacionEstimacionRequest request, String emailAutenticado) {
        return toDTO(datosService.confirmar(citaId, request, emailAutenticado));
    }

    EstimacionResultado obtenerResultado(Cita cita) {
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
                e.getGravedadSugerida() != null ? e.getGravedadSugerida().name() : null,
                e.getTiempoSugeridoMin(),
                e.getOrigen().name(),
                Boolean.TRUE.equals(e.getConfirmada()),
                e.getConfirmadaPorMedicoId(),
                e.getConfirmadaEn(),
                e.getCreadoEn()
        );
    }
}
```

### 11.40 `backend/src/main/java/com/saludoax/backend/service/EstimacionValidadorClinico.java` (MODIFICADO)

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

    public static final int TIEMPO_MINIMO_MIN = 1;
    public static final int TIEMPO_MAXIMO_MIN = 240;

    private static final Logger log = LoggerFactory.getLogger(EstimacionValidadorClinico.class);

    private final FallbackEstimacionService fallbackEstimacionService;

    public EstimacionValidadorClinico(FallbackEstimacionService fallbackEstimacionService) {
        this.fallbackEstimacionService = fallbackEstimacionService;
    }

    public EstimacionResultado validar(EstimacionResultado resultadoIA, Cita cita) {
        Integer tiempo = resultadoIA.getTiempoEstimadoMin();
        if (tiempo == null || tiempo < TIEMPO_MINIMO_MIN || tiempo > TIEMPO_MAXIMO_MIN) {
            log.warn("IA devolvio un tiempo fuera de rango ({}) para la cita {}, se aplica el resultado determinista",
                    tiempo, cita.getId());
            return fallbackEstimacionService.estimar(cita);
        }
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

### 11.41 `backend/src/main/java/com/saludoax/backend/service/FallbackEstimacionService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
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
        return new EstimacionResultado(gravedad, tiempoEstimadoMin, OrigenEstimacion.RESPALDO);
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

### 11.42 `backend/src/main/java/com/saludoax/backend/service/GroqEstimacionService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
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

            return new EstimacionResultado(gravedad, tiempoEstimadoMin, OrigenEstimacion.IA);
        } catch (Exception e) {
            log.error("No se pudo interpretar la respuesta de Groq", e);
            throw new IllegalStateException("Respuesta de IA invalida", e);
        }
    }
}
```

### 11.43 `backend/src/main/java/com/saludoax/backend/service/PacienteService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.PacienteDTO;
import com.saludoax.backend.dto.TurnoResponseDTO;
import com.saludoax.backend.dto.TurnoSalaEsperaDTO;
import com.saludoax.backend.dto.UltimosVitalesDTO;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final CitaRepository citaRepository;
    private final SalaEsperaService salaEsperaService;

    public PacienteService(PacienteRepository pacienteRepository, UsuarioRepository usuarioRepository,
                           CitaRepository citaRepository, SalaEsperaService salaEsperaService) {
        this.pacienteRepository = pacienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.citaRepository = citaRepository;
        this.salaEsperaService = salaEsperaService;
    }

    public Page<PacienteDTO> listar(String nombre, Pageable pageable) {
        Page<Paciente> page = (nombre == null || nombre.isBlank())
                ? pacienteRepository.findAll(pageable)
                : pacienteRepository.findByNombreContainingIgnoreCase(nombre, pageable);
        return page.map(this::toDTO);
    }

    public PacienteDTO obtener(Long id) {
        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado"));
        return toDTO(paciente);
    }

    @Transactional
    public PacienteDTO crear(String emailUsuarioAutenticado, PacienteDTO dto) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuarioAutenticado)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (pacienteRepository.findByUsuarioId(usuario.getId()).isPresent()) {
            throw new IllegalArgumentException("Este usuario ya tiene un perfil de paciente");
        }

        Paciente paciente = new Paciente();
        paciente.setUsuario(usuario);
        aplicarCambios(paciente, dto);

        pacienteRepository.save(paciente);
        usuarioRepository.save(usuario);
        return toDTO(paciente);
    }

    @Transactional
    public PacienteDTO actualizar(Long id, PacienteDTO dto) {
        Paciente paciente = pacienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Paciente no encontrado"));

        aplicarCambios(paciente, dto);
        pacienteRepository.save(paciente);
        usuarioRepository.save(paciente.getUsuario());
        return toDTO(paciente);
    }

    @Transactional
    public void eliminar(Long id) {
        if (!pacienteRepository.existsById(id)) {
            throw new IllegalArgumentException("Paciente no encontrado");
        }
        if (citaRepository.existsByPacienteId(id)) {
            throw new ConflictoException("El paciente tiene citas registradas y no puede eliminarse");
        }
        pacienteRepository.deleteById(id);
    }

    private void aplicarCambios(Paciente paciente, PacienteDTO dto) {
        paciente.setNombre(dto.getNombre());
        paciente.getUsuario().setNombre(dto.getNombre());
        paciente.setTelefono(dto.getTelefono());
        paciente.setPesoKg(dto.getPesoKg());
        paciente.setPresionSistolica(dto.getPresionSistolica());
        paciente.setPresionDiastolica(dto.getPresionDiastolica());
        paciente.setFechaNacimiento(dto.getFechaNacimiento());
        paciente.setSexo(dto.getSexo());
        paciente.setContextoSalud(dto.getContextoSalud());
    }

    @Transactional(readOnly = true)
    public boolean esPropietario(Long pacienteId, String email) {
        return pacienteId != null && email != null
                && pacienteRepository.existsByIdAndUsuarioEmail(pacienteId, email);
    }

    @Transactional(readOnly = true)
    public boolean esPacienteDeMedico(Long pacienteId, String emailMedico) {
        return pacienteId != null && emailMedico != null
                && citaRepository.existsByPacienteIdAndMedicoUsuarioEmail(pacienteId, emailMedico);
    }

    public PacienteDTO buscarPorUsuarioId(Long usuarioId) {
        Paciente paciente = pacienteRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Perfil de paciente no encontrado"));
        return toDTO(paciente);
    }

    @Transactional(readOnly = true)
    public TurnoResponseDTO obtenerMiTurno(Long usuarioId) {
        Paciente paciente = pacienteRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Perfil de paciente no encontrado"));

        List<EstadoCita> activos = List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);
        Cita cita = citaRepository
                .findFirstByPacienteIdAndEstadoInOrderByFechaHoraAsc(paciente.getId(), activos)
                .orElseThrow(() -> new IllegalArgumentException("No tienes citas pendientes"));

        TurnoSalaEsperaDTO turno = salaEsperaService.obtenerTurnoDeCita(cita.getId());

        String horaFormateada = cita.getFechaHora()
                .format(DateTimeFormatter.ofPattern("h:mm a", new Locale("es", "MX")));

        return new TurnoResponseDTO(
                turno != null ? turno.getPosicion() : 0,
                turno != null ? turno.getMinutosEsperaEstimados() : 0,
                cita.getMedico().getNombre(),
                cita.getMedico().getEspecialidad(),
                horaFormateada,
                cita.getMedico().getConsultorio(),
                turno != null ? turno.getGravedad() : null
        );
    }

    @Transactional(readOnly = true)
    public UltimosVitalesDTO obtenerUltimosVitales(Long usuarioId) {
        Paciente paciente = pacienteRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Perfil de paciente no encontrado"));

        List<EstadoCita> atendidas = List.of(EstadoCita.ATENDIDA, EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA);
        Cita ultimaCita = citaRepository
                .findFirstByPacienteIdAndEstadoInOrderByFechaHoraDesc(paciente.getId(), atendidas)
                .orElse(null);

        if (ultimaCita == null) {
            return new UltimosVitalesDTO(null, null, null, null, null, null);
        }

        return new UltimosVitalesDTO(
                ultimaCita.getPesoKg(),
                ultimaCita.getPresionSistolica(),
                ultimaCita.getPresionDiastolica(),
                ultimaCita.getContextoSalud(),
                ultimaCita.getFechaHora(),
                ultimaCita.getMedico().getNombre()
        );
    }

    private PacienteDTO toDTO(Paciente p) {
        return new PacienteDTO(p.getId(), p.getNombre(), p.getTelefono(), p.getPesoKg(),
                p.getPresionSistolica(), p.getPresionDiastolica(),
                p.getFechaNacimiento(), p.getSexo(), p.getContextoSalud());
    }
}
```

### 11.44 `backend/src/main/java/com/saludoax/backend/service/SalaEsperaService.java` (MODIFICADO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.TurnoSalaEsperaDTO;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.EstadoTurno;
import com.saludoax.backend.model.TurnoSalaEspera;
import com.saludoax.backend.repository.TurnoSalaEsperaProjection;
import com.saludoax.backend.repository.TurnoSalaEsperaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SalaEsperaService {

    private static final List<String> ESTADOS_ACTIVOS = List.of(
            EstadoTurno.ESPERANDO.name(), EstadoTurno.EN_CONSULTA.name());

    private final TurnoSalaEsperaRepository turnoRepository;

    public SalaEsperaService(TurnoSalaEsperaRepository turnoRepository) {
        this.turnoRepository = turnoRepository;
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
        if (turno.getEstado() != EstadoTurno.ESPERANDO) {
            throw new ConflictoException("El turno no esta en espera");
        }
        Long medicoId = turno.getCita().getMedico().getId();
        if (turnoRepository.existsByCitaMedicoIdAndEstado(medicoId, EstadoTurno.EN_CONSULTA)) {
            throw new ConflictoException("El medico ya tiene una consulta en curso");
        }
        turno.setEstado(EstadoTurno.EN_CONSULTA);
        turnoRepository.save(turno);
    }

    @Transactional
    public void finalizar(Long citaId) {
        TurnoSalaEspera turno = buscarTurnoOFallar(citaId);
        if (turno.getEstado() != EstadoTurno.EN_CONSULTA) {
            throw new ConflictoException("El turno no esta en consulta");
        }
        turno.setEstado(EstadoTurno.FINALIZADO);
        turno.getCita().setEstado(EstadoCita.ATENDIDA);
        turnoRepository.save(turno);
    }

    @Transactional
    public void retirarTurnoEnEspera(Long citaId) {
        turnoRepository.findByCitaId(citaId)
                .filter(t -> t.getEstado() == EstadoTurno.ESPERANDO)
                .ifPresent(turnoRepository::delete);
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

### 11.45 `backend/src/main/resources/application-local.properties.example` (NUEVO)

```text
spring.datasource.url=jdbc:mysql://localhost:3306/saludoax?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.username=CAMBIA_ESTE_USUARIO
spring.datasource.password=CAMBIA_ESTA_PASSWORD

spring.flyway.validate-on-migrate=true

spring.jpa.properties.hibernate.default_batch_fetch_size=16

jwt.secret=GENERA_UNO_CON_openssl_rand_base64_48
```

### 11.46 `backend/src/main/resources/application-prod.properties` (MODIFICADO)

```properties
server.port=${SERVER_PORT:8095}

spring.datasource.url=${SPRING_DATASOURCE_URL}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.username=${SPRING_DATASOURCE_USERNAME}
spring.datasource.password=${SPRING_DATASOURCE_PASSWORD}

spring.jpa.properties.hibernate.default_batch_fetch_size=16

jwt.secret=${JWT_SECRET}
jwt.expiration-ms=${JWT_EXPIRATION_MS:1800000}

app.ia.api-key=${APP_IA_API_KEY}
app.ia.api-url=${APP_IA_API_URL:https://api.groq.com/openai/v1/chat/completions}
app.ia.model=${APP_IA_MODEL:llama-3.3-70b-versatile}

spring.mail.host=${GMAIL_HOST:smtp.gmail.com}
spring.mail.port=${GMAIL_PORT:587}
spring.mail.username=${GMAIL_USER}
spring.mail.password=${GMAIL_PASS}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

app.frontend-url=${APP_FRONTEND_URL:https://saludoax.me}
```

### 11.47 `backend/src/main/resources/application.properties.example` (MODIFICADO)

```text
# ========== BASE ==========
spring.application.name=saludoax-backend
server.port=8080

spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.default_batch_fetch_size=16
# spring.jpa.show-sql=true

spring.flyway.enabled=true

# ========== DATASOURCE ==========
# Con docker-compose: usuario/password los defines en el archivo .env
# Con XAMPP: usuario root y password vacio
spring.datasource.url=jdbc:mysql://localhost:3306/saludoax?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.username=CAMBIA_ESTE_USUARIO
spring.datasource.password=CAMBIA_ESTA_PASSWORD

# ========== JWT (genera uno con: openssl rand -base64 48) ==========
jwt.secret=CAMBIA_ESTE_SECRETO
jwt.expiration-ms=1800000

# ========== IA ==========
app.ia.api-key=CAMBIA_ESTA_KEY
app.ia.api-url=https://api.groq.com/openai/v1/chat/completions
app.ia.model=llama-3.3-70b-versatile

# ========== MAIL (SMTP Gmail) ==========
# Crea un archivo application.properties (sin .example) con tus credenciales reales.
# La password es una contrasena de aplicacion de Google, no la del correo.
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=TU_CORREO@gmail.com
spring.mail.password=TU_CONTRASENA_DE_APLICACION
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true

# Base del enlace que se manda en el correo de recuperacion
app.frontend-url=http://localhost:5173
```

### 11.48 `backend/src/main/resources/db/migration/V12__reglas_integridad_final.sql` (NUEVO)

```sql
ALTER TABLE citas
    ADD COLUMN fecha_hora_activa DATETIME
        GENERATED ALWAYS AS (CASE WHEN estado = 'CANCELADA' THEN NULL ELSE fecha_hora END) STORED;

ALTER TABLE citas
    ADD CONSTRAINT uq_citas_medico_horario_activo UNIQUE (medico_id, fecha_hora_activa);

ALTER TABLE horarios_medico
    ADD CONSTRAINT chk_horarios_dia_semana
        CHECK (dia_semana IN ('LUNES','MARTES','MIERCOLES','JUEVES','VIERNES','SABADO','DOMINGO')),
    ADD CONSTRAINT chk_horarios_rango CHECK (hora_fin > hora_inicio);

ALTER TABLE estimaciones
    ADD COLUMN gravedad_sugerida VARCHAR(20) NULL AFTER gravedad,
    ADD COLUMN tiempo_sugerido_min INT NULL AFTER gravedad_sugerida,
    ADD COLUMN origen VARCHAR(10) NOT NULL DEFAULT 'RESPALDO' AFTER tiempo_sugerido_min,
    ADD COLUMN confirmada TINYINT(1) NOT NULL DEFAULT 0 AFTER origen,
    ADD COLUMN confirmada_por_medico_id BIGINT NULL AFTER confirmada,
    ADD COLUMN confirmada_en DATETIME NULL AFTER confirmada_por_medico_id;

UPDATE estimaciones
SET gravedad_sugerida = gravedad,
    tiempo_sugerido_min = tiempo_estimado_min;

ALTER TABLE estimaciones
    ADD CONSTRAINT chk_estimaciones_tiempo CHECK (tiempo_estimado_min BETWEEN 1 AND 240),
    ADD CONSTRAINT chk_estimaciones_gravedad_sugerida
        CHECK (gravedad_sugerida IS NULL OR gravedad_sugerida IN ('LEVE','MODERADA','URGENTE')),
    ADD CONSTRAINT chk_estimaciones_origen CHECK (origen IN ('IA','RESPALDO')),
    ADD CONSTRAINT fk_estimaciones_confirmada_por
        FOREIGN KEY (confirmada_por_medico_id) REFERENCES medicos(id);

ALTER TABLE medicos
    ADD CONSTRAINT uq_medicos_cedula UNIQUE (cedula);

DROP INDEX idx_usuarios_email ON usuarios;
```

### 11.49 `backend/src/test/java/com/saludoax/backend/exception/GlobalExceptionHandlerTest.java` (NUEVO)

```java
package com.saludoax.backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler manejador = new GlobalExceptionHandler();

    @Test
    void conflictoDevuelve409ConMensaje() {
        ResponseEntity<Map<String, Object>> r = manejador.handleConflicto(new ConflictoException("ocupado"));

        assertThat(r.getStatusCode().value()).isEqualTo(409);
        assertThat(r.getBody()).containsEntry("mensaje", "ocupado").containsEntry("status", 409);
    }

    @Test
    void integridadDevuelve409() {
        ResponseEntity<Map<String, Object>> r = manejador.handleIntegridad(new DataIntegrityViolationException("fk"));

        assertThat(r.getStatusCode().value()).isEqualTo(409);
        assertThat(r.getBody()).containsEntry("mensaje", "La operacion viola una restriccion de integridad");
    }

    @Test
    void argumentoInvalidoDevuelve400() {
        assertThat(manejador.handleIllegalArgument(new IllegalArgumentException("x")).getStatusCode().value())
                .isEqualTo(400);
    }

    @Test
    void cuerpoIlegibleDevuelve400() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("json", mock(HttpInputMessage.class));

        assertThat(manejador.handleSolicitudInvalida(ex).getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void cabeceraFaltanteDevuelve400() throws Exception {
        MethodParameter parametro = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("metodoConParametro", String.class), 0);
        MissingRequestHeaderException ex = new MissingRequestHeaderException("Authorization", parametro);

        assertThat(manejador.handleSolicitudInvalida(ex).getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void validacionDevuelve422ConDetalle() throws Exception {
        BeanPropertyBindingResult resultado = new BeanPropertyBindingResult(new Object(), "solicitud");
        resultado.addError(new org.springframework.validation.FieldError("solicitud", "estado", "El estado es obligatorio"));
        MethodParameter parametro = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("metodoConParametro", String.class), 0);

        ResponseEntity<Map<String, Object>> r =
                manejador.handleValidation(new MethodArgumentNotValidException(parametro, resultado));

        assertThat(r.getStatusCode().value()).isEqualTo(422);
        assertThat(r.getBody().get("detalle")).isEqualTo(Map.of("estado", "El estado es obligatorio"));
    }

    @Test
    void cuentaDesactivadaDevuelve403() {
        ResponseEntity<Map<String, Object>> r = manejador.handleCuentaDesactivada(new DisabledException("x"));

        assertThat(r.getStatusCode().value()).isEqualTo(403);
        assertThat(r.getBody()).containsEntry("mensaje", "Cuenta desactivada");
    }

    @SuppressWarnings("unused")
    private void metodoConParametro(String valor) {
    }
}
```

### 11.50 `backend/src/test/java/com/saludoax/backend/integracion/IntegracionBase.java` (NUEVO)

```java
package com.saludoax.backend.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
abstract class IntegracionBase {

    static final String CLAVE_PACIENTE = "Paciente123!";
    static final String CLAVE_MEDICO = "Medico123!";
    static final String CLAVE_ADMIN = "Admin123!";

    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("saludoax")
            .withUsername("pruebas")
            .withPassword("pruebas");

    static {
        MYSQL.start();
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registro.add("spring.datasource.username", MYSQL::getUsername);
        registro.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected String login(String email, String clave) throws Exception {
        String cuerpo = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", clave))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(cuerpo).get("token").asText();
    }

    protected String json(Object valor) throws Exception {
        return objectMapper.writeValueAsString(valor);
    }

    protected JsonNode leer(String contenido) throws Exception {
        return objectMapper.readTree(contenido);
    }

    protected String bearer(String token) {
        return "Bearer " + token;
    }

    protected Long idPaciente(String email) {
        return jdbc.queryForObject("SELECT p.id FROM pacientes p JOIN usuarios u ON u.id = p.usuario_id WHERE u.email = ?",
                Long.class, email);
    }

    protected Long idMedico(String email) {
        return jdbc.queryForObject("SELECT m.id FROM medicos m JOIN usuarios u ON u.id = m.usuario_id WHERE u.email = ?",
                Long.class, email);
    }

    protected LocalDate lunesFuturo(int semanas) {
        return LocalDate.now().plusWeeks(semanas).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }
}
```

### 11.51 `backend/src/test/java/com/saludoax/backend/integracion/RestriccionesIntegracionTest.java` (NUEVO)

```java
package com.saludoax.backend.integracion;

import com.saludoax.backend.config.LimpiezaTokensTarea;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RestriccionesIntegracionTest extends IntegracionBase {

    @Autowired
    private LimpiezaTokensTarea limpiezaTokensTarea;

    private Long insertarCita(Long medicoId, Long pacienteId, String fechaHora) {
        jdbc.update("INSERT INTO citas (paciente_id, medico_id, fecha_hora, estado) VALUES (?, ?, ?, 'PENDIENTE')",
                pacienteId, medicoId, fechaHora);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    @Test
    void flywayAplicoHastaV12() {
        assertThat(jdbc.queryForObject("SELECT MAX(CAST(version AS UNSIGNED)) FROM flyway_schema_history WHERE success = 1",
                Integer.class)).isEqualTo(12);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.statistics "
                + "WHERE table_schema = DATABASE() AND index_name = 'idx_usuarios_email'", Integer.class)).isZero();
    }

    @Test
    void uniqueDeHorarioActivoRechazaDuplicadoYPermiteTrasCancelar() {
        Long medico = idMedico("medico2@saludoax.com");
        Long primera = insertarCita(medico, idPaciente("paciente1@correo.com"), "2032-03-01 13:00:00");

        assertThatThrownBy(() -> insertarCita(medico, idPaciente("paciente2@correo.com"), "2032-03-01 13:00:00"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_citas_medico_horario_activo");

        jdbc.update("UPDATE citas SET estado = 'CANCELADA' WHERE id = ?", primera);
        assertThat(jdbc.queryForObject("SELECT fecha_hora_activa FROM citas WHERE id = ?", Object.class, primera)).isNull();

        assertThatCode(() -> insertarCita(medico, idPaciente("paciente2@correo.com"), "2032-03-01 13:00:00"))
                .doesNotThrowAnyException();
    }

    @Test
    void checksDeHorarioMedico() {
        Long medico = idMedico("medico3@saludoax.com");
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO horarios_medico (medico_id, dia_semana, hora_inicio, hora_fin) VALUES (?, 'FERIADO', '08:00', '10:00')",
                medico)).isInstanceOf(DataAccessException.class).hasMessageContaining("chk_horarios_dia_semana");
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO horarios_medico (medico_id, dia_semana, hora_inicio, hora_fin) VALUES (?, 'LUNES', '10:00', '10:00')",
                medico)).isInstanceOf(DataAccessException.class).hasMessageContaining("chk_horarios_rango");
        assertThatCode(() -> jdbc.update(
                "INSERT INTO horarios_medico (medico_id, dia_semana, hora_inicio, hora_fin) VALUES (?, 'SABADO', '09:00', '12:00')",
                medico)).doesNotThrowAnyException();
    }

    @Test
    void checksDeEstimaciones() {
        Long medico = idMedico("medico3@saludoax.com");
        Long paciente = idPaciente("paciente6@correo.com");
        Long c1 = insertarCita(medico, paciente, "2032-04-05 10:00:00");
        Long c2 = insertarCita(medico, paciente, "2032-04-05 10:30:00");
        Long c3 = insertarCita(medico, paciente, "2032-04-05 11:00:00");
        Long c4 = insertarCita(medico, paciente, "2032-04-05 11:30:00");
        String sql = "INSERT INTO estimaciones (cita_id, tiempo_estimado_min, gravedad, gravedad_sugerida, origen) VALUES (?, ?, ?, ?, ?)";

        assertThatThrownBy(() -> jdbc.update(sql, c1, 0, "LEVE", "LEVE", "IA"))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_estimaciones_tiempo");
        assertThatThrownBy(() -> jdbc.update(sql, c1, 241, "LEVE", "LEVE", "IA"))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_estimaciones_tiempo");
        assertThatThrownBy(() -> jdbc.update(sql, c2, 20, "LEVE", "LEVE", "MANUAL"))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_estimaciones_origen");
        assertThatThrownBy(() -> jdbc.update(sql, c3, 20, "LEVE", "GRAVE", "IA"))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_estimaciones_gravedad_sugerida");
        assertThatCode(() -> jdbc.update(sql, c4, 240, "URGENTE", "URGENTE", "RESPALDO")).doesNotThrowAnyException();
        assertThat(jdbc.queryForObject("SELECT confirmada FROM estimaciones WHERE cita_id = ?", Integer.class, c4)).isZero();
        assertThatThrownBy(() -> jdbc.update(
                "UPDATE estimaciones SET confirmada_por_medico_id = 999999 WHERE cita_id = ?", c4))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cedulaUnicaPermiteVariosNulos() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM medicos WHERE cedula IS NULL", Integer.class))
                .isGreaterThan(1);
        jdbc.update("UPDATE medicos SET cedula = 'CED-UNICA-1' WHERE id = ?", idMedico("medico4@saludoax.com"));

        assertThatThrownBy(() -> jdbc.update("UPDATE medicos SET cedula = 'CED-UNICA-1' WHERE id = ?",
                idMedico("medico5@saludoax.com")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_medicos_cedula");
    }

    @Test
    void limpiezaProgramadaBorraSoloTokensExpirados() {
        Long usuario = jdbc.queryForObject("SELECT id FROM usuarios WHERE email = 'paciente7@correo.com'", Long.class);
        java.time.LocalDateTime vencido = java.time.LocalDateTime.now().minusHours(1);
        java.time.LocalDateTime vigente = java.time.LocalDateTime.now().plusHours(1);
        jdbc.update("INSERT INTO token_blacklist (usuario_id, token_jti, fecha_expiracion) VALUES (?, ?, ?)",
                usuario, "00000000-0000-0000-0000-000000000001", vencido);
        jdbc.update("INSERT INTO token_blacklist (usuario_id, token_jti, fecha_expiracion) VALUES (?, ?, ?)",
                usuario, "00000000-0000-0000-0000-000000000002", vigente);
        jdbc.update("INSERT INTO password_reset_token (usuario_id, token_hash, expira_en) VALUES (?, ?, ?)",
                usuario, "a".repeat(64), vencido);
        jdbc.update("INSERT INTO password_reset_token (usuario_id, token_hash, expira_en) VALUES (?, ?, ?)",
                usuario, "b".repeat(64), vigente);

        limpiezaTokensTarea.limpiarExpirados();

        assertThat(jdbc.queryForList("SELECT token_jti FROM token_blacklist WHERE usuario_id = ?", String.class, usuario))
                .containsExactly("00000000-0000-0000-0000-000000000002");
        assertThat(jdbc.queryForList("SELECT token_hash FROM password_reset_token WHERE usuario_id = ?", String.class, usuario))
                .containsExactly("b".repeat(64));
    }
}
```

### 11.52 `backend/src/test/java/com/saludoax/backend/integracion/SeguridadYReglasApiIntegracionTest.java` (NUEVO)

```java
package com.saludoax.backend.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.saludoax.backend.controller.AuthController;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SeguridadYReglasApiIntegracionTest extends IntegracionBase {

    @Test
    void loginDeUsuarioDesactivadoDevuelve403() throws Exception {
        jdbc.update("UPDATE usuarios SET activo = 0 WHERE email = 'paciente10@correo.com'");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "paciente10@correo.com", "password", CLAVE_PACIENTE))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Cuenta desactivada"));
    }

    @Test
    void tokenPrevioDeUsuarioDesactivadoDevuelve401() throws Exception {
        String token = login("paciente9@correo.com", CLAVE_PACIENTE);
        mockMvc.perform(get("/api/pacientes/mi-perfil").header("Authorization", bearer(token)))
                .andExpect(status().isOk());

        jdbc.update("UPDATE usuarios SET activo = 0 WHERE email = 'paciente9@correo.com'");

        mockMvc.perform(get("/api/pacientes/mi-perfil").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinCabeceraDevuelve401EnJson() throws Exception {
        mockMvc.perform(get("/api/pacientes/mi-perfil"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje").exists())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void pacienteNoVePerfilAjeno() throws Exception {
        String token = login("paciente1@correo.com", CLAVE_PACIENTE);

        mockMvc.perform(get("/api/pacientes/" + idPaciente("paciente2@correo.com")).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tienes permiso para realizar esta accion"));
        mockMvc.perform(get("/api/pacientes/" + idPaciente("paciente1@correo.com")).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void medicoSoloVePacientesConCitaPropia() throws Exception {
        Long medicoId = idMedico("medico1@saludoax.com");
        Long conCita = jdbc.queryForObject("SELECT MIN(paciente_id) FROM citas WHERE medico_id = ?", Long.class, medicoId);
        Long sinCita = jdbc.queryForObject("SELECT MIN(id) FROM pacientes WHERE id NOT IN "
                + "(SELECT paciente_id FROM citas WHERE medico_id = ?)", Long.class, medicoId);
        String token = login("medico1@saludoax.com", CLAVE_MEDICO);

        mockMvc.perform(get("/api/pacientes/" + sinCita).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/pacientes/" + conCita).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/pacientes").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/citas").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void reservaDobleFueraDeHorarioYCancelacion() throws Exception {
        Long medicoId = idMedico("medico1@saludoax.com");
        LocalTime inicio = jdbc.queryForObject("SELECT MIN(hora_inicio) FROM horarios_medico "
                + "WHERE medico_id = ? AND dia_semana = 'LUNES'", LocalTime.class, medicoId);
        LocalDate lunes = lunesFuturo(3);
        String fechaHora = lunes.atTime(inicio.plusHours(1)).toString() + ":00";
        String p1 = login("paciente1@correo.com", CLAVE_PACIENTE);
        String p2 = login("paciente2@correo.com", CLAVE_PACIENTE);
        String admin = login("admin@saludoax.com", CLAVE_ADMIN);

        String creada = mockMvc.perform(post("/api/citas").header("Authorization", bearer(p1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("medicoId", medicoId, "fechaHora", fechaHora,
                                "presionSistolica", 130, "presionDiastolica", 85, "pesoKg", 70,
                                "contextoSalud", "Dolor de cabeza"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andReturn().getResponse().getContentAsString();
        long citaId = leer(creada).get("id").asLong();

        mockMvc.perform(post("/api/citas").header("Authorization", bearer(p2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("medicoId", medicoId, "fechaHora", fechaHora))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El horario seleccionado ya esta ocupado"));

        String disponibilidad = mockMvc.perform(get("/api/medicos/" + medicoId + "/disponibilidad")
                        .param("fecha", lunes.toString()).header("Authorization", bearer(p2)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode franjas = leer(disponibilidad);
        String horaReservada = inicio.plusHours(1).toString();
        boolean ocupadaMarcada = false;
        for (JsonNode f : franjas) {
            if (f.get("hora").asText().equals(horaReservada)) {
                ocupadaMarcada = !f.get("disponible").asBoolean();
            }
        }
        assertThat(ocupadaMarcada).isTrue();

        mockMvc.perform(post("/api/citas").header("Authorization", bearer(p2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("medicoId", medicoId, "fechaHora", lunes.minusDays(1).atTime(9, 0) + ":00"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Horario fuera de la agenda del medico"));

        mockMvc.perform(patch("/api/citas/" + citaId + "/estado").header("Authorization", bearer(p1))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(patch("/api/citas/" + citaId + "/estado").header("Authorization", bearer(p1))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("estado", "CONFIRMADA"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/citas/" + citaId + "/estado").header("Authorization", bearer(p1))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("estado", "CANCELADA"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mockMvc.perform(patch("/api/citas/" + citaId + "/estado").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("estado", "CONFIRMADA"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Transicion de estado no permitida"));

        mockMvc.perform(post("/api/citas").header("Authorization", bearer(p2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("medicoId", medicoId, "fechaHora", fechaHora))))
                .andExpect(status().isCreated());
    }

    @Test
    void borrarPacienteConCitasDevuelve409() throws Exception {
        String admin = login("admin@saludoax.com", CLAVE_ADMIN);

        mockMvc.perform(delete("/api/pacientes/" + idPaciente("paciente3@correo.com")).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
    }

    @Test
    void recuperarRespondeIgualExistaONoElCorreo() throws Exception {
        for (String correo : new String[]{"paciente4@correo.com", "nadie@correo.com"}) {
            mockMvc.perform(post("/api/auth/recuperar").contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("email", correo))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mensaje").value(AuthController.MENSAJE_RECUPERACION));
        }
    }

    @Test
    void altaDeMedicoValidaHorariosYCedulaUnica() throws Exception {
        String admin = login("admin@saludoax.com", CLAVE_ADMIN);
        Map<String, Object> base = Map.of(
                "nombre", "Dra. Integracion",
                "email", "integracion1@saludoax.com",
                "password", "Medico123!",
                "cedula", "CED-INT-1",
                "consultorio", "3",
                "horarios", java.util.List.of(Map.of("diaSemana", "LUNES", "horaInicio", "8am", "horaFin", "12:00")));

        mockMvc.perform(post("/api/admin/medicos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(base)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detalle['horarios[0].horaInicio']").exists());

        Map<String, Object> valido = new java.util.HashMap<>(base);
        valido.put("horarios", java.util.List.of(Map.of("diaSemana", "LUNES", "horaInicio", "08:00", "horaFin", "12:00")));
        mockMvc.perform(post("/api/admin/medicos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(valido)))
                .andExpect(status().isCreated());

        valido.put("email", "integracion2@saludoax.com");
        mockMvc.perform(post("/api/admin/medicos").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(valido)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un medico con esa cedula"));
    }

    @Test
    void logoutSinCabeceraDevuelve400() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isBadRequest());
    }
}
```

### 11.53 `backend/src/test/java/com/saludoax/backend/integracion/TriajeIntegracionTest.java` (NUEVO)

```java
package com.saludoax.backend.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.saludoax.backend.repository.TurnoSalaEsperaProjection;
import com.saludoax.backend.repository.TurnoSalaEsperaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TriajeIntegracionTest extends IntegracionBase {

    @Autowired
    private TurnoSalaEsperaRepository turnoRepository;

    private Long crearTurno(Long medicoId, Long pacienteId, String fechaHora, String gravedad, int minutos,
                            String llegada, String estadoTurno) {
        jdbc.update("INSERT INTO citas (paciente_id, medico_id, fecha_hora, estado) VALUES (?, ?, ?, 'PENDIENTE')",
                pacienteId, medicoId, fechaHora);
        Long citaId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        jdbc.update("INSERT INTO estimaciones (cita_id, tiempo_estimado_min, gravedad, gravedad_sugerida, "
                        + "tiempo_sugerido_min, origen) VALUES (?, ?, ?, ?, ?, 'RESPALDO')",
                citaId, minutos, gravedad, gravedad, minutos);
        jdbc.update("INSERT INTO turnos_sala_espera (cita_id, estado, hora_llegada) VALUES (?, ?, ?)",
                citaId, estadoTurno, llegada);
        return citaId;
    }

    @Test
    void ordenaPorGravedadYLlegadaConPosicionYTiempoAcumulado() throws Exception {
        Long medicoId = idMedico("medico5@saludoax.com");
        Long leveTemprano = crearTurno(medicoId, idPaciente("paciente1@correo.com"), "2031-01-06 09:00:00",
                "LEVE", 15, "2031-01-06 08:00:00", "ESPERANDO");
        Long leveTardio = crearTurno(medicoId, idPaciente("paciente2@correo.com"), "2031-01-06 09:30:00",
                "LEVE", 15, "2031-01-06 08:05:00", "ESPERANDO");
        Long moderada = crearTurno(medicoId, idPaciente("paciente3@correo.com"), "2031-01-06 10:00:00",
                "MODERADA", 25, "2031-01-06 08:10:00", "ESPERANDO");
        Long urgente = crearTurno(medicoId, idPaciente("paciente4@correo.com"), "2031-01-06 10:30:00",
                "URGENTE", 40, "2031-01-06 08:30:00", "ESPERANDO");
        crearTurno(medicoId, idPaciente("paciente5@correo.com"), "2031-01-06 11:00:00",
                "URGENTE", 40, "2031-01-06 07:00:00", "FINALIZADO");

        List<TurnoSalaEsperaProjection> fila = turnoRepository.listarConTriageYPosicion(
                medicoId, List.of("ESPERANDO", "EN_CONSULTA"));

        assertThat(fila).extracting(TurnoSalaEsperaProjection::getCitaId)
                .containsExactly(urgente, moderada, leveTemprano, leveTardio);
        assertThat(fila).extracting(TurnoSalaEsperaProjection::getPosicion).containsExactly(1, 2, 3, 4);
        assertThat(fila).extracting(TurnoSalaEsperaProjection::getMinutosEsperaEstimados)
                .containsExactly(0, 40, 65, 80);

        assertThat(turnoRepository.buscarConTriageYPosicion(leveTardio, List.of("ESPERANDO", "EN_CONSULTA")))
                .get().extracting(TurnoSalaEsperaProjection::getPosicion).isEqualTo(4);

        String token = login("medico5@saludoax.com", CLAVE_MEDICO);
        mockMvc.perform(put("/api/citas/" + leveTardio + "/estimacion/confirmacion")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("gravedad", "URGENTE", "tiempoEstimadoMin", 30))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmada").value(true))
                .andExpect(jsonPath("$.gravedad").value("URGENTE"))
                .andExpect(jsonPath("$.gravedadSugerida").value("LEVE"))
                .andExpect(jsonPath("$.tiempoSugeridoMin").value(15))
                .andExpect(jsonPath("$.confirmadaPorMedicoId").value(medicoId));

        String respuesta = mockMvc.perform(get("/api/medicos/" + medicoId + "/sala-espera")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode lista = leer(respuesta);
        assertThat(lista).hasSize(4);
        assertThat(lista.get(0).get("citaId").asLong()).isEqualTo(leveTardio);
        assertThat(lista.get(1).get("citaId").asLong()).isEqualTo(urgente);
        assertThat(lista.get(1).get("minutosEsperaEstimados").asInt()).isEqualTo(30);
        assertThat(lista.get(3).get("minutosEsperaEstimados").asInt()).isEqualTo(95);

        mockMvc.perform(put("/api/citas/" + leveTardio + "/estimacion/confirmacion")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("gravedad", "URGENTE", "tiempoEstimadoMin", 241))))
                .andExpect(status().isUnprocessableEntity());

        String otroMedico = login("medico1@saludoax.com", CLAVE_MEDICO);
        mockMvc.perform(put("/api/citas/" + leveTardio + "/estimacion/confirmacion")
                        .header("Authorization", bearer(otroMedico))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("gravedad", "LEVE", "tiempoEstimadoMin", 10))))
                .andExpect(status().isForbidden());
    }
}
```

### 11.54 `backend/src/test/java/com/saludoax/backend/security/CustomUserDetailsServiceTest.java` (NUEVO)

```java
package com.saludoax.backend.security;

import com.saludoax.backend.model.Rol;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomUserDetailsServiceTest {

    private UsuarioRepository repositorio;
    private CustomUserDetailsService servicio;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        repositorio = mock(UsuarioRepository.class);
        servicio = new CustomUserDetailsService(repositorio);
        usuario = new Usuario();
        usuario.setId(7L);
        usuario.setEmail("paciente@correo.com");
        usuario.setPasswordHash("hash");
        usuario.setRol(new Rol(2L, "PACIENTE"));
        when(repositorio.findByEmail("paciente@correo.com")).thenReturn(Optional.of(usuario));
    }

    @Test
    void usuarioActivoQuedaHabilitado() {
        UserDetails detalles = servicio.loadUserByUsername("paciente@correo.com");

        assertThat(detalles.isEnabled()).isTrue();
        assertThat(detalles.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_PACIENTE");
    }

    @Test
    void usuarioDesactivadoQuedaDeshabilitado() {
        usuario.setActivo(false);

        assertThat(servicio.loadUserByUsername("paciente@correo.com").isEnabled()).isFalse();
    }

    @Test
    void usuarioInexistenteLanzaExcepcion() {
        when(repositorio.findByEmail("nadie@correo.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.loadUserByUsername("nadie@correo.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
```

### 11.55 `backend/src/test/java/com/saludoax/backend/service/AdminServiceTest.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.ActualizarMedicoRequest;
import com.saludoax.backend.dto.CrearMedicoRequest;
import com.saludoax.backend.dto.CrearUsuarioRequest;
import com.saludoax.backend.dto.HorarioInputDTO;
import com.saludoax.backend.dto.MedicoAdminDTO;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Rol;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.EspecialidadRepository;
import com.saludoax.backend.repository.MedicoRepository;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.RolRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminServiceTest {

    private UsuarioRepository usuarioRepository;
    private MedicoRepository medicoRepository;
    private AdminService servicio;
    private Medico medico;

    @BeforeEach
    void preparar() {
        usuarioRepository = mock(UsuarioRepository.class);
        medicoRepository = mock(MedicoRepository.class);
        RolRepository rolRepository = mock(RolRepository.class);
        EspecialidadRepository especialidadRepository = mock(EspecialidadRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode(any())).thenReturn("hash");
        when(rolRepository.findByNombre("MEDICO")).thenReturn(Optional.of(new Rol(3L, "MEDICO")));
        when(rolRepository.findByNombre("PACIENTE")).thenReturn(Optional.of(new Rol(2L, "PACIENTE")));
        when(especialidadRepository.findAllById(any())).thenReturn(List.of());
        servicio = new AdminService(usuarioRepository, medicoRepository, mock(PacienteRepository.class),
                rolRepository, especialidadRepository, encoder);
        medico = DatosPrueba.medico(4L, true, true);
        medico.getUsuario().setRol(new Rol(3L, "MEDICO"));
        medico.setCedula("CED-4");
        when(medicoRepository.findById(4L)).thenReturn(Optional.of(medico));
    }

    private CrearMedicoRequest solicitudMedico(String cedula, List<HorarioInputDTO> horarios) {
        CrearMedicoRequest r = new CrearMedicoRequest();
        r.setNombre("Dra. Nueva");
        r.setEmail("nueva@saludoax.com");
        r.setPassword("Medico123!");
        r.setCedula(cedula);
        r.setConsultorio("7");
        r.setHorarios(horarios);
        return r;
    }

    @Test
    void cedulaDuplicadaAlCrearDevuelveConflicto() {
        when(medicoRepository.existsByCedula("CED-1")).thenReturn(true);

        assertThatThrownBy(() -> servicio.crearMedico(solicitudMedico("CED-1", List.of())))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Ya existe un medico con esa cedula");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void creaMedicoConHorarioValido() {
        MedicoAdminDTO dto = servicio.crearMedico(solicitudMedico(" CED-9 ",
                List.of(new HorarioInputDTO("LUNES", "08:00", "12:00"))));

        assertThat(dto.getCedula()).isEqualTo("CED-9");
        assertThat(dto.getHorarios()).hasSize(1);
        assertThat(dto.getEspecialidad()).isEqualTo("Medicina General");
    }

    @Test
    void horarioConFinNoPosteriorDevuelve400() {
        assertThatThrownBy(() -> servicio.crearMedico(solicitudMedico("CED-10",
                List.of(new HorarioInputDTO("LUNES", "12:00", "12:00")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La hora de fin debe ser posterior a la hora de inicio");
    }

    @Test
    void actualizarMedicoAplicaElCorreo() {
        ActualizarMedicoRequest r = new ActualizarMedicoRequest();
        r.setNombre("Dr. Cuatro");
        r.setEmail("nuevo.correo@saludoax.com");
        r.setCedula("CED-4");
        r.setConsultorio("2");

        MedicoAdminDTO dto = servicio.actualizarMedico(4L, r);

        assertThat(dto.getEmail()).isEqualTo("nuevo.correo@saludoax.com");
        assertThat(medico.getUsuario().getNombre()).isEqualTo("Dr. Cuatro");
    }

    @Test
    void actualizarMedicoConCorreoOcupadoDevuelve400() {
        when(usuarioRepository.existsByEmail("ocupado@saludoax.com")).thenReturn(true);
        ActualizarMedicoRequest r = new ActualizarMedicoRequest();
        r.setNombre("Dr. Cuatro");
        r.setEmail("ocupado@saludoax.com");

        assertThatThrownBy(() -> servicio.actualizarMedico(4L, r)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void actualizarMedicoConCedulaDeOtroDevuelveConflicto() {
        when(medicoRepository.existsByCedulaAndIdNot("CED-1", 4L)).thenReturn(true);
        ActualizarMedicoRequest r = new ActualizarMedicoRequest();
        r.setCedula("CED-1");

        assertThatThrownBy(() -> servicio.actualizarMedico(4L, r)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void desactivarYReactivarMedicoSincronizaDisponible() {
        servicio.desactivarMedico(4L);
        assertThat(medico.getUsuario().getActivo()).isFalse();
        assertThat(medico.getDisponible()).isFalse();

        servicio.reactivarMedico(4L);
        assertThat(medico.getUsuario().getActivo()).isTrue();
        assertThat(medico.getDisponible()).isTrue();
    }

    @Test
    void desactivarUsuarioMedicoTambienLoMarcaNoDisponible() {
        Usuario admin = new Usuario();
        admin.setId(1L);
        when(usuarioRepository.findByEmail("admin@saludoax.com")).thenReturn(Optional.of(admin));
        when(usuarioRepository.findById(104L)).thenReturn(Optional.of(medico.getUsuario()));
        when(medicoRepository.findByUsuarioId(104L)).thenReturn(Optional.of(medico));

        servicio.desactivarUsuario(104L, "admin@saludoax.com");

        assertThat(medico.getDisponible()).isFalse();
    }

    @Test
    void adminNoPuedeDesactivarseASiMismo() {
        Usuario admin = new Usuario();
        admin.setId(1L);
        when(usuarioRepository.findByEmail("admin@saludoax.com")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> servicio.desactivarUsuario(1L, "admin@saludoax.com"))
                .hasMessage("No puedes desactivar tu propia cuenta");
    }

    @Test
    void altaDeUsuarioMedicoNormalizaCedulaVaciaANula() {
        CrearUsuarioRequest r = new CrearUsuarioRequest();
        r.setNombre("Dr. Sin Cedula");
        r.setEmail("sincedula@saludoax.com");
        r.setPassword("Medico123!");
        r.setRol("MEDICO");
        r.setCedula("   ");

        servicio.crearUsuario(r);

        ArgumentCaptor<Medico> captor = ArgumentCaptor.forClass(Medico.class);
        verify(medicoRepository).save(captor.capture());
        assertThat(captor.getValue().getCedula()).isNull();
        verify(medicoRepository, never()).existsByCedula(any());
    }

    @Test
    void horaMalFormadaEnListaAnidadaEsErrorDeValidacion() {
        Validator validador = Validation.buildDefaultValidatorFactory().getValidator();
        CrearMedicoRequest r = solicitudMedico("CED-11", List.of(new HorarioInputDTO("LUNES", "8am", "25:00")));

        Set<ConstraintViolation<CrearMedicoRequest>> violaciones = validador.validate(r);

        assertThat(violaciones).extracting(v -> v.getPropertyPath().toString())
                .contains("horarios[0].horaInicio", "horarios[0].horaFin");
    }
}
```

### 11.56 `backend/src/test/java/com/saludoax/backend/service/AuthServiceRecuperacionTest.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.controller.AuthController;
import com.saludoax.backend.dto.RecuperarRequest;
import com.saludoax.backend.model.PasswordResetToken;
import com.saludoax.backend.model.Usuario;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.PasswordResetTokenRepository;
import com.saludoax.backend.repository.RolRepository;
import com.saludoax.backend.repository.TokenBlacklistRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import com.saludoax.backend.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailSendException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceRecuperacionTest {

    private UsuarioRepository usuarioRepository;
    private PasswordResetTokenRepository resetRepository;
    private EmailService emailService;
    private AuthService servicio;

    @BeforeEach
    void preparar() {
        usuarioRepository = mock(UsuarioRepository.class);
        resetRepository = mock(PasswordResetTokenRepository.class);
        emailService = mock(EmailService.class);
        servicio = new AuthService(usuarioRepository, mock(RolRepository.class), mock(PacienteRepository.class),
                mock(PasswordEncoder.class), mock(AuthenticationManager.class), mock(JwtUtil.class),
                mock(TokenBlacklistRepository.class), resetRepository, emailService);
        Usuario usuario = new Usuario();
        usuario.setId(3L);
        usuario.setEmail("existe@correo.com");
        when(usuarioRepository.findByEmail("existe@correo.com")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByEmail("noexiste@correo.com")).thenReturn(Optional.empty());
    }

    @Test
    void correoInexistenteNoGeneraTokenNiCorreo() {
        servicio.solicitarRecuperacion("noexiste@correo.com");

        verify(resetRepository, never()).save(any());
        verify(emailService, never()).enviarCorreoReset(anyString(), anyString());
    }

    @Test
    void correoExistenteInvalidaPreviosYEnviaCorreo() {
        servicio.solicitarRecuperacion("existe@correo.com");

        verify(resetRepository).invalidarPendientes(3L);
        verify(resetRepository).save(any(PasswordResetToken.class));
        verify(emailService).enviarCorreoReset(eq("existe@correo.com"), anyString());
    }

    @Test
    void fallaSmtpNoRompeLaSolicitud() {
        doThrow(new MailSendException("smtp caido")).when(emailService).enviarCorreoReset(anyString(), anyString());

        assertThatCode(() -> servicio.solicitarRecuperacion("existe@correo.com")).doesNotThrowAnyException();
    }

    @Test
    void controladorRespondeLoMismoExistaONoElCorreo() {
        AuthController controlador = new AuthController(servicio);
        RecuperarRequest existe = new RecuperarRequest();
        existe.setEmail("existe@correo.com");
        RecuperarRequest noExiste = new RecuperarRequest();
        noExiste.setEmail("noexiste@correo.com");
        doThrow(new MailSendException("smtp caido")).when(emailService).enviarCorreoReset(anyString(), anyString());

        ResponseEntity<Map<String, String>> a = controlador.recuperar(existe);
        ResponseEntity<Map<String, String>> b = controlador.recuperar(noExiste);

        assertThat(a.getStatusCode().value()).isEqualTo(200);
        assertThat(b.getStatusCode().value()).isEqualTo(200);
        assertThat(a.getBody()).isEqualTo(b.getBody());
        assertThat(a.getBody().get("mensaje")).isEqualTo(AuthController.MENSAJE_RECUPERACION);
    }
}
```

### 11.57 `backend/src/test/java/com/saludoax/backend/service/CitaServiceTest.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.CitaDTO;
import com.saludoax.backend.dto.FranjaDisponibleDTO;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.HorarioMedico;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import com.saludoax.backend.repository.HorarioMedicoRepository;
import com.saludoax.backend.repository.MedicoRepository;
import com.saludoax.backend.repository.PacienteRepository;
import com.saludoax.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CitaServiceTest {

    private static final Set<String> ADMIN = Set.of(CitaService.ROL_ADMIN);
    private static final Set<String> MEDICO = Set.of(CitaService.ROL_MEDICO);
    private static final Set<String> PACIENTE = Set.of(CitaService.ROL_PACIENTE);

    private CitaRepository citaRepository;
    private PacienteRepository pacienteRepository;
    private MedicoRepository medicoRepository;
    private HorarioMedicoRepository horarioRepository;
    private EstimacionRepository estimacionRepository;
    private SalaEsperaService salaEsperaService;
    private CitaService servicio;
    private Medico medico;
    private Paciente paciente;
    private LocalDate lunes;

    @BeforeEach
    void preparar() {
        citaRepository = mock(CitaRepository.class);
        pacienteRepository = mock(PacienteRepository.class);
        medicoRepository = mock(MedicoRepository.class);
        horarioRepository = mock(HorarioMedicoRepository.class);
        estimacionRepository = mock(EstimacionRepository.class);
        salaEsperaService = mock(SalaEsperaService.class);
        servicio = new CitaService(citaRepository, pacienteRepository, medicoRepository,
                mock(UsuarioRepository.class), horarioRepository, estimacionRepository, salaEsperaService);

        medico = DatosPrueba.medico(1L, true, true);
        paciente = new Paciente();
        paciente.setId(5L);
        paciente.setNombre("Paciente cinco");
        lunes = LocalDate.now().plusWeeks(1).with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        HorarioMedico horario = new HorarioMedico();
        horario.setMedico(medico);
        horario.setDiaSemana("LUNES");
        horario.setHoraInicio(LocalTime.of(8, 0));
        horario.setHoraFin(LocalTime.of(14, 0));

        when(pacienteRepository.findById(5L)).thenReturn(Optional.of(paciente));
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico));
        when(horarioRepository.findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(eq(1L), anyString())).thenReturn(List.of());
        when(horarioRepository.findByMedicoIdAndDiaSemanaOrderByHoraInicioAsc(1L, "LUNES")).thenReturn(List.of(horario));
        when(estimacionRepository.findByCitaId(any())).thenReturn(Optional.empty());
    }

    private CitaDTO solicitud(LocalDateTime fechaHora) {
        CitaDTO dto = new CitaDTO();
        dto.setPacienteId(5L);
        dto.setMedicoId(1L);
        dto.setFechaHora(fechaHora);
        return dto;
    }

    private Cita citaEnEstado(EstadoCita estado) {
        Cita cita = new Cita();
        cita.setId(20L);
        cita.setPaciente(paciente);
        cita.setMedico(medico);
        cita.setFechaHora(lunes.atTime(9, 0));
        cita.setEstado(estado);
        when(citaRepository.findById(20L)).thenReturn(Optional.of(cita));
        return cita;
    }

    @Test
    void creaCitaDentroDeLaAgenda() {
        CitaDTO creada = servicio.crear(solicitud(lunes.atTime(9, 30)), "paciente@correo.com");

        assertThat(creada.getEstado()).isEqualTo("PENDIENTE");
        verify(citaRepository).saveAndFlush(any(Cita.class));
    }

    @Test
    void rechazaHorarioOcupadoCon409() {
        when(citaRepository.existsByMedicoIdAndFechaHoraAndEstadoNot(1L, lunes.atTime(9, 0), EstadoCita.CANCELADA))
                .thenReturn(true);

        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(9, 0)), "p@correo.com"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El horario seleccionado ya esta ocupado");
        verify(citaRepository, never()).saveAndFlush(any());
    }

    @Test
    void traduceViolacionUniqueA409() {
        when(citaRepository.saveAndFlush(any(Cita.class))).thenThrow(new DataIntegrityViolationException("uq"));

        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(10, 0)), "p@correo.com"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El horario seleccionado ya esta ocupado");
    }

    @Test
    void rechazaDiaSinAgenda() {
        LocalDateTime domingo = lunes.minusDays(1).atTime(9, 0);

        assertThatThrownBy(() -> servicio.crear(solicitud(domingo), "p@correo.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Horario fuera de la agenda del medico");
    }

    @Test
    void rechazaHoraQueNoEsMultiploDe30() {
        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(9, 15)), "p@correo.com"))
                .hasMessage("Horario fuera de la agenda del medico");
    }

    @Test
    void rechazaFranjaQueTerminaDespuesDelCierre() {
        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(14, 0)), "p@correo.com"))
                .hasMessage("Horario fuera de la agenda del medico");
    }

    @Test
    void aceptaUltimaFranjaQueTerminaAlCierre() {
        assertThat(servicio.crear(solicitud(lunes.atTime(13, 30)), "p@correo.com").getEstado())
                .isEqualTo("PENDIENTE");
    }

    @Test
    void rechazaMedicoConUsuarioDesactivado() {
        medico.getUsuario().setActivo(false);

        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(9, 0)), "p@correo.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El medico no esta disponible");
    }

    @Test
    void rechazaMedicoNoDisponible() {
        medico.setDisponible(false);

        assertThatThrownBy(() -> servicio.crear(solicitud(lunes.atTime(9, 0)), "p@correo.com"))
                .hasMessage("El medico no esta disponible");
    }

    @Test
    void disponibilidadMarcaFranjasOcupadas() {
        Cita ocupada = new Cita();
        ocupada.setFechaHora(lunes.atTime(8, 30));
        when(citaRepository.findByMedicoIdAndFechaHoraBetweenAndEstadoNot(eq(1L), any(), any(), eq(EstadoCita.CANCELADA)))
                .thenReturn(List.of(ocupada));

        List<FranjaDisponibleDTO> franjas = servicio.disponibilidad(1L, lunes);

        assertThat(franjas).hasSize(12);
        assertThat(franjas.get(0).getHora()).isEqualTo("08:00");
        assertThat(franjas.get(0).isDisponible()).isTrue();
        assertThat(franjas.get(1).isDisponible()).isFalse();
        assertThat(franjas.get(11).getHora()).isEqualTo("13:30");
    }

    @Test
    void disponibilidadDeMedicoInactivoNoOfreceFranjas() {
        medico.setDisponible(false);

        assertThat(servicio.disponibilidad(1L, lunes)).allMatch(f -> !f.isDisponible());
    }

    @ParameterizedTest(name = "ADMIN {0} -> {1}: permitida={2}")
    @CsvSource({
            "PENDIENTE, CONFIRMADA, true",
            "PENDIENTE, CANCELADA, true",
            "PENDIENTE, ATENDIDA, true",
            "PENDIENTE, PENDIENTE, false",
            "CONFIRMADA, CANCELADA, true",
            "CONFIRMADA, ATENDIDA, true",
            "CONFIRMADA, PENDIENTE, false",
            "CONFIRMADA, CONFIRMADA, false",
            "CANCELADA, PENDIENTE, false",
            "CANCELADA, CONFIRMADA, false",
            "CANCELADA, ATENDIDA, false",
            "CANCELADA, CANCELADA, false",
            "ATENDIDA, PENDIENTE, false",
            "ATENDIDA, CONFIRMADA, false",
            "ATENDIDA, CANCELADA, false",
            "ATENDIDA, ATENDIDA, false"
    })
    void transicionesDelAdministrador(EstadoCita actual, EstadoCita nuevo, boolean permitida) {
        Cita cita = citaEnEstado(actual);

        if (permitida) {
            assertThat(servicio.cambiarEstado(20L, nuevo, ADMIN).getEstado()).isEqualTo(nuevo.name());
            assertThat(cita.getEstado()).isEqualTo(nuevo);
        } else {
            assertThatThrownBy(() -> servicio.cambiarEstado(20L, nuevo, ADMIN))
                    .isInstanceOf(ConflictoException.class)
                    .hasMessage("Transicion de estado no permitida");
            assertThat(cita.getEstado()).isEqualTo(actual);
        }
    }

    @Test
    void medicoConfirmaCitaPendiente() {
        citaEnEstado(EstadoCita.PENDIENTE);

        assertThat(servicio.cambiarEstado(20L, EstadoCita.CONFIRMADA, MEDICO).getEstado()).isEqualTo("CONFIRMADA");
    }

    @Test
    void medicoNoPuedePasarDePendienteAAtendida() {
        citaEnEstado(EstadoCita.PENDIENTE);

        assertThatThrownBy(() -> servicio.cambiarEstado(20L, EstadoCita.ATENDIDA, MEDICO))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void medicoMarcaAtendidaUnaCitaConfirmada() {
        citaEnEstado(EstadoCita.CONFIRMADA);

        assertThat(servicio.cambiarEstado(20L, EstadoCita.ATENDIDA, MEDICO).getEstado()).isEqualTo("ATENDIDA");
    }

    @Test
    void pacienteCancelaYSeRetiraSuTurno() {
        citaEnEstado(EstadoCita.PENDIENTE);

        assertThat(servicio.cambiarEstado(20L, EstadoCita.CANCELADA, PACIENTE).getEstado()).isEqualTo("CANCELADA");
        verify(salaEsperaService).retirarTurnoEnEspera(20L);
    }

    @Test
    void pacienteNoPuedeConfirmar() {
        citaEnEstado(EstadoCita.PENDIENTE);

        assertThatThrownBy(() -> servicio.cambiarEstado(20L, EstadoCita.CONFIRMADA, PACIENTE))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void pacienteNoPuedeMarcarAtendida() {
        citaEnEstado(EstadoCita.CONFIRMADA);

        assertThatThrownBy(() -> servicio.cambiarEstado(20L, EstadoCita.ATENDIDA, PACIENTE))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void confirmarNoRetiraElTurno() {
        citaEnEstado(EstadoCita.PENDIENTE);

        servicio.cambiarEstado(20L, EstadoCita.CONFIRMADA, ADMIN);

        verify(salaEsperaService, never()).retirarTurnoEnEspera(any());
    }
}
```

### 11.58 `backend/src/test/java/com/saludoax/backend/service/DatosPrueba.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.Medico;
import com.saludoax.backend.model.Paciente;
import com.saludoax.backend.model.Usuario;

import java.time.LocalDate;

final class DatosPrueba {

    private DatosPrueba() {}

    static Cita citaConVitales(Integer sistolica, Integer diastolica, Integer edad) {
        Paciente paciente = new Paciente();
        paciente.setId(1L);
        paciente.setNombre("Paciente prueba");
        if (edad != null) {
            paciente.setFechaNacimiento(LocalDate.now().minusYears(edad));
        }
        Cita cita = new Cita();
        cita.setId(10L);
        cita.setPaciente(paciente);
        cita.setMedico(medico(1L, true, true));
        cita.setPresionSistolica(sistolica);
        cita.setPresionDiastolica(diastolica);
        cita.setEstado(EstadoCita.PENDIENTE);
        return cita;
    }

    static Medico medico(Long id, boolean usuarioActivo, boolean disponible) {
        Usuario usuario = new Usuario();
        usuario.setId(100L + id);
        usuario.setEmail("medico" + id + "@saludoax.com");
        usuario.setActivo(usuarioActivo);
        Medico medico = new Medico();
        medico.setId(id);
        medico.setNombre("Medico " + id);
        medico.setUsuario(usuario);
        medico.setDisponible(disponible);
        return medico;
    }
}
```

### 11.59 `backend/src/test/java/com/saludoax/backend/service/EstimacionDatosServiceTest.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.ConfirmacionEstimacionRequest;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import com.saludoax.backend.repository.CitaRepository;
import com.saludoax.backend.repository.EstimacionRepository;
import com.saludoax.backend.repository.MedicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EstimacionDatosServiceTest {

    private EstimacionRepository estimacionRepository;
    private MedicoRepository medicoRepository;
    private SalaEsperaService salaEsperaService;
    private EstimacionDatosService servicio;
    private Cita cita;
    private Estimacion existente;

    @BeforeEach
    void preparar() {
        estimacionRepository = mock(EstimacionRepository.class);
        medicoRepository = mock(MedicoRepository.class);
        salaEsperaService = mock(SalaEsperaService.class);
        servicio = new EstimacionDatosService(mock(CitaRepository.class), estimacionRepository,
                medicoRepository, salaEsperaService);
        cita = DatosPrueba.citaConVitales(150, 90, 40);
        existente = new Estimacion();
        existente.setCita(cita);
        existente.setGravedad(Gravedad.MODERADA);
        existente.setTiempoEstimadoMin(25);
        existente.setGravedadSugerida(Gravedad.MODERADA);
        existente.setTiempoSugeridoMin(25);
        existente.setOrigen(OrigenEstimacion.RESPALDO);
    }

    @Test
    void confirmarCorrigeValoresFinalesYConservaSugeridos() {
        when(estimacionRepository.findByCitaId(10L)).thenReturn(Optional.of(existente));
        when(medicoRepository.findByUsuarioEmail("medico1@saludoax.com"))
                .thenReturn(Optional.of(DatosPrueba.medico(1L, true, true)));

        Estimacion resultado = servicio.confirmar(10L,
                new ConfirmacionEstimacionRequest(Gravedad.URGENTE, 60), "medico1@saludoax.com");

        assertThat(resultado.getGravedad()).isEqualTo(Gravedad.URGENTE);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(60);
        assertThat(resultado.getGravedadSugerida()).isEqualTo(Gravedad.MODERADA);
        assertThat(resultado.getTiempoSugeridoMin()).isEqualTo(25);
        assertThat(resultado.getConfirmada()).isTrue();
        assertThat(resultado.getConfirmadaPorMedicoId()).isEqualTo(1L);
        assertThat(resultado.getConfirmadaEn()).isNotNull();
        verify(estimacionRepository).save(existente);
    }

    @Test
    void confirmarPorAdminNoRegistraMedico() {
        when(estimacionRepository.findByCitaId(10L)).thenReturn(Optional.of(existente));
        when(medicoRepository.findByUsuarioEmail("admin@saludoax.com")).thenReturn(Optional.empty());

        Estimacion resultado = servicio.confirmar(10L,
                new ConfirmacionEstimacionRequest(Gravedad.LEVE, 10), "admin@saludoax.com");

        assertThat(resultado.getConfirmada()).isTrue();
        assertThat(resultado.getConfirmadaPorMedicoId()).isNull();
    }

    @Test
    void confirmarSinEstimacionFalla() {
        when(estimacionRepository.findByCitaId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.confirmar(10L,
                new ConfirmacionEstimacionRequest(Gravedad.LEVE, 10), "medico1@saludoax.com"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void recalcularReiniciaLaConfirmacion() {
        existente.setConfirmada(true);
        existente.setConfirmadaPorMedicoId(1L);
        existente.setConfirmadaEn(LocalDateTime.now());
        when(estimacionRepository.findByCitaId(10L)).thenReturn(Optional.of(existente));

        Estimacion resultado = servicio.guardarResultado(10L, cita,
                new EstimacionResultado(Gravedad.URGENTE, 40, OrigenEstimacion.IA));

        assertThat(resultado.getConfirmada()).isFalse();
        assertThat(resultado.getConfirmadaPorMedicoId()).isNull();
        assertThat(resultado.getConfirmadaEn()).isNull();
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.IA);
        assertThat(resultado.getGravedadSugerida()).isEqualTo(Gravedad.URGENTE);
        verify(salaEsperaService).registrarLlegada(cita);
    }
}
```

### 11.60 `backend/src/test/java/com/saludoax/backend/service/EstimacionServiceTest.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.ConfirmacionEstimacionRequest;
import com.saludoax.backend.dto.EstimacionDTO;
import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.Estimacion;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.ResourceAccessException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EstimacionServiceTest {

    private EstimacionDatosService datosService;
    private GroqEstimacionService groq;
    private EstimacionService servicio;
    private Cita cita;

    @BeforeEach
    void preparar() {
        datosService = mock(EstimacionDatosService.class);
        groq = mock(GroqEstimacionService.class);
        FallbackEstimacionService respaldo = new FallbackEstimacionService();
        servicio = new EstimacionService(datosService, groq, respaldo, new EstimacionValidadorClinico(respaldo));
        cita = DatosPrueba.citaConVitales(190, 125, 40);
        when(datosService.obtenerCitaConPaciente(10L)).thenReturn(cita);
        when(datosService.guardarResultado(eq(10L), eq(cita), any())).thenAnswer(inv -> {
            EstimacionResultado r = inv.getArgument(2);
            Estimacion e = new Estimacion();
            e.setId(1L);
            e.setCita(cita);
            e.setGravedad(r.getGravedad());
            e.setTiempoEstimadoMin(r.getTiempoEstimadoMin());
            e.setGravedadSugerida(r.getGravedad());
            e.setTiempoSugeridoMin(r.getTiempoEstimadoMin());
            e.setOrigen(r.getOrigen());
            return e;
        });
    }

    @Test
    void iaCaidaUsaRespaldoConOrigenRespaldo() {
        when(groq.estimar(cita)).thenThrow(new ResourceAccessException("timeout"));

        EstimacionDTO dto = servicio.estimar(10L);

        ArgumentCaptor<EstimacionResultado> captor = ArgumentCaptor.forClass(EstimacionResultado.class);
        verify(datosService).guardarResultado(eq(10L), eq(cita), captor.capture());
        assertThat(captor.getValue().getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
        assertThat(dto.getOrigen()).isEqualTo("RESPALDO");
        assertThat(dto.getGravedad()).isEqualTo("URGENTE");
        assertThat(dto.getTiempoEstimadoMin()).isEqualTo(40);
    }

    @Test
    void respuestaIlegibleDeIaUsaRespaldo() {
        when(groq.estimar(cita)).thenThrow(new IllegalStateException("json invalido"));

        assertThat(servicio.estimar(10L).getOrigen()).isEqualTo("RESPALDO");
    }

    @Test
    void respuestaAceptadaDeIaConservaOrigenIa() {
        when(groq.estimar(cita)).thenReturn(new EstimacionResultado(Gravedad.URGENTE, 50, OrigenEstimacion.IA));

        EstimacionDTO dto = servicio.estimar(10L);

        assertThat(dto.getOrigen()).isEqualTo("IA");
        assertThat(dto.getTiempoEstimadoMin()).isEqualTo(50);
        assertThat(dto.getGravedadSugerida()).isEqualTo("URGENTE");
    }

    @Test
    void noEstimaCitasCanceladas() {
        cita.setEstado(EstadoCita.CANCELADA);

        assertThatThrownBy(() -> servicio.estimar(10L)).isInstanceOf(ConflictoException.class);
        verify(datosService, never()).guardarResultado(any(), any(), any());
    }

    @Test
    void confirmarDevuelveValoresFinalesYSugeridos() {
        Estimacion confirmada = new Estimacion();
        confirmada.setId(1L);
        confirmada.setCita(cita);
        confirmada.setGravedad(Gravedad.MODERADA);
        confirmada.setTiempoEstimadoMin(35);
        confirmada.setGravedadSugerida(Gravedad.URGENTE);
        confirmada.setTiempoSugeridoMin(40);
        confirmada.setOrigen(OrigenEstimacion.RESPALDO);
        confirmada.setConfirmada(true);
        ConfirmacionEstimacionRequest req = new ConfirmacionEstimacionRequest(Gravedad.MODERADA, 35);
        when(datosService.confirmar(10L, req, "medico1@saludoax.com")).thenReturn(confirmada);

        EstimacionDTO dto = servicio.confirmar(10L, req, "medico1@saludoax.com");

        assertThat(dto.isConfirmada()).isTrue();
        assertThat(dto.getGravedad()).isEqualTo("MODERADA");
        assertThat(dto.getGravedadSugerida()).isEqualTo("URGENTE");
        assertThat(dto.getTiempoSugeridoMin()).isEqualTo(40);
    }
}
```

### 11.61 `backend/src/test/java/com/saludoax/backend/service/EstimacionValidadorClinicoTest.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EstimacionValidadorClinicoTest {

    private final EstimacionValidadorClinico validador =
            new EstimacionValidadorClinico(new FallbackEstimacionService());

    private final Cita citaModerada = DatosPrueba.citaConVitales(150, 85, 30);

    @Test
    void descartaIaQueSubestimaLaGravedad() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.LEVE, 10, OrigenEstimacion.IA);

        EstimacionResultado resultado = validador.validar(ia, citaModerada);

        assertThat(resultado.getGravedad()).isEqualTo(Gravedad.MODERADA);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(25);
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
    }

    @Test
    void aceptaIaQueIgualaLaGravedadMinima() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.MODERADA, 30, OrigenEstimacion.IA);

        EstimacionResultado resultado = validador.validar(ia, citaModerada);

        assertThat(resultado).isSameAs(ia);
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.IA);
    }

    @Test
    void aceptaIaQueSuperaLaGravedadMinima() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.URGENTE, 45, OrigenEstimacion.IA);

        assertThat(validador.validar(ia, citaModerada)).isSameAs(ia);
    }

    @Test
    void descartaIaConTiempoMenorAUnMinuto() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.URGENTE, 0, OrigenEstimacion.IA);

        EstimacionResultado resultado = validador.validar(ia, citaModerada);

        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(25);
    }

    @Test
    void descartaIaConTiempoMayorA240() {
        EstimacionResultado ia = new EstimacionResultado(Gravedad.URGENTE, 241, OrigenEstimacion.IA);

        assertThat(validador.validar(ia, citaModerada).getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
    }
}
```

### 11.62 `backend/src/test/java/com/saludoax/backend/service/FallbackEstimacionServiceTest.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.dto.EstimacionResultado;
import com.saludoax.backend.model.Gravedad;
import com.saludoax.backend.model.OrigenEstimacion;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class FallbackEstimacionServiceTest {

    private final FallbackEstimacionService servicio = new FallbackEstimacionService();

    @ParameterizedTest(name = "{0}: {1}/{2} a {3} anios -> {4} {5} min")
    @CsvSource(nullValues = "NULO", value = {
            "normal adulto joven,                 120, 80, 30, LEVE, 15",
            "sistolica 140,                       140, 80, 30, MODERADA, 25",
            "diastolica 90,                       120, 90, 30, MODERADA, 25",
            "sistolica 85 hipotension,            85, 60, 30, MODERADA, 25",
            "sistolica 180 crisis,                180, 100, 30, URGENTE, 40",
            "diastolica 120 crisis,               120, 120, 30, URGENTE, 40",
            "limite 179/119 sin crisis,           179, 119, 30, MODERADA, 25",
            "limite 139/89 normal,                139, 89, 30, LEVE, 15",
            "sistolica 90 no es hipotension,      90, 60, 30, LEVE, 15",
            "sistolica 89 hipotension,            89, 60, 30, MODERADA, 25",
            "edad 65 sube LEVE a MODERADA,        120, 80, 65, MODERADA, 25",
            "edad 64 no sube,                     120, 80, 64, LEVE, 15",
            "edad 70 sube MODERADA a URGENTE,     150, 95, 70, URGENTE, 40",
            "edad 80 con crisis sigue URGENTE,    190, 130, 80, URGENTE, 40",
            "sin vitales,                         NULO, NULO, 30, LEVE, 15",
            "sin vitales ni edad,                 NULO, NULO, NULO, LEVE, 15",
            "sin vitales y edad 70,               NULO, NULO, 70, MODERADA, 25",
            "solo diastolica 95,                  NULO, 95, 30, MODERADA, 25"
    })
    void calculaGravedadYDuracion(String escenario, Integer sistolica, Integer diastolica, Integer edad,
                                  Gravedad esperada, int minutosEsperados) {
        EstimacionResultado resultado = servicio.estimar(DatosPrueba.citaConVitales(sistolica, diastolica, edad));

        assertThat(resultado.getGravedad()).isEqualTo(esperada);
        assertThat(resultado.getTiempoEstimadoMin()).isEqualTo(minutosEsperados);
        assertThat(resultado.getOrigen()).isEqualTo(OrigenEstimacion.RESPALDO);
    }
}
```

### 11.63 `backend/src/test/java/com/saludoax/backend/service/SalaEsperaServiceTest.java` (NUEVO)

```java
package com.saludoax.backend.service;

import com.saludoax.backend.exception.ConflictoException;
import com.saludoax.backend.model.Cita;
import com.saludoax.backend.model.EstadoCita;
import com.saludoax.backend.model.EstadoTurno;
import com.saludoax.backend.model.TurnoSalaEspera;
import com.saludoax.backend.repository.TurnoSalaEsperaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaEsperaServiceTest {

    private TurnoSalaEsperaRepository repositorio;
    private SalaEsperaService servicio;
    private Cita cita;

    @BeforeEach
    void preparar() {
        repositorio = mock(TurnoSalaEsperaRepository.class);
        servicio = new SalaEsperaService(repositorio);
        cita = DatosPrueba.citaConVitales(120, 80, 30);
    }

    private TurnoSalaEspera turno(EstadoTurno estado) {
        TurnoSalaEspera turno = new TurnoSalaEspera();
        turno.setId(3L);
        turno.setCita(cita);
        turno.setEstado(estado);
        when(repositorio.findByCitaId(10L)).thenReturn(Optional.of(turno));
        return turno;
    }

    @Test
    void iniciaTurnoEnEspera() {
        TurnoSalaEspera turno = turno(EstadoTurno.ESPERANDO);

        servicio.iniciar(10L);

        assertThat(turno.getEstado()).isEqualTo(EstadoTurno.EN_CONSULTA);
    }

    @Test
    void noIniciaTurnoYaEnConsulta() {
        turno(EstadoTurno.EN_CONSULTA);

        assertThatThrownBy(() -> servicio.iniciar(10L))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El turno no esta en espera");
    }

    @Test
    void noIniciaTurnoFinalizado() {
        turno(EstadoTurno.FINALIZADO);

        assertThatThrownBy(() -> servicio.iniciar(10L)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void soloUnaConsultaEnCursoPorMedico() {
        TurnoSalaEspera turno = turno(EstadoTurno.ESPERANDO);
        when(repositorio.existsByCitaMedicoIdAndEstado(1L, EstadoTurno.EN_CONSULTA)).thenReturn(true);

        assertThatThrownBy(() -> servicio.iniciar(10L))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El medico ya tiene una consulta en curso");
        assertThat(turno.getEstado()).isEqualTo(EstadoTurno.ESPERANDO);
    }

    @Test
    void finalizaConsultaYMarcaCitaAtendida() {
        TurnoSalaEspera turno = turno(EstadoTurno.EN_CONSULTA);

        servicio.finalizar(10L);

        assertThat(turno.getEstado()).isEqualTo(EstadoTurno.FINALIZADO);
        assertThat(cita.getEstado()).isEqualTo(EstadoCita.ATENDIDA);
    }

    @Test
    void noFinalizaTurnoEnEspera() {
        turno(EstadoTurno.ESPERANDO);

        assertThatThrownBy(() -> servicio.finalizar(10L))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("El turno no esta en consulta");
    }

    @Test
    void noFinalizaTurnoYaFinalizado() {
        turno(EstadoTurno.FINALIZADO);

        assertThatThrownBy(() -> servicio.finalizar(10L)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void turnoInexistenteDevuelveError() {
        when(repositorio.findByCitaId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.iniciar(10L)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void retiraSoloTurnosEnEspera() {
        TurnoSalaEspera turno = turno(EstadoTurno.ESPERANDO);

        servicio.retirarTurnoEnEspera(10L);

        verify(repositorio).delete(turno);
    }

    @Test
    void noRetiraTurnoEnConsulta() {
        turno(EstadoTurno.EN_CONSULTA);

        servicio.retirarTurnoEnEspera(10L);

        verify(repositorio, never()).delete(any());
    }
}
```

### 11.64 `backend/src/test/resources/application.properties` (NUEVO)

```properties
spring.application.name=saludoax-pruebas
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.default_batch_fetch_size=16
spring.flyway.enabled=true
jwt.secret=clave-de-pruebas-que-no-es-secreta-y-tiene-mas-de-sesenta-y-cuatro-bytes-de-largo-0123456789
jwt.expiration-ms=1800000
app.ia.api-key=clave-falsa
app.ia.api-url=http://127.0.0.1:9/v1/chat/completions
app.ia.model=modelo-falso
spring.mail.host=127.0.0.1
spring.mail.port=2599
spring.mail.username=pruebas
spring.mail.password=pruebas
app.frontend-url=http://localhost:5173
```

### 11.65 `backend/src/test/resources/docker-java.properties` (NUEVO)

```properties
api.version=1.44
```

### 11.66 `backend/bruno/Citas/Confirmar Estimacion.bru` (NUEVO)

```text
meta {
  name: Confirmar Estimacion
  type: http
  seq: 5
}

put {
  url: {{baseUrl}}/api/citas/{{citaId}}/estimacion/confirmacion
  body: json
  auth: none
}

headers {
  Authorization: Bearer {{tokenMedico}}
  Content-Type: application/json
}

body:json {
  {
    "gravedad": "MODERADA",
    "tiempoEstimadoMin": 30
  }
}

tests {
  test("status is 200", function() {
    expect(res.getStatus()).to.equal(200);
  });
  test("valores finales confirmados y sugeridos conservados", function() {
    expect(res.body.confirmada).to.equal(true);
    expect(res.body.gravedad).to.equal("MODERADA");
    expect(res.body.tiempoEstimadoMin).to.equal(30);
    expect(res.body.gravedadSugerida).to.be.a("string");
    expect(res.body.tiempoSugeridoMin).to.be.a("number");
  });
}
```

### 11.67 `backend/bruno/Citas/Crear Cita.bru` (MODIFICADO)

```text
meta {
  name: Crear Cita
  type: http
  seq: 1
}

post {
  url: {{baseUrl}}/api/citas
  body: json
  auth: none
}

headers {
  Authorization: Bearer {{tokenAdmin}}
  Content-Type: application/json
}

script:pre-request {
  const pad = (n) => String(n).padStart(2, "0");
  const lunes = new Date();
  lunes.setHours(0, 0, 0, 0);
  const diasHastaLunes = ((8 - lunes.getDay()) % 7) || 7;
  lunes.setDate(lunes.getDate() + diasHastaLunes + 7 * (1 + Math.floor(Math.random() * 40)));
  const minutos = 8 * 60 + 30 * Math.floor(Math.random() * 12);
  const fecha = `${lunes.getFullYear()}-${pad(lunes.getMonth() + 1)}-${pad(lunes.getDate())}`;
  const hora = `${pad(Math.floor(minutos / 60))}:${pad(minutos % 60)}`;
  const domingo = new Date(lunes);
  domingo.setDate(lunes.getDate() - 1);
  bru.setVar("fechaLunes", fecha);
  bru.setVar("horaCita", hora);
  bru.setVar("fechaFutura", `${fecha}T${hora}:00`);
  bru.setVar("fechaDomingo", `${domingo.getFullYear()}-${pad(domingo.getMonth() + 1)}-${pad(domingo.getDate())}T09:00:00`);
}

body:json {
  {
    "pacienteId": 1,
    "medicoId": 1,
    "fechaHora": "{{fechaFutura}}",
    "presionSistolica": 190,
    "presionDiastolica": 125,
    "pesoKg": 70,
    "contextoSalud": "Dolor de pecho intenso"
  }
}

script:post-response {
  bru.setVar("citaId", res.body.id);
}

tests {
  test("status is 201", function() {
    expect(res.getStatus()).to.equal(201);
  });
  test("cita creada en estado PENDIENTE dentro de la agenda", function() {
    expect(res.body.estado).to.equal("PENDIENTE");
    expect(res.body.fechaHora).to.equal(bru.getVar("fechaFutura"));
  });
}
```

### 11.68 `backend/bruno/Citas/Doble Reserva 409.bru` (NUEVO)

```text
meta {
  name: Doble Reserva 409
  type: http
  seq: 2
}

post {
  url: {{baseUrl}}/api/citas
  body: json
  auth: none
}

headers {
  Authorization: Bearer {{tokenPaciente}}
  Content-Type: application/json
}

body:json {
  {
    "medicoId": 1,
    "fechaHora": "{{fechaFutura}}"
  }
}

tests {
  test("status is 409", function() {
    expect(res.getStatus()).to.equal(409);
  });
  test("mensaje de horario ocupado", function() {
    expect(res.body.mensaje).to.equal("El horario seleccionado ya esta ocupado");
  });
}
```

### 11.69 `backend/bruno/Citas/Estimar Cita.bru` (MODIFICADO)

```text
meta {
  name: Estimar Cita
  type: http
  seq: 4
}

post {
  url: {{baseUrl}}/api/citas/{{citaId}}/estimar
  body: none
  auth: none
}

headers {
  Authorization: Bearer {{tokenMedico}}
}

tests {
  test("status is 200", function() {
    expect(res.getStatus()).to.equal(200);
  });
  test("estimacion sin confirmar con origen", function() {
    expect(res.body.confirmada).to.equal(false);
    expect(["IA", "RESPALDO"]).to.include(res.body.origen);
  });
  test("devuelve gravedad y tiempo estimado", function() {
    expect(["LEVE", "MODERADA", "URGENTE"]).to.include(res.body.gravedad);
    expect(res.body.tiempoEstimadoMin).to.be.a("number");
  });
}
```

### 11.70 `backend/bruno/Citas/Fuera de Horario 400.bru` (NUEVO)

```text
meta {
  name: Fuera de Horario 400
  type: http
  seq: 3
}

post {
  url: {{baseUrl}}/api/citas
  body: json
  auth: none
}

headers {
  Authorization: Bearer {{tokenPaciente}}
  Content-Type: application/json
}

body:json {
  {
    "medicoId": 1,
    "fechaHora": "{{fechaDomingo}}"
  }
}

tests {
  test("status is 400", function() {
    expect(res.getStatus()).to.equal(400);
  });
  test("mensaje de agenda", function() {
    expect(res.body.mensaje).to.equal("Horario fuera de la agenda del medico");
  });
}
```

### 11.71 `backend/bruno/Citas/Obtener Estimacion.bru` (MODIFICADO)

```text
meta {
  name: Obtener Estimacion
  type: http
  seq: 6
}

get {
  url: {{baseUrl}}/api/citas/{{citaId}}/estimacion
  body: none
  auth: none
}

headers {
  Authorization: Bearer {{tokenAdmin}}
}

tests {
  test("status is 200", function() {
    expect(res.getStatus()).to.equal(200);
  });
  test("la estimacion pertenece a la cita creada", function() {
    expect(res.body.citaId).to.equal(bru.getVar("citaId"));
  });
  test("conserva la confirmacion del medico", function() {
    expect(res.body.confirmada).to.equal(true);
    expect(res.body.gravedad).to.equal("MODERADA");
    expect(res.body.tiempoEstimadoMin).to.equal(30);
  });
}
```

### 11.72 `backend/bruno/Errores/401 - Sin Token.bru` (NUEVO)

```text
meta {
  name: 401 - Sin Token
  type: http
  seq: 6
}

get {
  url: {{baseUrl}}/api/pacientes/mi-perfil
  body: none
  auth: none
}

tests {
  test("status is 401", function() {
    expect(res.getStatus()).to.equal(401);
  });
  test("cuerpo JSON uniforme", function() {
    expect(res.body.status).to.equal(401);
    expect(res.body.mensaje).to.be.a("string");
  });
}
```

### 11.73 `backend/bruno/Errores/403 - Login Cuenta Desactivada.bru` (NUEVO)

```text
meta {
  name: 403 - Login Cuenta Desactivada
  type: http
  seq: 9
}

post {
  url: {{baseUrl}}/api/auth/login
  body: json
  auth: none
}

headers {
  Content-Type: application/json
}

body:json {
  {
    "email": "paciente10@correo.com",
    "password": "Paciente123!"
  }
}

tests {
  test("status is 403", function() {
    expect(res.getStatus()).to.equal(403);
  });
  test("mensaje de cuenta desactivada", function() {
    expect(res.body.mensaje).to.equal("Cuenta desactivada");
  });
}
```

### 11.74 `backend/bruno/Errores/403 - Rol Incorrecto.bru` (MODIFICADO)

```text
meta {
  name: 403 - Rol Incorrecto
  type: http
  seq: 3
}

post {
  url: {{baseUrl}}/api/admin/medicos
  body: json
  auth: none
}

headers {
  Authorization: Bearer {{tokenPaciente}}
  Content-Type: application/json
}

body:json {
  {
    "nombre": "Dr Prueba",
    "email": "drprueba@saludoax.com",
    "password": "Medico123!",
    "cedula": "CED-BRUNO-403",
    "consultorio": "C1",
    "especialidades": [1],
    "horarios": [{ "diaSemana": "LUNES", "horaInicio": "08:00", "horaFin": "12:00" }]
  }
}

tests {
  test("status is 403", function() {
    expect(res.getStatus()).to.equal(403);
  });
  test("mensaje de permiso denegado", function() {
    expect(res.body.mensaje).to.equal("No tienes permiso para realizar esta accion");
  });
}
```

### 11.75 `backend/bruno/Errores/Buscar Usuario a Desactivar.bru` (NUEVO)

```text
meta {
  name: Buscar Usuario a Desactivar
  type: http
  seq: 7
}

get {
  url: {{baseUrl}}/api/admin/usuarios?busqueda=paciente10@correo.com
  body: none
  auth: none
}

params:query {
  busqueda: paciente10@correo.com
}

headers {
  Authorization: Bearer {{tokenAdmin}}
}

script:post-response {
  bru.setVar("usuarioDesactivarId", res.body.contenido[0].id);
}

tests {
  test("status is 200", function() {
    expect(res.getStatus()).to.equal(200);
  });
  test("encuentra al usuario", function() {
    expect(res.body.contenido[0].email).to.equal("paciente10@correo.com");
  });
}
```

### 11.76 `backend/bruno/Errores/Desactivar Usuario.bru` (NUEVO)

```text
meta {
  name: Desactivar Usuario
  type: http
  seq: 8
}

patch {
  url: {{baseUrl}}/api/admin/usuarios/{{usuarioDesactivarId}}/desactivar
  body: none
  auth: none
}

headers {
  Authorization: Bearer {{tokenAdmin}}
}

tests {
  test("status is 200", function() {
    expect(res.getStatus()).to.equal(200);
  });
}
```

### 11.77 `backend/bruno/Errores/Reactivar Usuario.bru` (NUEVO)

```text
meta {
  name: Reactivar Usuario
  type: http
  seq: 10
}

patch {
  url: {{baseUrl}}/api/admin/usuarios/{{usuarioDesactivarId}}/reactivar
  body: none
  auth: none
}

headers {
  Authorization: Bearer {{tokenAdmin}}
}

tests {
  test("status is 200", function() {
    expect(res.getStatus()).to.equal(200);
  });
}
```

### 11.78 `backend/bruno/Medicos/Disponibilidad.bru` (NUEVO)

```text
meta {
  name: Disponibilidad
  type: http
  seq: 3
}

get {
  url: {{baseUrl}}/api/medicos/1/disponibilidad?fecha={{fechaLunes}}
  body: none
  auth: none
}

params:query {
  fecha: {{fechaLunes}}
}

headers {
  Authorization: Bearer {{tokenPaciente}}
}

tests {
  test("status is 200", function() {
    expect(res.getStatus()).to.equal(200);
  });
  test("lista franjas de 30 minutos", function() {
    expect(res.body).to.be.an("array").that.is.not.empty;
    expect(res.body[0]).to.have.property("hora");
    expect(res.body[0]).to.have.property("disponible");
  });
  test("la franja reservada aparece ocupada", function() {
    const reservada = res.body.find((f) => f.hora === bru.getVar("horaCita"));
    expect(reservada).to.exist;
    expect(reservada.disponible).to.equal(false);
  });
}
```

### 11.79 `frontend/package.json` (MODIFICADO)

```json
{
  "name": "saludoax-frontend",
  "private": true,
  "version": "0.1.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview",
    "test": "vitest run"
  },
  "dependencies": {
    "@tailwindcss/vite": "^4.3.3",
    "axios": "^1.7.4",
    "lucide-react": "^1.27.0",
    "react": "^18.3.1",
    "react-dom": "^18.3.1",
    "react-router-dom": "^6.26.0",
    "tailwindcss": "^4.3.3"
  },
  "devDependencies": {
    "@testing-library/dom": "^10.4.2",
    "@testing-library/jest-dom": "^6.9.1",
    "@testing-library/react": "^16.3.3",
    "@testing-library/user-event": "^14.6.14",
    "@vitejs/plugin-react": "^4.3.1",
    "jsdom": "^25.0.1",
    "vite": "^5.4.1",
    "vitest": "^2.1.9"
  }
}
```

### 11.80 `frontend/src/App.jsx` (MODIFICADO)

```jsx
import { BrowserRouter, Routes, Route, Navigate, Outlet } from 'react-router-dom'
import { AuthProvider, useAuth } from './context/AuthContext'
import Login from './pages/Login'
import Register from './pages/Register'
import RecuperarPassword from './pages/RecuperarPassword'
import RestablecerPassword from './pages/RestablecerPassword'
import RegistroSalud from './pages/RegistroSalud'
import MisCitas from './pages/MisCitas'
import AgendarCita from './pages/AgendarCita'
import MiEspera from './pages/MiEspera'
import AdminUsuarios from './pages/AdminUsuarios'
import AdminMedicos from './pages/AdminMedicos'
import AgendaMedico from './pages/AgendaMedico'
import SalaEspera from './pages/SalaEspera'
import AvisoGlobal from './components/AvisoGlobal'

function PrivateRoute({ children, allowedRoles }) {
  const { user } = useAuth()

  if (!user) return <Navigate to="/login" replace />
  if (allowedRoles && !allowedRoles.includes(user.rol)) return <Navigate to="/" replace />

  return children
}

function HomeRedirect() {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />

  const redirectMap = {
    ADMIN: '/admin/usuarios',
    MEDICO: '/medico/agenda',
    PACIENTE: '/mis-citas',
  }
  return <Navigate to={redirectMap[user.rol] || '/'} replace />
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AvisoGlobal />
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/recuperar" element={<RecuperarPassword />} />
          <Route path="/restablecer/:token" element={<RestablecerPassword />} />

          <Route path="/" element={<PrivateRoute><HomeRedirect /></PrivateRoute>} />

          <Route path="/salud" element={<PrivateRoute allowedRoles={['PACIENTE']}><RegistroSalud /></PrivateRoute>} />
          <Route path="/mis-citas" element={<PrivateRoute allowedRoles={['PACIENTE']}><MisCitas /></PrivateRoute>} />
          <Route path="/agendar-cita" element={<PrivateRoute allowedRoles={['PACIENTE']}><AgendarCita /></PrivateRoute>} />
          <Route path="/mi-espera" element={<PrivateRoute allowedRoles={['PACIENTE']}><MiEspera /></PrivateRoute>} />

          <Route path="/medico/agenda" element={<PrivateRoute allowedRoles={['MEDICO']}><AgendaMedico /></PrivateRoute>} />
          <Route path="/medico/sala-espera" element={<PrivateRoute allowedRoles={['MEDICO']}><SalaEspera /></PrivateRoute>} />

          <Route path="/admin/usuarios" element={<PrivateRoute allowedRoles={['ADMIN']}><AdminUsuarios /></PrivateRoute>} />
          <Route path="/admin/medicos" element={<PrivateRoute allowedRoles={['ADMIN']}><AdminMedicos /></PrivateRoute>} />

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
```

### 11.81 `frontend/src/api/authService.js` (MODIFICADO)

```javascript
import axiosClient from './axiosClient'

export async function login(email, password) {
  try {
    const { data } = await axiosClient.post('/auth/login', { email, password })
    localStorage.setItem('saludoax_token', data.token)
    localStorage.setItem('saludoax_user', JSON.stringify({ email: data.email, rol: data.rol, nombre: data.nombre }))
    return data
  } catch (error) {
    if (!error.response) {
      throw new Error('No se pudo conectar con el servidor. Revisa tu conexion.')
    }
    throw new Error(error.response.data?.mensaje || 'Correo o contrasena incorrectos.')
  }
}

export async function register(email, password) {
  const { data } = await axiosClient.post('/auth/register', { email, password })
  localStorage.setItem('saludoax_token', data.token)
  localStorage.setItem('saludoax_user', JSON.stringify({ email: data.email, rol: data.rol, nombre: data.nombre }))
  return data
}

export async function logout() {
  try {
    await axiosClient.post('/auth/logout')
  } catch {
    // Si el backend no responde, igual cerramos sesion localmente
  } finally {
    localStorage.removeItem('saludoax_token')
    localStorage.removeItem('saludoax_user')
  }
}

function tokenExpirado() {
  const token = localStorage.getItem('saludoax_token')
  if (!token) return true
  try {
    const payload = JSON.parse(atob(token.split('.')[1]))
    return payload.exp * 1000 < Date.now()
  } catch {
    return true
  }
}

export function getCurrentUser() {
  if (tokenExpirado()) {
    localStorage.removeItem('saludoax_token')
    localStorage.removeItem('saludoax_user')
    return null
  }
  const raw = localStorage.getItem('saludoax_user')
  return raw ? JSON.parse(raw) : null
}
```

### 11.82 `frontend/src/api/axiosClient.js` (MODIFICADO)

```javascript
import axios from 'axios'

export const EVENTO_AVISO = 'saludoax:aviso'

const axiosClient = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
})

axiosClient.interceptors.request.use((config) => {
    const token = localStorage.getItem('saludoax_token')
    if (token) {
        config.headers.Authorization = `Bearer ${token}`
    }
    return config
})

export function manejarErrorRespuesta(error) {
    const estado = error.response?.status
    const url = error.config?.url || ''
    const mensaje = error.response?.data?.mensaje

    if (estado === 401 && !url.includes('/auth/login')) {
        localStorage.removeItem('saludoax_token')
        localStorage.removeItem('saludoax_user')
        if (window.location.pathname !== '/login') {
            window.location.href = '/login'
        }
    } else if ((estado === 403 || estado === 409) && mensaje && !url.includes('/auth/')) {
        window.dispatchEvent(new CustomEvent(EVENTO_AVISO, { detail: { estado, mensaje } }))
    }
    return Promise.reject(error)
}

axiosClient.interceptors.response.use((response) => response, manejarErrorRespuesta)

export default axiosClient
```

### 11.83 `frontend/src/api/citaService.js` (MODIFICADO)

```javascript
import axiosClient from './axiosClient'

export async function crearCita(datos) {
  const { data } = await axiosClient.post('/citas', datos)
  return data
}

export async function listarCitasPorPaciente(pacienteId, page = 0, size = 10) {
  const { data } = await axiosClient.get(`/citas/paciente/${pacienteId}`, {
    params: { page, size, sort: 'fechaHora,desc' },
  })
  return data
}

export async function listarCitasPorMedico(medicoId, page = 0, size = 10) {
  const { data } = await axiosClient.get(`/citas/medico/${medicoId}`, {
    params: { page, size, sort: 'fechaHora,asc' },
  })
  return data
}

export async function cambiarEstadoCita(citaId, estado) {
  const { data } = await axiosClient.patch(`/citas/${citaId}/estado`, { estado })
  return data
}
```

### 11.84 `frontend/src/api/especialidadService.js` (MODIFICADO)

```javascript
import axiosClient from './axiosClient'

export async function listarEspecialidades() {
    const { data } = await axiosClient.get('/especialidades')
    return data
}
```

### 11.85 `frontend/src/api/estimacionService.js` (MODIFICADO)

```javascript
import axiosClient from './axiosClient'

export async function estimarCita(citaId) {
    const { data } = await axiosClient.post(`/citas/${citaId}/estimar`)
    return data
}

export async function confirmarEstimacion(citaId, gravedad, tiempoEstimadoMin) {
    const { data } = await axiosClient.put(`/citas/${citaId}/estimacion/confirmacion`, { gravedad, tiempoEstimadoMin })
    return data
}
```

### 11.86 `frontend/src/api/medicoService.js` (MODIFICADO)

```javascript
import axiosClient from './axiosClient'

export async function listarMedicos(page = 0, size = 10, filtros = {}) {
  const { data } = await axiosClient.get('/medicos', { params: { page, size, ...filtros } })
  return data
}

export async function obtenerMiPerfil() {
  const { data } = await axiosClient.get('/medicos/mi-perfil')
  return data
}

export async function obtenerDisponibilidad(medicoId, fecha) {
  const { data } = await axiosClient.get(`/medicos/${medicoId}/disponibilidad`, { params: { fecha } })
  return data
}
```

### 11.87 `frontend/src/api/pacienteService.js` (MODIFICADO)

```javascript
import axiosClient from './axiosClient'

export async function crearPerfilPaciente(datos) {
  const { data } = await axiosClient.post('/pacientes', datos)
  return data
}

export async function obtenerMiPerfil() {
  const { data } = await axiosClient.get('/pacientes/mi-perfil')
  return data
}

export async function actualizarPerfilPaciente(id, datos) {
  const { data } = await axiosClient.put(`/pacientes/${id}`, datos)
  return data
}

export async function obtenerUltimosVitales() {
  const { data } = await axiosClient.get('/pacientes/ultimos-vitales')
  return data
}
```

### 11.88 `frontend/src/components/AvisoGlobal.jsx` (NUEVO)

```jsx
import { useEffect, useState } from 'react'
import { EVENTO_AVISO } from '../api/axiosClient'

export default function AvisoGlobal() {
  const [aviso, setAviso] = useState(null)

  useEffect(() => {
    let temporizador
    const mostrar = (evento) => {
      setAviso(evento.detail)
      clearTimeout(temporizador)
      temporizador = setTimeout(() => setAviso(null), 6000)
    }
    window.addEventListener(EVENTO_AVISO, mostrar)
    return () => {
      window.removeEventListener(EVENTO_AVISO, mostrar)
      clearTimeout(temporizador)
    }
  }, [])

  if (!aviso) return null

  const esConflicto = aviso.estado === 409
  return (
    <div className="fixed top-4 right-4 left-4 sm:left-auto sm:w-96 z-50" role="alert">
      <div className={`flex items-start gap-3 rounded-xl border px-4 py-3 text-sm shadow-lg bg-white ${esConflicto ? 'border-moderada text-moderada' : 'border-urgente text-urgente'}`}>
        <span className="flex-1">
          <span className="block font-semibold">{esConflicto ? 'No se pudo completar la operación' : 'Acceso denegado'}</span>
          <span className="block text-ink">{aviso.mensaje}</span>
        </span>
        <button type="button" onClick={() => setAviso(null)} className="text-muted hover:text-ink" aria-label="Cerrar aviso">✕</button>
      </div>
    </div>
  )
}
```

### 11.89 `frontend/src/components/Header.jsx` (MODIFICADO)

```jsx
import { useAuth } from '../context/AuthContext'
import { useNavigate } from 'react-router-dom'
import { LogOut } from 'lucide-react'

function getInitials(name) {
  if (!name) return '??'
  const parts = name.split(' ')
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase()
  return name.slice(0, 2).toUpperCase()
}

export default function Header({ title, subtitle, accion, onAbrirMenu }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  const hoy = new Date().toLocaleDateString('es-MX', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  })

  const nombre = user?.nombre || user?.email || ''
  const email = user?.email || ''
  const iniciales = getInitials(nombre)

  return (
      <header className="h-16 shrink-0 bg-white border-b border-line flex items-center justify-between gap-3 px-4 sm:px-6 lg:px-8">
        <div className="flex items-center gap-3 sm:gap-4 min-w-0">
          <button
              type="button"
              onClick={onAbrirMenu}
              className="lg:hidden rounded-lg border border-line p-2 text-muted hover:bg-subtle hover:text-ink"
              aria-label="Abrir menú"
              aria-controls="menu-lateral"
          >
            <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="2" stroke="currentColor" className="w-5 h-5">
              <path strokeLinecap="round" strokeLinejoin="round" d="M3.75 6.75h16.5M3.75 12h16.5m-16.5 5.25h16.5" />
            </svg>
          </button>
          <h1 className="text-lg font-semibold tracking-[-0.01em] truncate">{title}</h1>
          {subtitle && <span className="text-sm text-muted hidden md:inline truncate">{subtitle}</span>}
          {!subtitle && <span className="text-sm text-muted hidden md:inline capitalize">{hoy}</span>}
          {accion && <div className="shrink-0">{accion}</div>}
        </div>

        <div className="flex items-center gap-4 shrink-0">
          <div className="flex items-center gap-3">
          <span className="w-9 h-9 rounded-full bg-brand-700 text-white text-xs font-semibold flex items-center justify-center">
            {iniciales}
          </span>
            <span className="leading-tight hidden md:block">
            <span className="block text-sm font-semibold truncate max-w-[180px]">{nombre}</span>
            <span className="block text-xs text-muted truncate max-w-[180px]">{email}</span>
          </span>
          </div>
          <button
              onClick={handleLogout}
              className="flex items-center gap-2 rounded-lg border border-line px-3 py-2 text-sm font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150"
          >
            <LogOut className="w-5 h-5" />
            <span className="hidden sm:inline">Cerrar sesión</span>
          </button>
        </div>
      </header>
  )
}
```

### 11.90 `frontend/src/components/Layout.jsx` (MODIFICADO)

```jsx
import { useState } from 'react'
import Sidebar from './Sidebar'
import Header from './Header'
import { useAuth } from '../context/AuthContext'

export default function Layout({ title, subtitle, accion, children }) {
    const { user } = useAuth()
    const [menuAbierto, setMenuAbierto] = useState(false)

    return (
        <div className="flex min-h-screen bg-canvas text-ink antialiased">
            <Sidebar rol={user?.rol} abierto={menuAbierto} onCerrar={() => setMenuAbierto(false)} />
            <div className="flex-1 flex flex-col min-w-0">
                <Header title={title} subtitle={subtitle} accion={accion} onAbrirMenu={() => setMenuAbierto(true)} />
                <main className="flex-1 p-4 sm:p-6 lg:p-8 overflow-y-auto">
                    {children}
                </main>
            </div>
        </div>
    )
}
```

### 11.91 `frontend/src/components/LogoMarca.jsx` (NUEVO)

```jsx
export function LogoMarca({ size = 'w-11 h-11' }) {
  return (
    <span className={`${size} rounded-xl bg-brand-700 flex items-center justify-center text-white`}>
      <svg viewBox="0 0 32 32" className="w-6 h-6" fill="none" aria-hidden="true">
        <path d="M13 4h6v9h9v6h-9v9h-6v-9H4v-6h9V4z" fill="currentColor" opacity=".28"/>
        <path d="M4 16h5l3-6 4 12 3-6h9" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round"/>
      </svg>
    </span>
  );
}
```

### 11.92 `frontend/src/components/ModalNuevoMedico.jsx` (NUEVO)

```jsx
import { useState, useEffect } from 'react';
import axiosClient from '../api/axiosClient';
import { listarEspecialidades } from '../api/especialidadService';

export function ModalNuevoMedico({ abierto, onCerrar, onGuardado, datosIniciales = null }) {
  const [form, setForm] = useState({
    nombre: '', email: '', password: '', cedula: '', consultorio: '',
    especialidades: [], horarios: [],
  });
  const [catalogoEspecialidades, setCatalogoEspecialidades] = useState([]);
  const [errorGeneral, setErrorGeneral] = useState('');
  const [cargando, setCargando] = useState(false);
  const editando = datosIniciales !== null;

  useEffect(() => {
    if (abierto) {
      setForm({
        nombre: '', email: '', password: '', cedula: '', consultorio: '',
        especialidades: [], horarios: [],
      });
      setErrorGeneral('');
      listarEspecialidades().then(setCatalogoEspecialidades).catch(() => setCatalogoEspecialidades([]));
    }
  }, [abierto]);

  useEffect(() => {
    if (datosIniciales) {
      setForm({
        nombre: datosIniciales.nombre || '',
        email: datosIniciales.email || '',
        password: '',
        cedula: datosIniciales.cedula || '',
        consultorio: datosIniciales.consultorio || '',
        especialidades: datosIniciales.especialidadesAdicionales?.map((e) => e.id) || [],
        horarios: datosIniciales.horarios?.map((h) => ({
          diaSemana: h.diaSemana,
          horaInicio: h.horaInicio.slice(0, 5),
          horaFin: h.horaFin.slice(0, 5),
        })) || [],
      });
    }
  }, [datosIniciales]);

  function actualizar(campo, valor) {
    setForm((f) => ({ ...f, [campo]: valor }));
  }

  function actualizarHorario(index, campo, valor) {
    setForm((f) => {
      const nuevos = [...f.horarios];
      nuevos[index] = { ...nuevos[index], [campo]: valor };
      return { ...f, horarios: nuevos };
    });
  }

  function agregarHorario() {
    setForm((f) => ({
      ...f,
      horarios: [...f.horarios, { diaSemana: '', horaInicio: '', horaFin: '' }],
    }));
  }

  function quitarHorario(index) {
    setForm((f) => ({
      ...f,
      horarios: f.horarios.filter((_, i) => i !== index),
    }));
  }

  async function manejarEnvio(evento) {
    evento.preventDefault();
    setErrorGeneral('');

    if (!form.nombre.trim()) {
      setErrorGeneral('El nombre es obligatorio.');
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      setErrorGeneral('Correo inválido.');
      return;
    }
    if (!editando && !/^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$/.test(form.password)) {
      setErrorGeneral('Contraseña mínima 8 caracteres, mayúscula, número y especial.');
      return;
    }

    setCargando(true);
    try {
      const payload = { ...form, rol: 'MEDICO' };
      if (editando) {
        await axiosClient.put(`/admin/medicos/${datosIniciales.id}`, payload);
      } else {
        await axiosClient.post('/admin/medicos', payload);
      }
      onGuardado();
    } catch (error) {
      setErrorGeneral(error.response?.data?.mensaje || 'No se pudo guardar el médico.');
    } finally {
      setCargando(false);
    }
  }

  if (!abierto) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-ink/50 p-4" role="dialog" aria-modal="true" aria-labelledby="modal-medico">
      <div className="w-full max-w-[720px] max-h-[90vh] overflow-y-auto rounded-xl bg-white shadow-[0_20px_40px_-12px_rgba(15,23,42,0.35)]">
        <div className="px-6 py-5 border-b border-line flex items-start justify-between gap-4 sticky top-0 bg-white z-10">
          <div>
            <h2 id="modal-medico" className="text-base font-semibold">{editando ? 'Editar médico' : 'Nuevo médico'}</h2>
            <p className="mt-1 text-sm text-muted">Los campos con * son obligatorios.</p>
          </div>
          <button type="button" onClick={onCerrar} className="shrink-0 text-muted hover:text-ink" aria-label="Cerrar">
            <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className="w-5 h-5">
              <path strokeLinecap="round" strokeLinejoin="round" d="M6 18 18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <form onSubmit={manejarEnvio} className="p-6 space-y-6" noValidate>
          {errorGeneral && <p className="text-xs text-urgente font-medium" role="alert">{errorGeneral}</p>}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
            <div className="col-span-2">
              <label htmlFor="nombre-medico" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Nombre completo *</label>
              <input
                id="nombre-medico" type="text" placeholder="Dra. Ana Gómez López"
                value={form.nombre} onChange={(e) => actualizar('nombre', e.target.value)}
                className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                required
              />
            </div>

            <div className="col-span-2">
              <label htmlFor="email-medico" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Correo electrónico *</label>
              <input
                id="email-medico" type="email"
                value={form.email} onChange={(e) => actualizar('email', e.target.value)}
                className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                required
              />
            </div>

            {editando ? (
              <div className="col-span-2">
                <label htmlFor="consultorio-medico" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Consultorio *</label>
                <input
                  id="consultorio-medico" type="text" placeholder="5"
                  value={form.consultorio} onChange={(e) => actualizar('consultorio', e.target.value)}
                  className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                />
              </div>
            ) : (
              <>
                <div className="col-span-2">
                  <label htmlFor="password-medico" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Contraseña inicial *</label>
                  <input
                    id="password-medico" type="password"
                    value={form.password} onChange={(e) => actualizar('password', e.target.value)}
                    className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                    required
                  />
                  <p className="mt-2 text-xs text-muted">Mínimo 8 caracteres, una mayúscula, un número y un carácter especial.</p>
                </div>
                <div className="col-span-2">
                  <label htmlFor="cedula-medico" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Cédula profesional *</label>
                  <input
                    id="cedula-medico" type="text" placeholder="12345678"
                    value={form.cedula} onChange={(e) => actualizar('cedula', e.target.value)}
                    className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink tabular-nums placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                    required
                  />
                </div>
                <div className="col-span-2">
                  <label htmlFor="consultorio-medico" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Consultorio *</label>
                  <input
                    id="consultorio-medico" type="text" placeholder="5"
                    value={form.consultorio} onChange={(e) => actualizar('consultorio', e.target.value)}
                    className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                    required
                  />
                </div>
              </>
            )}

            <div className="col-span-2">
              <label className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Especialidades (principal + adicionales) *</label>
              <div className="flex flex-wrap gap-2">
                {catalogoEspecialidades.map((esp) => (
                  <label key={esp.id} className="inline-flex items-center gap-2 rounded-full border px-3 py-1.5 text-sm cursor-pointer transition-colors duration-150">
                    <input
                      type="checkbox"
                      checked={form.especialidades.includes(esp.id)}
                      onChange={(e) => {
                        if (e.target.checked) actualizar('especialidades', [...form.especialidades, esp.id]);
                        else actualizar('especialidades', form.especialidades.filter((id) => id !== esp.id));
                      }}
                      className="w-4 h-4 rounded border-line text-brand-700 focus:ring-2 focus:ring-brand-700/25"
                    />
                    <span>{esp.nombre}</span>
                  </label>
                ))}
              </div>
              {form.especialidades.length === 0 && <p className="mt-2 text-xs text-urgente">Selecciona al menos una especialidad.</p>}
            </div>

            <div className="col-span-2">
              <div className="flex items-center justify-between mb-3">
                <label className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted">Horarios de atención</label>
                <button type="button" onClick={agregarHorario} className="text-xs font-semibold text-brand-700 hover:text-brand-800 underline underline-offset-2">+ Agregar franja</button>
              </div>
              {form.horarios.length === 0 && <p className="text-xs text-muted mb-3">Sin horarios definidos aún.</p>}
              {form.horarios.map((h, i) => (
                <div key={i} className="grid grid-cols-2 sm:grid-cols-[1fr_1fr_1fr_auto] gap-3 mb-3 p-3 rounded-lg bg-subtle/50">
                  <select
                    value={h.diaSemana} onChange={(e) => actualizarHorario(i, 'diaSemana', e.target.value)}
                    className="rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                  >
                    <option value="">Día</option>
                    <option value="LUNES">Lunes</option>
                    <option value="MARTES">Martes</option>
                    <option value="MIERCOLES">Miércoles</option>
                    <option value="JUEVES">Jueves</option>
                    <option value="VIERNES">Viernes</option>
                    <option value="SABADO">Sábado</option>
                    <option value="DOMINGO">Domingo</option>
                  </select>
                  <input
                    type="time" value={h.horaInicio} onChange={(e) => actualizarHorario(i, 'horaInicio', e.target.value)}
                    className="rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                  />
                  <input
                    type="time" value={h.horaFin} onChange={(e) => actualizarHorario(i, 'horaFin', e.target.value)}
                    className="rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                  />
                  <button
                    type="button" onClick={() => quitarHorario(i)}
                    className="text-urgente hover:text-urgente/70 text-sm font-medium"
                  >
                    Quitar
                  </button>
                </div>
              ))}
            </div>
          </div>

          <div className="px-0 pt-4 border-t border-line flex justify-end gap-3">
            <button
              type="button" onClick={onCerrar}
              className="rounded-lg border border-line bg-white px-4 py-2.5 text-sm font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150"
            >
              Cancelar
            </button>
            <button
              type="submit" disabled={cargando}
              className="rounded-lg bg-brand-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-800 active:bg-brand-900 transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-brand-600 focus:ring-offset-2 disabled:opacity-60"
            >
              {cargando ? 'Guardando...' : editando ? 'Actualizar' : 'Crear médico'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
```

### 11.93 `frontend/src/components/ModalNuevoUsuario.jsx` (NUEVO)

```jsx
import { useEffect, useState } from 'react';
import axiosClient from '../api/axiosClient';

const PASSWORD_REGEX = /^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$/;
const ID_FORMULARIO = 'form-nuevo-usuario';
const ETIQUETAS_ROL = { ADMIN: 'Administrador', MEDICO: 'Médico', PACIENTE: 'Paciente' };

export function ModalNuevoUsuario({ abierto, onCerrar, onCreado, datosIniciales = null }) {
  const editando = datosIniciales !== null;
  const [form, setForm] = useState({
    rol: 'MEDICO', nombre: '', email: '', password: '', cedula: '', consultorio: '',
  });
  const [errores, setErrores] = useState({});
  const [errorGeneral, setErrorGeneral] = useState('');
  const [cargando, setCargando] = useState(false);

  useEffect(() => {
    if (!abierto) return;
    if (datosIniciales) {
      setForm({
        rol: datosIniciales.rol, nombre: datosIniciales.nombre, email: datosIniciales.email,
        password: '', cedula: '', consultorio: '',
      });
    } else {
      setForm({ rol: 'MEDICO', nombre: '', email: '', password: '', cedula: '', consultorio: '' });
    }
    setErrores({});
    setErrorGeneral('');
  }, [abierto, datosIniciales]);

  if (!abierto) return null;

  function actualizar(campo, valor) {
    setForm((f) => ({ ...f, [campo]: valor }));
  }

  function validar() {
    const nuevosErrores = {};
    if (!form.nombre.trim()) nuevosErrores.nombre = 'El nombre es obligatorio.';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) nuevosErrores.email = 'Correo inválido.';
    const passwordObligatoria = !editando;
    if (passwordObligatoria && !PASSWORD_REGEX.test(form.password)) {
      nuevosErrores.password = 'Mínimo 8 caracteres, una mayúscula, un número y un carácter especial.';
    }
    if (editando && form.password && !PASSWORD_REGEX.test(form.password)) {
      nuevosErrores.password = 'Mínimo 8 caracteres, una mayúscula, un número y un carácter especial.';
    }
    setErrores(nuevosErrores);
    return Object.keys(nuevosErrores).length === 0;
  }

  async function manejarEnvio(evento) {
    evento.preventDefault();
    setErrorGeneral('');
    if (!validar()) return;

    setCargando(true);
    try {
      if (editando) {
        await axiosClient.put(`/admin/usuarios/${datosIniciales.id}`, {
          nombre: form.nombre, email: form.email, password: form.password || undefined,
        });
      } else {
        await axiosClient.post('/admin/usuarios', form);
      }
      onCreado();
    } catch (error) {
      setErrorGeneral(error.response?.data?.mensaje || 'No se pudo guardar el usuario.');
    } finally {
      setCargando(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-ink/50 p-4" role="dialog" aria-modal="true" aria-labelledby="modal-alta">
      <div className="w-full max-w-[560px] max-h-[90vh] overflow-y-auto rounded-xl bg-white shadow-[0_20px_40px_-12px_rgba(15,23,42,0.35)]">
        <div className="px-6 py-5 border-b border-line flex items-start justify-between gap-4">
          <div>
            <h2 id="modal-alta" className="text-base font-semibold">{editando ? 'Editar usuario' : 'Nuevo usuario'}</h2>
            <p className="mt-1 text-sm text-muted">
              {editando ? 'El rol no se puede cambiar desde aquí.' : 'La cuenta y el perfil se crean en una sola operación.'}
            </p>
          </div>
          <button type="button" onClick={onCerrar} className="shrink-0 text-muted hover:text-ink" aria-label="Cerrar">
            <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className="w-5 h-5">
              <path strokeLinecap="round" strokeLinejoin="round" d="M6 18 18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <form id={ID_FORMULARIO} onSubmit={manejarEnvio} className="p-6 space-y-5" noValidate>
          {editando ? (
            <div>
              <label className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Rol</label>
              <p className="rounded-lg border border-line bg-subtle px-3 py-2.5 text-sm text-ink">
                {ETIQUETAS_ROL[form.rol] || form.rol}
              </p>
            </div>
          ) : (
            <div>
              <label htmlFor="rol" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Rol</label>
              <select
                id="rol" value={form.rol} onChange={(e) => actualizar('rol', e.target.value)}
                className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
              >
                <option value="MEDICO">Médico</option>
                <option value="PACIENTE">Paciente</option>
                <option value="ADMIN">Administrador</option>
              </select>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
            <div className="col-span-2">
              <label htmlFor="nombre-nuevo" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                Nombre completo
              </label>
              <input
                id="nombre-nuevo" type="text" placeholder="Dra. Silvia Ramos Ojeda"
                value={form.nombre} onChange={(e) => actualizar('nombre', e.target.value)}
                className={`w-full rounded-lg border bg-white px-3 py-2.5 text-sm text-ink placeholder:text-slate-400 focus:ring-2 focus:outline-none ${
                  errores.nombre ? 'border-urgente focus:border-urgente focus:ring-urgente/25' : 'border-line focus:border-brand-700 focus:ring-brand-700/25'
                }`}
              />
              {errores.nombre && <p className="mt-2 text-xs text-urgente font-medium">{errores.nombre}</p>}
            </div>

            <div className="col-span-2">
              <label htmlFor="email-nuevo" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                Correo electrónico
              </label>
              <input
                id="email-nuevo" type="email"
                value={form.email} onChange={(e) => actualizar('email', e.target.value)}
                className={`w-full rounded-lg border bg-white px-3 py-2.5 text-sm text-ink focus:ring-2 focus:outline-none ${
                  errores.email ? 'border-urgente focus:border-urgente focus:ring-urgente/25' : 'border-line focus:border-brand-700 focus:ring-brand-700/25'
                }`}
              />
              {errores.email && <p className="mt-2 text-xs text-urgente font-medium">{errores.email}</p>}
            </div>

            {!editando && form.rol === 'MEDICO' && (
              <>
                <div>
                  <label htmlFor="cedula" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                    Cédula profesional
                  </label>
                  <input
                    id="cedula" type="text" placeholder="12345678"
                    value={form.cedula} onChange={(e) => actualizar('cedula', e.target.value)}
                    className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink tabular-nums placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                  />
                </div>
                <div>
                  <label htmlFor="consultorio" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                    Consultorio
                  </label>
                  <input
                    id="consultorio" type="text" placeholder="5"
                    value={form.consultorio} onChange={(e) => actualizar('consultorio', e.target.value)}
                    className="w-full rounded-lg border border-line bg-white px-3 py-2.5 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                  />
                </div>
              </>
            )}

            <div className="col-span-2">
              <label htmlFor="password-nuevo" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                {editando ? 'Nueva contraseña (opcional)' : 'Contraseña inicial'}
              </label>
              <input
                id="password-nuevo" type="password"
                value={form.password} onChange={(e) => actualizar('password', e.target.value)}
                className={`w-full rounded-lg border bg-white px-3 py-2.5 text-sm text-ink focus:ring-2 focus:outline-none ${
                  errores.password ? 'border-urgente focus:border-urgente focus:ring-urgente/25' : 'border-line focus:border-brand-700 focus:ring-brand-700/25'
                }`}
              />
              <p className="mt-2 text-xs text-muted">
                {editando ? 'Déjala en blanco para no cambiarla.' : 'Mínimo 8 caracteres, una mayúscula, un número y un carácter especial.'}
              </p>
              {errores.password && <p className="mt-1 text-xs text-urgente font-medium">{errores.password}</p>}
            </div>
          </div>

          {errorGeneral && <p className="text-xs text-urgente font-medium" role="alert">{errorGeneral}</p>}
        </form>

        <div className="px-6 py-4 border-t border-line flex justify-end gap-3">
          <button
            type="button" onClick={onCerrar}
            className="rounded-lg border border-line bg-white px-4 py-2.5 text-sm font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150"
          >
            Cancelar
          </button>
          <button
            type="submit" form={ID_FORMULARIO} disabled={cargando}
            className="rounded-lg bg-brand-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-800 active:bg-brand-900 transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-brand-600 focus:ring-offset-2 disabled:opacity-60"
          >
            {cargando ? 'Guardando...' : editando ? 'Guardar cambios' : 'Crear usuario'}
          </button>
        </div>
      </div>
    </div>
  );
}
```

### 11.94 `frontend/src/components/Sidebar.jsx` (MODIFICADO)

```jsx
import { NavLink } from 'react-router-dom'

const NAV_PACIENTE = [
    { to: '/mis-citas', label: 'Mis citas', icon: CalendarIcon },
    { to: '/agendar-cita', label: 'Agendar cita', icon: PlusIcon },
    { to: '/mi-espera', label: 'Mi turno', icon: ClockIcon },
    { to: '/salud', label: 'Datos de salud', icon: HealthIcon },
]

const NAV_MEDICO = [
    { to: '/medico/agenda', label: 'Agenda del día', icon: CalendarIcon },
    { to: '/medico/sala-espera', label: 'Sala de espera', icon: UsersIcon },
]

const NAV_ADMIN = [
    { to: '/admin/usuarios', label: 'Usuarios', icon: UsersIcon },
    { to: '/admin/medicos', label: 'Médicos', icon: MedicoIcon },
]

function CalendarIcon({ className }) {
    return (
        <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className={className}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M6.75 3v2.25M17.25 3v2.25M3 18.75V7.5a2.25 2.25 0 0 1 2.25-2.25h13.5A2.25 2.25 0 0 1 21 7.5v11.25m-18 0A2.25 2.25 0 0 0 5.25 21h13.5A2.25 2.25 0 0 0 21 18.75m-18 0v-7.5A2.25 2.25 0 0 1 5.25 9h13.5A2.25 2.25 0 0 1 21 11.25v7.5" />
        </svg>
    )
}

function PlusIcon({ className }) {
    return (
        <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className={className}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v6m3-3H9m12 0a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z" />
        </svg>
    )
}

function ClockIcon({ className }) {
    return (
        <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className={className}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 6v6h4.5m4.5 0a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z" />
        </svg>
    )
}

function UsersIcon({ className }) {
    return (
        <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className={className}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M15 19.128a9.38 9.38 0 0 0 2.625.372 9.337 9.337 0 0 0 4.121-.952 4.125 4.125 0 0 0-7.533-2.493M15 19.128v-.003c0-1.113-.285-2.16-.786-3.07M15 19.128v.106A12.318 12.318 0 0 1 8.624 21c-2.331 0-4.512-.645-6.374-1.766l-.001-.109a6.375 6.375 0 0 1 11.964-3.07M12 6.375a3.375 3.375 0 1 1-6.75 0 3.375 3.375 0 0 1 6.75 0Zm8.25 2.25a2.625 2.625 0 1 1-5.25 0 2.625 2.625 0 0 1 5.25 0Z" />
        </svg>
    )
}

function MedicoIcon({ className }) {
    return (
        <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className={className}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 12a7.5 7.5 0 0 0 15 0m-15 0a7.5 7.5 0 1 1 15 0m-15 0H3m16.5 0H21m-1.5 0H12m-8.457 3.077 1.41-.513m14.095-5.13 1.41-.513M5.106 17.785l1.15-.964m11.49-9.642 1.149-.964M7.501 19.795l.75-1.3m7.5-12.99.75-1.3m-6.063 16.658.26-1.477m2.605-14.772.26-1.477m0 17.726-.26-1.477M10.698 4.614l-.26-1.477M16.5 19.794l-.75-1.299M7.5 4.205 12 12m6.894 5.785-1.149-.964M6.256 7.178l-1.15-.964m15.352 8.864-1.41-.513M4.954 9.435l-1.41-.514M12.002 12l-3.75 6.495" />
        </svg>
    )
}

function HealthIcon({ className }) {
    return (
        <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className={className}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M15.75 6a3.75 3.75 0 1 1-7.5 0 3.75 3.75 0 0 1 7.5 0ZM4.501 20.118a7.5 7.5 0 0 1 14.998 0A17.933 17.933 0 0 1 12 21.75c-2.676 0-5.216-.584-7.499-1.632Z" />
        </svg>
    )
}

const rolLabels = {
    PACIENTE: 'Paciente',
    MEDICO: 'Médico',
    ADMIN: 'Administración',
}

const rolNav = {
    PACIENTE: NAV_PACIENTE,
    MEDICO: NAV_MEDICO,
    ADMIN: NAV_ADMIN,
}

export default function Sidebar({ rol, abierto = false, onCerrar = () => {} }) {
    const items = rolNav[rol] || []
    const label = rolLabels[rol] || ''

    return (
        <>
            <div
                className={`fixed inset-0 z-30 bg-ink/50 lg:hidden ${abierto ? 'block' : 'hidden'}`}
                onClick={onCerrar}
                aria-hidden="true"
            />
            <aside
                id="menu-lateral"
                className={`fixed inset-y-0 left-0 z-40 w-64 shrink-0 bg-brand-900 text-white flex flex-col min-h-screen transform transition-transform duration-200 lg:static lg:translate-x-0 ${
                    abierto ? 'translate-x-0' : '-translate-x-full'
                }`}
                aria-label="Menú principal"
            >
                <div className="h-16 flex items-center gap-3 px-5 border-b border-white/10 shrink-0">
                    <span className="w-9 h-9 rounded-lg bg-brand-700 flex items-center justify-center text-white shrink-0">
                        <svg viewBox="0 0 32 32" className="w-5 h-5" fill="none" aria-hidden="true">
                            <path d="M13 4h6v9h9v6h-9v9h-6v-9H4v-6h9V4z" fill="currentColor" opacity=".28" />
                            <path d="M4 16h5l3-6 4 12 3-6h9" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
                        </svg>
                    </span>
                    <span className="text-base font-semibold tracking-tight flex-1">SaludOAX</span>
                    <button
                        type="button"
                        onClick={onCerrar}
                        className="lg:hidden rounded-lg p-1.5 text-white/70 hover:bg-white/10 hover:text-white"
                        aria-label="Cerrar menú"
                    >
                        <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="2" stroke="currentColor" className="w-5 h-5">
                            <path strokeLinecap="round" strokeLinejoin="round" d="M6 18 18 6M6 6l12 12" />
                        </svg>
                    </button>
                </div>

                <nav className="flex-1 p-3 space-y-1 overflow-y-auto">
                    <p className="px-3 pt-3 pb-2 text-[11px] font-semibold uppercase tracking-[0.08em] text-white/50">{label}</p>
                    {items.map((item) => (
                        <NavLink
                            key={item.to}
                            to={item.to}
                            end
                            onClick={onCerrar}
                            className={({ isActive }) =>
                                `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm transition-colors duration-150 ${
                                    isActive
                                        ? 'font-semibold bg-white/15 text-white'
                                        : 'font-medium text-white/70 hover:bg-white/10 hover:text-white'
                                }`
                            }
                        >
                            <item.icon className="w-5 h-5 shrink-0" />
                            {item.label}
                        </NavLink>
                    ))}
                </nav>

                <div className="p-3 border-t border-white/10 shrink-0">
                    <p className="px-3 py-2 text-xs text-white/50 leading-4">Centro de Salud Comunitario</p>
                </div>
            </aside>
        </>
    )
}
```

### 11.95 `frontend/src/pages/AdminMedicos.jsx` (NUEVO)

```jsx
import { useState, useEffect, useCallback } from 'react';
import axiosClient from '../api/axiosClient';
import { listarEspecialidades } from '../api/especialidadService';
import { ModalNuevoMedico } from '../components/ModalNuevoMedico';
import Layout from '../components/Layout';
import ConfirmModal from '../components/ConfirmModal';

const TAMANO_PAGINA = 10;

export default function AdminMedicos() {
  const [medicos, setMedicos] = useState([]);
  const [pagina, setPagina] = useState(0);
  const [totalPaginas, setTotalPaginas] = useState(1);
  const [totalElementos, setTotalElementos] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');

  const [busqueda, setBusqueda] = useState('');
  const [filtroEspecialidad, setFiltroEspecialidad] = useState('');
  const [especialidades, setEspecialidades] = useState([]);
  const [medicoSeleccionado, setMedicoSeleccionado] = useState(null);
  const [modalMedicoAbierto, setModalMedicoAbierto] = useState(false);
  const [editando, setEditando] = useState(false);
  const [confirmarAccion, setConfirmarAccion] = useState(null);

  const cargarMedicos = useCallback(async () => {
    setCargando(true);
    setError('');
    try {
      const { data } = await axiosClient.get('/admin/medicos', {
        params: {
          page: pagina,
          size: TAMANO_PAGINA,
          busqueda: busqueda || undefined,
          especialidad: filtroEspecialidad || undefined,
        },
      });
      setMedicos(data.contenido);
      setTotalPaginas(data.totalPaginas);
      setTotalElementos(data.totalElementos);
    } catch (err) {
      setError('No se pudieron cargar los médicos. Intenta de nuevo.');
    } finally {
      setCargando(false);
    }
  }, [pagina, busqueda, filtroEspecialidad]);

  useEffect(() => {
    cargarMedicos();
    listarEspecialidades().then((data) => setEspecialidades(data)).catch(() => setEspecialidades([]));
  }, [cargarMedicos]);

  function manejarDesactivar(medicoId) {
    setConfirmarAccion({
      tipo: 'desactivar',
      medicoId,
      titulo: 'Desactivar médico',
      mensaje: '¿Desactivar este médico? Perderá acceso al sistema.',
    });
  }

  function manejarReactivar(medicoId) {
    setConfirmarAccion({
      tipo: 'reactivar',
      medicoId,
      titulo: 'Reactivar médico',
      mensaje: '¿Reactivar este médico? Recuperará su acceso al sistema.',
    });
  }

  function ejecutarConfirmacion() {
    if (!confirmarAccion) return;
    const { tipo, medicoId } = confirmarAccion;
    const ruta = tipo === 'desactivar' ? 'desactivar' : 'reactivar';
    axiosClient.patch(`/admin/medicos/${medicoId}/${ruta}`)
      .then(() => { setConfirmarAccion(null); cargarMedicos(); })
      .catch((err) => setError(err.response?.data?.mensaje || 'No se pudo completar la operación.'));
  }

  function iniciales(nombre) {
    if (!nombre) return '??';
    const partes = nombre.trim().split(' ');
    return (partes[0][0] + (partes[1]?.[0] || '')).toUpperCase();
  }

  function colorAvatar(m) {
    if (!m.activo) return 'bg-slate-300 text-slate-600';
    return 'bg-brand-700 text-white';
  }

  function badgeEspecialidad(nombre) {
    return (
      <span className="inline-flex items-center rounded-full border border-line bg-subtle px-2 py-0.5 text-xs font-semibold text-ink">
        {nombre}
      </span>
    );
  }

  const inicioRango = totalElementos === 0 ? 0 : pagina * TAMANO_PAGINA + 1;
  const finRango = Math.min((pagina + 1) * TAMANO_PAGINA, totalElementos);
  const numerosPagina = Array.from({ length: totalPaginas }, (_, i) => i);

  return (
    <Layout title="Gestión de médicos" accion={
            <button
              type="button"
              onClick={() => { setEditando(false); setMedicoSeleccionado(null); setModalMedicoAbierto(true); }}
              className="flex items-center gap-2 rounded-lg bg-brand-700 px-4 py-2 text-sm font-semibold text-white transition-colors duration-150 hover:bg-brand-800 active:bg-brand-900 focus:outline-none focus:ring-2 focus:ring-brand-600 focus:ring-offset-2"
            >
              <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="2" stroke="currentColor" className="w-5 h-5">
                <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
              </svg>
              Nuevo médico
            </button>
          }>
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">

            <section className="lg:col-span-8 rounded-xl border border-line bg-white min-w-0">
              <div className="px-6 py-4 border-b border-line flex flex-wrap items-end gap-4">
                <div className="min-w-[220px] flex-1">
                  <label htmlFor="buscar-medico" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                    Buscar por nombre o cédula
                  </label>
                  <div className="relative">
                    <span className="absolute inset-y-0 left-0 pl-3 flex items-center text-muted pointer-events-none">
                      <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className="w-5 h-5">
                        <path strokeLinecap="round" strokeLinejoin="round" d="m21 21-5.197-5.197m0 0A7.5 7.5 0 1 0 5.196 5.196a7.5 7.5 0 0 0 10.607 10.607Z" />
                      </svg>
                    </span>
                    <input
                      id="buscar-medico" type="search" placeholder="nombre o cédula"
                      value={busqueda}
                      onChange={(e) => { setPagina(0); setBusqueda(e.target.value); }}
                      className="w-full rounded-lg border border-line bg-white pl-10 pr-3 py-2 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                    />
                  </div>
                </div>

                <div className="min-w-[160px]">
                  <label htmlFor="filtro-especialidad" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                    Especialidad
                  </label>
                  <select
                    id="filtro-especialidad" value={filtroEspecialidad}
                    onChange={(e) => { setPagina(0); setFiltroEspecialidad(e.target.value); }}
                    className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                  >
                    <option value="">Todas</option>
                    {especialidades.map((e) => <option key={e.id} value={e.id}>{e.nombre}</option>)}
                  </select>
                </div>
              </div>

              {error && (
                <p className="px-6 py-3 text-sm text-urgente font-medium" role="alert">{error}</p>
              )}

              {cargando ? (
                <p className="px-6 py-10 text-center text-sm text-muted">Cargando médicos...</p>
              ) : medicos.length === 0 ? (
                <p className="px-6 py-10 text-center text-sm text-muted">No se encontraron médicos con estos filtros.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="bg-subtle text-left">
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Médico</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Especialidades</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Consultorio</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted text-right">Acciones</th>
                      </tr>
                    </thead>
                    <tbody>
                      {medicos.map((m) => (
                        <tr key={m.id} className="border-t border-line hover:bg-subtle/60 transition-colors duration-150">
                          <td className="px-6 py-4">
                            <div className="flex items-center gap-3">
                              <span className={`w-9 h-9 shrink-0 rounded-full text-xs font-semibold flex items-center justify-center ${colorAvatar(m)}`}>
                                {iniciales(m.nombre)}
                              </span>
                              <span className="leading-tight">
                                <span className={`block font-medium ${!m.activo && 'text-muted'}`}>{m.nombre}</span>
                                <span className="block text-xs text-muted">Céd: {m.cedula || '—'}</span>
                              </span>
                            </div>
                          </td>
                          <td className="px-6 py-4">
                            <div className="flex flex-wrap gap-1.5">
                              {m.especialidad && badgeEspecialidad(m.especialidad)}
                              {m.especialidadesAdicionales?.slice(0, 3).map((e) => (
                                <span key={e.id} className="inline-flex items-center rounded-full border border-line bg-subtle px-2 py-0.5 text-xs font-semibold text-ink">
                                  {e.nombre}
                                </span>
                              ))}
                              {(m.especialidadesAdicionales?.length || 0) > 3 && (
                                <span className="inline-flex items-center rounded-full border border-line bg-subtle px-2 py-0.5 text-xs font-semibold text-muted">
                                  +{(m.especialidadesAdicionales?.length || 0) - 3} más
                                </span>
                              )}
                            </div>
                          </td>
                          <td className="px-6 py-4 text-sm">
                            {m.consultorio || '—'}
                          </td>
                          <td className="px-6 py-4">
                            <div className="flex items-center justify-end gap-2">
                              <button
                                type="button"
                                onClick={() => { setEditando(true); setMedicoSeleccionado(m); setModalMedicoAbierto(true); }}
                                className="rounded-lg border border-line bg-white px-3 py-1.5 text-xs font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150"
                              >
                                Editar
                              </button>
                              {m.activo ? (
                                <button
                                  type="button"
                                  onClick={() => manejarDesactivar(m.id)}
                                  className="rounded-lg border border-line bg-white px-3 py-1.5 text-xs font-semibold text-urgente hover:bg-urgente hover:text-white hover:border-urgente transition-colors duration-150"
                                >
                                  Desactivar
                                </button>
                              ) : (
                                <button
                                  type="button"
                                  onClick={() => manejarReactivar(m.id)}
                                  className="rounded-lg border border-line bg-white px-3 py-1.5 text-xs font-semibold text-leve hover:bg-leve hover:text-white hover:border-leve transition-colors duration-150"
                                >
                                  Reactivar
                                </button>
                              )}
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              {totalPaginas > 1 && (
                <div className="px-6 py-4 border-t border-line flex flex-wrap items-center justify-between gap-2">
                  <p className="text-sm text-muted">
                    Mostrando {inicioRango}–{finRango} de {totalElementos} médicos
                  </p>
                  <nav className="flex items-center gap-1" aria-label="Paginación">
                    <button
                      type="button"
                      onClick={() => setPagina((p) => Math.max(0, p - 1))}
                      disabled={pagina === 0}
                      className="rounded-lg border border-line bg-white px-3 py-1.5 text-sm font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150 disabled:opacity-40 disabled:cursor-not-allowed"
                    >
                      Anterior
                    </button>
                    {numerosPagina.map((i) => (
                      <button
                        key={i}
                        type="button"
                        onClick={() => setPagina(i)}
                        className={`rounded-lg px-3 py-1.5 text-sm font-semibold transition-colors duration-150 ${
                          i === pagina
                            ? 'bg-brand-700 text-white'
                            : 'border border-line bg-white text-muted hover:bg-subtle hover:text-ink'
                        }`}
                      >
                        {i + 1}
                      </button>
                    ))}
                    <button
                      type="button"
                      onClick={() => setPagina((p) => Math.min(totalPaginas - 1, p + 1))}
                      disabled={pagina === totalPaginas - 1}
                      className="rounded-lg border border-line bg-white px-3 py-1.5 text-sm font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150 disabled:opacity-40 disabled:cursor-not-allowed"
                    >
                      Siguiente
                    </button>
                  </nav>
                </div>
              )}
            </section>

            <aside className="lg:col-span-4 space-y-6">
              <div className="rounded-xl border border-line bg-white p-5">
                <h3 className="text-sm font-semibold uppercase tracking-[0.06em] text-muted mb-4">Resultado de la búsqueda</h3>
                <div className="rounded-lg bg-brand-50 p-4 text-center">
                  <p className="text-xs font-semibold uppercase tracking-[0.06em] text-muted">Médicos que coinciden con los filtros</p>
                  <p className="mt-1 text-2xl font-bold text-brand-800">{totalElementos}</p>
                </div>
              </div>

              <div className="rounded-xl border border-line bg-white p-5">
                <h4 className="text-sm font-semibold uppercase tracking-[0.06em] text-muted mb-3">Reglas de negocio</h4>
                <ul className="space-y-2 text-xs text-muted leading-5">
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-brand-700 mt-1.5" />La contraseña inicial debe tener mínimo 8 caracteres, una mayúscula, un número y un carácter especial.</li>
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-info mt-1.5" />La cédula profesional es obligatoria y no puede repetirse entre médicos.</li>
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-leve mt-1.5" />Los pacientes solo pueden agendar en franjas de 30 minutos dentro de los horarios registrados.</li>
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-moderada mt-1.5" />Al desactivar, el médico no puede iniciar sesión, sus sesiones dejan de ser aceptadas y no recibe nuevas citas.</li>
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-neutro mt-1.5" />Al reactivar recupera su consultorio, especialidades y horarios.</li>
                </ul>
              </div>
            </aside>
          </div>

      <ModalNuevoMedico
        abierto={modalMedicoAbierto}
        onCerrar={() => { setModalMedicoAbierto(false); setMedicoSeleccionado(null); setEditando(false); }}
        onGuardado={() => { setModalMedicoAbierto(false); setMedicoSeleccionado(null); setEditando(false); cargarMedicos(); }}
        datosIniciales={editando ? medicoSeleccionado : null}
      />

      <ConfirmModal
        open={!!confirmarAccion}
        title={confirmarAccion?.titulo || ''}
        message={confirmarAccion?.mensaje || ''}
        onConfirm={ejecutarConfirmacion}
        onCancel={() => setConfirmarAccion(null)}
      />
    </Layout>
  );
}
```

### 11.96 `frontend/src/pages/AdminUsuarios.jsx` (NUEVO)

```jsx
import { useEffect, useState, useCallback } from 'react';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';
import { ModalNuevoUsuario } from '../components/ModalNuevoUsuario';
import Layout from '../components/Layout';

const TAMANO_PAGINA = 10;

export default function AdminUsuarios() {
  const { user } = useAuth();

  const [usuarios, setUsuarios] = useState([]);
  const [pagina, setPagina] = useState(0);
  const [totalPaginas, setTotalPaginas] = useState(1);
  const [totalElementos, setTotalElementos] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');

  const [busqueda, setBusqueda] = useState('');
  const [filtroRol, setFiltroRol] = useState('');
  const [filtroEstado, setFiltroEstado] = useState('');

  const [modalAbierto, setModalAbierto] = useState(false);
  const [usuarioSeleccionado, setUsuarioSeleccionado] = useState(null);

  const cargarUsuarios = useCallback(async () => {
    setCargando(true);
    setError('');
    try {
      const { data } = await axiosClient.get('/admin/usuarios', {
        params: {
          page: pagina,
          size: TAMANO_PAGINA,
          busqueda: busqueda || undefined,
          rol: filtroRol || undefined,
          activo: filtroEstado || undefined,
        },
      });
      setUsuarios(data.contenido);
      setTotalPaginas(data.totalPaginas);
      setTotalElementos(data.totalElementos);
    } catch (err) {
      setError('No se pudieron cargar los usuarios. Intenta de nuevo.');
    } finally {
      setCargando(false);
    }
  }, [pagina, busqueda, filtroRol, filtroEstado]);

  useEffect(() => {
    cargarUsuarios();
  }, [cargarUsuarios]);

  async function manejarDesactivar(usuarioId) {
    try {
      await axiosClient.patch(`/admin/usuarios/${usuarioId}/desactivar`);
      cargarUsuarios();
    } catch (err) {
      setError(err.response?.data?.mensaje || 'No se pudo desactivar el usuario.');
    }
  }

  async function manejarReactivar(usuarioId) {
    try {
      await axiosClient.patch(`/admin/usuarios/${usuarioId}/reactivar`);
      cargarUsuarios();
    } catch (err) {
      setError(err.response?.data?.mensaje || 'No se pudo reactivar el usuario.');
    }
  }

  function iniciales(nombre) {
    if (!nombre) return '??';
    const partes = nombre.trim().split(' ');
    return (partes[0][0] + (partes[1]?.[0] || '')).toUpperCase();
  }

  function etiquetaRol(rol) {
    return { ADMIN: 'Administrador', MEDICO: 'Médico', PACIENTE: 'Paciente' }[rol] || rol;
  }

  function colorAvatar(u) {
    if (!u.activo) return 'bg-slate-300 text-slate-600';
    if (u.rol === 'ADMIN') return 'bg-brand-800 text-white';
    return 'bg-brand-700 text-white';
  }

  const inicioRango = totalElementos === 0 ? 0 : pagina * TAMANO_PAGINA + 1;
  const finRango = Math.min((pagina + 1) * TAMANO_PAGINA, totalElementos);
  const numerosPagina = Array.from({ length: totalPaginas }, (_, i) => i);

  return (
    <Layout title="Gestión de usuarios" accion={
            <button
              type="button"
              onClick={() => { setUsuarioSeleccionado(null); setModalAbierto(true); }}
              className="flex items-center gap-2 rounded-lg bg-brand-700 px-4 py-2 text-sm font-semibold text-white transition-colors duration-150 hover:bg-brand-800 active:bg-brand-900 focus:outline-none focus:ring-2 focus:ring-brand-600 focus:ring-offset-2"
            >
              <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="2" stroke="currentColor" className="w-5 h-5">
                <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
              </svg>
              Nuevo usuario
            </button>
          }>
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">

            <section className="lg:col-span-8 rounded-xl border border-line bg-white min-w-0">
              <div className="px-6 py-4 border-b border-line flex flex-wrap items-end gap-4">
                <div className="min-w-[200px] flex-1">
                  <label htmlFor="buscar" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                    Buscar por correo
                  </label>
                  <div className="relative">
                    <span className="absolute inset-y-0 left-0 pl-3 flex items-center text-muted pointer-events-none">
                      <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="1.5" stroke="currentColor" className="w-5 h-5">
                        <path strokeLinecap="round" strokeLinejoin="round" d="m21 21-5.197-5.197m0 0A7.5 7.5 0 1 0 5.196 5.196a7.5 7.5 0 0 0 10.607 10.607Z" />
                      </svg>
                    </span>
                    <input
                      id="buscar" type="search" placeholder="correo@saludoax.me"
                      value={busqueda}
                      onChange={(e) => { setPagina(0); setBusqueda(e.target.value); }}
                      className="w-full rounded-lg border border-line bg-white pl-10 pr-3 py-2 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                    />
                  </div>
                </div>

                <div className="min-w-[160px]">
                  <label htmlFor="filtro-rol" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                    Rol
                  </label>
                  <select
                    id="filtro-rol" value={filtroRol}
                    onChange={(e) => { setPagina(0); setFiltroRol(e.target.value); }}
                    className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                  >
                    <option value="">Todos los roles</option>
                    <option value="ADMIN">Administrador</option>
                    <option value="MEDICO">Médico</option>
                    <option value="PACIENTE">Paciente</option>
                  </select>
                </div>

                <div className="min-w-[130px]">
                  <label htmlFor="filtro-estado" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
                    Estado
                  </label>
                  <select
                    id="filtro-estado" value={filtroEstado}
                    onChange={(e) => { setPagina(0); setFiltroEstado(e.target.value); }}
                    className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                  >
                    <option value="">Todos</option>
                    <option value="true">Activo</option>
                    <option value="false">Inactivo</option>
                  </select>
                </div>
              </div>

              {error && (
                <p className="px-6 py-3 text-sm text-urgente font-medium" role="alert">{error}</p>
              )}

              {cargando ? (
                <p className="px-6 py-10 text-center text-sm text-muted">Cargando usuarios...</p>
              ) : usuarios.length === 0 ? (
                <p className="px-6 py-10 text-center text-sm text-muted">No se encontraron usuarios con estos filtros.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="bg-subtle text-left">
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Usuario</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Rol</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Estado</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted text-right">Acciones</th>
                      </tr>
                    </thead>
                    <tbody>
                      {usuarios.map((u) => {
                        const esUnoMismo = u.email === user?.email;
                        return (
                          <tr key={u.id} className="border-t border-line hover:bg-subtle/60 transition-colors duration-150">
                            <td className="px-6 py-4">
                              <div className="flex items-center gap-3">
                                <span className={`w-9 h-9 shrink-0 rounded-full text-xs font-semibold flex items-center justify-center ${colorAvatar(u)}`}>
                                  {iniciales(u.nombre)}
                                </span>
                                <span className="leading-tight">
                                  <span className={`block font-medium ${!u.activo && 'text-muted'}`}>{u.nombre}</span>
                                  <span className="block text-xs text-muted">{u.email}</span>
                                </span>
                              </div>
                            </td>
                            <td className="px-6 py-4">
                              <span className="inline-flex items-center rounded-full border border-line bg-subtle px-2.5 py-1 text-xs font-semibold text-ink">
                                {etiquetaRol(u.rol)}
                              </span>
                            </td>
                            <td className="px-6 py-4">
                              <span className="inline-flex items-center gap-2 rounded-full border border-line bg-subtle px-2.5 py-1 text-xs font-semibold text-ink">
                                <span className={`w-1.5 h-1.5 rounded-full ${u.activo ? 'bg-leve' : 'bg-neutro'}`} />
                                {u.activo ? 'Activo' : 'Inactivo'}
                              </span>
                            </td>
                            <td className="px-6 py-4">
                              <div className="flex items-center justify-end gap-2">
                                <button
                                  type="button"
                                  onClick={() => { setUsuarioSeleccionado(u); setModalAbierto(true); }}
                                  className="rounded-lg border border-line bg-white px-3 py-1.5 text-xs font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150"
                                >
                                  Editar
                                </button>
                                {u.activo ? (
                                  <button
                                    type="button"
                                    disabled={esUnoMismo}
                                    title={esUnoMismo ? 'No puedes desactivar tu propia cuenta' : undefined}
                                    onClick={() => manejarDesactivar(u.id)}
                                    className={
                                      esUnoMismo
                                        ? 'rounded-lg border border-line bg-subtle px-3 py-1.5 text-xs font-semibold text-slate-400 cursor-not-allowed'
                                        : 'rounded-lg border border-line bg-white px-3 py-1.5 text-xs font-semibold text-urgente hover:bg-urgente hover:text-white hover:border-urgente transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-urgente focus:ring-offset-2'
                                    }
                                  >
                                    Desactivar
                                  </button>
                                ) : (
                                  <button
                                    type="button"
                                    onClick={() => manejarReactivar(u.id)}
                                    className="rounded-lg border border-line bg-white px-3 py-1.5 text-xs font-semibold text-leve hover:bg-leve hover:text-white hover:border-leve transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-leve focus:ring-offset-2"
                                  >
                                    Reactivar
                                  </button>
                                )}
                              </div>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              )}

              {totalPaginas > 1 && (
                <div className="px-6 py-4 border-t border-line flex flex-wrap items-center justify-between gap-2">
                  <p className="text-sm text-muted">
                    Mostrando {inicioRango}–{finRango} de {totalElementos} usuarios
                  </p>
                  <nav className="flex items-center gap-1" aria-label="Paginación">
                    <button
                      type="button"
                      onClick={() => setPagina((p) => Math.max(0, p - 1))}
                      disabled={pagina === 0}
                      className="rounded-lg border border-line bg-white px-3 py-1.5 text-sm font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150 disabled:opacity-40 disabled:cursor-not-allowed"
                    >
                      Anterior
                    </button>
                    {numerosPagina.map((i) => (
                      <button
                        key={i}
                        type="button"
                        onClick={() => setPagina(i)}
                        className={`rounded-lg px-3 py-1.5 text-sm font-semibold transition-colors duration-150 ${
                          i === pagina
                            ? 'bg-brand-700 text-white'
                            : 'border border-line bg-white text-muted hover:bg-subtle hover:text-ink'
                        }`}
                      >
                        {i + 1}
                      </button>
                    ))}
                    <button
                      type="button"
                      onClick={() => setPagina((p) => Math.min(totalPaginas - 1, p + 1))}
                      disabled={pagina === totalPaginas - 1}
                      className="rounded-lg border border-line bg-white px-3 py-1.5 text-sm font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150 disabled:opacity-40 disabled:cursor-not-allowed"
                    >
                      Siguiente
                    </button>
                  </nav>
                </div>
              )}
            </section>

            <aside className="lg:col-span-4 space-y-6">
              <div className="rounded-xl border border-line bg-white p-6">
                <h3 className="text-sm font-semibold uppercase tracking-[0.06em] text-muted mb-4">Resultado de la búsqueda</h3>
                <div className="rounded-lg bg-brand-50 p-4 text-center">
                  <p className="text-xs font-semibold uppercase tracking-[0.06em] text-muted">Usuarios que coinciden con los filtros</p>
                  <p className="mt-1 text-2xl font-bold text-brand-800">{totalElementos}</p>
                </div>
              </div>

              <div className="rounded-xl border border-line bg-white p-5">
                <h4 className="text-sm font-semibold uppercase tracking-[0.06em] text-muted mb-3">Reglas de negocio</h4>
                <ul className="space-y-2 text-xs text-muted leading-5">
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-leve mt-1.5" />Un administrador no puede desactivar su propia cuenta.</li>
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-brand-700 mt-1.5" />La contraseña inicial debe tener mínimo 8 caracteres, una mayúscula, un número y un carácter especial.</li>
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-info mt-1.5" />El correo identifica al usuario y no puede repetirse.</li>
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-moderada mt-1.5" />Al desactivar una cuenta ya no puede iniciar sesión y sus sesiones abiertas dejan de ser aceptadas.</li>
                  <li className="flex gap-2"><span className="shrink-0 w-1.5 h-1.5 rounded-full bg-neutro mt-1.5" />La baja es lógica: al reactivar recupera su mismo rol y perfil. El rol no se cambia después del alta.</li>
                </ul>
              </div>
            </aside>
          </div>

      <ModalNuevoUsuario
        abierto={modalAbierto}
        onCerrar={() => { setModalAbierto(false); setUsuarioSeleccionado(null); }}
        onCreado={() => { setModalAbierto(false); setUsuarioSeleccionado(null); cargarUsuarios(); }}
        datosIniciales={usuarioSeleccionado}
      />
    </Layout>
  );
}
```

### 11.97 `frontend/src/pages/AgendaMedico.jsx` (MODIFICADO)

```jsx
import { useState, useEffect, useCallback } from 'react'
import Layout from '../components/Layout'
import GravedadBadge from '../components/GravedadBadge'
import EstadoCitaBadge from '../components/EstadoCitaBadge'
import Pagination from '../components/Pagination'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import { Search, Zap, LoaderCircle, CheckCircle2 } from 'lucide-react'
import { listarCitasPorMedico, cambiarEstadoCita } from '../api/citaService'
import { estimarCita, confirmarEstimacion } from '../api/estimacionService'
import { obtenerMiPerfil } from '../api/medicoService'
import { fechaLocalISO, formatoFechaLarga } from '../utilidades/fechas'
import { etiquetaOrigen } from '../utilidades/franjas'

const GRAVEDADES = ['LEVE', 'MODERADA', 'URGENTE']
const ESTILO_ETIQUETA = 'block text-[11px] font-semibold uppercase tracking-[0.06em] text-muted mb-1.5'

function OrigenEtiqueta({ cita }) {
  const etiqueta = etiquetaOrigen(cita)
  if (!etiqueta) return null
  const color = cita.confirmada ? 'bg-leve/10 text-leve border-leve/30' : 'bg-subtle text-muted border-line'
  return (
    <span className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-semibold ${color}`}>
      {cita.confirmada && <CheckCircle2 className="w-3 h-3" />}
      {etiqueta}
    </span>
  )
}

export default function AgendaMedico() {
  const [citas, setCitas] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [seleccionadaId, setSeleccionadaId] = useState(null)
  const [buscador, setBuscador] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('TODOS')
  const [filtroFecha, setFiltroFecha] = useState(fechaLocalISO())
  const [page, setPage] = useState(0)
  const [procesando, setProcesando] = useState(null)
  const [mensajeAccion, setMensajeAccion] = useState(null)
  const [correccion, setCorreccion] = useState({ gravedad: 'LEVE', minutos: '15' })

  useEffect(() => {
    let activo = true
    setLoading(true)
    setError(null)
    obtenerMiPerfil()
      .then((medico) => listarCitasPorMedico(medico.id, page))
      .then((data) => {
        if (activo) setCitas(data)
      })
      .catch(() => {
        if (activo) setError('No se pudo cargar la agenda del día.')
      })
      .finally(() => {
        if (activo) setLoading(false)
      })
    return () => { activo = false }
  }, [page])

  const seleccionada = citas?.contenido?.find((c) => c.id === seleccionadaId) || null

  const actualizarCita = useCallback((id, cambios) => {
    setCitas((prev) => prev && {
      ...prev,
      contenido: prev.contenido.map((c) => (c.id === id ? { ...c, ...cambios } : c)),
    })
  }, [])

  const handleSelect = useCallback((cita) => {
    setSeleccionadaId(cita.id)
    setMensajeAccion(null)
    setCorreccion({
      gravedad: cita.gravedad || 'LEVE',
      minutos: cita.tiempoEstimadoMin ? String(cita.tiempoEstimadoMin) : '15',
    })
  }, [])

  const ejecutar = async (clave, accion, exito) => {
    setProcesando(clave)
    setMensajeAccion(null)
    try {
      await accion()
      setMensajeAccion({ tipo: 'exito', texto: exito })
    } catch (err) {
      setMensajeAccion({ tipo: 'error', texto: err.response?.data?.mensaje || 'No se pudo completar la acción.' })
    } finally {
      setProcesando(null)
    }
  }

  const handleEstimar = () => ejecutar('estimar', async () => {
    const res = await estimarCita(seleccionada.id)
    actualizarCita(seleccionada.id, {
      gravedad: res.gravedad,
      tiempoEstimadoMin: res.tiempoEstimadoMin,
      gravedadSugerida: res.gravedadSugerida,
      tiempoSugeridoMin: res.tiempoSugeridoMin,
      origen: res.origen,
      confirmada: res.confirmada,
    })
    setCorreccion({ gravedad: res.gravedad, minutos: String(res.tiempoEstimadoMin) })
  }, 'Estimación calculada. Confírmela o corríjala antes de atender.')

  const minutosValidos = Number.isInteger(Number(correccion.minutos))
    && Number(correccion.minutos) >= 1 && Number(correccion.minutos) <= 240

  const handleConfirmarEstimacion = (e) => {
    e.preventDefault()
    if (!minutosValidos) return
    ejecutar('confirmar', async () => {
      const res = await confirmarEstimacion(seleccionada.id, correccion.gravedad, Number(correccion.minutos))
      actualizarCita(seleccionada.id, {
        gravedad: res.gravedad,
        tiempoEstimadoMin: res.tiempoEstimadoMin,
        confirmada: res.confirmada,
      })
    }, 'Estimación confirmada.')
  }

  const handleConfirmarCita = () => ejecutar('cita', async () => {
    const res = await cambiarEstadoCita(seleccionada.id, 'CONFIRMADA')
    actualizarCita(seleccionada.id, { estado: res.estado })
  }, 'Cita confirmada.')

  if (loading) return <Layout title="Agenda del día"><LoadingSpinner /></Layout>
  if (error) return <Layout title="Agenda del día"><EmptyState title="Error" description={error} /></Layout>

  const hayCitasEnOtraFecha = !!filtroFecha && (citas?.contenido?.length ?? 0) > 0
  const citasFiltradas = (citas?.contenido || []).filter((cita) => {
    const coincideNombre = cita.pacienteNombre.toLowerCase().includes(buscador.toLowerCase())
    const coincideEstado = filtroEstado === 'TODOS' || cita.estado === filtroEstado
    const coincideFecha = !filtroFecha || cita.fechaHora.startsWith(filtroFecha)
    return coincideNombre && coincideEstado && coincideFecha
  })
  const activa = seleccionada && (seleccionada.estado === 'PENDIENTE' || seleccionada.estado === 'CONFIRMADA')

  return (
      <Layout title="Agenda del día" subtitle={new Date().toLocaleDateString('es-MX', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}>
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <section className="lg:col-span-8 rounded-xl border border-line bg-white min-w-0">
            <div className="px-4 sm:px-6 py-4 border-b border-line flex flex-wrap items-end gap-4">
              <div className="min-w-[200px] flex-1">
                <label htmlFor="buscar" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Buscar paciente</label>
                <div className="relative">
                  <span className="absolute inset-y-0 left-0 pl-3 flex items-center text-muted pointer-events-none">
                    <Search className="w-5 h-5" />
                  </span>
                  <input id="buscar" type="search" placeholder="Nombre del paciente" value={buscador} onChange={(e) => setBuscador(e.target.value)}
                         className="w-full rounded-lg border border-line bg-white pl-10 pr-3 py-2 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none" />
                </div>
              </div>
              <div className="min-w-[150px]">
                <label htmlFor="filtro-estado" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Estado</label>
                <select id="filtro-estado" value={filtroEstado} onChange={(e) => setFiltroEstado(e.target.value)}
                        className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none">
                  <option value="TODOS">Todos</option>
                  <option value="PENDIENTE">Pendiente</option>
                  <option value="CONFIRMADA">Confirmada</option>
                  <option value="ATENDIDA">Atendida</option>
                  <option value="CANCELADA">Cancelada</option>
                </select>
              </div>
              <div className="min-w-[150px]">
                <label htmlFor="filtro-fecha" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Fecha</label>
                <input id="filtro-fecha" type="date" value={filtroFecha} onChange={(e) => setFiltroFecha(e.target.value)}
                       className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none" />
              </div>
            </div>

            {citasFiltradas.length === 0 ? (
                <EmptyState
                    title={filtroFecha ? `Sin citas el ${formatoFechaLarga(filtroFecha)}` : 'Sin citas'}
                    description={
                      hayCitasEnOtraFecha
                          ? `Esta página tiene ${citas.contenido.length} cita(s) en otras fechas.`
                          : 'No hay citas que coincidan con los filtros.'
                    }
                >
                  {hayCitasEnOtraFecha && (
                      <button type="button" onClick={() => setFiltroFecha('')}
                              className="text-sm font-semibold text-brand-700 hover:text-brand-800 underline underline-offset-4">
                        Ver todas las fechas
                      </button>
                  )}
                </EmptyState>
            ) : (
                <>
                  <div className="overflow-x-auto">
                    <table className="w-full text-sm">
                      <thead>
                      <tr className="bg-subtle text-left">
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Hora</th>
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Paciente</th>
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Gravedad</th>
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted text-right">Duración</th>
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Estado</th>
                      </tr>
                      </thead>
                      <tbody>
                      {citasFiltradas.map((cita) => (
                          <tr key={cita.id} onClick={() => handleSelect(cita)}
                              className={`border-t border-line cursor-pointer transition-colors duration-150 ${
                                  seleccionadaId === cita.id ? 'bg-brand-50' : 'hover:bg-subtle/60'
                              }`}>
                            <td className="px-4 sm:px-6 py-4 font-semibold tabular-nums whitespace-nowrap">
                              {new Date(cita.fechaHora).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })}
                            </td>
                            <td className="px-4 sm:px-6 py-4">
                              <span className="block font-medium">{cita.pacienteNombre}</span>
                              <span className="block text-xs text-muted">{cita.contextoSalud || 'Sin motivo registrado'}</span>
                            </td>
                            <td className="px-4 sm:px-6 py-4">
                              <div className="flex flex-col items-start gap-1">
                                <GravedadBadge gravedad={cita.gravedad} />
                                <OrigenEtiqueta cita={cita} />
                              </div>
                            </td>
                            <td className="px-4 sm:px-6 py-4 text-right tabular-nums">{cita.tiempoEstimadoMin ? `${cita.tiempoEstimadoMin} min` : '—'}</td>
                            <td className="px-4 sm:px-6 py-4"><EstadoCitaBadge estado={cita.estado} /></td>
                          </tr>
                      ))}
                      </tbody>
                    </table>
                  </div>
                  <Pagination page={citas.paginaActual} totalPages={citas.totalPaginas} totalElements={citas.totalElementos} size={citas.tamanoPagina} onPageChange={setPage} />
                </>
            )}
          </section>

          <aside className="lg:col-span-4 rounded-xl border border-line bg-white">
            {!seleccionada ? (
                <div className="p-6 text-center text-sm text-muted">
                  <p>Seleccione una cita de la lista para ver su detalle.</p>
                </div>
            ) : (
                <>
                  <div className="px-6 py-5 border-b border-line">
                    <p className="text-xs font-semibold uppercase tracking-[0.08em] text-muted">
                      Cita seleccionada · {new Date(seleccionada.fechaHora).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })} h
                    </p>
                    <h2 className="mt-2 text-xl font-semibold tracking-[-0.02em]">{seleccionada.pacienteNombre}</h2>
                    <div className="mt-2 flex items-center gap-2">
                      <EstadoCitaBadge estado={seleccionada.estado} />
                      <span className="text-sm text-muted">Cita #{seleccionada.id}</span>
                    </div>
                    {seleccionada.estado === 'PENDIENTE' && (
                        <button type="button" onClick={handleConfirmarCita} disabled={!!procesando}
                                className="mt-4 btn-secondary w-full">
                          {procesando === 'cita' ? 'Confirmando...' : 'Confirmar cita'}
                        </button>
                    )}
                  </div>

                  {mensajeAccion && (
                      <p role={mensajeAccion.tipo === 'error' ? 'alert' : 'status'}
                         className={`px-6 pt-4 text-xs font-semibold ${mensajeAccion.tipo === 'error' ? 'text-urgente' : 'text-leve'}`}>
                        {mensajeAccion.texto}
                      </p>
                  )}

                  <div className="px-6 py-5 border-b border-line">
                    <h3 className="text-sm font-semibold">Motivo de consulta</h3>
                    <p className="mt-2 text-sm text-muted leading-6">{seleccionada.contextoSalud || 'Sin notas registradas.'}</p>
                  </div>

                  <div className="px-6 py-5 border-b border-line">
                    <h3 className="text-sm font-semibold">Signos vitales de esta visita</h3>
                    <div className="mt-4 grid grid-cols-3 gap-3">
                      <div>
                        <span className={ESTILO_ETIQUETA}>Peso (kg)</span>
                        <p className="text-sm font-semibold tabular-nums">{seleccionada.pesoKg ?? '—'}</p>
                      </div>
                      <div>
                        <span className={ESTILO_ETIQUETA}>Sistólica</span>
                        <p className="text-sm font-semibold tabular-nums">{seleccionada.presionSistolica ?? '—'}</p>
                      </div>
                      <div>
                        <span className={ESTILO_ETIQUETA}>Diastólica</span>
                        <p className="text-sm font-semibold tabular-nums">{seleccionada.presionDiastolica ?? '—'}</p>
                      </div>
                    </div>

                    {activa && (
                        <div className="mt-4">
                          <button type="button" onClick={handleEstimar} disabled={!!procesando}
                                  className="flex items-center gap-2 rounded-lg bg-brand-700 px-4 py-2 text-sm font-semibold text-white transition-colors duration-150 hover:bg-brand-800 active:bg-brand-900 focus:outline-none focus:ring-2 focus:ring-brand-600 focus:ring-offset-2 disabled:opacity-50">
                            {procesando === 'estimar' ? <LoaderCircle className="w-5 h-5 animate-spin" /> : <Zap className="w-5 h-5" />}
                            {procesando === 'estimar' ? 'Estimando...' : (seleccionada.gravedad ? 'Recalcular estimación' : 'Estimar con IA')}
                          </button>
                        </div>
                    )}
                  </div>

                  {seleccionada.gravedad && (
                      <div className="px-6 py-5 border-b border-line">
                        <div className="flex items-center justify-between gap-2">
                          <h3 className="text-sm font-semibold">Estimación de consulta</h3>
                          <OrigenEtiqueta cita={seleccionada} />
                        </div>
                        <div className="mt-4 grid grid-cols-2 gap-3">
                          <div className="rounded-lg bg-subtle px-4 py-3">
                            <p className="text-[11px] font-semibold uppercase tracking-[0.06em] text-muted">Gravedad final</p>
                            <p className="mt-2"><GravedadBadge gravedad={seleccionada.gravedad} /></p>
                          </div>
                          <div className="rounded-lg bg-subtle px-4 py-3">
                            <p className="text-[11px] font-semibold uppercase tracking-[0.06em] text-muted">Duración final</p>
                            <p className="mt-1.5 flex items-baseline gap-1.5">
                              <span className="text-2xl font-semibold tabular-nums tracking-[-0.02em]">{seleccionada.tiempoEstimadoMin}</span>
                              <span className="text-sm text-muted font-medium">min</span>
                            </p>
                          </div>
                        </div>
                        {seleccionada.gravedadSugerida && (
                            <p className="mt-3 text-xs text-muted">
                              Sugerido por el sistema ({seleccionada.origen === 'IA' ? 'IA' : 'respaldo determinista'}): {seleccionada.gravedadSugerida.toLowerCase()}, {seleccionada.tiempoSugeridoMin} min.
                            </p>
                        )}
                      </div>
                  )}

                  {seleccionada.gravedad && activa && (
                      <form onSubmit={handleConfirmarEstimacion} className="px-6 py-5" noValidate>
                        <h3 className="text-sm font-semibold">Confirmar o corregir estimación</h3>
                        <div className="mt-4 grid grid-cols-2 gap-3">
                          <div>
                            <label htmlFor="correccion-gravedad" className={ESTILO_ETIQUETA}>Gravedad</label>
                            <select id="correccion-gravedad" value={correccion.gravedad}
                                    onChange={(e) => setCorreccion((c) => ({ ...c, gravedad: e.target.value }))}
                                    className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm">
                              {GRAVEDADES.map((g) => <option key={g} value={g}>{g.charAt(0) + g.slice(1).toLowerCase()}</option>)}
                            </select>
                          </div>
                          <div>
                            <label htmlFor="correccion-minutos" className={ESTILO_ETIQUETA}>Minutos (1–240)</label>
                            <input id="correccion-minutos" type="number" min={1} max={240} step={1} value={correccion.minutos}
                                   onChange={(e) => setCorreccion((c) => ({ ...c, minutos: e.target.value }))}
                                   className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm tabular-nums" />
                          </div>
                        </div>
                        {!minutosValidos && <p className="mt-2 text-xs font-semibold text-urgente">Indique un número entero de minutos entre 1 y 240.</p>}
                        <button type="submit" disabled={!!procesando || !minutosValidos}
                                className="mt-4 w-full rounded-lg bg-leve px-4 py-2 text-sm font-semibold text-white hover:opacity-90 disabled:opacity-50">
                          {procesando === 'confirmar' ? 'Guardando...' : 'Confirmar estimación'}
                        </button>
                        <p className="mt-3 text-xs text-muted">La gravedad y los minutos confirmados ordenan la sala de espera. Es una referencia operativa, no un diagnóstico.</p>
                      </form>
                  )}
                </>
            )}
          </aside>
        </div>
      </Layout>
  )
}
```

### 11.98 `frontend/src/pages/AgendarCita.jsx` (MODIFICADO)

```jsx
import { useState, useEffect } from 'react'
import { crearCita } from '../api/citaService'
import { listarMedicos, obtenerDisponibilidad } from '../api/medicoService'
import { obtenerMiPerfil } from '../api/pacienteService'
import Layout from '../components/Layout'
import { useNavigate } from 'react-router-dom'
import { Stethoscope, Calendar, AlertCircle, CheckCircle2, ArrowLeft } from 'lucide-react'
import { fechaLocalISO } from '../utilidades/fechas'
import { franjasLibres, construirFechaHora } from '../utilidades/franjas'
import { validarSignosVitales, numeroOpcional, LONGITUD_MAXIMA_MOTIVO } from '../utilidades/validaciones'

const TAMANO_LISTA_MEDICOS = 200
const FORMULARIO_VACIO = {
  medicoId: '',
  fecha: '',
  hora: '',
  pesoKg: '',
  presionSistolica: '',
  presionDiastolica: '',
  contextoSalud: '',
}

export default function AgendarCita() {
  const navigate = useNavigate()
  const [medicos, setMedicos] = useState([])
  const [form, setForm] = useState(FORMULARIO_VACIO)
  const [franjas, setFranjas] = useState([])
  const [cargandoFranjas, setCargandoFranjas] = useState(false)
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [success, setSuccess] = useState(false)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    Promise.all([
      listarMedicos(0, TAMANO_LISTA_MEDICOS)
        .then((res) => setMedicos((res.contenido || []).filter((m) => m.disponible)))
        .catch(() => setErrors({ medicos: 'No se pudieron cargar los médicos.' })),
      obtenerMiPerfil()
        .catch(() => setServerError('No tienes perfil de paciente. Completa tus datos de salud primero.')),
    ]).finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    if (!form.medicoId || !form.fecha) {
      setFranjas([])
      return
    }
    let activo = true
    setCargandoFranjas(true)
    obtenerDisponibilidad(form.medicoId, form.fecha)
      .then((data) => { if (activo) setFranjas(franjasLibres(data, form.fecha)) })
      .catch(() => { if (activo) setFranjas([]) })
      .finally(() => { if (activo) setCargandoFranjas(false) })
    return () => { activo = false }
  }, [form.medicoId, form.fecha, success])

  const handleChange = (e) => {
    const { name, value } = e.target
    setForm((f) => ({
      ...f,
      [name]: value,
      ...(name === 'medicoId' || name === 'fecha' ? { hora: '' } : {}),
    }))
    if (errors[name]) setErrors((er) => ({ ...er, [name]: '' }))
  }

  const validate = () => {
    const newErrors = validarSignosVitales(form)
    if (!form.medicoId) newErrors.medicoId = 'Selecciona un médico'
    if (!form.fecha) newErrors.fecha = 'Selecciona una fecha'
    if (!form.hora) newErrors.hora = 'Selecciona un horario disponible'
    setErrors(newErrors)
    return Object.keys(newErrors).length === 0
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setServerError('')
    setSuccess(false)
    if (!validate()) return

    setSubmitting(true)
    try {
      await crearCita({
        medicoId: Number(form.medicoId),
        fechaHora: construirFechaHora(form.fecha, form.hora),
        pesoKg: numeroOpcional(form.pesoKg),
        presionSistolica: numeroOpcional(form.presionSistolica),
        presionDiastolica: numeroOpcional(form.presionDiastolica),
        contextoSalud: form.contextoSalud.trim() || null,
      })
      setSuccess(true)
      setForm(FORMULARIO_VACIO)
    } catch (err) {
      const datos = err.response?.data
      const porCampo = datos?.detalle ? Object.values(datos.detalle).join(' ') : ''
      setServerError(porCampo || datos?.mensaje || 'No se pudo agendar la cita.')
    } finally {
      setSubmitting(false)
    }
  }

  const campoNumero = (name, etiqueta, unidad, min, max, step = '1') => (
    <div>
      <label htmlFor={name} className="label">{etiqueta} <span className="text-muted font-normal">({unidad}, opcional)</span></label>
      <input id={name} name={name} type="number" inputMode="decimal" min={min} max={max} step={step}
             value={form[name]} onChange={handleChange} className="input-field" />
      {errors[name] && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors[name]}</p>}
    </div>
  )

  return (
    <Layout title="Agendar cita" subtitle="Selecciona el médico, la fecha y un horario libre">
      <button
        onClick={() => navigate('/mis-citas')}
        className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-muted hover:text-ink transition-colors duration-150"
      >
        <ArrowLeft className="w-4 h-4" />
        Volver a mis citas
      </button>

      <div className="card">
        {loading && (
          <div className="text-center py-8">
            <p className="text-muted">Cargando...</p>
          </div>
        )}

        {serverError && !loading && (
          <div className="mb-6 flex items-center gap-3 rounded-xl border border-urgente/30 bg-urgente/5 px-4 py-3 text-sm text-urgente" role="alert">
            <AlertCircle className="w-5 h-5 shrink-0" />
            {serverError}
          </div>
        )}

        {success && (
          <div className="mb-6 flex items-center gap-3 rounded-xl border border-leve/30 bg-leve/5 px-4 py-3 text-sm text-leve" role="status">
            <CheckCircle2 className="w-5 h-5 shrink-0" />
            Cita agendada correctamente.
          </div>
        )}

        {!loading && (
          <form onSubmit={handleSubmit} noValidate className="space-y-6">
            {errors.medicos && <p className="text-xs font-semibold text-urgente">{errors.medicos}</p>}
            <div>
              <label htmlFor="medicoId" className="label">Médico</label>
              <div className="relative">
                <Stethoscope className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted pointer-events-none" />
                <select id="medicoId" name="medicoId" value={form.medicoId} onChange={handleChange}
                        className="input-field pl-10 appearance-none bg-white" required>
                  <option value="">-- Selecciona un médico --</option>
                  {medicos.map((m) => (
                    <option key={m.id} value={m.id}>
                      {m.nombre} ({m.especialidad || 'Medicina General'})
                    </option>
                  ))}
                </select>
              </div>
              {errors.medicoId && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors.medicoId}</p>}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
              <div>
                <label htmlFor="fecha" className="label">Fecha</label>
                <div className="relative">
                  <Calendar className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted pointer-events-none" />
                  <input id="fecha" name="fecha" type="date" min={fechaLocalISO()} value={form.fecha}
                         onChange={handleChange} disabled={!form.medicoId} className="input-field pl-10" required />
                </div>
                {errors.fecha && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors.fecha}</p>}
              </div>

              <div>
                <label htmlFor="hora" className="label">Hora</label>
                <select id="hora" name="hora" value={form.hora} onChange={handleChange}
                        disabled={!form.fecha || cargandoFranjas || franjas.length === 0}
                        className="input-field appearance-none bg-white" required>
                  <option value="">
                    {!form.fecha
                      ? 'Selecciona primero una fecha'
                      : cargandoFranjas
                        ? 'Consultando disponibilidad...'
                        : franjas.length ? '-- Selecciona un horario libre --' : 'Sin horarios libres ese día'}
                  </option>
                  {franjas.map((s) => (
                    <option key={s} value={s}>{s}</option>
                  ))}
                </select>
                {errors.hora && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors.hora}</p>}
              </div>
            </div>

            <fieldset className="space-y-4">
              <legend className="text-sm font-semibold uppercase tracking-[0.06em] text-muted mb-2">Signos vitales y motivo</legend>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                {campoNumero('pesoKg', 'Peso', 'kg', 1, 400, '0.1')}
                {campoNumero('presionSistolica', 'Presión sistólica', 'mmHg', 50, 300)}
                {campoNumero('presionDiastolica', 'Presión diastólica', 'mmHg', 30, 200)}
              </div>
              <div>
                <label htmlFor="contextoSalud" className="label">Motivo de consulta <span className="text-muted font-normal">(opcional)</span></label>
                <textarea id="contextoSalud" name="contextoSalud" rows={3} maxLength={LONGITUD_MAXIMA_MOTIVO}
                          value={form.contextoSalud} onChange={handleChange} className="input-field resize-none"
                          placeholder="Describe brevemente tus síntomas" />
                <div className="mt-1.5 flex items-center justify-between">
                  {errors.contextoSalud && <p className="text-xs font-semibold text-urgente">{errors.contextoSalud}</p>}
                  <p className="text-xs text-muted/60 ml-auto">{form.contextoSalud.length}/{LONGITUD_MAXIMA_MOTIVO}</p>
                </div>
              </div>
            </fieldset>

            <div className="flex flex-col sm:flex-row sm:items-center gap-3 pt-2">
              <button type="submit" disabled={submitting} className="btn-primary sm:w-auto sm:px-6 inline-flex items-center justify-center gap-2">
                {submitting ? 'Agendando...' : 'Agendar cita'}
              </button>
              <button type="button" onClick={() => navigate('/mis-citas')} className="btn-secondary">
                Cancelar
              </button>
            </div>
          </form>
        )}
      </div>
    </Layout>
  )
}
```

### 11.99 `frontend/src/pages/Login.jsx` (MODIFICADO)

```jsx
import { useState } from 'react';
import { Navigate, useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { LogoMarca } from '../components/LogoMarca';
import { validarFormularioAcceso, tieneErrores } from '../utilidades/validaciones';

export default function Login() {
  const { user, cargando, login } = useAuth();
  const navegar = useNavigate();

  const [email, setEmail] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [mostrarContrasena, setMostrarContrasena] = useState(false);
  const [erroresCampos, setErroresCampos] = useState({});
  const [errorGeneral, setErrorGeneral] = useState('');

  if (user) return <Navigate to="/" replace />;

  async function manejarEnvio(evento) {
    evento.preventDefault();
    setErrorGeneral('');
    const erroresEncontrados = validarFormularioAcceso({ email, contrasena });
    setErroresCampos(erroresEncontrados);
    if (tieneErrores(erroresEncontrados)) return;

    try {
      await login(email.trim(), contrasena);
      navegar('/', { replace: true });
    } catch (error) {
      setErrorGeneral(error.message);
    }
  }

  return (
    <div className="min-h-screen bg-canvas flex flex-col justify-center items-center p-4 text-ink antialiased">
      <div className="max-w-md w-full card shadow-sm">
        <div className="flex flex-col items-center">
          <LogoMarca />
          <span className="mt-3 text-base font-semibold tracking-tight text-brand-800">SaludOAX</span>
        </div>

        <h1 className="mt-6 text-xl font-semibold tracking-[-0.01em] text-center">Iniciar sesión</h1>
        <p className="mt-1.5 text-sm text-muted text-center">Ingrese sus credenciales para continuar.</p>

        <form onSubmit={manejarEnvio} className="mt-8 space-y-5" noValidate>
          <div>
            <label htmlFor="email" className="label">
              Correo electrónico
            </label>
            <input
              id="email" type="email" autoComplete="email"
              value={email} onChange={(e) => setEmail(e.target.value)}
              className={`input-field ${erroresCampos.email ? 'border-urgente focus:border-urgente focus:ring-urgente' : ''}`}
            />
            {erroresCampos.email && (
              <p className="mt-2 text-xs text-urgente font-medium">{erroresCampos.email}</p>
            )}
          </div>

          <div>
            <div className="flex items-baseline justify-between mb-2">
              <label htmlFor="password" className="label">
                Contraseña
              </label>
              <Link to="/recuperar" className="text-xs font-semibold text-brand-700 hover:text-brand-800 underline underline-offset-2">
                ¿Olvidó su contraseña?
              </Link>
            </div>
            <div className="relative">
              <input
                id="password" type={mostrarContrasena ? 'text' : 'password'} autoComplete="current-password"
                value={contrasena} onChange={(e) => setContrasena(e.target.value)}
                className={`input-field pr-11 ${erroresCampos.contrasena ? 'border-urgente focus:border-urgente focus:ring-urgente' : ''}`}
              />
              <button
                type="button" onClick={() => setMostrarContrasena((v) => !v)}
                className="absolute inset-y-0 right-0 pr-3 flex items-center text-muted hover:text-ink"
                aria-label={mostrarContrasena ? 'Ocultar contraseña' : 'Mostrar contraseña'}
              >
                {mostrarContrasena ? '🙈' : '👁️'}
              </button>
            </div>
            {erroresCampos.contrasena && (
              <p className="mt-2 text-xs text-urgente font-medium">{erroresCampos.contrasena}</p>
            )}
          </div>

          {errorGeneral && (
            <p className="text-xs text-urgente font-medium" role="alert">{errorGeneral}</p>
          )}

          <button type="submit" disabled={cargando} className="btn-primary">
            {cargando ? 'Ingresando...' : 'Entrar'}
          </button>
        </form>

        <p className="mt-8 text-sm text-muted text-center">
          ¿Aún no tiene cuenta?{' '}
          <Link to="/register" className="font-semibold text-brand-700 hover:text-brand-800 underline underline-offset-2">
            Crear cuenta de paciente
          </Link>
        </p>
      </div>
    </div>
  );
}
```

### 11.100 `frontend/src/pages/MiEspera.jsx` (MODIFICADO)

```jsx
import { useState, useEffect } from 'react'
import Layout from '../components/Layout'
import GravedadBadge from '../components/GravedadBadge'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import { obtenerMiTurno } from '../api/salaEsperaService'
import { Clock, Users, ClipboardList } from 'lucide-react'

export default function MiEspera() {
  const [turno, setTurno] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    cargar()
    const id = setInterval(cargar, 15000)
    return () => clearInterval(id)
  }, [])

  const cargar = async () => {
    try {
      const data = await obtenerMiTurno()
      setTurno(data)
      setError(null)
    } catch (err) {
      if (!turno) setError(err.response?.data?.mensaje || 'No se pudo cargar tu turno.')
    } finally {
      setLoading(false)
    }
  }

  if (loading) return <Layout title="Mi turno"><LoadingSpinner /></Layout>
  if (error) return <Layout title="Mi turno"><p className="text-sm text-muted">{error}</p></Layout>

  if (!turno) {
    return (
        <Layout title="Mi turno">
          <EmptyState
              icon={ClipboardList}
              title="Sin cita para hoy"
              description="No tienes ninguna cita agendada para el día de hoy. Agenda una cita para ver tu posición en la fila."
          />
        </Layout>
    )
  }

  return (
      <Layout title="Mi turno" subtitle="Sala de espera">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <section className="lg:col-span-8 space-y-6">
            <div className="rounded-2xl bg-brand-900 text-white p-8 text-center">
              <p className="text-sm font-semibold uppercase tracking-[0.08em] text-white/70">Su posición en la fila</p>
              <p className="mt-2 text-[112px] leading-[100px] font-bold tracking-[-0.04em] tabular-nums">
                {turno.posicion || '—'}
              </p>
              <p className="mt-4 text-lg text-white/80">
                Tiempo estimado de espera: <span className="font-semibold text-white tabular-nums">{turno.minutosEsperaEstimados || 0} min</span>
              </p>
            </div>

            <div className="rounded-xl border border-line bg-white">
              <div className="px-6 py-4 border-b border-line">
                <h2 className="text-sm font-semibold">Cita de hoy</h2>
              </div>
              <dl className="p-6 grid grid-cols-2 gap-x-6 gap-y-4 text-sm">
                <div>
                  <dt className="text-xs font-semibold uppercase tracking-[0.06em] text-muted">Médico</dt>
                  <dd className="mt-1 font-medium">{turno.medicoNombre || '—'}</dd>
                </div>
                <div>
                  <dt className="text-xs font-semibold uppercase tracking-[0.06em] text-muted">Especialidad</dt>
                  <dd className="mt-1 font-medium">{turno.especialidad || '—'}</dd>
                </div>
                <div>
                  <dt className="text-xs font-semibold uppercase tracking-[0.06em] text-muted">Hora de cita</dt>
                  <dd className="mt-1 font-medium tabular-nums">{turno.horaCita || '—'}</dd>
                </div>
                <div>
                  <dt className="text-xs font-semibold uppercase tracking-[0.06em] text-muted">Consultorio</dt>
                  <dd className="mt-1 font-medium">{turno.consultorio || '—'}</dd>
                </div>
                <div className="col-span-2">
                  <dt className="text-xs font-semibold uppercase tracking-[0.06em] text-muted">Gravedad estimada</dt>
                  <dd className="mt-1"><GravedadBadge gravedad={turno.gravedad} /></dd>
                </div>
              </dl>
            </div>
          </section>

          <aside className="lg:col-span-4 space-y-6">
            <section className="rounded-xl border border-line bg-white p-5">
              <div className="flex items-center gap-3">
                <Users className="w-5 h-5 text-muted" />
                <h2 className="text-sm font-semibold">¿Cómo funciona?</h2>
              </div>
              <p className="mt-3 text-sm text-muted leading-6">
                La fila se ordena por gravedad estimada, no por hora de llegada. Los pacientes con mayor urgencia pasan primero.
              </p>
            </section>

            <section className="rounded-xl border border-line bg-white p-5">
              <div className="flex items-center gap-3">
                <Clock className="w-5 h-5 text-muted" />
                <h2 className="text-sm font-semibold">Mientras espera</h2>
              </div>
              <ul className="mt-3 text-sm text-muted leading-6 space-y-2">
                <li>• Esté atento al llamado por el módulo de triage</li>
                <li>• Puede salir de la sala, pero regrese antes de su turno</li>
                <li>• Si su estado de salud empeora, notifique al personal</li>
              </ul>
            </section>
          </aside>
        </div>
      </Layout>
  )
}
```

### 11.101 `frontend/src/pages/MisCitas.jsx` (MODIFICADO)

```jsx
import { useEffect, useState } from 'react'
import { listarCitasPorPaciente, cambiarEstadoCita } from '../api/citaService'
import { obtenerMiPerfil } from '../api/pacienteService'
import Layout from '../components/Layout'
import EstadoCitaBadge from '../components/EstadoCitaBadge'
import Pagination from '../components/Pagination'
import ConfirmModal from '../components/ConfirmModal'
import { Calendar, Clock, AlertCircle, CalendarPlus } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function MisCitas() {
  const [pagina, setPagina] = useState(0)
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [citaACancelar, setCitaACancelar] = useState(null)
  const [cancelando, setCancelando] = useState(false)
  const [pacienteId, setPacienteId] = useState(null)

  useEffect(() => {
    obtenerMiPerfil()
      .then((perfil) => setPacienteId(perfil.id))
      .catch(() => setError('No se pudo cargar tu perfil de paciente.'))
  }, [])

  useEffect(() => {
    if (!pacienteId) return
    cargar(pagina)
  }, [pacienteId, pagina])

  const cargar = async (page) => {
    setLoading(true)
    setError('')
    try {
      const res = await listarCitasPorPaciente(pacienteId, page, 5)
      setData(res)
    } catch (err) {
      setError('No se pudieron cargar las citas. Intenta de nuevo.')
    } finally {
      setLoading(false)
    }
  }

  const confirmarCancelacion = async () => {
    setCancelando(true)
    try {
      await cambiarEstadoCita(citaACancelar.id, 'CANCELADA')
      setCitaACancelar(null)
      cargar(pagina)
    } catch (err) {
      setError(err.response?.data?.mensaje || 'No se pudo cancelar la cita.')
    } finally {
      setCancelando(false)
    }
  }

  return (
    <Layout title="Mis citas" subtitle="Consulta y administra tus citas médicas">
      <div className="flex items-center justify-between mb-8">
        <Link
          to="/agendar-cita"
          className="inline-flex items-center gap-2 rounded-lg bg-brand-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-800 active:bg-brand-900 transition-colors duration-150"
        >
          <CalendarPlus className="w-4 h-4" />
          Nueva cita
        </Link>
      </div>

      {error && (
        <div className="mb-6 flex items-center gap-3 rounded-xl border border-urgente/30 bg-urgente/5 px-4 py-3 text-sm text-urgente">
          <AlertCircle className="w-5 h-5 shrink-0" />
          {error}
        </div>
      )}

      {loading && !pacienteId && (
        <div className="card text-center py-12">
          <p className="text-muted">Cargando perfil...</p>
        </div>
      )}

      {loading && pacienteId && (
        <div className="card text-center py-12">
          <p className="text-muted">Cargando citas...</p>
        </div>
      )}

      {!loading && data && data.contenido.length === 0 && (
        <div className="card text-center py-16">
          <Calendar className="w-12 h-12 text-muted/40 mx-auto" />
          <p className="mt-4 text-base font-semibold">No tienes citas registradas</p>
          <p className="mt-1 text-sm text-muted">Agenda tu primera cita médica</p>
          <Link
            to="/agendar-cita"
            className="mt-6 inline-flex items-center gap-2 rounded-lg bg-brand-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-800 transition-colors duration-150"
          >
            <CalendarPlus className="w-4 h-4" />
            Agendar cita
          </Link>
        </div>
      )}

      {data && data.contenido.length > 0 && (
        <div className="card p-0 divide-y divide-line overflow-hidden">
          {data.contenido.map((cita) => (
            <div key={cita.id} className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 px-4 sm:px-6 py-4 hover:bg-subtle/50 transition-colors duration-150">
              <div className="flex items-center gap-4">
                <div className="w-10 h-10 rounded-xl bg-brand-50 flex items-center justify-center shrink-0">
                  <Calendar className="w-5 h-5 text-brand-700" />
                </div>
                <div>
                  <p className="text-sm font-semibold">
                    {new Date(cita.fechaHora).toLocaleDateString('es-MX', {
                      weekday: 'long',
                      day: 'numeric',
                      month: 'long',
                      year: 'numeric',
                    })}
                  </p>
                  <div className="flex items-center gap-2 mt-0.5">
                    <Clock className="w-3.5 h-3.5 text-muted" />
                    <span className="text-sm text-muted">
                      {new Date(cita.fechaHora).toLocaleTimeString('es-MX', {
                        hour: '2-digit',
                        minute: '2-digit',
                      })}
                    </span>
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-3">
                <EstadoCitaBadge estado={cita.estado} />
                {(cita.estado === 'PENDIENTE' || cita.estado === 'CONFIRMADA') && (
                  <button
                    type="button"
                    onClick={() => setCitaACancelar(cita)}
                    className="rounded-lg border border-urgente/30 px-3 py-1.5 text-xs font-semibold text-urgente hover:bg-urgente/5 transition-colors duration-150"
                  >
                    Cancelar
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {data && (
        <Pagination
          page={data.paginaActual || 0}
          totalPages={data.totalPaginas || 1}
          totalElements={data.totalElementos || 0}
          size={5}
          pageLabel="Mostrando"
          onPageChange={setPagina}
        />
      )}

      <ConfirmModal
        open={!!citaACancelar}
        title="Cancelar cita"
        message={`Estás por cancelar tu cita del ${
          citaACancelar
            ? new Date(citaACancelar.fechaHora).toLocaleDateString('es-MX', {
                weekday: 'long',
                day: 'numeric',
                month: 'long',
                year: 'numeric',
                hour: '2-digit',
                minute: '2-digit',
              })
            : ''
        }. Esta acción no se puede deshacer.`}
        onConfirm={confirmarCancelacion}
        onCancel={() => setCitaACancelar(null)}
        loading={cancelando}
      />
    </Layout>
  )
}
```

### 11.102 `frontend/src/pages/RecuperarPassword.jsx` (MODIFICADO)

```jsx
import { useState } from 'react';
import { Link } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { LogoMarca } from '../components/LogoMarca';

export default function RecuperarPassword() {
  const [email, setEmail] = useState('');
  const [mensaje, setMensaje] = useState('');
  const [error, setError] = useState('');
  const [cargando, setCargando] = useState(false);

  async function manejarEnvio(evento) {
    evento.preventDefault();
    setMensaje('');
    setError('');
    setCargando(true);
    try {
      const { data } = await axiosClient.post('/auth/recuperar', { email: email.trim() });
      setMensaje(data.mensaje);
    } catch (err) {
      setError(err.response?.data?.mensaje || 'Ocurrio un error, intenta mas tarde.');
    } finally {
      setCargando(false);
    }
  }

  return (
    <div className="min-h-screen bg-canvas flex flex-col justify-center items-center p-4 text-ink antialiased">
      <div className="max-w-md w-full card shadow-sm">
        <div className="flex flex-col items-center">
          <LogoMarca />
          <span className="mt-3 text-base font-semibold tracking-tight text-brand-800">SaludOAX</span>
        </div>

        <h1 className="mt-6 text-xl font-semibold tracking-[-0.01em] text-center">Recuperar contraseña</h1>
        <p className="mt-1.5 text-sm text-muted text-center">
          Escriba su correo y le enviaremos las instrucciones para restablecerla.
        </p>

        <form onSubmit={manejarEnvio} className="mt-8 space-y-5" noValidate>
          <div>
            <label htmlFor="email" className="label">
              Correo electrónico
            </label>
            <input
              id="email" type="email" placeholder="nombre@correo.com" autoComplete="email"
              value={email} onChange={(e) => setEmail(e.target.value)} required
              className="input-field"
            />
          </div>

          <button type="submit" disabled={cargando} className="btn-primary">
            {cargando ? 'Enviando...' : 'Enviar instrucciones'}
          </button>
        </form>

        {mensaje && (
          <div className="mt-6 rounded-lg bg-leve/10 border border-leve/30 px-4 py-3" role="status">
            <p className="text-xs text-leve font-medium leading-5">{mensaje}</p>
          </div>
        )}

        {error && (
          <div className="mt-6 rounded-lg bg-urgente/10 border border-urgente/30 px-4 py-3" role="alert">
            <p className="text-xs text-urgente font-medium leading-5">{error}</p>
          </div>
        )}

        <p className="mt-6 text-sm text-muted text-center">
          <Link to="/login" className="font-semibold text-brand-700 hover:text-brand-800 underline underline-offset-2">
            Volver a iniciar sesión
          </Link>
        </p>
      </div>
    </div>
  );
}
```

### 11.103 `frontend/src/pages/Register.jsx` (MODIFICADO)

```jsx
import { useState } from 'react';
import { Navigate, useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { LogoMarca } from '../components/LogoMarca';

const REGEX_EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const REGLAS_PASSWORD = [
  { texto: 'Mínimo 8 caracteres', test: (p) => p.length >= 8 },
  { texto: 'Una letra mayúscula', test: (p) => /[A-Z]/.test(p) },
  { texto: 'Un número', test: (p) => /[0-9]/.test(p) },
  { texto: 'Un carácter especial (por ejemplo ! # $ %)', test: (p) => /[^A-Za-z0-9]/.test(p) },
];

export default function Register() {
  const { user, cargando, register } = useAuth();
  const navegar = useNavigate();

  const [email, setEmail] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [confirmar, setConfirmar] = useState('');
  const [errorGeneral, setErrorGeneral] = useState('');
  const [errorConfirmar, setErrorConfirmar] = useState('');

  if (user) return <Navigate to="/" replace />;

  async function manejarEnvio(evento) {
    evento.preventDefault();
    setErrorGeneral('');
    setErrorConfirmar('');

    if (!REGEX_EMAIL.test(email.trim())) {
      setErrorGeneral('Correo inválido.');
      return;
    }
    if (!REGLAS_PASSWORD.every((regla) => regla.test(contrasena))) {
      setErrorGeneral('La contraseña no cumple los requisitos.');
      return;
    }
    if (contrasena !== confirmar) {
      setErrorConfirmar('Las contraseñas no coinciden.');
      return;
    }

    try {
      await register(email.trim(), contrasena, 'PACIENTE');
      navegar('/', { replace: true });
    } catch (error) {
      setErrorGeneral(error.message);
    }
  }

  return (
    <div className="min-h-screen bg-canvas flex flex-col justify-center items-center p-4 text-ink antialiased">
      <div className="max-w-md w-full card shadow-sm">
        <div className="flex flex-col items-center">
          <LogoMarca />
          <span className="mt-3 text-base font-semibold tracking-tight text-brand-800">SaludOAX</span>
        </div>

        <h1 className="mt-6 text-xl font-semibold tracking-[-0.01em] text-center">Crear cuenta</h1>
        <p className="mt-1.5 text-sm text-muted text-center">El registro público crea siempre una cuenta de paciente.</p>

        <form onSubmit={manejarEnvio} className="mt-8 space-y-5" noValidate>
          <div>
            <label htmlFor="email" className="label">
              Correo electrónico
            </label>
            <input
              id="email" type="email" placeholder="nombre@correo.com" autoComplete="email"
              value={email} onChange={(e) => setEmail(e.target.value)}
              className="input-field"
            />
            <p className="mt-2 text-xs text-muted">Será su identificador de acceso.</p>
          </div>

          <div>
            <label htmlFor="password" className="label">
              Contraseña
            </label>
            <input
              id="password" type="password" autoComplete="new-password"
              value={contrasena} onChange={(e) => setContrasena(e.target.value)}
              className="input-field"
            />
            <ul className="mt-3 space-y-1.5 text-xs" aria-live="polite">
              {REGLAS_PASSWORD.map((regla) => {
                const cumple = regla.test(contrasena);
                return (
                  <li key={regla.texto} className={`flex items-center gap-2 font-medium ${cumple ? 'text-leve' : 'text-urgente'}`}>
                    {cumple ? '✓' : '✕'} {regla.texto}
                  </li>
                );
              })}
            </ul>
          </div>

          <div>
            <label htmlFor="password2" className="label">
              Confirmar contraseña
            </label>
            <input
              id="password2" type="password" autoComplete="new-password"
              value={confirmar} onChange={(e) => setConfirmar(e.target.value)}
              className={`input-field ${errorConfirmar ? 'border-urgente focus:border-urgente focus:ring-urgente' : ''}`}
            />
            {errorConfirmar && <p className="mt-2 text-xs text-urgente font-medium">{errorConfirmar}</p>}
          </div>

          {errorGeneral && <p className="text-xs text-urgente font-medium" role="alert">{errorGeneral}</p>}

          <button type="submit" disabled={cargando} className="btn-primary">
            {cargando ? 'Creando cuenta...' : 'Crear cuenta'}
          </button>
        </form>

        <p className="mt-8 text-sm text-muted text-center">
          ¿Ya tiene cuenta?{' '}
          <Link to="/login" className="font-semibold text-brand-700 hover:text-brand-800 underline underline-offset-2">
            Iniciar sesión
          </Link>
        </p>
      </div>
    </div>
  );
}
```

### 11.104 `frontend/src/pages/RegistroSalud.jsx` (MODIFICADO)

```jsx
import { useState, useEffect } from 'react'
import { crearPerfilPaciente, obtenerMiPerfil, actualizarPerfilPaciente, obtenerUltimosVitales } from '../api/pacienteService'
import { useAuth } from '../context/AuthContext'
import Layout from '../components/Layout'
import { Heart, Weight, AlertCircle, CheckCircle2, FileText, User, Calendar, Stethoscope } from 'lucide-react'

export default function RegistroSalud() {
  const { updateUser } = useAuth()
  const [form, setForm] = useState({
    nombre: '',
    telefono: '',
    fechaNacimiento: '',
    sexo: '',
    pesoKg: '',
    presionSistolica: '',
    presionDiastolica: '',
    contextoSalud: '',
  })
  const [ultimosVitales, setUltimosVitales] = useState(null)
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [success, setSuccess] = useState(false)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [editando, setEditando] = useState(false)
  const [perfilId, setPerfilId] = useState(null)
  const [vitalesPerfil, setVitalesPerfil] = useState({ pesoKg: null, presionSistolica: null, presionDiastolica: null })

  useEffect(() => {
    Promise.all([
      obtenerMiPerfil()
        .then((perfil) => {
          setEditando(true)
          setPerfilId(perfil.id)
          setVitalesPerfil({
            pesoKg: perfil.pesoKg ?? null,
            presionSistolica: perfil.presionSistolica ?? null,
            presionDiastolica: perfil.presionDiastolica ?? null,
          })
          setForm({
            nombre: perfil.nombre || '',
            telefono: perfil.telefono || '',
            fechaNacimiento: perfil.fechaNacimiento || '',
            sexo: perfil.sexo || '',
            pesoKg: perfil.pesoKg != null ? String(perfil.pesoKg) : '',
            presionSistolica: perfil.presionSistolica != null ? String(perfil.presionSistolica) : '',
            presionDiastolica: perfil.presionDiastolica != null ? String(perfil.presionDiastolica) : '',
            contextoSalud: perfil.contextoSalud || '',
          })
        })
        .catch(() => setEditando(false)),
      obtenerUltimosVitales()
        .then(setUltimosVitales)
        .catch(() => {}),
    ]).finally(() => setLoading(false))
  }, [])

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value })
    if (errors[e.target.name]) setErrors((e) => ({ ...e, [e.target.name]: '' }))
  }

  const validate = () => {
    const newErrors = {}
    if (!form.nombre.trim()) newErrors.nombre = 'El nombre es obligatorio'
    if (form.contextoSalud.length > 500) newErrors.contextoSalud = 'Máximo 500 caracteres'

    if (form.fechaNacimiento && new Date(form.fechaNacimiento) >= new Date()) {
      newErrors.fechaNacimiento = 'La fecha de nacimiento debe ser anterior a hoy'
    }

    setErrors(newErrors)
    return Object.keys(newErrors).length === 0
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setServerError('')
    setSuccess(false)
    if (!validate()) return

    setSubmitting(true)
    try {
      const payload = {
        nombre: form.nombre,
        telefono: form.telefono || null,
        fechaNacimiento: form.fechaNacimiento || null,
        sexo: form.sexo || null,
        pesoKg: vitalesPerfil.pesoKg,
        presionSistolica: vitalesPerfil.presionSistolica,
        presionDiastolica: vitalesPerfil.presionDiastolica,
        contextoSalud: form.contextoSalud,
      }

      if (editando && perfilId) {
        await actualizarPerfilPaciente(perfilId, payload)
        const stored = JSON.parse(localStorage.getItem('saludoax_user') || '{}')
        stored.nombre = payload.nombre
        localStorage.setItem('saludoax_user', JSON.stringify(stored))
        updateUser({ nombre: payload.nombre })
      } else {
        await crearPerfilPaciente(payload)
        const stored = JSON.parse(localStorage.getItem('saludoax_user') || '{}')
        stored.nombre = payload.nombre
        localStorage.setItem('saludoax_user', JSON.stringify(stored))
        updateUser({ nombre: payload.nombre })
      }
      setSuccess(true)
    } catch (err) {
      setServerError(err.response?.data?.mensaje || 'No se pudo guardar la información.')
    } finally {
      setSubmitting(false)
    }
  }

  const vitalesDisponibles = ultimosVitales && ultimosVitales.pesoKg != null

  return (
    <Layout title={editando ? 'Editar datos de salud' : 'Datos de salud'} subtitle="Información necesaria para la estimación de tu consulta">
      {loading && (
        <div className="card text-center py-12">
          <p className="text-muted">Cargando...</p>
        </div>
      )}

      {!loading && (
        <form onSubmit={handleSubmit} noValidate>
          <div className="card space-y-8">
            {serverError && (
              <div className="flex items-center gap-3 rounded-xl border border-urgente/30 bg-urgente/5 px-4 py-3 text-sm text-urgente">
                <AlertCircle className="w-5 h-5 shrink-0" />
                {serverError}
              </div>
            )}

            {success && (
              <div className="flex items-center gap-3 rounded-xl border border-leve/30 bg-leve/5 px-4 py-3 text-sm text-leve">
                <CheckCircle2 className="w-5 h-5 shrink-0" />
                Información guardada correctamente.
              </div>
            )}

            <div>
              <div className="flex items-center gap-2 mb-4">
                <User className="w-4 h-4 text-muted" />
                <h2 className="text-sm font-semibold uppercase tracking-[0.06em] text-muted">Datos personales</h2>
              </div>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-x-6 gap-y-5">
                <div className="md:col-span-2">
                  <label htmlFor="nombre" className="label">Nombre completo</label>
                  <input id="nombre" name="nombre" value={form.nombre} onChange={handleChange} className="input-field" />
                  {errors.nombre && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors.nombre}</p>}
                </div>
                <div>
                  <label htmlFor="telefono" className="label">Teléfono</label>
                  <input id="telefono" name="telefono" value={form.telefono} onChange={handleChange} className="input-field" />
                </div>
                <div>
                  <label htmlFor="fechaNacimiento" className="label">Fecha de nacimiento</label>
                  <input id="fechaNacimiento" name="fechaNacimiento" type="date" value={form.fechaNacimiento} onChange={handleChange} className="input-field" />
                  {errors.fechaNacimiento && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors.fechaNacimiento}</p>}
                </div>
                <div>
                  <label htmlFor="sexo" className="label">Sexo</label>
                  <select id="sexo" name="sexo" value={form.sexo} onChange={handleChange} className="input-field">
                    <option value="">Sin especificar</option>
                    <option value="MASCULINO">Masculino</option>
                    <option value="FEMENINO">Femenino</option>
                    <option value="OTRO">Otro</option>
                  </select>
                </div>
              </div>
            </div>

            <hr className="border-line" />

            <div>
              <div className="flex items-center gap-2 mb-4">
                <Heart className="w-4 h-4 text-muted" />
                <h2 className="text-sm font-semibold uppercase tracking-[0.06em] text-muted">Signos vitales — última consulta</h2>
              </div>

              {!vitalesDisponibles && (
                <div className="rounded-xl border border-dashed border-line bg-subtle/50 px-5 py-8 text-center">
                  <p className="text-sm text-muted">Aún no hay registros de consultas anteriores.</p>
                  <p className="text-xs text-muted/60 mt-1">Los signos vitales se capturarán durante tu primera consulta.</p>
                </div>
              )}

              {vitalesDisponibles && (
                <div className="rounded-xl border border-line divide-y divide-line overflow-hidden">
                  <div className="flex items-center gap-3 px-4 py-3">
                    <Calendar className="w-4 h-4 text-muted shrink-0" />
                    <span className="text-sm text-muted">
                      Registrados el {new Date(ultimosVitales.fechaCita).toLocaleDateString('es-MX', {
                        weekday: 'long', day: 'numeric', month: 'long', year: 'numeric',
                        hour: '2-digit', minute: '2-digit',
                      })}
                    </span>
                  </div>
                  {ultimosVitales.medicoNombre && (
                    <div className="flex items-center gap-3 px-4 py-3">
                      <Stethoscope className="w-4 h-4 text-muted shrink-0" />
                      <span className="text-sm text-muted">Atendido por <span className="font-semibold text-ink">{ultimosVitales.medicoNombre}</span></span>
                    </div>
                  )}
                  <div className="grid grid-cols-3 divide-x divide-line">
                    <div className="px-4 py-4 text-center">
                      <div className="flex items-center justify-center gap-1.5 text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-1">
                        <Weight className="w-3.5 h-3.5" />
                        Peso
                      </div>
                      <p className="text-lg font-bold tabular-nums">{ultimosVitales.pesoKg} <span className="text-sm font-normal text-muted">kg</span></p>
                    </div>
                    <div className="px-4 py-4 text-center">
                      <p className="text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-1">Sistólica</p>
                      <p className="text-lg font-bold tabular-nums">{ultimosVitales.presionSistolica} <span className="text-sm font-normal text-muted">mmHg</span></p>
                    </div>
                    <div className="px-4 py-4 text-center">
                      <p className="text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-1">Diastólica</p>
                      <p className="text-lg font-bold tabular-nums">{ultimosVitales.presionDiastolica} <span className="text-sm font-normal text-muted">mmHg</span></p>
                    </div>
                  </div>
                </div>
              )}
            </div>

            <hr className="border-line" />

            <div>
              <div className="flex items-center gap-2 mb-4">
                <FileText className="w-4 h-4 text-muted" />
                <h2 className="text-sm font-semibold uppercase tracking-[0.06em] text-muted">Contexto de salud</h2>
              </div>
              <div>
                <label htmlFor="contextoSalud" className="label">Motivo de consulta / notas adicionales</label>
                <textarea
                  id="contextoSalud"
                  name="contextoSalud"
                  value={form.contextoSalud}
                  onChange={handleChange}
                  maxLength={500}
                  rows={4}
                  className="input-field resize-none"
                  placeholder="Describe brevemente el motivo de tu consulta, síntomas o cualquier información relevante..."
                />
                <div className="mt-1.5 flex items-center justify-between">
                  {errors.contextoSalud && <p className="text-xs font-semibold text-urgente">{errors.contextoSalud}</p>}
                  <p className="text-xs text-muted/60 ml-auto">{form.contextoSalud.length}/500</p>
                </div>
              </div>
            </div>
          </div>

          <div className="mt-6 flex items-center gap-3">
            <button type="submit" disabled={submitting} className="btn-primary inline-flex items-center justify-center gap-2">
              {submitting ? 'Guardando...' : (editando ? 'Actualizar datos' : 'Guardar datos')}
            </button>
          </div>
        </form>
      )}
    </Layout>
  )
}
```

### 11.105 `frontend/src/pages/RestablecerPassword.jsx` (MODIFICADO)

```jsx
import { useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { LogoMarca } from '../components/LogoMarca';

const REGLAS_PASSWORD = [
  { texto: 'Mínimo 8 caracteres', test: (p) => p.length >= 8 },
  { texto: 'Una mayúscula, un número y un carácter especial', test: (p) => /[A-Z]/.test(p) && /[0-9]/.test(p) && /[^A-Za-z0-9]/.test(p) },
];

export default function RestablecerPassword() {
  const { token } = useParams();
  const navegar = useNavigate();

  const [contrasena, setContrasena] = useState('');
  const [confirmar, setConfirmar] = useState('');
  const [errorConfirmar, setErrorConfirmar] = useState('');
  const [errorGeneral, setErrorGeneral] = useState('');
  const [cargando, setCargando] = useState(false);

  async function manejarEnvio(evento) {
    evento.preventDefault();
    setErrorConfirmar('');
    setErrorGeneral('');

    if (!REGLAS_PASSWORD.every((r) => r.test(contrasena))) {
      setErrorGeneral('La contraseña no cumple los requisitos.');
      return;
    }
    if (contrasena !== confirmar) {
      setErrorConfirmar('Las contraseñas no coinciden. Escríbalas de nuevo.');
      return;
    }

    setCargando(true);
    try {
      await axiosClient.post('/auth/restablecer', { token, nuevaPassword: contrasena });
      navegar('/login', { replace: true });
    } catch (error) {
      setErrorGeneral(error.response?.data?.mensaje || 'El enlace expiró o no es válido.');
    } finally {
      setCargando(false);
    }
  }

  return (
    <div className="min-h-screen bg-canvas flex flex-col justify-center items-center p-4 text-ink antialiased">
      <div className="max-w-md w-full card shadow-sm">
        <div className="flex flex-col items-center">
          <LogoMarca />
          <span className="mt-3 text-base font-semibold tracking-tight text-brand-800">SaludOAX</span>
        </div>

        <h1 className="mt-6 text-xl font-semibold tracking-[-0.01em] text-center">Restablecer contraseña</h1>
        <p className="mt-1.5 text-sm text-muted text-center">
          Escriba su nueva contraseña. Debe ser distinta a la anterior.
        </p>

        <form onSubmit={manejarEnvio} className="mt-8 space-y-5" noValidate>
          <div>
            <label htmlFor="password" className="label">
              Nueva contraseña
            </label>
            <input
              id="password" type="password" autoComplete="new-password"
              value={contrasena} onChange={(e) => setContrasena(e.target.value)}
              className="input-field"
            />
            <ul className="mt-3 space-y-1.5 text-xs" aria-live="polite">
              {REGLAS_PASSWORD.map((regla) => {
                const cumple = regla.test(contrasena);
                return (
                  <li key={regla.texto} className={`flex items-center gap-2 font-medium ${cumple ? 'text-leve' : 'text-urgente'}`}>
                    {cumple ? '✓' : '✕'} {regla.texto}
                  </li>
                );
              })}
            </ul>
          </div>

          <div>
            <label htmlFor="password2" className="label">
              Confirmar contraseña
            </label>
            <input
              id="password2" type="password" autoComplete="new-password"
              value={confirmar} onChange={(e) => setConfirmar(e.target.value)}
              className={`input-field ${errorConfirmar ? 'border-urgente focus:border-urgente focus:ring-urgente' : ''}`}
            />
            {errorConfirmar && <p className="mt-2 text-xs text-urgente font-medium">{errorConfirmar}</p>}
          </div>

          {errorGeneral && <p className="text-xs text-urgente font-medium" role="alert">{errorGeneral}</p>}

          <button type="submit" disabled={cargando} className="btn-primary">
            {cargando ? 'Restableciendo...' : 'Restablecer contraseña'}
          </button>
        </form>

        <p className="mt-6 text-sm text-muted text-center">
          <Link to="/login" className="font-semibold text-brand-700 hover:text-brand-800 underline underline-offset-2">
            Volver a iniciar sesión
          </Link>
        </p>
      </div>
    </div>
  );
}
```

### 11.106 `frontend/src/pages/SalaEspera.jsx` (MODIFICADO)

```jsx
import { useState, useEffect, useCallback } from 'react'
import Layout from '../components/Layout'
import GravedadBadge from '../components/GravedadBadge'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import { Users, Play } from 'lucide-react'
import { obtenerMiPerfil } from '../api/medicoService'
import { listarSalaEspera, iniciarConsulta, finalizarConsulta } from '../api/salaEsperaService'

export default function SalaEspera() {
  const [medicoId, setMedicoId] = useState(null)
  const [turnos, setTurnos] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [accionEnCurso, setAccionEnCurso] = useState(null)
  const [errorAccion, setErrorAccion] = useState(null)

  const cargar = useCallback(async (idMedico) => {
    try {
      const data = await listarSalaEspera(idMedico)
      setTurnos(data)
    } catch {
      setError('No se pudo cargar la sala de espera.')
    }
  }, [])

  useEffect(() => {
    let activo = true
    obtenerMiPerfil()
      .then((medico) => {
        if (!activo) return
        setMedicoId(medico.id)
        return cargar(medico.id)
      })
      .catch(() => {
        if (activo) setError('No se pudo cargar el perfil del médico.')
      })
      .finally(() => {
        if (activo) setLoading(false)
      })
    return () => { activo = false }
  }, [cargar])

  useEffect(() => {
    if (!medicoId) return
    const id = setInterval(() => cargar(medicoId), 15000)
    return () => clearInterval(id)
  }, [medicoId, cargar])

  const handleIniciar = async (citaId) => {
    setAccionEnCurso(citaId)
    setErrorAccion(null)
    try {
      await iniciarConsulta(citaId)
      await cargar(medicoId)
    } catch (err) {
      setErrorAccion(err.response?.data?.mensaje || 'No se pudo iniciar la consulta.')
    } finally {
      setAccionEnCurso(null)
    }
  }

  const handleFinalizar = async (citaId) => {
    setAccionEnCurso(citaId)
    setErrorAccion(null)
    try {
      await finalizarConsulta(citaId)
      await cargar(medicoId)
    } catch (err) {
      setErrorAccion(err.response?.data?.mensaje || 'No se pudo finalizar la consulta.')
    } finally {
      setAccionEnCurso(null)
    }
  }

  if (loading) return <Layout title="Sala de espera"><LoadingSpinner /></Layout>
  if (error) return <Layout title="Sala de espera"><EmptyState title="Error" description={error} /></Layout>

  const todos = turnos || []
  const consultaEnCurso = todos.find((t) => t.estado === 'EN_CONSULTA')
  const pacientesEspera = todos.filter((t) => t.estado === 'ESPERANDO')
  const vacio = pacientesEspera.length === 0

  return (
      <Layout title="Sala de espera">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-8 space-y-6 min-w-0">
            <section className="rounded-xl border border-line bg-white">
              <div className="px-6 py-4 border-b border-line">
                <div className="flex items-center gap-2">
                  <span className="w-2 h-2 rounded-full bg-leve" />
                  <h2 className="text-sm font-semibold">Fila de hoy</h2>
                </div>
                <p className="mt-1 text-sm text-muted">Se actualiza cada 15 s · Ordenada por gravedad (confirmada o sugerida) y hora de llegada.</p>
                {errorAccion && <p className="mt-2 text-xs font-semibold text-urgente" role="alert">{errorAccion}</p>}
              </div>

              {vacio ? (
                  <EmptyState icon={Users} title="Sin pacientes en espera" description="Los pacientes aparecen aquí al estimar su cita al llegar." />
              ) : (
                  <div className="overflow-x-auto">
                    <table className="w-full text-sm">
                      <thead>
                      <tr className="bg-subtle text-left">
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted w-16">#</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Paciente</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Gravedad</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted text-right">Espera</th>
                        <th scope="col" className="px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted text-right">Acción</th>
                      </tr>
                      </thead>
                      <tbody>
                      {pacientesEspera.map((p) => (
                          <tr key={p.citaId} className="border-t border-line hover:bg-subtle/60 transition-colors duration-150">
                            <td className="px-6 py-4 align-top">
                            <span className={`w-8 h-8 rounded-full flex items-center justify-center text-sm font-bold tabular-nums ${
                                p.posicion === 1 ? 'bg-brand-800 text-white' : 'bg-subtle border border-line text-ink'
                            }`}>
                              {p.posicion}
                            </span>
                            </td>
                            <td className="px-6 py-4 align-top">
                              <span className="block font-semibold">{p.pacienteNombre}</span>
                              <span className="block text-xs text-muted tabular-nums">
                                Llegó {new Date(p.horaLlegada).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })} h
                              </span>
                            </td>
                            <td className="px-6 py-4 align-top">
                              <GravedadBadge gravedad={p.gravedad} />
                            </td>
                            <td className="px-6 py-4 align-top text-right tabular-nums font-semibold">{p.minutosEsperaEstimados} min</td>
                            <td className="px-6 py-4 align-top text-right">
                              <button type="button" disabled={p.posicion !== 1 || !!consultaEnCurso || accionEnCurso === p.citaId}
                                      onClick={() => handleIniciar(p.citaId)}
                                      className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-offset-2 disabled:opacity-40 disabled:cursor-not-allowed ${
                                          p.posicion === 1
                                              ? 'bg-brand-700 text-white hover:bg-brand-800 active:bg-brand-900 focus:ring-brand-600'
                                              : 'border border-line bg-white text-muted hover:bg-subtle hover:text-ink'
                                      }`}>
                                Llamar
                              </button>
                            </td>
                          </tr>
                      ))}
                      </tbody>
                    </table>
                  </div>
              )}
              {!vacio && (
                  <div className="px-6 py-4 border-t border-line">
                    <p className="text-sm text-muted">La espera acumula la duración de las consultas que van adelante en la fila.</p>
                  </div>
              )}
            </section>
          </div>

          <aside className="lg:col-span-4 space-y-6">
            <section className="rounded-xl bg-info text-white p-5">
              {consultaEnCurso ? (
                  <>
                    <div className="flex items-center gap-3">
                      <Play className="w-5 h-5 shrink-0" />
                      <div>
                        <p className="text-[11px] font-semibold uppercase tracking-[0.08em] text-white/70">Consulta en curso</p>
                        <p className="mt-1 text-base font-semibold leading-6">{consultaEnCurso.pacienteNombre}</p>
                      </div>
                    </div>
                    <button type="button" disabled={accionEnCurso === consultaEnCurso.citaId}
                            onClick={() => handleFinalizar(consultaEnCurso.citaId)}
                            className="mt-4 w-full rounded-lg bg-white px-4 py-2.5 text-sm font-semibold text-info hover:bg-white/90 transition-colors duration-150 focus:outline-none focus:ring-2 focus:ring-white focus:ring-offset-2 focus:ring-offset-info disabled:opacity-60">
                      Finalizar consulta
                    </button>
                  </>
              ) : (
                  <p className="text-sm text-white/80">Ningún paciente en consulta ahora mismo.</p>
              )}
            </section>

            <section className="rounded-xl border border-line bg-white">
              <div className="px-5 py-4 border-b border-line">
                <h2 className="text-sm font-semibold">Estado de la fila</h2>
              </div>
              <dl className="p-5 grid grid-cols-2 gap-3">
                <div className="rounded-lg bg-subtle px-4 py-3">
                  <dt className="text-[11px] font-semibold uppercase tracking-[0.06em] text-muted">En espera</dt>
                  <dd className="mt-1 text-2xl font-semibold tabular-nums tracking-[-0.02em]">{pacientesEspera.length}</dd>
                </div>
                <div className="rounded-lg bg-subtle px-4 py-3">
                  <dt className="text-[11px] font-semibold uppercase tracking-[0.06em] text-muted">Espera del último</dt>
                  <dd className="mt-1 text-2xl font-semibold tabular-nums tracking-[-0.02em]">{pacientesEspera[pacientesEspera.length - 1]?.minutosEsperaEstimados ?? 0} min</dd>
                </div>
              </dl>
            </section>

            <section className="rounded-xl border border-line bg-white">
              <div className="px-5 py-4 border-b border-line">
                <h2 className="text-sm font-semibold">Reparto por gravedad</h2>
              </div>
              <ul className="p-5 space-y-3 text-sm">
                {['URGENTE', 'MODERADA', 'LEVE'].map((g) => {
                  const count = pacientesEspera.filter((p) => p.gravedad === g).length
                  return (
                      <li key={g} className="flex items-center justify-between gap-3">
                        <GravedadBadge gravedad={g} />
                        <span className="font-semibold tabular-nums">{count}</span>
                      </li>
                  )
                })}
              </ul>
            </section>

            <section className="rounded-xl border border-line bg-white p-5">
              <h2 className="text-sm font-semibold">Criterio de orden</h2>
              <p className="mt-2 text-sm text-muted leading-5">
                El sistema ordena por gravedad y, a igual gravedad, por hora de llegada. Para cambiar la prioridad de un paciente, confirme o corrija su estimación desde la agenda.
              </p>
              <p className="mt-3 text-sm text-muted leading-5">
                Si un paciente presenta una emergencia médica grave, remítalo al área de valoración inmediata sin esperar turno.
              </p>
            </section>
          </aside>
        </div>
      </Layout>
  )
}
```

### 11.107 `frontend/src/pruebas/AgendarCita.test.jsx` (NUEVO)

```jsx
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'

vi.mock('../api/authService', () => ({
  login: vi.fn(),
  register: vi.fn(),
  logout: vi.fn(),
  getCurrentUser: vi.fn(() => ({ email: 'paciente1@correo.com', rol: 'PACIENTE', nombre: 'Paciente' })),
}))
vi.mock('../api/medicoService', () => ({
  listarMedicos: vi.fn(),
  obtenerDisponibilidad: vi.fn(),
  obtenerMiPerfil: vi.fn(),
}))
vi.mock('../api/pacienteService', () => ({
  obtenerMiPerfil: vi.fn(),
}))
vi.mock('../api/citaService', () => ({
  crearCita: vi.fn(),
}))

import { listarMedicos, obtenerDisponibilidad } from '../api/medicoService'
import { obtenerMiPerfil } from '../api/pacienteService'
import { crearCita } from '../api/citaService'
import { AuthProvider } from '../context/AuthContext'
import AgendarCita from '../pages/AgendarCita'

const FECHA = '2030-01-07'

function renderizar() {
  return render(
    <AuthProvider>
      <MemoryRouter>
        <AgendarCita />
      </MemoryRouter>
    </AuthProvider>
  )
}

async function elegirMedicoYFecha() {
  renderizar()
  const selectorMedico = await screen.findByLabelText('Médico')
  await waitFor(() => expect(screen.getByRole('option', { name: /Dra. Ana/ })).toBeInTheDocument())
  await userEvent.selectOptions(selectorMedico, '1')
  fireEvent.change(screen.getByLabelText('Fecha'), { target: { value: FECHA } })
  await waitFor(() => expect(obtenerDisponibilidad).toHaveBeenCalledWith('1', FECHA))
  await screen.findByRole('option', { name: '08:00' })
}

describe('AgendarCita', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    listarMedicos.mockResolvedValue({
      contenido: [
        { id: 1, nombre: 'Dra. Ana', especialidad: 'Cardiologia', disponible: true },
        { id: 2, nombre: 'Dr. Inactivo', especialidad: 'Pediatria', disponible: false },
      ],
    })
    obtenerMiPerfil.mockResolvedValue({ id: 1 })
    obtenerDisponibilidad.mockResolvedValue([
      { hora: '08:00', disponible: true },
      { hora: '08:30', disponible: false },
      { hora: '09:00', disponible: true },
    ])
  })

  it('carga hasta 200 medicos y oculta los no disponibles', async () => {
    renderizar()
    await screen.findByRole('option', { name: /Dra. Ana/ })
    expect(listarMedicos).toHaveBeenCalledWith(0, 200)
    expect(screen.queryByRole('option', { name: /Dr. Inactivo/ })).not.toBeInTheDocument()
  })

  it('ofrece solo las franjas libres que devuelve la disponibilidad', async () => {
    await elegirMedicoYFecha()
    expect(screen.getByRole('option', { name: '08:00' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: '09:00' })).toBeInTheDocument()
    expect(screen.queryByRole('option', { name: '08:30' })).not.toBeInTheDocument()
  })

  it('valida rangos de signos vitales antes de enviar', async () => {
    await elegirMedicoYFecha()
    await userEvent.selectOptions(screen.getByLabelText('Hora'), '09:00')
    await userEvent.type(screen.getByLabelText(/Presión sistólica/), '400')
    await userEvent.click(screen.getByRole('button', { name: 'Agendar cita' }))
    expect(screen.getByText(/sistólica debe estar entre 50 y 300/)).toBeInTheDocument()
    expect(crearCita).not.toHaveBeenCalled()
  })

  it('envia la cita con signos vitales y motivo', async () => {
    crearCita.mockResolvedValue({ id: 99, estado: 'PENDIENTE' })
    await elegirMedicoYFecha()
    await userEvent.selectOptions(screen.getByLabelText('Hora'), '09:00')
    await userEvent.type(screen.getByLabelText(/Peso/), '70.5')
    await userEvent.type(screen.getByLabelText(/Presión sistólica/), '130')
    await userEvent.type(screen.getByLabelText(/Presión diastólica/), '85')
    await userEvent.type(screen.getByLabelText(/Motivo de consulta/), 'Dolor de cabeza')
    await userEvent.click(screen.getByRole('button', { name: 'Agendar cita' }))
    await waitFor(() => expect(crearCita).toHaveBeenCalledWith({
      medicoId: 1,
      fechaHora: '2030-01-07T09:00:00',
      pesoKg: 70.5,
      presionSistolica: 130,
      presionDiastolica: 85,
      contextoSalud: 'Dolor de cabeza',
    }))
    expect(await screen.findByText('Cita agendada correctamente.')).toBeInTheDocument()
  })

  it('muestra el conflicto del servidor si otro paciente tomo el horario', async () => {
    crearCita.mockRejectedValue({ response: { status: 409, data: { mensaje: 'El horario seleccionado ya esta ocupado' } } })
    await elegirMedicoYFecha()
    await userEvent.selectOptions(screen.getByLabelText('Hora'), '08:00')
    await userEvent.click(screen.getByRole('button', { name: 'Agendar cita' }))
    expect(await screen.findByText('El horario seleccionado ya esta ocupado')).toBeInTheDocument()
  })
})
```

### 11.108 `frontend/src/pruebas/Login.test.jsx` (NUEVO)

```jsx
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'

vi.mock('../api/authService', () => ({
  login: vi.fn(),
  register: vi.fn(),
  logout: vi.fn(),
  getCurrentUser: vi.fn(() => null),
}))

import * as authService from '../api/authService'
import { AuthProvider } from '../context/AuthContext'
import Login from '../pages/Login'

function renderizar() {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={['/login']}>
        <Login />
      </MemoryRouter>
    </AuthProvider>
  )
}

describe('formulario de inicio de sesion', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('muestra errores de campos vacios sin llamar a la API', async () => {
    renderizar()
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))
    expect(screen.getByText('El correo es obligatorio.')).toBeInTheDocument()
    expect(screen.getByText('La contrasena es obligatoria.')).toBeInTheDocument()
    expect(authService.login).not.toHaveBeenCalled()
  })

  it('valida el formato del correo', async () => {
    renderizar()
    await userEvent.type(screen.getByLabelText('Correo electrónico'), 'sin-arroba')
    await userEvent.type(screen.getByLabelText('Contraseña'), 'Paciente123!')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))
    expect(screen.getByText(/Correo invalido/)).toBeInTheDocument()
    expect(authService.login).not.toHaveBeenCalled()
  })

  it('envia las credenciales con el correo recortado', async () => {
    authService.login.mockResolvedValue({ token: 't', email: 'paciente1@correo.com', rol: 'PACIENTE', nombre: 'P' })
    renderizar()
    await userEvent.type(screen.getByLabelText('Correo electrónico'), '  paciente1@correo.com ')
    await userEvent.type(screen.getByLabelText('Contraseña'), 'Paciente123!')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))
    expect(authService.login).toHaveBeenCalledWith('paciente1@correo.com', 'Paciente123!')
  })

  it('muestra el mensaje del servidor cuando la cuenta esta desactivada', async () => {
    authService.login.mockRejectedValue(new Error('Cuenta desactivada'))
    renderizar()
    await userEvent.type(screen.getByLabelText('Correo electrónico'), 'paciente10@correo.com')
    await userEvent.type(screen.getByLabelText('Contraseña'), 'Paciente123!')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Cuenta desactivada')
  })
})
```

### 11.109 `frontend/src/pruebas/axiosClient.test.js` (NUEVO)

```javascript
import { describe, it, expect, vi } from 'vitest'
import { manejarErrorRespuesta, EVENTO_AVISO } from '../api/axiosClient'

function error(status, url, mensaje) {
  return { config: { url }, response: { status, data: { mensaje } } }
}

describe('manejarErrorRespuesta', () => {
  it('cierra la sesion ante un 401 fuera del login', async () => {
    localStorage.setItem('saludoax_token', 't')
    localStorage.setItem('saludoax_user', '{}')
    await expect(manejarErrorRespuesta(error(401, '/citas/1', 'x'))).rejects.toBeDefined()
    expect(localStorage.getItem('saludoax_token')).toBeNull()
    expect(localStorage.getItem('saludoax_user')).toBeNull()
  })

  it('no cierra la sesion por un 401 del propio login', async () => {
    localStorage.setItem('saludoax_token', 't')
    await expect(manejarErrorRespuesta(error(401, '/auth/login', 'Credenciales invalidas'))).rejects.toBeDefined()
    expect(localStorage.getItem('saludoax_token')).toBe('t')
  })

  it('publica el mensaje del servidor ante 409 y 403', async () => {
    const recibido = vi.fn()
    window.addEventListener(EVENTO_AVISO, recibido)
    await expect(manejarErrorRespuesta(error(409, '/citas', 'El horario seleccionado ya esta ocupado'))).rejects.toBeDefined()
    await expect(manejarErrorRespuesta(error(403, '/pacientes/2', 'No tienes permiso para realizar esta accion'))).rejects.toBeDefined()
    window.removeEventListener(EVENTO_AVISO, recibido)
    expect(recibido).toHaveBeenCalledTimes(2)
    expect(recibido.mock.calls[0][0].detail).toEqual({ estado: 409, mensaje: 'El horario seleccionado ya esta ocupado' })
    expect(recibido.mock.calls[1][0].detail.estado).toBe(403)
  })
})
```

### 11.110 `frontend/src/pruebas/configuracion.js` (NUEVO)

```javascript
import '@testing-library/jest-dom/vitest'
import { afterEach } from 'vitest'
import { cleanup } from '@testing-library/react'

afterEach(() => {
  cleanup()
  localStorage.clear()
})
```

### 11.111 `frontend/src/pruebas/fechas.test.js` (NUEVO)

```javascript
import { describe, it, expect } from 'vitest'
import { fechaLocalISO, formatoFechaLarga } from '../utilidades/fechas'

describe('fechaLocalISO', () => {
  it('usa la fecha local con ceros a la izquierda', () => {
    expect(fechaLocalISO(new Date(2026, 0, 5, 23, 59))).toBe('2026-01-05')
  })

  it('no se recorre al dia siguiente por zona horaria a medianoche local', () => {
    expect(fechaLocalISO(new Date(2026, 11, 31, 23, 30))).toBe('2026-12-31')
  })
})

describe('formatoFechaLarga', () => {
  it('formatea en espanol de Mexico sin desfase de zona horaria', () => {
    const texto = formatoFechaLarga('2026-07-05')
    expect(texto).toMatch(/5/)
    expect(texto.toLowerCase()).toMatch(/julio/)
    expect(texto).toMatch(/2026/)
  })
})
```

### 11.112 `frontend/src/pruebas/franjas.test.js` (NUEVO)

```javascript
import { describe, it, expect } from 'vitest'
import { franjasLibres, construirFechaHora, etiquetaOrigen } from '../utilidades/franjas'

const franjas = [
  { hora: '08:00', disponible: true },
  { hora: '08:30', disponible: false },
  { hora: '10:00:00', disponible: true },
  { hora: '10:30', disponible: true },
]

describe('franjasLibres', () => {
  it('ofrece solo las franjas disponibles en una fecha futura', () => {
    expect(franjasLibres(franjas, '2030-01-07', new Date(2029, 0, 1, 12, 0))).toEqual(['08:00', '10:00', '10:30'])
  })

  it('descarta las franjas que ya pasaron cuando la fecha es hoy', () => {
    const ahora = new Date(2030, 0, 7, 10, 15)
    expect(franjasLibres(franjas, '2030-01-07', ahora)).toEqual(['10:30'])
  })

  it('devuelve lista vacia si no hay franjas', () => {
    expect(franjasLibres(undefined, '2030-01-07')).toEqual([])
  })
})

describe('construirFechaHora', () => {
  it('arma la fecha y hora local que espera la API', () => {
    expect(construirFechaHora('2030-01-07', '09:30')).toBe('2030-01-07T09:30:00')
    expect(construirFechaHora('2030-01-07', '09:30:00')).toBe('2030-01-07T09:30:00')
  })
})

describe('etiquetaOrigen', () => {
  it('describe el origen de la estimacion', () => {
    expect(etiquetaOrigen(null)).toBeNull()
    expect(etiquetaOrigen({ origen: 'IA', confirmada: false })).toBe('IA')
    expect(etiquetaOrigen({ origen: 'RESPALDO', confirmada: false })).toBe('Respaldo')
    expect(etiquetaOrigen({ origen: 'IA', confirmada: true })).toBe('Confirmada por el médico')
  })
})
```

### 11.113 `frontend/src/pruebas/validaciones.test.js` (NUEVO)

```javascript
import { describe, it, expect } from 'vitest'
import {
  validarFormularioAcceso,
  tieneErrores,
  validarSignosVitales,
  numeroOpcional,
  RANGOS_VITALES,
} from '../utilidades/validaciones'

describe('validarFormularioAcceso', () => {
  it('exige correo y contrasena', () => {
    const errores = validarFormularioAcceso({ email: '', contrasena: '' })
    expect(errores.email).toBe('El correo es obligatorio.')
    expect(errores.contrasena).toBe('La contrasena es obligatoria.')
  })

  it('rechaza correo con formato invalido', () => {
    expect(validarFormularioAcceso({ email: 'correo-sin-arroba', contrasena: 'Clave123!' }).email)
      .toMatch(/Correo invalido/)
  })

  it('rechaza contrasena debil', () => {
    expect(validarFormularioAcceso({ email: 'a@b.com', contrasena: 'clave123' }).contrasena)
      .toMatch(/minimo 8 caracteres/)
  })

  it('acepta datos validos', () => {
    const errores = validarFormularioAcceso({ email: ' paciente1@correo.com ', contrasena: 'Paciente123!' })
    expect(tieneErrores(errores)).toBe(false)
  })
})

describe('validarSignosVitales', () => {
  it('acepta campos vacios porque son opcionales', () => {
    expect(validarSignosVitales({ pesoKg: '', presionSistolica: '', presionDiastolica: '', contextoSalud: '' })).toEqual({})
  })

  it('acepta valores dentro de rango', () => {
    expect(validarSignosVitales({ pesoKg: '70.5', presionSistolica: '120', presionDiastolica: '80' })).toEqual({})
  })

  it.each([
    ['pesoKg', '0'],
    ['pesoKg', '401'],
    ['presionSistolica', '49'],
    ['presionSistolica', '301'],
    ['presionDiastolica', '29'],
    ['presionDiastolica', '201'],
    ['pesoKg', 'abc'],
  ])('rechaza %s = %s', (campo, valor) => {
    const errores = validarSignosVitales({ [campo]: valor })
    expect(errores[campo]).toBe(RANGOS_VITALES[campo].mensaje)
  })

  it('exige diastolica menor que sistolica', () => {
    expect(validarSignosVitales({ presionSistolica: '90', presionDiastolica: '95' }).presionDiastolica)
      .toMatch(/menor que la sistólica/)
  })

  it('limita el motivo a 500 caracteres', () => {
    expect(validarSignosVitales({ contextoSalud: 'x'.repeat(501) }).contextoSalud).toBeDefined()
    expect(validarSignosVitales({ contextoSalud: 'x'.repeat(500) }).contextoSalud).toBeUndefined()
  })
})

describe('numeroOpcional', () => {
  it('convierte vacio en null y texto numerico en numero', () => {
    expect(numeroOpcional('')).toBeNull()
    expect(numeroOpcional('  ')).toBeNull()
    expect(numeroOpcional(undefined)).toBeNull()
    expect(numeroOpcional('72.5')).toBe(72.5)
  })
})
```

### 11.114 `frontend/src/utilidades/franjas.js` (NUEVO)

```javascript
import { fechaLocalISO } from './fechas';

export function franjasLibres(franjas, fecha, ahora = new Date()) {
  const esHoy = fecha === fechaLocalISO(ahora);
  const minutosAhora = ahora.getHours() * 60 + ahora.getMinutes();
  return (franjas || [])
    .filter((f) => f.disponible)
    .map((f) => f.hora.slice(0, 5))
    .filter((hora) => {
      if (!esHoy) return true;
      const [h, m] = hora.split(':').map(Number);
      return h * 60 + m > minutosAhora;
    });
}

export function construirFechaHora(fecha, hora) {
  return `${fecha}T${hora.slice(0, 5)}:00`;
}

export function etiquetaOrigen(estimacion) {
  if (!estimacion || !estimacion.origen) return null;
  if (estimacion.confirmada) return 'Confirmada por el médico';
  return estimacion.origen === 'IA' ? 'IA' : 'Respaldo';
}
```

### 11.115 `frontend/src/utilidades/validaciones.js` (MODIFICADO)

```javascript
const REGEX_EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const REGEX_PASSWORD_SEGURA = /^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$/;

export function validarFormularioAcceso({ email, contrasena }) {
  const errores = {};

  if (!email || !email.trim()) {
    errores.email = 'El correo es obligatorio.';
  } else if (!REGEX_EMAIL.test(email.trim())) {
    errores.email = 'Correo invalido. Ejemplo: nombre@correo.com';
  }

  if (!contrasena || !contrasena.trim()) {
    errores.contrasena = 'La contrasena es obligatoria.';
  } else if (!REGEX_PASSWORD_SEGURA.test(contrasena)) {
    errores.contrasena =
      'Debe tener minimo 8 caracteres, una mayuscula, un numero y un caracter especial.';
  }

  return errores;
}

export function tieneErrores(errores) {
  return Object.keys(errores).length > 0;
}
export const RANGOS_VITALES = {
  pesoKg: { min: 1, max: 400, mensaje: 'El peso debe estar entre 1 y 400 kg.' },
  presionSistolica: { min: 50, max: 300, mensaje: 'La presión sistólica debe estar entre 50 y 300 mmHg.' },
  presionDiastolica: { min: 30, max: 200, mensaje: 'La presión diastólica debe estar entre 30 y 200 mmHg.' },
};

export const LONGITUD_MAXIMA_MOTIVO = 500;

export function validarSignosVitales(valores) {
  const errores = {};
  for (const [campo, rango] of Object.entries(RANGOS_VITALES)) {
    const crudo = valores[campo];
    if (crudo === undefined || crudo === null || String(crudo).trim() === '') continue;
    const numero = Number(crudo);
    if (!Number.isFinite(numero) || numero < rango.min || numero > rango.max) {
      errores[campo] = rango.mensaje;
    }
  }
  if (!errores.presionSistolica && !errores.presionDiastolica
      && String(valores.presionSistolica ?? '').trim() !== ''
      && String(valores.presionDiastolica ?? '').trim() !== ''
      && Number(valores.presionDiastolica) >= Number(valores.presionSistolica)) {
    errores.presionDiastolica = 'La presión diastólica debe ser menor que la sistólica.';
  }
  if ((valores.contextoSalud || '').length > LONGITUD_MAXIMA_MOTIVO) {
    errores.contextoSalud = `El motivo no puede superar ${LONGITUD_MAXIMA_MOTIVO} caracteres.`;
  }
  return errores;
}

export function numeroOpcional(valor) {
  if (valor === undefined || valor === null || String(valor).trim() === '') return null;
  return Number(valor);
}
```

### 11.116 `frontend/vite.config.js` (MODIFICADO)

```javascript
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/pruebas/configuracion.js',
    css: false,
  },
})
```

### 11.117 `.gitignore` (MODIFICADO)

```text
# === Backend (Spring Boot / Maven) ===
backend/target/
backend/.mvn/wrapper/maven-wrapper.jar
backend/src/main/resources/application.properties

# === Frontend (React / Vite) ===
frontend/node_modules/
frontend/dist/
frontend/.env

# === Docker ===
.env

# === IDE ===
.idea/
*.iml
.vscode/
.DS_Store

# === Logs ===
*.log

# === Datos y configuracion local (no versionar) ===
db/backup.sql
backend/src/main/resources/application-local.properties
cambios_finales.patch
```

### 11.118 `README.md` (MODIFICADO)

````markdown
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
| Base de datos | MySQL 8.0 con Flyway (migraciones versionadas V1–V12) |
| Frontend | React 18, Vite 5, JavaScript (JSX), Axios, React Router 6, Tailwind CSS 4 |
| IA | Groq (Llama 3.3 70B) vía `RestClient`, con validador clínico y respaldo determinista |
| Correo | SMTP (solo para recuperación de contraseña) |
| Pruebas | JUnit 5 + Mockito, Testcontainers (MySQL 8.0), MockMvc, JaCoCo, Vitest + Testing Library, Bruno |
| Despliegue | VPS, Nginx, Let's Encrypt (Certbot), systemd, MySQL en Docker |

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

`application.properties` y `application-local.properties` están en `.gitignore` porque contienen secretos; deben copiarse desde sus `.example` antes de compilar. Flyway crea el esquema (V1 a V12) y `DataSeeder` carga los datos de prueba en el primer arranque: 1 administrador, 10 pacientes, 5 médicos con 25 franjas de horario y 10 citas.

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
cd frontend && npm test        # Vitest
```

## Credenciales de prueba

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

## Estimación de gravedad con IA

`POST /api/citas/{id}/estimar` envía a Groq la edad, el sexo, el peso, la presión de la cita, los antecedentes y el motivo (nunca el nombre). Tiempos de espera: **2 s de conexión y 6 s de lectura**.

- **Validador clínico:** si la IA devuelve una gravedad menor que la mínima del criterio determinista o un tiempo fuera de 1–240 min, se descarta su resultado.
- **Respaldo determinista:** si la IA falla o se descarta, se aplica el criterio por umbrales (crisis ≥180/≥120 → URGENTE; ≥140/≥90 o sistólica <90 → MODERADA; edad ≥65 sube un nivel; 15/25/40 min).
- **Confirmación del médico:** se guarda el valor sugerido y su origen (`IA` o `RESPALDO`); el médico confirma o corrige la gravedad y los minutos finales, que son los que ordenan la sala. Recalcular reinicia la confirmación.

La sala se ordena por gravedad final (URGENTE → MODERADA → LEVE) y, a igual gravedad, por hora de llegada; la posición y la espera acumulada se calculan con `ROW_NUMBER()` y `SUM() OVER` en una sola consulta.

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
````

---

## 12. Pendientes reales y elementos no verificados

Las cuatro fallas críticas de la versión anterior quedaron **corregidas y verificadas** con MySQL real: doble reserva (409), cuentas desactivadas (403 al iniciar sesión y 401 con tokens previos), borrado de paciente con citas (409) y médico que consultaba pacientes ajenos (403). Lo que sigue pendiente o sin verificar:

| # | Pendiente / no verificado | Detalle |
|---|---|---|
| 1 | **Secretos en el historial de git** | `application-local.properties` (con `jwt.secret` y credenciales de base de datos locales) y `db/backup.sql` (hashes BCrypt y datos de prueba) ya no se versionan, pero siguen en los commits anteriores. Hay que **rotar** esos valores y, si el repositorio es público, depurar el historial (por ejemplo con `git filter-repo`). Esta verificación no reescribió el historial. |
| 2 | Aplicar V12 sobre bases existentes | Probado solo sobre bases vacías (Testcontainers y contenedor desechable). Sobre una base con datos, V12 **fallará** si existen dos citas activas del mismo médico a la misma hora, estimaciones con `tiempo_estimado_min` fuera de 1–240, horarios con día no válido o `hora_fin ≤ hora_inicio`, o cédulas repetidas. Antes de desplegar conviene revisar con consultas como `SELECT medico_id, fecha_hora, COUNT(*) FROM citas WHERE estado <> 'CANCELADA' GROUP BY 1,2 HAVING COUNT(*) > 1`. No se ejecutó contra la base de desarrollo ni de producción. |
| 3 | Cambio de rol de un usuario existente | NO EXISTE (RF-15 parcial). El rol se asigna solo en el alta. |
| 4 | Catálogo de especialidades | NO EXISTE alta/edición/baja de especialidades (RF-16 parcial); el catálogo es fijo desde V7. |
| 5 | Reordenamiento manual de la fila | No hay arrastre ni prioridad manual; la reordenación se hace corrigiendo gravedad y minutos de la estimación. |
| 6 | IA real | NO VERIFICADA: no se envió información al proveedor. Se verificaron el respaldo, el validador (incluido el rango 1–240) y el registro del origen. |
| 7 | Correo real | NO VERIFICADO con un servidor SMTP real; se verificó que una falla de SMTP no rompe la respuesta. |
| 8 | Despliegue | NO VERIFICADO en el VPS (TLS, Nginx, systemd, MySQL en 127.0.0.1:3307). |
| 9 | Revisión visual | El diseño adaptable (menú colapsable, rejillas `lg`) se verificó por código y con pruebas de componentes en jsdom; **no** se revisó en un navegador ni en un teléfono real. |
| 10 | Disparo programado de la limpieza | Se probó el método `limpiarExpirados()` contra MySQL real; el disparo por `cron` (03:00) no se observó. |
| 11 | Zona horaria | La aplicación compara fechas con la hora local de la JVM (`LocalDateTime.now()`); el servicio debe correr con `TZ=America/Mexico_City` (así lo fija la unidad systemd). Las columnas con `DEFAULT CURRENT_TIMESTAMP` usan la zona del servidor MySQL; si difiere de la JVM, `hora_llegada` y `creado_en` quedan en otra zona. |
| 12 | Concurrencia | La doble reserva simultánea queda cubierta por el UNIQUE (probado a nivel SQL); no se hizo prueba de carga concurrente por HTTP. |
| 13 | Cobertura desigual | Global 70,0 %; `MedicoService` 25,0 %, `PacienteService` 25,3 %, `GroqEstimacionService` 30,8 %, `AuthService` 44,2 %, paquete `controller` 44,2 %. |
| 14 | Filtro de fecha en la agenda del médico | Se aplica en el cliente sobre la página actual (10 citas); con muchas citas otras fechas pueden quedar en páginas siguientes. |
| 15 | Avisos en pruebas del frontend | "Not implemented: navigation" de jsdom y banderas futuras de React Router v7 (no afectan el resultado). |
| 16 | Orden de validación y autorización | `@Valid` se evalúa antes de `@PreAuthorize`: un rol sin permiso con cuerpo inválido recibe 422 en lugar de 403. |
| 17 | Informe anterior sin versionar | `RESUMEN_FINAL_SALUDOAX.md` describe el estado previo (incluido el proveedor de mensajería retirado); no se agregó al índice ni al parche. |
| 18 | Artefactos locales | `frontend/dist/` se regeneró con `vite build` (ignorado por git). |

---

## 13. Inventario de pantallas

| # | Ruta | Rol | Descripción visual |
|---|---|---|---|
| 1 | `/login` | Público | Tarjeta centrada con logotipo, correo, contraseña con mostrar/ocultar, "¿Olvidó su contraseña?", botón "Entrar". Errores bajo cada campo; mensaje general (por ejemplo "Credenciales invalidas" o "Cuenta desactivada"). |
| 2 | `/register` | Público | Tarjeta "Crear cuenta", correo, contraseña con 4 reglas ✓/✕, confirmación, "Crear cuenta". |
| 3 | `/recuperar` | Público | Campo de correo, "Enviar instrucciones"; siempre muestra el mismo mensaje neutro en verde. |
| 4 | `/restablecer/:token` | Público | Nueva contraseña con reglas, confirmación, "Restablecer contraseña"; error "Token invalido o expirado". |
| 5 | `/mis-citas` | Paciente | En móvil, barra superior con botón de menú (☰) que abre el menú lateral deslizable; en escritorio, menú fijo. Lista de citas en tarjetas (fecha, hora, estado) con "Cancelar" en PENDIENTE y CONFIRMADA; modal de confirmación; vacío "No tienes citas registradas". |
| 6 | `/agendar-cita` | Paciente | Selector de médico (solo disponibles), fecha, hora (solo franjas libres; "Consultando disponibilidad…" o "Sin horarios libres ese día"); sección "Signos vitales y motivo" con peso, sistólica, diastólica y motivo (contador /500); validación en línea; banda verde "Cita agendada correctamente." o banda roja con el mensaje del servidor (por ejemplo "El horario seleccionado ya esta ocupado"). |
| 7 | `/mi-espera` | Paciente | Panel con posición grande y espera estimada; datos de la cita; se actualiza cada 15 s. |
| 8 | `/salud` | Paciente | Datos personales, tarjeta de últimos signos vitales (solo lectura), contexto de salud; "Guardar datos" / "Actualizar datos" (sin borrar vitales). |
| 9 | `/medico/agenda` | Médico | Filtros (paciente, estado, fecha); tabla con Gravedad (badge + etiqueta IA / Respaldo / Confirmada por el médico) y Duración; panel de detalle con "Confirmar cita" (si está pendiente), motivo, signos vitales, "Estimar con IA"/"Recalcular estimación", tarjeta "Estimación de consulta" con valores finales y sugeridos, y formulario "Confirmar o corregir estimación" (gravedad, minutos 1–240, "Confirmar estimación"); mensajes de éxito o error en línea. |
| 10 | `/medico/sala-espera` | Médico | Fila ordenada (posición, paciente, llegada, gravedad, espera, "Llamar"); tarjeta "Consulta en curso" con "Finalizar consulta"; errores 409 en línea; actualización cada 15 s. |
| 11 | `/admin/usuarios` | Admin | Encabezado con botón "Nuevo usuario"; filtros; tabla con Editar/Desactivar/Reactivar (Desactivar deshabilitado en la propia cuenta); paginación; panel "Resultado de la búsqueda" con el total real y "Reglas de negocio" corregidas; en móvil, una sola columna. |
| 12 | `/admin/medicos` | Admin | Encabezado con "Nuevo médico"; filtros por nombre/cédula y especialidad; tabla; modal con especialidades y franjas horarias (rejilla adaptable); errores del servidor (cédula duplicada 409, validación 422); panel con el total real y reglas corregidas. |
| — | Aviso global | Todos | Recuadro en la esquina superior derecha (ancho completo en móvil) para respuestas 403 ("Acceso denegado") y 409 ("No se pudo completar la operación") con el mensaje del servidor; se cierra solo a los 6 s. |
