package com.viru.trazabilidad.model.enums;

/**
 * Resultados de la validacion ante SENASA (CU-10). Conforme emite el
 * certificado; No Conforme inmoviliza el lote; los errores no hacen ninguno.
 */
public enum ResultadoValidacion {

    /** El lote cumple: se emite el certificado. */
    CONFORME("Conforme"),
    /** El lote no cumple: se inmoviliza. */
    NO_CONFORME("No Conforme"),
    /** SENASA no respondio a tiempo. */
    SIN_RESPUESTA("Sin Respuesta"),
    /** No se pudo conectar con SENASA. */
    ERROR_CONEXION("Error de Conexión"),
    /** SENASA rechazo la credencial. */
    ERROR_AUTENTICACION("Error de Autenticación");

    /** Texto que se muestra en pantalla. */
    private final String etiqueta;

    ResultadoValidacion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
