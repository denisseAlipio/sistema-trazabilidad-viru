package com.viru.trazabilidad.service;

import com.viru.trazabilidad.dto.Indicador;
import com.viru.trazabilidad.dto.ResumenLote;
import com.viru.trazabilidad.dto.StockProducto;
import com.viru.trazabilidad.model.CertificadoTrazabilidad;
import com.viru.trazabilidad.model.Producto;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoCertificadoFito;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import com.viru.trazabilidad.repository.CajaRepository;
import com.viru.trazabilidad.repository.CertificadoFitosanitarioRepository;
import com.viru.trazabilidad.repository.CertificadoTrazabilidadRepository;
import com.viru.trazabilidad.repository.OrdenPackingRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/**
 * Calcula los indicadores del panel de cada rol con consultas reales a
 * Oracle (ningun numero esta escrito a mano).
 */
@Service
public class PanelService {

    /** Dependencias: Spring las entrega por el constructor. */
    private final LoteService loteService;
    private final ProductoService productoService;
    private final UsuarioService usuarioService;
    private final CertificacionService certificacionService;
    private final DespachoService despachoService;
    private final BitacoraService bitacoraService;
    private final OrdenPackingRepository ordenRepository;
    private final CajaRepository cajaRepository;
    private final CertificadoTrazabilidadRepository certificadoRepository;
    private final CertificadoFitosanitarioRepository fitosanitarioRepository;

    /** Spring entrega los servicios y repositorios que usan los indicadores. */
    public PanelService(LoteService loteService, ProductoService productoService,
                        UsuarioService usuarioService, CertificacionService certificacionService,
                        DespachoService despachoService,
                        BitacoraService bitacoraService, OrdenPackingRepository ordenRepository,
                        CajaRepository cajaRepository,
                        CertificadoTrazabilidadRepository certificadoRepository,
                        CertificadoFitosanitarioRepository fitosanitarioRepository) {
        this.loteService = loteService;
        this.productoService = productoService;
        this.usuarioService = usuarioService;
        this.certificacionService = certificacionService;
        this.despachoService = despachoService;
        this.bitacoraService = bitacoraService;
        this.ordenRepository = ordenRepository;
        this.cajaRepository = cajaRepository;
        this.certificadoRepository = certificadoRepository;
        this.fitosanitarioRepository = fitosanitarioRepository;
    }

    // ---------------------------------------------------------------
    // Supervisor de Packing
    // ---------------------------------------------------------------

    /**
     * Indicadores del panel del Supervisor de Packing.
     * @param supervisor supervisor en sesion
     * @return tarjetas con sus valores
     */
    public List<Indicador> indicadoresSupervisor(Usuario supervisor) {
        List<Indicador> lista = new ArrayList<>();
        lista.add(new Indicador("Lotes habilitados", texto(loteService.contarPorEstado(EstadoLote.HABILITADO)),
                "bi-box-seam", "/packing/lotes", false));
        lista.add(new Indicador("Stock disponible (kg)", kg(loteService.stockDisponibleTotal()),
                "bi-speedometer", "/packing/lotes", false));
        lista.add(new Indicador("Mis órdenes pendientes",
                texto(ordenRepository.countBySupervisorAndEstado(supervisor, EstadoOrden.PENDIENTE)),
                "bi-hourglass-split", "/packing/ordenes?estado=PENDIENTE", false));
        lista.add(new Indicador("Mis órdenes en proceso",
                texto(ordenRepository.countBySupervisorAndEstado(supervisor, EstadoOrden.EN_PROCESO)),
                "bi-arrow-repeat", "/packing/ordenes?estado=EN_PROCESO", false));
        lista.add(new Indicador("Mis órdenes completadas",
                texto(ordenRepository.countBySupervisorAndEstado(supervisor, EstadoOrden.COMPLETADO)),
                "bi-check2-circle", "/packing/ordenes?estado=COMPLETADO", false));
        lista.add(new Indicador("Cajas y pallets que registré",
                texto(cajaRepository.countByUsuarioRegistro(supervisor)),
                "bi-qr-code", "/packing/cajas", false));
        return lista;
    }

    /** Stock no comprometido agrupado por producto (solo lotes habilitados). */
    public List<StockProducto> stockPorProducto() {
        List<ResumenLote> catalogo = loteService.consultarCatalogo(null, null, null, null);
        List<StockProducto> filas = new ArrayList<>();
        for (Producto producto : productoService.listar()) {
            int lotes = 0;
            BigDecimal disponible = BigDecimal.ZERO;
            for (ResumenLote resumen : catalogo) {
                boolean esDelProducto = resumen.getLote().getProducto().getId().equals(producto.getId());
                if (esDelProducto && !resumen.getLote().estaInmovilizado()) {
                    lotes++;
                    disponible = disponible.add(resumen.getDisponibleKg());
                }
            }
            filas.add(new StockProducto(producto.getNombre(), lotes, disponible));
        }
        return filas;
    }

    // ---------------------------------------------------------------
    // Tecnico de Calidad
    // ---------------------------------------------------------------

    /**
     * Indicadores del panel del Tecnico de Calidad.
     * @param tecnico tecnico en sesion
     * @return tarjetas con sus valores
     */
    public List<Indicador> indicadoresTecnico(Usuario tecnico) {
        long inmovilizados = loteService.contarPorEstado(EstadoLote.INMOVILIZADO);
        List<Indicador> lista = new ArrayList<>();
        lista.add(new Indicador("Lotes pendientes de certificación",
                texto(certificacionService.listarLotesPendientes().size()),
                "bi-patch-question", "/calidad/certificacion", false));
        lista.add(new Indicador("Lotes inmovilizados", texto(inmovilizados),
                "bi-slash-circle", "/calidad/inmovilizados", inmovilizados > 0));
        lista.add(new Indicador("Certificados que emití", texto(certificadoRepository.countByTecnico(tecnico)),
                "bi-patch-check", "/calidad/certificados", false));
        lista.add(new Indicador("Certificados de trazabilidad (total)", texto(certificadoRepository.count()),
                "bi-file-earmark-text", "/calidad/certificados", false));
        lista.add(new Indicador("Certificados fitosanitarios vigentes",
                texto(fitosanitarioRepository.countByEstado(EstadoCertificadoFito.VIGENTE)),
                "bi-shield-check", "/calidad/certificados", false));
        lista.add(new Indicador("Cajas amparadas", texto(cajaRepository.countByCertificadoIsNotNull()),
                "bi-qr-code", "/calidad/trazabilidad", false));
        return lista;
    }

    // ---------------------------------------------------------------
    // Jefe de Despacho
    // ---------------------------------------------------------------

    /**
     * Indicadores del panel del Jefe de Despacho.
     * @return tarjetas con sus valores
     */
    public List<Indicador> indicadoresDespacho() {
        List<CertificadoTrazabilidad> disponibles = despachoService.listarLotes();
        BigDecimal peso = BigDecimal.ZERO;
        for (CertificadoTrazabilidad certificado : disponibles) {
            peso = peso.add(certificado.getPesoTotalKg());
        }
        long inmovilizados = loteService.contarPorEstado(EstadoLote.INMOVILIZADO);

        List<Indicador> lista = new ArrayList<>();
        lista.add(new Indicador("Lotes disponibles para despacho", texto(disponibles.size()),
                "bi-truck", "/despacho/reefer", false));
        lista.add(new Indicador("Peso certificado disponible (kg)", kg(peso),
                "bi-speedometer", "/despacho/reefer", false));
        lista.add(new Indicador("Manifiestos emitidos", texto(despachoService.listarManifiestos().size()),
                "bi-file-earmark-check", "/despacho/manifiestos", false));
        lista.add(new Indicador("Lotes despachados", texto(loteService.contarPorEstado(EstadoLote.DESPACHADO)),
                "bi-box-arrow-right", "/despacho/manifiestos", false));
        lista.add(new Indicador("Lotes inmovilizados (no despachables)", texto(inmovilizados),
                "bi-slash-circle", null, inmovilizados > 0));
        return lista;
    }

    // ---------------------------------------------------------------
    // Administrador
    // ---------------------------------------------------------------

    /**
     * Indicadores del panel del Administrador.
     * @return tarjetas con sus valores
     */
    public List<Indicador> indicadoresAdministrador() {
        long bloqueados = usuarioService.contarBloqueados();
        long inmovilizados = loteService.contarPorEstado(EstadoLote.INMOVILIZADO);
        long ordenesActivas = ordenRepository.countByEstado(EstadoOrden.PENDIENTE)
                + ordenRepository.countByEstado(EstadoOrden.EN_PROCESO);

        List<Indicador> lista = new ArrayList<>();
        lista.add(new Indicador("Usuarios activos", texto(usuarioService.contarActivos()),
                "bi-people", "/admin/usuarios", false));
        lista.add(new Indicador("Cuentas bloqueadas", texto(bloqueados),
                "bi-lock", "/admin/usuarios", bloqueados > 0));
        lista.add(new Indicador("Productos", texto(productoService.contar()),
                "bi-basket", "/admin/productos", false));
        lista.add(new Indicador("Lotes de cosecha", texto(loteService.contar()),
                "bi-box-seam", "/admin/lotes", false));
        lista.add(new Indicador("Lotes inmovilizados", texto(inmovilizados),
                "bi-slash-circle", "/admin/lotes", inmovilizados > 0));
        lista.add(new Indicador("Órdenes activas", texto(ordenesActivas),
                "bi-clipboard-check", null, false));
        lista.add(new Indicador("Órdenes completadas", texto(ordenRepository.countByEstado(EstadoOrden.COMPLETADO)),
                "bi-check2-circle", null, false));
        lista.add(new Indicador("Certificados emitidos", texto(certificadoRepository.count()),
                "bi-patch-check", null, false));
        lista.add(new Indicador("Registros de bitácora de hoy", texto(bitacoraService.contarDesde(LocalDate.now())),
                "bi-journal-text", "/admin/bitacora", false));
        return lista;
    }

    // ---------------------------------------------------------------
    // Formato de los valores
    // ---------------------------------------------------------------

    /**
     * Convierte un numero en texto para la tarjeta.
     * @param numero valor calculado
     * @return el numero como texto
     */
    private String texto(long numero) {
        return String.valueOf(numero);
    }

    /**
     * 6200.5 -> "6,200.50"
     * @param valor kilos
     * @return texto con separador de miles y 2 decimales
     */
    private String kg(BigDecimal valor) {
        return String.format(Locale.US, "%,.2f", valor);
    }
}
