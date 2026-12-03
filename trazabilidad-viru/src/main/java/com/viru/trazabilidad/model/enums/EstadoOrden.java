package com.viru.trazabilidad.model.enums;

/**
 * Estados de una Orden de Packing: Pendiente (CU-05), En Proceso (primera
 * caja, CU-03) y Completado (CU-06/CU-07).
 */
public enum EstadoOrden {

    /** Recien generada, todavia sin cajas. */
    PENDIENTE("Pendiente"),
    /** Ya tiene al menos una caja registrada. */
    EN_PROCESO("En Proceso"),
    /** Empaque terminado y stock descontado. */
    COMPLETADO("Completado");

    /** Texto que se muestra en pantalla. */
    private final String etiqueta;

    EstadoOrden(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
