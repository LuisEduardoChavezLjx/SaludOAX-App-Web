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
