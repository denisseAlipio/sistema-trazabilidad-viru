package com.viru.trazabilidad.service;

import com.viru.trazabilidad.dto.ResumenLote;
import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Bitacora;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import com.viru.trazabilidad.repository.CertificadoTrazabilidadRepository;
import com.viru.trazabilidad.repository.LoteCosechaRepository;
import com.viru.trazabilidad.repository.OrdenPackingRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio del Catalogo de Lotes: consulta de stock (RF-04) y registro de
 * lotes por el Administrador (supuesto: el informe no define ese CU).
 */
@Service
public class LoteService {

    /** Una orden "compromete" stock mientras este Pendiente o En Proceso (CU-05, paso 4). */
    private static final List<EstadoOrden> ESTADOS_QUE_COMPROMETEN =
            List.of(EstadoOrden.PENDIENTE, EstadoOrden.EN_PROCESO);

    /** Dependencias: Spring las entrega por el constructor. */
    private final LoteCosechaRepository loteRepository;
    private final OrdenPackingRepository ordenRepository;
    private final CertificadoTrazabilidadRepository certificadoRepository;
    private final ProductoService productoService;
    private final BitacoraService bitacoraService;

    /**
     * @param loteRepository acceso a la tabla LOTE_COSECHA
     * @param ordenRepository para sumar lo comprometido en ordenes
     * @param certificadoRepository para saber si un lote esta certificado
     * @param productoService para validar el producto del lote
     * @param bitacoraService para registrar cambios
     */
    public LoteService(LoteCosechaRepository loteRepository, OrdenPackingRepository ordenRepository,
                       CertificadoTrazabilidadRepository certificadoRepository,
                       ProductoService productoService, BitacoraService bitacoraService) {
        this.loteRepository = loteRepository;
        this.ordenRepository = ordenRepository;
        this.certificadoRepository = certificadoRepository;
        this.productoService = productoService;
        this.bitacoraService = bitacoraService;
    }

    // ---------------------------------------------------------------
    // Consultas
    // ---------------------------------------------------------------

    /**
     * Busca un lote por su id.
     * @param id identificador del lote
     * @return el lote
     * @throws ReglaNegocioException si no existe
     */
    public LoteCosecha obtener(Long id) {
        LoteCosecha lote = loteRepository.findById(id).orElse(null);
        if (lote == null) {
            throw new ReglaNegocioException("El lote solicitado no existe en el Catálogo de Lotes.");
        }
        return lote;
    }

    /**
     * Cantidad total de lotes (indicador del panel).
     * @return numero de lotes
     */
    public long contar() {
        return loteRepository.count();
    }

    /**
     * Cantidad de lotes en un estado (indicador del panel).
     * @param estado estado a contar
     * @return numero de lotes
     */
    public long contarPorEstado(EstadoLote estado) {
        return loteRepository.countByEstado(estado);
    }

    /**
     * CU-05, paso 4: stock disponible NO comprometido =
     * stock actual del lote - cantidades de sus ordenes Pendiente y En Proceso.
     * @param lote el lote
     * @return kilos disponibles que no estan comprometidos en ordenes
     */
    public BigDecimal stockNoComprometido(LoteCosecha lote) {
        return lote.getStockActualKg().subtract(cantidadComprometida(lote));
    }

    /**
     * Kilos del lote reservados por ordenes Pendiente y En Proceso.
     * @param lote el lote
     * @return kilos comprometidos (cero si no hay ordenes)
     */
    public BigDecimal cantidadComprometida(LoteCosecha lote) {
        BigDecimal suma = ordenRepository.sumarCantidadPorLote(lote, ESTADOS_QUE_COMPROMETEN);
        return (suma == null) ? BigDecimal.ZERO : suma;
    }

    /**
     * Arma el resumen de un lote con sus valores calculados.
     * @param lote el lote
     * @return resumen con kilos comprometidos y disponibles
     */
    public ResumenLote resumir(LoteCosecha lote) {
        // [SECUENCIA CU-05 · 2.1] calcularStock(id) → disponible = stock - comprometido
        // [SECUENCIA CU-05 · 2.2] getStock() → stock actual del lote
        BigDecimal stock = lote.getStockActualKg();
        // [SECUENCIA CU-05 · 2.3] sumarComprometido(id) → kilos de las ordenes Pendiente y En Proceso
        BigDecimal comprometido = cantidadComprometida(lote);
        BigDecimal disponible = stock.subtract(comprometido);
        boolean certificado = certificadoRepository.existsByLote(lote);
        boolean conOrdenes = ordenRepository.existsByLote(lote);
        return new ResumenLote(lote, comprometido, disponible, certificado, conOrdenes);
    }

    /**
     * RF-04: consulta del Catalogo de Lotes filtrado por fundo de origen,
     * variedad, calibre y fecha de cosecha. Un filtro vacio no filtra.
     * @param fundo filtro por fundo (opcional)
     * @param variedad filtro por variedad (opcional)
     * @param calibre filtro por calibre (opcional)
     * @param fechaCosecha filtro por fecha (opcional)
     * @return lotes que cumplen los filtros, con sus valores calculados
     */
    public List<ResumenLote> consultarCatalogo(String fundo, String variedad, String calibre,
                                               LocalDate fechaCosecha) {
        List<ResumenLote> resultado = new ArrayList<>();
        // [SECUENCIA CU-05 · 1.3] buscarDisponibles(filtros) → lee LOTE_COSECHA y aplica los filtros
        for (LoteCosecha lote : loteRepository.findAllByOrderByCodigoLoteAsc()) {
            if (!contiene(lote.getFundo(), fundo)) {
                continue;
            }
            if (!contiene(lote.getVariedad(), variedad)) {
                continue;
            }
            if (!contiene(lote.getCalibre(), calibre)) {
                continue;
            }
            if (fechaCosecha != null && !fechaCosecha.equals(lote.getFechaCosecha())) {
                continue;
            }
            resultado.add(resumir(lote));
        }
        return resultado;
    }

    /** Suma del stock no comprometido de todos los lotes habilitados (indicador del panel). */
    public BigDecimal stockDisponibleTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (LoteCosecha lote : loteRepository.findByEstadoOrderByCodigoLoteAsc(EstadoLote.HABILITADO)) {
            total = total.add(stockNoComprometido(lote));
        }
        return total;
    }

    // ---------------------------------------------------------------
    // Registro y actualizacion (Administrador)
    // ---------------------------------------------------------------

    /**
     * Registra un lote nuevo (supuesto: lo hace el Administrador).
     * Si no se indica codigo, el sistema lo asigna solo: L-<anio>-<numero de 4 cifras>.
     * @param codigoLote codigo unico del lote, o vacio/null para asignarlo automaticamente
     * @param idProducto producto del lote
     * @param codigoProductor codigo del productor
     * @param fundo fundo de origen
     * @param parcela parcela
     * @param variedad variedad
     * @param calibre calibre
     * @param fechaCosecha fecha de cosecha
     * @param pesoInicialKg peso cosechado (tambien es el stock inicial)
     * @return el lote guardado
     */
    @Transactional
    public LoteCosecha registrar(String codigoLote, Long idProducto, String codigoProductor, String fundo,
                                 String parcela, String variedad, String calibre, LocalDate fechaCosecha,
                                 BigDecimal pesoInicialKg) {
        codigoLote = (codigoLote == null) ? "" : codigoLote.trim().toUpperCase();
        if (codigoLote.isEmpty()) {
            codigoLote = siguienteCodigoDeLote();     // codigo automatico
        }
        if (!codigoLote.matches("[A-Z0-9-]{3,20}")) {
            throw new ReglaNegocioException("El código del lote debe tener entre 3 y 20 caracteres "
                    + "(letras, números y guion).");
        }
        if (loteRepository.existsByCodigoLote(codigoLote)) {
            throw new ReglaNegocioException("Ya existe un lote con el código «" + codigoLote + "».");
        }
        if (pesoInicialKg == null || pesoInicialKg.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("El peso neto del lote debe ser mayor que cero.");
        }
        if (pesoInicialKg.scale() > 2 || pesoInicialKg.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new ReglaNegocioException("El peso neto admite como máximo 2 decimales y 8 cifras enteras.");
        }

        LoteCosecha lote = new LoteCosecha();
        lote.setCodigoLote(codigoLote);
        aplicarDatosDescriptivos(lote, idProducto, codigoProductor, fundo, parcela, variedad, calibre, fechaCosecha);
        lote.setPesoInicialKg(pesoInicialKg);
        lote.setStockActualKg(pesoInicialKg);     // al registrarse, todo el peso esta disponible
        lote.setEstado(EstadoLote.HABILITADO);
        loteRepository.save(lote);

        bitacoraService.registrar(AccionesBitacora.LOTE_REGISTRADO, "LoteCosecha", lote.getId(),
                "Lote " + codigoLote + " registrado con " + pesoInicialKg + " kg", Bitacora.EXITO);
        return lote;
    }

    /**
     * Actualiza los datos descriptivos de un lote.
     *
     * SUPUESTO: solo se permite mientras el lote NO tenga ordenes de packing.
     * Una vez que hay ordenes y cajas, cambiar el fundo o la variedad alteraria
     * la trazabilidad de origen de las cajas ya registradas (RN01).
     * El codigo, el peso y el estado nunca se editan a mano.
     * @param id identificador del lote
     * @param idProducto producto del lote
     * @param codigoProductor codigo del productor
     * @param fundo fundo de origen
     * @param parcela parcela
     * @param variedad variedad
     * @param calibre calibre
     * @param fechaCosecha fecha de cosecha
     * @return el lote actualizado
     */
    @Transactional
    public LoteCosecha actualizar(Long id, Long idProducto, String codigoProductor, String fundo,
                                  String parcela, String variedad, String calibre, LocalDate fechaCosecha) {
        LoteCosecha lote = obtener(id);
        if (ordenRepository.existsByLote(lote)) {
            throw new ReglaNegocioException("El lote " + lote.getCodigoLote() + " ya tiene órdenes de packing: "
                    + "sus datos de origen no se pueden modificar para no alterar la trazabilidad.");
        }
        aplicarDatosDescriptivos(lote, idProducto, codigoProductor, fundo, parcela, variedad, calibre, fechaCosecha);
        loteRepository.save(lote);
        bitacoraService.registrar(AccionesBitacora.LOTE_ACTUALIZADO, "LoteCosecha", lote.getId(),
                "Datos del lote " + lote.getCodigoLote() + " actualizados", Bitacora.EXITO);
        return lote;
    }

    // ---------------------------------------------------------------
    // Metodos privados de apoyo
    // ---------------------------------------------------------------

    /**
     * Valida y copia al lote los datos que se pueden editar.
     * @param lote lote que se completa
     * @param idProducto producto
     * @param codigoProductor codigo del productor
     * @param fundo fundo
     * @param parcela parcela
     * @param variedad variedad
     * @param calibre calibre
     * @param fechaCosecha fecha de cosecha
     */
    private void aplicarDatosDescriptivos(LoteCosecha lote, Long idProducto, String codigoProductor,
                                          String fundo, String parcela, String variedad, String calibre,
                                          LocalDate fechaCosecha) {
        if (idProducto == null) {
            throw new ReglaNegocioException("Debe seleccionar el producto del lote.");
        }
        Producto producto = productoService.obtener(idProducto);
        if (fechaCosecha == null) {
            throw new ReglaNegocioException("La fecha de cosecha es obligatoria.");
        }
        if (fechaCosecha.isAfter(LocalDate.now())) {
            throw new ReglaNegocioException("La fecha de cosecha no puede ser posterior a hoy.");
        }
        lote.setProducto(producto);
        lote.setCodigoProductor(textoObligatorio(codigoProductor, "El código de productor", 20));
        lote.setFundo(textoObligatorio(fundo, "El fundo de origen", 80));
        lote.setParcela(textoObligatorio(parcela, "La parcela", 40));
        lote.setVariedad(textoObligatorio(variedad, "La variedad", 60));
        lote.setCalibre(textoObligatorio(calibre, "El calibre", 20));
        lote.setFechaCosecha(fechaCosecha);
    }

    /**
     * Exige que un texto no este vacio y no supere el largo maximo.
     * @param valor texto escrito
     * @param nombreCampo nombre del campo para el mensaje de error
     * @param maximo cantidad maxima de caracteres
     * @return el texto sin espacios al inicio ni al final
     */
    private String textoObligatorio(String valor, String nombreCampo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaNegocioException(nombreCampo + " es un dato obligatorio.");
        }
        valor = valor.trim();
        if (valor.length() > maximo) {
            throw new ReglaNegocioException(nombreCampo + " no puede superar los " + maximo + " caracteres.");
        }
        return valor;
    }

    /**
     * Codigo que recibira el proximo lote: L-<anio>-<numero de 4 cifras>.
     * Es el numero mas alto del anio + 1 (ver Correlativo). Tambien se muestra
     * en el formulario "Nuevo lote" como referencia.
     * @return el siguiente codigo de lote libre
     */
    public String siguienteCodigoDeLote() {
        String prefijo = "L-" + LocalDate.now().getYear() + "-";
        String masAlto = loteRepository.buscarCodigoMasAlto(Correlativo.patron(prefijo), prefijo.length() + 4);
        return Correlativo.siguiente(prefijo, masAlto, 4);
    }

    /**
     * true si el filtro esta vacio o si el texto lo contiene (sin distinguir mayusculas).
     * @param texto texto del lote
     * @param filtro texto buscado (puede estar vacio)
     * @return true si coincide
     */
    private boolean contiene(String texto, String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return true;
        }
        return texto != null && texto.toLowerCase().contains(filtro.trim().toLowerCase());
    }
}
