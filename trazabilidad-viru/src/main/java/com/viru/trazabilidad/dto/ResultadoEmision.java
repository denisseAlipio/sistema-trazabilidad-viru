package com.viru.trazabilidad.dto;

import com.viru.trazabilidad.model.CertificadoTrazabilidad;
import com.viru.trazabilidad.model.enums.ResultadoValidacion;

/**
 * Lo que devuelve CertificacionService.emitirCertificado() al controlador:
 * el resultado de SENASA, el mensaje para el Tecnico y, solo si fue
 * "Conforme", el certificado emitido.
 */
public class ResultadoEmision {

    /** Respuesta de SENASA (Conforme, No Conforme, Sin Respuesta, etc.). */
    private final ResultadoValidacion resultado;
    /** Mensaje que se muestra al Tecnico de Calidad. */
    private final String mensaje;
    /** Certificado emitido; null si SENASA no respondio "Conforme". */
    private final CertificadoTrazabilidad certificado;

    /**
     * @param resultado respuesta de SENASA
     * @param mensaje texto para el Tecnico
     * @param certificado certificado emitido o null
     */
    public ResultadoEmision(ResultadoValidacion resultado, String mensaje, CertificadoTrazabilidad certificado) {
        this.resultado = resultado;
        this.mensaje = mensaje;
        this.certificado = certificado;
    }

    public boolean isCertificadoEmitido() {
        return certificado != null;
    }

    public ResultadoValidacion getResultado() {
        return resultado;
    }

    public String getMensaje() {
        return mensaje;
    }

    public CertificadoTrazabilidad getCertificado() {
        return certificado;
    }
}
