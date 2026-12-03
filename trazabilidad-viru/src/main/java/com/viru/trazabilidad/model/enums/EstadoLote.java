package com.viru.trazabilidad.model.enums;

/**
 * Estados de un lote de cosecha. Un enum es una lista cerrada de valores:
 * no se puede escribir un estado que no exista.
 */
public enum EstadoLote {

    HABILITADO("Habilitado"),      // admite ordenes de packing
    INMOVILIZADO("Inmovilizado"),  // SENASA lo declaro "No Conforme" (CU-11)
    DESPACHADO("Despachado");      // salio en un Manifiesto de Carga (CU-12)

    /** Texto que se muestra en pantalla. */
    private final String etiqueta;

    EstadoLote(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
