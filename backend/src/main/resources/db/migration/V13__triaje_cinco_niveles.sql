ALTER TABLE estimaciones
    DROP CHECK chk_estimaciones_gravedad,
    DROP CHECK chk_estimaciones_gravedad_sugerida;

UPDATE estimaciones
SET gravedad = CASE gravedad
        WHEN 'URGENTE' THEN 'NARANJA'
        WHEN 'MODERADA' THEN 'AMARILLO'
        WHEN 'LEVE' THEN 'VERDE'
        ELSE gravedad
    END,
    gravedad_sugerida = CASE gravedad_sugerida
        WHEN 'URGENTE' THEN 'NARANJA'
        WHEN 'MODERADA' THEN 'AMARILLO'
        WHEN 'LEVE' THEN 'VERDE'
        ELSE gravedad_sugerida
    END;

ALTER TABLE estimaciones
    ADD CONSTRAINT chk_estimaciones_gravedad
        CHECK (gravedad IN ('ROJO','NARANJA','AMARILLO','VERDE','AZUL')),
    ADD CONSTRAINT chk_estimaciones_gravedad_sugerida
        CHECK (gravedad_sugerida IS NULL OR gravedad_sugerida IN ('ROJO','NARANJA','AMARILLO','VERDE','AZUL'));
