ALTER TABLE citas
    ADD COLUMN motivo_cancelacion VARCHAR(255) NULL AFTER contexto_salud,
    ADD COLUMN cancelada_en DATETIME NULL AFTER motivo_cancelacion;

CREATE INDEX idx_citas_estado_fecha ON citas(estado, fecha_hora);
