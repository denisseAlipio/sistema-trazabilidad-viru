package com.viru.trazabilidad.model.enums;

/** Tipo de unidad que se registra en CU-03: una caja o un pallet. */
public enum TipoUnidad {

    /** Caja individual. */
    CAJA("Caja"),
    /** Pallet (varias cajas apiladas). */
    PALLET("Pallet");

    /** Texto que se muestra en pantalla. */
    private final String etiqueta;

    TipoUnidad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
