package com.viru.trazabilidad.senasa;

import com.viru.trazabilidad.model.enums.EstadoCertificadoFito;

/**
 * Respuesta de SENASA a la consulta de vigencia de un Certificado
 * Fitosanitario (CU-12, pasos 4 y 5). Si no hubo respuesta, estado es null.
 */
public class RespuestaVigencia {

    /** Estado del certificado segun SENASA; null significa que no hubo respuesta. */
    private final EstadoCertificadoFito estado;
    /** Explicacion de la respuesta. */
    private final String detalle;
    /** Cuanto tardo la respuesta, en milisegundos. */
    private final long tiempoRespuestaMs;

    /**
     * @param estado estado informado (o null si no hubo respuesta)
     * @param detalle explicacion
     * @param tiempoRespuestaMs tiempo de respuesta en ms
     */
    public RespuestaVigencia(EstadoCertificadoFito estado, String detalle, long tiempoRespuestaMs) {
        this.estado = estado;
        this.detalle = detalle;
        this.tiempoRespuestaMs = tiempoRespuestaMs;
    }

    /** false = error de comunicacion con SENASA (CU-12, flujo 4.2). */
    public boolean huboRespuesta() {
        return estado != null;
    }

    public EstadoCertificadoFito getEstado() {
        return estado;
    }

    public String getDetalle() {
        return detalle;
    }

    public long getTiempoRespuestaMs() {
        return tiempoRespuestaMs;
    }
}
