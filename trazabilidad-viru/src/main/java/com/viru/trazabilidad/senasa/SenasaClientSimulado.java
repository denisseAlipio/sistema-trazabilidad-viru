package com.viru.trazabilidad.senasa;

import com.viru.trazabilidad.model.CertificadoFitosanitario;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.enums.EstadoCertificadoFito;
import com.viru.trazabilidad.model.enums.ResultadoValidacion;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * SIMULADOR de SENASA: NO se conecta al SENASA real. Responde segun las
 * listas de codigos de lote de application.properties (senasa.simulado.*).
 * Todos los numeros y textos que devuelve son ficticios.
 */
@Component
public class SenasaClientSimulado implements SenasaClient {

    /** Configuracion del simulador (listas de application.properties). */
    private final SenasaProperties propiedades;

    /**
     * Spring entrega la configuracion (inyeccion por constructor).
     * @param propiedades listas y parametros del simulador (application.properties)
     */
    public SenasaClientSimulado(SenasaProperties propiedades) {
        this.propiedades = propiedades;
    }

    // =================================================================
    // CU-10  VALIDAR ESTADO SANITARIO (mismos pasos del diagrama de secuencia)
    // =================================================================

    /**
     * CU-10: simula la validacion fitosanitaria de un lote.
     * @param lote lote que se valida
     * @return la respuesta simulada (Conforme, No Conforme, Sin Respuesta, etc.)
     */
    @Override
    public RespuestaValidacion validarEstadoSanitario(LoteCosecha lote) {
        long inicio = System.currentTimeMillis();
        // [SECUENCIA CU-10 · 2.4] construirSolicitud(datos) → arma los datos que se envian
        Map<String, String> solicitud = construirSolicitud(lote);
        // [SECUENCIA CU-10 · 2.6] enviar(solicitud) → se "envia" a SENASA (simulado)
        ResultadoValidacion resultado = enviar(solicitud);
        // [SECUENCIA CU-10 · 2.9] procesarRespuesta(respuesta) → dictamen y datos del certificado fitosanitario
        return procesarRespuesta(lote, resultado, inicio);
    }

    /**
     * 2.4 construirSolicitud: datos del lote y credencial (2.5 getApiKey).
     * @param lote lote que se valida
     * @return mapa con los datos que se enviarian a SENASA
     */
    private Map<String, String> construirSolicitud(LoteCosecha lote) {
        Map<String, String> solicitud = new LinkedHashMap<>();
        // [SECUENCIA CU-10 · 2.3] getDatos() → datos del lote (codigo, fundo, variedad, productor)
        solicitud.put("codigoLote", lote.getCodigoLote());
        solicitud.put("fundo", lote.getFundo());
        solicitud.put("variedad", lote.getVariedad());
        solicitud.put("codigoProductor", lote.getCodigoProductor());
        // La API Key viene de una variable de entorno; nunca se muestra ni se registra.
        // [SECUENCIA CU-10 · 2.5] getApiKey() → credencial de la variable de entorno SENASA_API_KEY
        solicitud.put("apiKey", propiedades.getApiKey());
        return solicitud;
    }

    /**
     * 2.6 a 2.8: en el simulador, la respuesta depende de la lista en que figura el lote.
     * @param solicitud datos armados en construirSolicitud
     * @return el resultado simulado
     */
    private ResultadoValidacion enviar(Map<String, String> solicitud) {
        String codigoLote = solicitud.get("codigoLote");
        // [SECUENCIA CU-10 · 2.7] consultar(solicitud) y [SECUENCIA CU-10 · 2.8] responder(estado)
        // → en el simulador, SENASA "responde" segun la lista de application.properties donde este el lote
        if (propiedades.getNoConforme().contains(codigoLote)) {
            return ResultadoValidacion.NO_CONFORME;
        }
        if (propiedades.getSinRespuesta().contains(codigoLote)) {
            return ResultadoValidacion.SIN_RESPUESTA;
        }
        if (propiedades.getErrorConexion().contains(codigoLote)) {
            return ResultadoValidacion.ERROR_CONEXION;
        }
        if (propiedades.getErrorAutenticacion().contains(codigoLote)) {
            return ResultadoValidacion.ERROR_AUTENTICACION;
        }
        return ResultadoValidacion.CONFORME;     // si no figura en ninguna lista
    }

    /**
     * 2.9 procesarRespuesta: arma el dictamen y, si es Conforme, el Certificado Fitosanitario.
     * @param lote lote validado
     * @param resultado resultado simulado
     * @param inicio momento en que empezo la consulta (para medir el tiempo)
     * @return la respuesta completa
     */
    private RespuestaValidacion procesarRespuesta(LoteCosecha lote, ResultadoValidacion resultado, long inicio) {
        String codigoLote = lote.getCodigoLote();
        String dictamen;
        switch (resultado) {
            case NO_CONFORME:
                dictamen = "Dictamen simulado: se registró una observación fitosanitaria para el lote "
                        + codigoLote + " (productor " + lote.getCodigoProductor() + ")";
                break;
            case SIN_RESPUESTA:
                dictamen = "Simulación de tiempo de espera agotado (más de " + propiedades.getTimeoutMs() + " ms)";
                break;
            case ERROR_CONEXION:
                dictamen = "Simulación de fallo de red";
                break;
            case ERROR_AUTENTICACION:
                dictamen = "Simulación de credenciales rechazadas (HTTP 401/403)";
                break;
            default:
                dictamen = "Dictamen simulado: el lote " + codigoLote + " cumple los requisitos fitosanitarios";
                break;
        }

        // Solo una respuesta Conforme trae datos del Certificado Fitosanitario.
        String numeroCertificado = null;
        LocalDate fechaVencimiento = null;
        String codigoConsulta = null;
        if (resultado == ResultadoValidacion.CONFORME) {
            LocalDate hoy = LocalDate.now();
            numeroCertificado = String.format("SIM-CF-%d-%06d", hoy.getYear(), lote.getId());
            fechaVencimiento = hoy.plusDays(propiedades.getDiasVigencia());
            codigoConsulta = "SIM-CONSULTA-" + lote.getId() + "-" + inicio;
        }
        long tiempoRespuestaMs = System.currentTimeMillis() - inicio;
        return new RespuestaValidacion(resultado, dictamen, numeroCertificado, fechaVencimiento,
                codigoConsulta, tiempoRespuestaMs);
    }

    // =================================================================
    // CU-12  CONSULTAR VIGENCIA DEL CERTIFICADO FITOSANITARIO
    // =================================================================

    /**
     * CU-12: simula la consulta de vigencia de un Certificado Fitosanitario.
     * @param certificado certificado que se consulta
     * @return el estado informado (o sin respuesta)
     */
    @Override
    public RespuestaVigencia consultarVigencia(CertificadoFitosanitario certificado) {
        long inicio = System.currentTimeMillis();
        String codigoLote = certificado.getLote().getCodigoLote();
        String numero = certificado.getNumeroCertificado();

        // [SECUENCIA CU-12 · 2.5] consultar(nro) y [SECUENCIA CU-12 · 2.6] responder(estado)
        // → en el simulador, SENASA "responde" segun la lista de application.properties donde este el lote
        EstadoCertificadoFito estado;
        String detalle;
        if (propiedades.getVigenciaErrorConexion().contains(codigoLote)) {
            estado = null;                                   // flujo 4.2: sin respuesta
            detalle = "Simulación de fallo de red al consultar el certificado " + numero;
        } else if (propiedades.getVigenciaRevocado().contains(codigoLote)) {
            estado = EstadoCertificadoFito.REVOCADO;
            detalle = "Respuesta simulada: el certificado " + numero + " fue revocado";
        } else if (propiedades.getVigenciaExpirado().contains(codigoLote)
                || LocalDate.now().isAfter(certificado.getFechaVencimiento())) {
            estado = EstadoCertificadoFito.EXPIRADO;
            detalle = "Respuesta simulada: el certificado " + numero + " está expirado";
        } else {
            estado = EstadoCertificadoFito.VIGENTE;
            detalle = "Respuesta simulada: el certificado " + numero + " está vigente";
        }
        return new RespuestaVigencia(estado, detalle, System.currentTimeMillis() - inicio);
    }
}
