package com.viru.trazabilidad.service;

import com.viru.trazabilidad.dto.ResultadoEmision;
import com.viru.trazabilidad.dto.ResumenLoteEmpacado;
import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.Caja;
import com.viru.trazabilidad.model.CertificadoFitosanitario;
import com.viru.trazabilidad.model.CertificadoTrazabilidad;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoCertificadoFito;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import com.viru.trazabilidad.model.enums.ResultadoValidacion;
import com.viru.trazabilidad.repository.CajaRepository;
import com.viru.trazabilidad.repository.CertificadoFitosanitarioRepository;
import com.viru.trazabilidad.repository.CertificadoTrazabilidadRepository;
import com.viru.trazabilidad.repository.LoteCosechaRepository;
import com.viru.trazabilidad.repository.OrdenPackingRepository;
import com.viru.trazabilidad.senasa.RespuestaValidacion;
import com.viru.trazabilidad.senasa.SenasaClient;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Servicio del Tecnico de Calidad: CU-08 Historial, CU-09 Emitir Certificado,
 * CU-10 Validar con SENASA y CU-11 Inmovilizar Lote.
 */
@Service
public class CertificacionService {

    /** Estados en que una orden sigue activa: Pendiente y En Proceso. */
    private static final List<EstadoOrden> ESTADOS_ACTIVOS =
            List.of(EstadoOrden.PENDIENTE, EstadoOrden.EN_PROCESO);

    /** Dependencias: Spring las entrega por el constructor. */
    private final LoteCosechaRepository loteRepository;
    private final OrdenPackingRepository ordenRepository;
    private final CajaRepository cajaRepository;
    private final CertificadoTrazabilidadRepository certificadoRepository;
    private final CertificadoFitosanitarioRepository fitosanitarioRepository;
    private final SenasaClient senasaClient;
    private final BitacoraService bitacoraService;
    private final TransactionTemplate transaccion;

    /**
     * Spring entrega los repositorios, el cliente SENASA, la bitacora y el
     * TransactionTemplate (para abrir transacciones solo donde se necesitan).
     */
    public CertificacionService(LoteCosechaRepository loteRepository,
                                OrdenPackingRepository ordenRepository,
                                CajaRepository cajaRepository,
                                CertificadoTrazabilidadRepository certificadoRepository,
                                CertificadoFitosanitarioRepository fitosanitarioRepository,
                                SenasaClient senasaClient,
                                BitacoraService bitacoraService,
                                PlatformTransactionManager administradorDeTransacciones) {
        this.loteRepository = loteRepository;
        this.ordenRepository = ordenRepository;
        this.cajaRepository = cajaRepository;
        this.certificadoRepository = certificadoRepository;
        this.fitosanitarioRepository = fitosanitarioRepository;
        this.senasaClient = senasaClient;
        this.bitacoraService = bitacoraService;
        this.transaccion = new TransactionTemplate(administradorDeTransacciones);
    }

    // =================================================================
    // CU-08  CONSULTAR HISTORIAL DE CAJA  (RF-05)
    // =================================================================

    /**
     * Busca la caja por su codigo. La ficha de trazabilidad se arma siguiendo
     * la cadena  caja -> orden -> lote -> producto. No modifica ningun dato.
     * @param codigoCaja codigo de trazabilidad escrito por el usuario (CJ-...)
     * @return la caja encontrada, con su orden, lote y supervisor
     */
    public Caja consultarHistorial(String codigoCaja) {
        // [SECUENCIA CU-08 · 2.2] buscarCaja(cod) → se limpia el codigo y se busca la caja
        String codigo = (codigoCaja == null) ? "" : codigoCaja.trim().toUpperCase();
        // [SECUENCIA CU-08 · 2.3] buscarPorCodigo(cod) → SELECT en CAJA
        Caja caja = cajaRepository.findByCodigoTrazabilidad(codigo).orElse(null);
        if (caja == null) {
            // Flujo alterno 4.1 (texto del informe)
            throw new ReglaNegocioException("El código " + codigo + " no se encuentra en el Registro de Cajas. "
                    + "Verifique el código e intente nuevamente");
        }
        // [SECUENCIA CU-08 · 2.4] obtenerFicha(caja) → con la caja se llega a su orden, lote y supervisor
        return caja;
    }

    // =================================================================
    // CU-09  EMITIR CERTIFICADO DE TRAZABILIDAD  (RF-06, RF-07, RF-11, RF-12)
    // =================================================================

    /**
     * CU-09, paso 2: lotes con ordenes completadas que aun no han sido
     * certificados, incluidos los inmovilizados pendientes de revalidacion.
     */
    public List<ResumenLoteEmpacado> listarLotesPendientes() {
        // [SECUENCIA CU-09 · 1.2] listarLotesPendientes() → lotes con ordenes completadas y sin certificado
        List<ResumenLoteEmpacado> pendientes = new ArrayList<>();
        // [SECUENCIA CU-09 · 1.3] buscarCompletadas() y [SECUENCIA CU-09 · 1.4] buscarCertificados()
        // → una sola consulta en LOTE_COSECHA, ORDEN_PACKING y CERTIFICADO_TRAZABILIDAD
        for (LoteCosecha lote : loteRepository.buscarPendientesDeCertificacion(EstadoOrden.COMPLETADO)) {
            pendientes.add(resumir(lote));
        }
        return pendientes;
    }

    /** CU-09, paso 4: resumen del lote (numero de cajas y peso total). */
    public ResumenLoteEmpacado getDatos(Long idLote) {
        // [SECUENCIA CU-09 · 2.2] getDatos() → SELECT del lote en LOTE_COSECHA
        return resumir(buscarLote(idLote));
    }

    /**
     * CU-09, pasos 5 a 10. Es el metodo que se ejecuta cuando el Tecnico
     * presiona "Solicitar Validacion Fitosanitaria".
     * @param idLote lote que se certifica
     * @param tecnico Tecnico de Calidad que emite
     * @return resultado de SENASA, mensaje y (si fue Conforme) el certificado
     */
    public ResultadoEmision emitirCertificado(Long idLote, Usuario tecnico) {
        // [SECUENCIA CU-09 · 3.1] emitir(lote) → empieza la emision del certificado
        // [SECUENCIA CU-10 · 2.1] emitir(lote) → empieza la emision del certificado
        // [SECUENCIA CU-11 · 2.1] emitir(lote) → empieza la emision del certificado
        LoteCosecha lote = buscarLote(idLote);
        validarPrecondiciones(lote);

        // ---- Paso 6: CU-10 Validar Estado Sanitario (fuera de la transaccion) ----
        RespuestaValidacion respuesta;
        try {
            // [SECUENCIA CU-09 · 3.2] validarEstadoSanitario(lote) → se consulta a SENASA (CU-10)
            // [SECUENCIA CU-10 · 2.2] validarEstadoSanitario(lote) → se consulta a SENASA (simulado)
            respuesta = senasaClient.validarEstadoSanitario(lote);
        } catch (RuntimeException falla) {
            // Cualquier falla inesperada del cliente se trata como error de conexion.
            respuesta = new RespuestaValidacion(ResultadoValidacion.ERROR_CONEXION,
                    "Falla al invocar el servicio", null, null, null, 0);
        }
        // [SECUENCIA CU-10 · 2.12] resultado(estado) → Conforme, No Conforme, Sin Respuesta o error
        ResultadoValidacion resultado = respuesta.getResultado();

        // CU-10, paso 7: la bitacora registra la consulta, la respuesta y el tiempo.
        boolean huboRespuesta = resultado == ResultadoValidacion.CONFORME
                || resultado == ResultadoValidacion.NO_CONFORME;
        // [SECUENCIA CU-10 · 2.10] registrar(evento) → se avisa a la bitacora (respuesta y tiempo)
        bitacoraService.registrar(AccionesBitacora.VALIDACION_SENASA, "LoteCosecha", lote.getId(),
                "Consulta a SENASA (simulada) del lote " + lote.getCodigoLote() + ". Respuesta: "
                        + resultado.getEtiqueta() + ". Tiempo de respuesta: " + respuesta.getTiempoRespuestaMs()
                        + " ms. " + respuesta.getDictamen(),
                huboRespuesta ? Bitacora.EXITO : Bitacora.FALLO);

        // ---- Paso 7 en adelante: se actua segun la respuesta (RF-12) ----
        final RespuestaValidacion respuestaFinal = respuesta;

        if (resultado == ResultadoValidacion.CONFORME) {
            // Pasos 8 a 10, en UNA transaccion: certificado + cajas amparadas.
            CertificadoTrazabilidad certificado =
                    transaccion.execute(estado -> generar(idLote, respuestaFinal, tecnico));
            return new ResultadoEmision(resultado, "Certificado " + certificado.getCodigoCertificado()
                    + " emitido para el lote " + lote.getCodigoLote() + ".", certificado);
        }

        if (resultado == ResultadoValidacion.NO_CONFORME) {
            // Flujo alterno 7.1: se extiende a CU-11 Inmovilizar Lote.
            String dictamen = respuesta.getDictamen();
            // [SECUENCIA CU-09 · 3.7] inmovilizarLote(lote, motivo) → si SENASA dice No Conforme (CU-11)
            // [SECUENCIA CU-11 · 2.2] inmovilizarLote(lote, motivo) → si SENASA dice No Conforme
            transaccion.executeWithoutResult(estado -> inmovilizar(idLote, dictamen));
            return new ResultadoEmision(resultado, "Lote " + lote.getCodigoLote()
                    + " inmovilizado. Motivo: No conformidad fitosanitaria SENASA — " + dictamen
                    + ". Acción requerida: Contacte al área de calidad para seguimiento", null);
        }

        // Flujo alterno 7.2: sin respuesta o error tecnico. No cambia nada del lote.
        String mensaje;
        if (resultado == ResultadoValidacion.SIN_RESPUESTA) {
            mensaje = "No se obtuvo respuesta del sistema de SENASA. Intente nuevamente en unos minutos";
        } else if (resultado == ResultadoValidacion.ERROR_AUTENTICACION) {
            mensaje = "Las credenciales de acceso a SENASA han expirado. Contacte al Administrador del sistema";
        } else {
            mensaje = "No se pudo establecer comunicación con SENASA. Verifique la conexión de red "
                    + "e intente nuevamente";
        }
        bitacoraService.registrar(AccionesBitacora.CERTIFICACION_NO_CONCLUIDA, "LoteCosecha", lote.getId(),
                "Intento de certificación no concluido para el lote " + lote.getCodigoLote() + ": "
                        + resultado.getEtiqueta(), Bitacora.FALLO);
        return new ResultadoEmision(resultado, mensaje, null);
    }

    /**
     * CU-09, pasos 8 a 10: genera el certificado y deja amparadas las cajas.
     * Se ejecuta dentro de una transaccion: si algo falla, no queda ni el
     * certificado ni ninguna caja a medio asignar.
     * @param idLote lote que se certifica
     * @param respuesta respuesta "Conforme" de SENASA
     * @param tecnico Tecnico de Calidad que emite
     * @return el certificado guardado
     */
    CertificadoTrazabilidad generar(Long idLote, RespuestaValidacion respuesta, Usuario tecnico) {
        LoteCosecha lote = buscarLote(idLote);
        validarPrecondiciones(lote);     // se vuelve a comprobar, ya dentro de la transaccion

        List<Caja> cajas = cajaRepository.buscarSinCertificado(lote, EstadoOrden.COMPLETADO);
        BigDecimal pesoTotal = BigDecimal.ZERO;
        for (Caja caja : cajas) {
            pesoTotal = pesoTotal.add(caja.getPesoNetoKg());
        }

        // Paso 8: certificado con identificador unico, resultado, fecha y tecnico emisor.
        CertificadoTrazabilidad certificado = new CertificadoTrazabilidad();
        certificado.setLote(lote);
        certificado.setTecnico(tecnico);
        certificado.setCodigoCertificado(siguienteCodigoDeCertificado());
        certificado.setResultadoSenasa(respuesta.getResultado());
        certificado.setTotalCajas(cajas.size());
        certificado.setPesoTotalKg(pesoTotal);
        // [SECUENCIA CU-09 · 3.6] guardar(certificado) → INSERT en CERTIFICADO_TRAZABILIDAD (si fue Conforme)
        certificadoRepository.save(certificado);

        // Paso 8: "registrando las cajas amparadas".
        for (Caja caja : cajas) {
            validarAmparable(caja, lote);
            caja.setCertificado(certificado);
            cajaRepository.save(caja);
        }

        // Se guardan los datos del Certificado Fitosanitario devueltos por SENASA.
        if (fitosanitarioRepository.findByLote(lote).isEmpty()) {
            CertificadoFitosanitario fitosanitario = new CertificadoFitosanitario();
            fitosanitario.setLote(lote);
            fitosanitario.setNumeroCertificado(respuesta.getNumeroCertificado());
            fitosanitario.setFechaEmision(LocalDate.now());
            fitosanitario.setFechaVencimiento(respuesta.getFechaVencimiento());
            fitosanitario.setEstado(EstadoCertificadoFito.VIGENTE);
            fitosanitario.setCodigoConsultaRemota(respuesta.getCodigoConsulta());
            fitosanitarioRepository.save(fitosanitario);
        }

        // Paso 9: si el lote estaba inmovilizado (revalidacion), se levanta.
        if (lote.estaInmovilizado()) {
            // [SECUENCIA CU-09 · 3.3] levantarInmovilizacion(lote) → solo si el lote estaba inmovilizado
            levantarInmovilizacion(lote);
        }

        // Paso 10: bitacora.
        // [SECUENCIA CU-09 · 3.8] registrar(evento) → se avisa a la bitacora
        bitacoraService.registrar(AccionesBitacora.CERTIFICADO_EMITIDO, "CertificadoTrazabilidad",
                certificado.getId(), "Certificado " + certificado.getCodigoCertificado() + " emitido para el lote "
                        + lote.getCodigoLote() + ": " + cajas.size() + " cajas amparadas, " + pesoTotal + " kg",
                Bitacora.EXITO);
        return certificado;
    }

    // =================================================================
    // CU-11  INMOVILIZAR LOTE  (RF-07)
    // =================================================================

    /**
     * Se ejecuta dentro de una transaccion (ver emitirCertificado).
     * @param idLote lote que se inmoviliza
     * @param dictamen motivo que dio SENASA
     */
    void inmovilizar(Long idLote, String dictamen) {
        LoteCosecha lote = buscarLote(idLote);
        boolean yaEstabaInmovilizado = lote.estaInmovilizado();

        String motivo = "No conformidad fitosanitaria SENASA — " + dictamen;
        if (motivo.length() > 300) {
            motivo = motivo.substring(0, 300);
        }

        // Paso 2 (o flujo 2.1: si ya estaba inmovilizado, solo actualiza la fecha).
        // [SECUENCIA CU-11 · 2.3] inmovilizar(motivo, fecha) → UPDATE en LOTE_COSECHA (estado Inmovilizado)
        lote.inmovilizar(motivo);
        loteRepository.save(lote);

        // Paso 3: se bloquean sus ordenes Pendiente y En Proceso. En una
        // revalidacion fallida (flujo 2.1) se omite para no duplicar el bloqueo.
        int ordenesBloqueadas = 0;
        if (!yaEstabaInmovilizado) {
            // [SECUENCIA CU-11 · 2.4] bloquearOrdenes(lote) → sus ordenes Pendiente y En Proceso
            for (OrdenPacking orden : ordenRepository.findByLoteAndEstadoIn(lote, ESTADOS_ACTIVOS)) {
                // [SECUENCIA CU-11 · 2.5] bloquear() → UPDATE en ORDEN_PACKING
                orden.bloquear();
                ordenRepository.save(orden);
                ordenesBloqueadas++;
            }
        }

        // Paso 4: la "alerta" al Tecnico y al Administrador es el aviso de lotes
        // inmovilizados que muestran sus paneles (no se envian correos).
        // [SECUENCIA CU-11 · 2.6] notificarAlerta(lote) → el aviso rojo «Lotes inmovilizados» de los paneles
        // Paso 6: bitacora con el detalle completo del motivo.
        // [SECUENCIA CU-11 · 2.7] registrar(evento) → se avisa a la bitacora
        bitacoraService.registrar(AccionesBitacora.LOTE_INMOVILIZADO, "LoteCosecha", lote.getId(),
                "Lote " + lote.getCodigoLote() + " inmovilizado. " + motivo + ". Órdenes bloqueadas: "
                        + ordenesBloqueadas + (yaEstabaInmovilizado ? " (revalidación fallida)" : ""),
                Bitacora.EXITO);
    }

    /**
     * CU-09, paso 9: retira la inmovilizacion y desbloquea las ordenes del lote.
     * @param lote lote que vuelve a estar habilitado
     */
    void levantarInmovilizacion(LoteCosecha lote) {
        // [SECUENCIA CU-09 · 3.4] habilitar() → el lote vuelve a estar Habilitado
        lote.levantarInmovilizacion();
        loteRepository.save(lote);
        for (OrdenPacking orden : ordenRepository.findByLoteAndEstadoIn(lote, ESTADOS_ACTIVOS)) {
            // [SECUENCIA CU-09 · 3.5] desbloquear() → sus ordenes se desbloquean
            orden.desbloquear();
            ordenRepository.save(orden);
        }
        bitacoraService.registrar(AccionesBitacora.INMOVILIZACION_LEVANTADA, "LoteCosecha", lote.getId(),
                "Inmovilización del lote " + lote.getCodigoLote() + " levantada por revalidación conforme",
                Bitacora.EXITO);
    }

    // =================================================================
    // CONSULTAS
    // =================================================================

    /**
     * Todos los certificados, del mas reciente al mas antiguo.
     * @return lista de certificados
     */
    public List<CertificadoTrazabilidad> listarCertificados() {
        return certificadoRepository.findAllByOrderByFechaEmisionDesc();
    }

    /**
     * Busca un certificado por su id.
     * @param id identificador del certificado
     * @return el certificado
     * @throws ReglaNegocioException si no existe
     */
    public CertificadoTrazabilidad obtenerCertificado(Long id) {
        CertificadoTrazabilidad certificado = certificadoRepository.findById(id).orElse(null);
        if (certificado == null) {
            throw new ReglaNegocioException("El certificado solicitado no existe.");
        }
        return certificado;
    }

    /**
     * Cajas amparadas por un certificado.
     * @param certificado el certificado
     * @return sus cajas ordenadas por codigo
     */
    public List<Caja> listarCajasAmparadas(CertificadoTrazabilidad certificado) {
        return cajaRepository.findByCertificadoOrderByCodigoTrazabilidadAsc(certificado);
    }

    /**
     * Certificado Fitosanitario del lote, o null si no tiene.
     * @param lote el lote
     * @return su certificado fitosanitario o null
     */
    public CertificadoFitosanitario buscarFitosanitario(LoteCosecha lote) {
        return fitosanitarioRepository.findByLote(lote).orElse(null);
    }

    /**
     * Lotes inmovilizados (aviso de CU-11, paso 4).
     * @return lista de lotes inmovilizados
     */
    public List<LoteCosecha> listarInmovilizados() {
        return loteRepository.findByEstadoOrderByCodigoLoteAsc(EstadoLote.INMOVILIZADO);
    }

    // =================================================================
    // Metodos privados de apoyo
    // =================================================================

    /**
     * Busca un lote por su id.
     * @param idLote identificador del lote
     * @return el lote
     * @throws ReglaNegocioException si no existe
     */
    private LoteCosecha buscarLote(Long idLote) {
        LoteCosecha lote = loteRepository.findById(idLote).orElse(null);
        if (lote == null) {
            throw new ReglaNegocioException("El lote solicitado no existe en el Catálogo de Lotes.");
        }
        return lote;
    }

    /**
     * Precondiciones de CU-09.
     * @param lote lote que se quiere certificar
     */
    private void validarPrecondiciones(LoteCosecha lote) {
        if (certificadoRepository.existsByLote(lote)) {
            throw new ReglaNegocioException("El lote " + lote.getCodigoLote()
                    + " ya cuenta con un Certificado de Trazabilidad.");
        }
        if (cajaRepository.buscarSinCertificado(lote, EstadoOrden.COMPLETADO).isEmpty()) {
            throw new ReglaNegocioException("El lote " + lote.getCodigoLote()
                    + " no tiene cajas/pallets registrados en una Orden de Packing completada.");
        }
    }

    /**
     * Una caja solo puede quedar amparada si pertenece al lote y su orden esta completada.
     * @param caja caja que se va a amparar
     * @param lote lote que se certifica
     */
    private void validarAmparable(Caja caja, LoteCosecha lote) {
        boolean mismoLote = caja.getOrden().getLote().getId().equals(lote.getId());
        boolean ordenCompletada = caja.getOrden().getEstado() == EstadoOrden.COMPLETADO;
        if (!mismoLote || !ordenCompletada || caja.estaAmparada()) {
            throw new ReglaNegocioException("La caja " + caja.getCodigoTrazabilidad()
                    + " no puede ser amparada por el certificado del lote " + lote.getCodigoLote() + ".");
        }
    }

    /**
     * Cuenta las cajas y el peso empacado de un lote.
     * @param lote el lote
     * @return resumen con cajas y peso total
     */
    private ResumenLoteEmpacado resumir(LoteCosecha lote) {
        // [SECUENCIA CU-09 · 2.3] buscarSinCertificado(id) → cajas de ordenes completadas aun sin certificado
        List<Caja> cajas = cajaRepository.buscarSinCertificado(lote, EstadoOrden.COMPLETADO);
        BigDecimal pesoTotal = BigDecimal.ZERO;
        for (Caja caja : cajas) {
            pesoTotal = pesoTotal.add(caja.getPesoNetoKg());
        }
        return new ResumenLoteEmpacado(lote, cajas.size(), pesoTotal);
    }

    /**
     * Identificador unico del certificado: CT-<anio>-<numero de 5 cifras>.
     * Es el numero mas alto del anio + 1 (ver Correlativo).
     * @return el siguiente codigo de certificado libre
     */
    private String siguienteCodigoDeCertificado() {
        String prefijo = "CT-" + LocalDate.now().getYear() + "-";
        String masAlto = certificadoRepository.buscarCodigoMasAlto(Correlativo.patron(prefijo), prefijo.length() + 5);
        return Correlativo.siguiente(prefijo, masAlto, 5);
    }
}
