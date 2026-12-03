package com.viru.trazabilidad.senasa;

import com.viru.trazabilidad.model.CertificadoFitosanitario;
import com.viru.trazabilidad.model.LoteCosecha;

/**
 * Contrato con SENASA (RF-10, RF-11, RNF-07): dice QUE se le pide a SENASA,
 * no COMO. Hoy lo implementa SenasaClientSimulado; un cliente real se
 * agregaria como otra clase sin cambiar los servicios.
 */
public interface SenasaClient {

    /**
     * CU-10: estado fitosanitario de un lote (lote, fundo, variedad y productor).
     * @param lote lote que se valida
     * @return la respuesta de SENASA
     */
    RespuestaValidacion validarEstadoSanitario(LoteCosecha lote);

    /**
     * CU-12, paso 4: vigencia del Certificado Fitosanitario de un lote.
     * @param certificado certificado fitosanitario del lote
     * @return el estado informado (o sin respuesta)
     */
    RespuestaVigencia consultarVigencia(CertificadoFitosanitario certificado);
}
