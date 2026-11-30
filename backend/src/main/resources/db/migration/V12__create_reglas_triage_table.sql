-- Reglas de triage escritas en el lenguaje del motor de reglas.
-- Cada guardado crea una version nueva; solo una queda activa.
-- Si la tabla esta vacia el backend usa las reglas por defecto (ReglasPorDefecto.java).
CREATE TABLE reglas_triage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_fuente TEXT NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    creado_por VARCHAR(150) NOT NULL,
    creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_reglas_triage_activa ON reglas_triage(activa);
