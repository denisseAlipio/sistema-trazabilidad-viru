package com.viru.trazabilidad.model.enums;

/** Estados del Certificado Fitosanitario segun el modelo de dominio del informe. */
public enum EstadoCertificadoFito {

    /** El certificado sigue siendo valido. */
    VIGENTE("Vigente"),
    /** Paso su fecha de vencimiento. */
    EXPIRADO("Expirado"),
    /** SENASA lo anulo. */
    REVOCADO("Revocado");

    /** Texto que se muestra en pantalla. */
    private final String etiqueta;

    EstadoCertificadoFito(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
