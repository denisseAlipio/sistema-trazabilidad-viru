package com.viru.trazabilidad;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Pruebas de arranque y de la proteccion de la bitacora en Oracle.
 */
@SpringBootTest
class TrazabilidadApplicationTests {

    @Autowired
    private DataSource dataSource;

    /** La aplicacion completa arranca y se conecta a Oracle. */
    @Test
    void contextLoads() {
    }

    /**
     * RN06: la bitacora es inalterable. El disparador de Oracle debe rechazar
     * un UPDATE y un DELETE. Las sentencias usan "WHERE 1 = 0" para que, aun
     * si el disparador faltara, no se modifique ningun registro.
     */
    @Test
    void laBitacoraRechazaModificacionesYEliminaciones() throws SQLException {
        try (Connection conexion = dataSource.getConnection();
             Statement sentencia = conexion.createStatement()) {

            SQLException alActualizar = assertThrows(SQLException.class,
                    () -> sentencia.executeUpdate("UPDATE bitacora SET detalle = 'alterado' WHERE 1 = 0"));
            assertTrue(alActualizar.getMessage().contains("ORA-20001"));

            SQLException alEliminar = assertThrows(SQLException.class,
                    () -> sentencia.executeUpdate("DELETE FROM bitacora WHERE 1 = 0"));
            assertTrue(alEliminar.getMessage().contains("ORA-20001"));
        }
    }
}
