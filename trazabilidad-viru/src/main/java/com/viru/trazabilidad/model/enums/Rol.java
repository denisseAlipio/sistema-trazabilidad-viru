package com.viru.trazabilidad.model.enums;

/**
 * Los cuatro roles del sistema (RF-14, RNF-01), cada uno con el texto que se
 * muestra en pantalla.
 */
public enum Rol {

    /** Registra ordenes y cajas (Packing). */
    SUPERVISOR_PACKING("Supervisor de Packing"),
    /** Consulta trazabilidad y emite certificados (Calidad). */
    TECNICO_CALIDAD("Técnico de Calidad"),
    /** Registra el contenedor y emite el manifiesto (Despacho). */
    JEFE_DESPACHO("Jefe de Despacho"),
    /** Gestiona usuarios, catalogos y bitacora. */
    ADMINISTRADOR("Administrador");

    /** Texto que se muestra en pantalla. */
    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
