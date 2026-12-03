package com.viru.trazabilidad.config;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import javax.sql.DataSource;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Protege la bitacora en Oracle (RN06): al arrancar crea, si no existe, un
 * trigger que rechaza cualquier UPDATE o DELETE sobre la tabla BITACORA.
 */
@Component
@Order(1)
public class ProteccionBitacora implements CommandLineRunner {

    /** Nombre del disparador (trigger) en Oracle. */
    private static final String NOMBRE_TRIGGER = "TRG_BITACORA_INALTERABLE";

    /** Sentencia SQL que crea el disparador: rechaza UPDATE y DELETE con el error ORA-20001. */
    private static final String CREAR_TRIGGER =
            "CREATE OR REPLACE TRIGGER " + NOMBRE_TRIGGER + "\n"
            + "BEFORE UPDATE OR DELETE ON bitacora\n"
            + "BEGIN\n"
            + "  RAISE_APPLICATION_ERROR(-20001, "
            + "'RN06: la bitacora es inalterable. No se permite modificar ni eliminar registros.');\n"
            + "END;";

    /** Conexion a Oracle (la entrega Spring). */
    private final DataSource dataSource;

    /**
     * Spring entrega la conexion a Oracle (inyeccion por constructor).
     * @param dataSource conexion a Oracle
     */
    public ProteccionBitacora(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Se ejecuta una vez al arrancar: crea el disparador si todavia no existe.
     * @param args argumentos de arranque (no se usan)
     */
    @Override
    public void run(String... args) throws Exception {
        try (Connection conexion = dataSource.getConnection();
             Statement sentencia = conexion.createStatement()) {

            boolean existe;
            try (ResultSet resultado = sentencia.executeQuery(
                    "SELECT COUNT(*) FROM user_triggers WHERE trigger_name = '" + NOMBRE_TRIGGER + "'")) {
                resultado.next();
                existe = resultado.getInt(1) > 0;
            }

            if (!existe) {
                sentencia.execute(CREAR_TRIGGER);
                System.out.println("[ViruTrace] Disparador " + NOMBRE_TRIGGER
                        + " creado: la bitacora queda protegida contra UPDATE y DELETE.");
            }
        }
    }
}
