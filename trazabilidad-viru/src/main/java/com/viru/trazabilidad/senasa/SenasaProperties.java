package com.viru.trazabilidad.senasa;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Configuracion de SENASA: lee las propiedades "senasa.*" de
 * application.properties (las listas se escriben separadas por comas).
 */
@Component
public class SenasaProperties {

    /** Modo de funcionamiento; hoy siempre "simulado". */
    @Value("${senasa.modo:simulado}")
    private String modo;

    /**
     * API Key del servicio real. NO esta escrita en el codigo: se lee de la
     * variable de entorno SENASA_API_KEY. El simulador no la utiliza.
     */
    @Value("${senasa.api-key:}")
    private String apiKey;

    /** RNF-02: tiempo maximo de respuesta, en milisegundos. */
    @Value("${senasa.timeout-ms:4000}")
    private int timeoutMs;

    /** Dias de vigencia que el simulador da a un certificado nuevo. */
    @Value("${senasa.simulado.dias-vigencia:30}")
    private int diasVigencia;

    // Listas de codigos de lote para los que el simulador devuelve cada resultado.
    @Value("${senasa.simulado.validacion.no-conforme:}")
    private List<String> noConforme;

    /** Lotes para los que el simulador responde "Sin Respuesta". */
    @Value("${senasa.simulado.validacion.sin-respuesta:}")
    private List<String> sinRespuesta;

    /** Lotes para los que el simulador responde "Error de Conexion". */
    @Value("${senasa.simulado.validacion.error-conexion:}")
    private List<String> errorConexion;

    /** Lotes para los que el simulador responde "Error de Autenticacion". */
    @Value("${senasa.simulado.validacion.error-autenticacion:}")
    private List<String> errorAutenticacion;

    // Listas de codigos de lote para la consulta de vigencia (CU-12).
    @Value("${senasa.simulado.vigencia.expirado:}")
    private List<String> vigenciaExpirado;

    /** Lotes cuyo certificado el simulador informa como Revocado. */
    @Value("${senasa.simulado.vigencia.revocado:}")
    private List<String> vigenciaRevocado;

    /** Lotes para los que la consulta de vigencia no obtiene respuesta. */
    @Value("${senasa.simulado.vigencia.error-conexion:}")
    private List<String> vigenciaErrorConexion;

    public String getModo() {
        return modo;
    }

    public String getApiKey() {
        return apiKey;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public int getDiasVigencia() {
        return diasVigencia;
    }

    public List<String> getNoConforme() {
        return noConforme;
    }

    public List<String> getSinRespuesta() {
        return sinRespuesta;
    }

    public List<String> getErrorConexion() {
        return errorConexion;
    }

    public List<String> getErrorAutenticacion() {
        return errorAutenticacion;
    }

    public List<String> getVigenciaExpirado() {
        return vigenciaExpirado;
    }

    public List<String> getVigenciaRevocado() {
        return vigenciaRevocado;
    }

    public List<String> getVigenciaErrorConexion() {
        return vigenciaErrorConexion;
    }
}
