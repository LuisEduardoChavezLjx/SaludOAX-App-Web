package com.saludoax.backend.integracion;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MigracionTriajeIntegracionTest {

    private static final MySQLContainer<?> MYSQL = IntegracionBase.MYSQL;
    private static final String BASE = "migracion_triaje";

    private String url() {
        return MYSQL.getJdbcUrl().replace("/" + MYSQL.getDatabaseName(), "/" + BASE);
    }

    private Connection conexion() throws SQLException {
        return DriverManager.getConnection(url(), "root", MYSQL.getPassword());
    }

    private Flyway flyway(String objetivo) {
        return Flyway.configure()
                .dataSource(url(), "root", MYSQL.getPassword())
                .locations("classpath:db/migration")
                .target(objetivo)
                .load();
    }

    @Test
    void migraDatosDeTresACincoNivelesSinPerdida() throws Exception {
        try (Connection c = DriverManager.getConnection(MYSQL.getJdbcUrl(), "root", MYSQL.getPassword());
             Statement s = c.createStatement()) {
            s.execute("DROP DATABASE IF EXISTS " + BASE);
            s.execute("CREATE DATABASE " + BASE);
        }

        flyway("12").migrate();

        try (Connection c = conexion(); Statement s = c.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            s.execute("INSERT INTO estimaciones (id, cita_id, tiempo_estimado_min, gravedad, gravedad_sugerida, origen) VALUES "
                    + "(1, 101, 40, 'URGENTE', 'URGENTE', 'IA'), "
                    + "(2, 102, 25, 'MODERADA', 'LEVE', 'RESPALDO'), "
                    + "(3, 103, 15, 'LEVE', 'MODERADA', 'IA'), "
                    + "(4, 104, 30, 'URGENTE', NULL, 'RESPALDO')");
        }

        flyway("13").migrate();

        Map<Long, String> resultado = new LinkedHashMap<>();
        try (Connection c = conexion(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id, gravedad, gravedad_sugerida, tiempo_estimado_min, origen "
                     + "FROM estimaciones ORDER BY id")) {
            while (rs.next()) {
                resultado.put(rs.getLong(1), rs.getString(2) + "|" + rs.getString(3) + "|" + rs.getInt(4) + "|" + rs.getString(5));
            }
        }

        assertThat(resultado).containsExactly(
                Map.entry(1L, "NARANJA|NARANJA|40|IA"),
                Map.entry(2L, "AMARILLO|VERDE|25|RESPALDO"),
                Map.entry(3L, "VERDE|AMARILLO|15|IA"),
                Map.entry(4L, "NARANJA|null|30|RESPALDO"));

        try (Connection c = conexion(); Statement s = c.createStatement()) {
            s.execute("SET FOREIGN_KEY_CHECKS = 0");
            assertThatThrownBy(() -> s.execute("INSERT INTO estimaciones (cita_id, tiempo_estimado_min, gravedad, origen) "
                    + "VALUES (201, 20, 'URGENTE', 'IA')"))
                    .hasMessageContaining("chk_estimaciones_gravedad");
            assertThatThrownBy(() -> s.execute("INSERT INTO estimaciones (cita_id, tiempo_estimado_min, gravedad, origen) "
                    + "VALUES (202, 241, 'ROJO', 'IA')"))
                    .hasMessageContaining("chk_estimaciones_tiempo");
            s.execute("INSERT INTO estimaciones (cita_id, tiempo_estimado_min, gravedad, gravedad_sugerida, origen) "
                    + "VALUES (203, 10, 'AZUL', 'ROJO', 'IA')");
        }

        assertThat(flyway("13").migrate().migrationsExecuted).isZero();
    }
}
