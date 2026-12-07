SET @v12_fallida := (SELECT COUNT(*) FROM flyway_schema_history WHERE version = '12' AND success = 0);
SET @otros_objetos_v12 := (
    SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE table_schema = DATABASE()
      AND constraint_name IN ('uq_citas_medico_horario_activo', 'chk_horarios_dia_semana', 'chk_horarios_rango',
                              'chk_estimaciones_tiempo', 'chk_estimaciones_origen', 'uq_medicos_cedula')
);
SELECT @v12_fallida AS v12_fallida, @otros_objetos_v12 AS otros_objetos_v12;

DROP TEMPORARY TABLE IF EXISTS citas_a_cancelar;
CREATE TEMPORARY TABLE citas_a_cancelar AS
SELECT id FROM (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY medico_id, fecha_hora
               ORDER BY FIELD(estado, 'ATENDIDA', 'CONFIRMADA', 'PENDIENTE'), id
           ) AS orden
    FROM citas
    WHERE estado <> 'CANCELADA'
) duplicadas
WHERE orden > 1;

SELECT c.id, c.medico_id, c.fecha_hora, c.estado AS estado_anterior
FROM citas c JOIN citas_a_cancelar x ON x.id = c.id
ORDER BY c.medico_id, c.fecha_hora, c.id;

DELETE FROM turnos_sala_espera
WHERE estado = 'ESPERANDO' AND cita_id IN (SELECT id FROM citas_a_cancelar);

UPDATE citas SET estado = 'CANCELADA' WHERE id IN (SELECT id FROM citas_a_cancelar);

UPDATE estimaciones SET tiempo_estimado_min = LEAST(GREATEST(tiempo_estimado_min, 1), 240)
WHERE tiempo_estimado_min NOT BETWEEN 1 AND 240;

SET @columna_parcial := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'citas' AND column_name = 'fecha_hora_activa'
);
SET @sentencia := IF(@v12_fallida > 0 AND @otros_objetos_v12 = 0 AND @columna_parcial > 0,
                     'ALTER TABLE citas DROP COLUMN fecha_hora_activa',
                     'SELECT ''sin columna parcial que retirar'' AS aviso');
PREPARE paso FROM @sentencia;
EXECUTE paso;
DEALLOCATE PREPARE paso;

DELETE FROM flyway_schema_history WHERE version = '12' AND success = 0 AND @otros_objetos_v12 = 0;

SELECT medico_id, fecha_hora, COUNT(*) AS activas
FROM citas WHERE estado <> 'CANCELADA'
GROUP BY medico_id, fecha_hora HAVING COUNT(*) > 1;
SELECT version, success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 2;
