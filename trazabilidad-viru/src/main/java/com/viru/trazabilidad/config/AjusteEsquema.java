package com.viru.trazabilidad.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Ajuste de la tabla LOTE_COSECHA para el nuevo estado DESPACHADO (CU-12).
 * Solo cambia la regla CHECK de la columna ESTADO; no toca ningun dato.
 */
@Component
@Order(0)
public class AjusteEsquema implements CommandLineRunner {

    /** Nombre con el que se crea la nueva regla CHECK de LOTE_COSECHA.ESTADO. */
    private static final String NOMBRE_REGLA = "CK_LOTE_COSECHA_ESTADO";

    /** Conexion a Oracle (la entrega Spring). */
    private final DataSource dataSource;

    /**
     * Spring entrega la conexion a Oracle (inyeccion por constructor).
     * @param dataSource conexion a Oracle
     */
    public AjusteEsquema(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Se ejecuta una vez al arrancar: si la regla CHECK no admite DESPACHADO,
     * la reemplaza por una que si lo admite. No borra ni cambia datos.
     * @param args argumentos de arranque (no se usan)
     */
    @Override
    public void run(String... args) throws Exception {
        try (Connection conexion = dataSource.getConnection();
             Statement sentencia = conexion.createStatement()) {

            // 1. Se buscan las reglas CHECK de ESTADO que todavia no aceptan DESPACHADO.
            //    (Hibernate las creo con la lista antigua: HABILITADO, INMOVILIZADO.)
            List<String> reglasAntiguas = new ArrayList<>();
            boolean yaActualizada = false;
            try (ResultSet fila = sentencia.executeQuery(
                    "SELECT constraint_name, search_condition_vc FROM user_constraints "
                            + "WHERE table_name = 'LOTE_COSECHA' AND constraint_type = 'C'")) {
                while (fila.next()) {
                    String condicion = (fila.getString(2) == null) ? "" : fila.getString(2).toUpperCase();
                    boolean esListaDeEstados = condicion.contains("ESTADO") && condicion.contains(" IN ");
                    if (esListaDeEstados && condicion.contains("'DESPACHADO'")) {
                        yaActualizada = true;
                    } else if (esListaDeEstados) {
                        reglasAntiguas.add(fila.getString(1));
                    }
                }
            }
            if (yaActualizada && reglasAntiguas.isEmpty()) {
                return;     // no hay nada que cambiar
            }

            // 2. Se reemplaza la regla antigua por una que incluye DESPACHADO.
            for (String regla : reglasAntiguas) {
                sentencia.execute("ALTER TABLE lote_cosecha DROP CONSTRAINT " + regla);
            }
            if (!yaActualizada) {
                sentencia.execute("ALTER TABLE lote_cosecha ADD CONSTRAINT " + NOMBRE_REGLA
                        + " CHECK (estado IN ('HABILITADO', 'INMOVILIZADO', 'DESPACHADO'))");
            }
            System.out.println("[ViruTrace] Regla CHECK de LOTE_COSECHA.ESTADO actualizada: admite DESPACHADO.");
        }
    }
}
