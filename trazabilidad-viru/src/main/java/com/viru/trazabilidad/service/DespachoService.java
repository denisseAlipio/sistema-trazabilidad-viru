package com.viru.trazabilidad.service;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.CertificadoFitosanitario;
import com.viru.trazabilidad.model.CertificadoTrazabilidad;
import com.viru.trazabilidad.model.ContenedorReefer;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.ManifiestoCarga;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoCertificadoFito;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.repository.CertificadoFitosanitarioRepository;
import com.viru.trazabilidad.repository.CertificadoTrazabilidadRepository;
import com.viru.trazabilidad.repository.ContenedorReeferRepository;
import com.viru.trazabilidad.repository.LoteCosechaRepository;
import com.viru.trazabilidad.repository.ManifiestoCargaRepository;
import com.viru.trazabilidad.senasa.RespuestaVigencia;
import com.viru.trazabilidad.senasa.SenasaClient;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Servicio de despacho: CU-12 Generar Manifiesto de Carga (RF-09, RF-10,
 * RN-02, RN-04, RN-05). Los parametros del contenedor los registra
 * ProtocoloFrioService (CU-13, incluido en CU-12).
 */
@Service
public class DespachoService {

    /** Dependencias: Spring las entrega por el constructor. */
    private final CertificadoTrazabilidadRepository certificadoRepository;
    private final CertificadoFitosanitarioRepository fitosanitarioRepository;
    private final LoteCosechaRepository loteRepository;
    private final ContenedorReeferRepository contenedorRepository;
    private final ManifiestoCargaRepository manifiestoRepository;
    private final SenasaClient senasaClient;
    private final BitacoraService bitacoraService;
    private final TransactionTemplate transaccion;

    /**
     * Spring entrega los repositorios, el cliente SENASA, la bitacora y el
     * TransactionTemplate (la consulta a SENASA va fuera de la transaccion).
     */
    public DespachoService(CertificadoTrazabilidadRepository certificadoRepository,
                           CertificadoFitosanitarioRepository fitosanitarioRepository,
                           LoteCosechaRepository loteRepository,
                           ContenedorReeferRepository contenedorRepository,
                           ManifiestoCargaRepository manifiestoRepository,
                           SenasaClient senasaClient,
                           BitacoraService bitacoraService,
                           PlatformTransactionManager administradorDeTransacciones) {
        this.certificadoRepository = certificadoRepository;
        this.fitosanitarioRepository = fitosanitarioRepository;
        this.loteRepository = loteRepository;
        this.contenedorRepository = contenedorRepository;
        this.manifiestoRepository = manifiestoRepository;
        this.senasaClient = senasaClient;
        this.bitacoraService = bitacoraService;
        this.transaccion = new TransactionTemplate(administradorDeTransacciones);
    }

    // =================================================================
    // CU-12, pasos 1 y 2: lotes disponibles para despacho
    // =================================================================

    /**
     * 1.2 listarLotes: lotes con Certificado de Trazabilidad, no inmovilizados
     * y no despachados (RN-02). Se devuelve el certificado porque trae el lote.
     */
    public List<CertificadoTrazabilidad> listarLotes() {
        // [SECUENCIA CU-12 · 1.2] listarLotes() → lotes que se pueden despachar
        List<CertificadoTrazabilidad> disponibles = new ArrayList<>();
        // [SECUENCIA CU-12 · 1.3] buscarCertificados() → SELECT de CERTIFICADO_TRAZABILIDAD
        for (CertificadoTrazabilidad certificado : certificadoRepository.findAllByOrderByFechaEmisionDesc()) {
            // [SECUENCIA CU-12 · 1.4] buscarDisponibles() → solo lotes HABILITADOS (no inmovilizados ni despachados)
            if (certificado.getLote().getEstado() == EstadoLote.HABILITADO) {
                disponibles.add(certificado);
            }
        }
        return disponibles;
    }

    /**
     * CU-12, paso 3: comprueba la seleccion del Jefe de Despacho.
     * Supuesto: un contenedor lleva lotes de un solo producto, porque el
     * protocolo de frio (rangos) se define por producto.
     * @param idLotes identificadores de los lotes marcados
     * @return los lotes validados
     */
    public List<LoteCosecha> validarSeleccion(List<Long> idLotes) {
        if (idLotes == null || idLotes.isEmpty()) {
            throw new ReglaNegocioException("Seleccione al menos un lote para consolidar en el contenedor.");
        }
        List<LoteCosecha> lotes = new ArrayList<>();
        Producto producto = null;
        for (Long idLote : idLotes) {
            LoteCosecha lote = (idLote == null) ? null : loteRepository.findById(idLote).orElse(null);
            boolean repetido = idLotes.indexOf(idLote) != idLotes.lastIndexOf(idLote);
            if (lote == null || repetido) {
                throw new ReglaNegocioException("La selección de lotes no es válida. Vuelva a elegirlos.");
            }
            if (lote.getEstado() != EstadoLote.HABILITADO || !certificadoRepository.existsByLote(lote)) {
                // RN-02: solo lotes certificados, no inmovilizados ni despachados.
                throw new ReglaNegocioException("El lote " + lote.getCodigoLote()
                        + " no está disponible para despacho (debe estar certificado, no inmovilizado y no despachado).");
            }
            if (producto != null && !producto.getId().equals(lote.getProducto().getId())) {
                throw new ReglaNegocioException("Los lotes de un mismo contenedor deben ser del mismo producto, "
                        + "porque comparten el protocolo de frío.");
            }
            producto = lote.getProducto();
            lotes.add(lote);
        }
        return lotes;
    }

    // =================================================================
    // CU-12, pasos 4 y 5: vigencia del Certificado Fitosanitario (RN-05)
    // =================================================================

    /**
     * 2.2 verificarVigencia: consulta a SENASA (simulado) cada certificado.
     * Si alguno no esta vigente (flujo 4.1) o SENASA no responde (flujo 4.2),
     * lanza el mensaje del informe y no se puede generar el manifiesto.
     * @param lotes lotes que van en el contenedor
     */
    public void verificarVigencia(List<LoteCosecha> lotes) {
        for (LoteCosecha lote : lotes) {
            // [SECUENCIA CU-12 · 2.3] getCertificado() → Certificado Fitosanitario del lote
            CertificadoFitosanitario certificado = fitosanitarioRepository.findByLote(lote).orElse(null);
            if (certificado == null) {
                throw new ReglaNegocioException("El lote " + lote.getCodigoLote()
                        + " no tiene Certificado Fitosanitario registrado. Contacte al área de calidad");
            }

            RespuestaVigencia respuesta;
            try {
                // [SECUENCIA CU-12 · 2.4] consultarVigencia(nro) → pregunta a SENASA (simulado)
                respuesta = senasaClient.consultarVigencia(certificado);
            } catch (RuntimeException falla) {
                respuesta = new RespuestaVigencia(null, "Falla al invocar el servicio", 0);
            }

            bitacoraService.registrar(AccionesBitacora.VIGENCIA_CONSULTADA, "CertificadoFitosanitario",
                    certificado.getId(), "Consulta de vigencia a SENASA (simulada) del certificado "
                            + certificado.getNumeroCertificado() + " del lote " + lote.getCodigoLote() + ": "
                            + respuesta.getDetalle() + ". Tiempo: " + respuesta.getTiempoRespuestaMs() + " ms",
                    respuesta.huboRespuesta() ? Bitacora.EXITO : Bitacora.FALLO);

            if (!respuesta.huboRespuesta()) {
                // Flujo 4.2 (texto del informe)
                throw new ReglaNegocioException("No se pudo verificar la vigencia del Certificado Fitosanitario. "
                        + "Intente nuevamente");
            }
            if (respuesta.getEstado() != EstadoCertificadoFito.VIGENTE) {
                // Se guarda el estado que informo SENASA y se detiene el despacho (flujo 4.1).
                EstadoCertificadoFito estadoSenasa = respuesta.getEstado();
                transaccion.executeWithoutResult(estado -> actualizarEstado(certificado.getId(), estadoSenasa));
                throw new ReglaNegocioException("El Certificado Fitosanitario del lote " + lote.getCodigoLote()
                        + " no se encuentra vigente (Estado: " + respuesta.getEstado().getEtiqueta()
                        + "). No es posible generar el Manifiesto de Carga. Contacte al área de calidad");
            }
        }
    }

    /**
     * Guarda en CERTIFICADO_FITOSANITARIO el estado que informo SENASA.
     * @param idCertificado certificado que se actualiza
     * @param estado nuevo estado (Expirado o Revocado)
     */
    private void actualizarEstado(Long idCertificado, EstadoCertificadoFito estado) {
        CertificadoFitosanitario certificado = fitosanitarioRepository.findById(idCertificado).orElseThrow();
        certificado.setEstado(estado);
        fitosanitarioRepository.save(certificado);
    }

    // =================================================================
    // CU-12, pasos 6 a 9: generar el Manifiesto de Carga
    // =================================================================

    /**
     * 2.1 generar: se ejecuta cuando el Jefe de Despacho confirma, despues de
     * registrar los parametros Reefer (CU-13). La consulta a SENASA va fuera
     * de la transaccion; el manifiesto y el cierre del despacho, dentro.
     * @param idLotes lotes del contenedor
     * @param idContenedor contenedor registrado en CU-13
     * @param jefeDespacho usuario que emite el manifiesto
     * @return el manifiesto generado y bloqueado
     */
    public ManifiestoCarga generarManifiesto(List<Long> idLotes, Long idContenedor, Usuario jefeDespacho) {
        // [SECUENCIA CU-12 · 2.1] generar(lotes, cont) → empieza a generar el manifiesto
        List<LoteCosecha> lotes = validarSeleccion(idLotes);
        // [SECUENCIA CU-12 · 2.2] verificarVigencia() → RN-05: el Certificado Fitosanitario debe estar vigente
        verificarVigencia(lotes);
        return transaccion.execute(estado -> crear(idLotes, idContenedor, jefeDespacho));
    }

    /**
     * 2.7 a 2.13, dentro de una transaccion: si algo falla, no queda nada a medias.
     * @param idLotes lotes del contenedor
     * @param idContenedor contenedor registrado en CU-13
     * @param jefeDespacho usuario que emite el manifiesto
     * @return el manifiesto guardado
     */
    ManifiestoCarga crear(List<Long> idLotes, Long idContenedor, Usuario jefeDespacho) {
        List<LoteCosecha> lotes = validarSeleccion(idLotes);     // se vuelve a comprobar dentro de la transaccion

        // [SECUENCIA CU-12 · 2.7] registrarParametros() → usa el contenedor ya registrado en CU-13 (RN-03)
        ContenedorReefer contenedor = contenedorRepository.findById(idContenedor).orElse(null);
        if (contenedor == null) {
            throw new ReglaNegocioException("Registre primero los parámetros del Contenedor Reefer (CU-13).");
        }
        if (manifiestoRepository.existsByContenedor(contenedor)) {
            // RN-04: el contenedor ya tiene su manifiesto.
            throw new ReglaNegocioException("El contenedor " + contenedor.getNumeroContenedor()
                    + " ya cuenta con un Manifiesto de Carga. No se puede duplicar ni reutilizar.");
        }
        Long idProductoProtocolo = contenedor.getProtocolo().getProducto().getId();
        if (!idProductoProtocolo.equals(lotes.get(0).getProducto().getId())) {
            throw new ReglaNegocioException("Los parámetros del contenedor no corresponden al producto de los lotes.");
        }

        // [SECUENCIA CU-12 · 2.8] m=crear(cont, lotes, param) → INSERT en MANIFIESTO_CARGA (codigo MC-anio-numero)
        BigDecimal pesoTotal = BigDecimal.ZERO;
        for (LoteCosecha lote : lotes) {
            pesoTotal = pesoTotal.add(certificadoRepository.findByLote(lote).orElseThrow().getPesoTotalKg());
        }
        ManifiestoCarga manifiesto = new ManifiestoCarga();
        manifiesto.setJefeDespacho(jefeDespacho);
        manifiesto.setContenedor(contenedor);
        manifiesto.setCodigoManifiesto(siguienteCodigo());
        manifiesto.setTotalLotes(lotes.size());
        manifiesto.setPesoTotalKg(pesoTotal);
        manifiestoRepository.save(manifiesto);

        // [SECUENCIA CU-12 · 2.9] cerrarDespacho(m)
        cerrarDespacho(manifiesto, lotes);

        // [SECUENCIA CU-12 · 2.12] registrar(evento) → MANIFIESTO_EMITIDO

        bitacoraService.registrar(AccionesBitacora.MANIFIESTO_EMITIDO, "ManifiestoCarga", manifiesto.getId(),
                "Manifiesto " + manifiesto.getCodigoManifiesto() + " emitido: contenedor "
                        + contenedor.getNumeroContenedor() + ", precinto " + contenedor.getNumeroPrecinto()
                        + ", " + lotes.size() + " lote(s), " + pesoTotal + " kg", Bitacora.EXITO);
        return manifiesto;
    }

    /**
     * 2.9 cerrarDespacho: bloquea el manifiesto (RN-04) y marca los lotes como despachados.
     * @param manifiesto manifiesto recien creado
     * @param lotes lotes que salen en el
     */
    void cerrarDespacho(ManifiestoCarga manifiesto, List<LoteCosecha> lotes) {
        // [SECUENCIA CU-12 · 2.10] bloquear() → RN-04: el manifiesto ya no se puede modificar
        manifiesto.bloquear();
        manifiestoRepository.save(manifiesto);
        for (LoteCosecha lote : lotes) {
            // [SECUENCIA CU-12 · 2.11] marcarDespachado() → el lote pasa a DESPACHADO
            lote.marcarDespachado(manifiesto);
            loteRepository.save(lote);
        }
    }

    // =================================================================
    // Consultas
    // =================================================================

    /**
     * Todos los manifiestos, del mas reciente al mas antiguo.
     * @return lista de manifiestos
     */
    public List<ManifiestoCarga> listarManifiestos() {
        return manifiestoRepository.findAllByOrderByFechaEmisionDesc();
    }

    /**
     * Busca un manifiesto por su id.
     * @param id identificador del manifiesto
     * @return el manifiesto
     * @throws ReglaNegocioException si no existe
     */
    public ManifiestoCarga obtenerManifiesto(Long id) {
        ManifiestoCarga manifiesto = manifiestoRepository.findById(id).orElse(null);
        if (manifiesto == null) {
            throw new ReglaNegocioException("El Manifiesto de Carga solicitado no existe.");
        }
        return manifiesto;
    }

    /**
     * Lotes que salieron en un manifiesto.
     * @param manifiesto el manifiesto
     * @return sus lotes ordenados por codigo
     */
    public List<LoteCosecha> lotesDelManifiesto(ManifiestoCarga manifiesto) {
        return loteRepository.findByManifiestoOrderByCodigoLoteAsc(manifiesto);
    }

    /**
     * Certificado de trazabilidad de un lote.
     * @param lote el lote
     * @return su certificado o null
     */
    public CertificadoTrazabilidad certificadoDe(LoteCosecha lote) {
        return certificadoRepository.findByLote(lote).orElse(null);
    }

    /**
     * Certificado fitosanitario de un lote.
     * @param lote el lote
     * @return su certificado fitosanitario o null
     */
    public CertificadoFitosanitario fitosanitarioDe(LoteCosecha lote) {
        return fitosanitarioRepository.findByLote(lote).orElse(null);
    }

    /**
     * Busca un contenedor por su id.
     * @param id identificador del contenedor
     * @return el contenedor
     * @throws ReglaNegocioException si no existe
     */
    public ContenedorReefer obtenerContenedor(Long id) {
        ContenedorReefer contenedor = contenedorRepository.findById(id).orElse(null);
        if (contenedor == null) {
            throw new ReglaNegocioException("El contenedor indicado no existe.");
        }
        return contenedor;
    }

    /**
     * Identificador correlativo unico: MC-<anio>-<numero de 5 cifras>.
     * Es el numero mas alto del anio + 1 (ver Correlativo).
     * @return el siguiente codigo de manifiesto libre
     */
    private String siguienteCodigo() {
        String prefijo = "MC-" + LocalDate.now().getYear() + "-";
        String masAlto = manifiestoRepository.buscarCodigoMasAlto(Correlativo.patron(prefijo), prefijo.length() + 5);
        return Correlativo.siguiente(prefijo, masAlto, 5);
    }
}
