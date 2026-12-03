package com.viru.trazabilidad.senasa;

import com.viru.trazabilidad.model.enums.ResultadoValidacion;
import java.time.LocalDate;

/**
 * Respuesta de SENASA a una validacion fitosanitaria (CU-10, paso 4):
 * el estado sanitario, el detalle del dictamen y, cuando es "Conforme",
 * los datos del Certificado Fitosanitario.
 */
public class RespuestaValidacion {

    /** Resultado de la validacion (Conforme, No Conforme, etc.). */
    private final ResultadoValidacion resultado;
    /** Explicacion del resultado que da SENASA. */
    private final String dictamen;
    /** Numero del Certificado Fitosanitario (solo si es Conforme). */
    private final String numeroCertificado;
    /** Fecha de vencimiento del certificado (solo si es Conforme). */
    private final LocalDate fechaVencimiento;
    /** Codigo para consultar el certificado en SENASA (solo si es Conforme). */
    private final String codigoConsulta;
    /** Cuanto tardo la respuesta, en milisegundos (se guarda en la bitacora). */
    private final long tiempoRespuestaMs;

    /**
     * @param resultado resultado de la validacion
     * @param dictamen explicacion de SENASA
     * @param numeroCertificado numero del certificado o null
     * @param fechaVencimiento vencimiento o null
     * @param codigoConsulta codigo de consulta o null
     * @param tiempoRespuestaMs tiempo de respuesta en ms
     */
    public RespuestaValidacion(ResultadoValidacion resultado, String dictamen, String numeroCertificado,
                               LocalDate fechaVencimiento, String codigoConsulta, long tiempoRespuestaMs) {
        this.resultado = resultado;
        this.dictamen = dictamen;
        this.numeroCertificado = numeroCertificado;
        this.fechaVencimiento = fechaVencimiento;
        this.codigoConsulta = codigoConsulta;
        this.tiempoRespuestaMs = tiempoRespuestaMs;
    }

    public ResultadoValidacion getResultado() {
        return resultado;
    }

    public String getDictamen() {
        return dictamen;
    }

    public String getNumeroCertificado() {
        return numeroCertificado;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public String getCodigoConsulta() {
        return codigoConsulta;
    }

    public long getTiempoRespuestaMs() {
        return tiempoRespuestaMs;
    }
}
