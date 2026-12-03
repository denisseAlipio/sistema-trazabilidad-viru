package com.viru.trazabilidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.CertificadoFitosanitario;
import com.viru.trazabilidad.model.ContenedorReefer;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.ManifiestoCarga;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.ProtocoloFrio;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoCertificadoFito;
import com.viru.trazabilidad.model.enums.EstadoLote;
import com.viru.trazabilidad.model.enums.ResultadoValidacion;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.model.enums.TipoUnidad;
import com.viru.trazabilidad.senasa.RespuestaValidacion;
import com.viru.trazabilidad.senasa.RespuestaVigencia;
import com.viru.trazabilidad.senasa.SenasaClient;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.CertificacionService;
import com.viru.trazabilidad.service.DespachoService;
import com.viru.trazabilidad.service.PackingService;
import com.viru.trazabilidad.service.ProtocoloFrioService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas de Despacho Reefer (CU-12 y CU-13). SENASA se reemplaza por un
 * doble; cada prueba hace rollback y no deja datos en Oracle.
 */
@SpringBootTest
@Transactional
class DespachoServiceTest {

    @Autowired
    private DespachoService despachoService;
    @Autowired
    private ProtocoloFrioService protocoloService;
    @Autowired
    private CertificacionService certificacionService;
    @Autowired
    private PackingService packingService;
    @Autowired
    private DatosDePrueba datos;

    @MockitoBean
    private BitacoraService bitacoraService;
    @MockitoBean
    private SenasaClient senasaClient;

    private BigDecimal num(String valor) {
        return new BigDecimal(valor);
    }

    /** Precinto distinto en cada llamada (el precinto es unico). */
    private String precinto() {
        return "PRE-" + (System.nanoTime() % 100000000L);
    }

    /** Deja un lote certificado (300 kg en dos cajas), listo para despachar. */
    private LoteCosecha loteCertificado() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        Usuario tecnico = datos.crearUsuario(Rol.TECNICO_CALIDAD);
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), num("300.00"), "Caja de 5 kg", null, supervisor);
        packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, num("200.00"), "Cartón", "Caja de 5 kg", supervisor);
        packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, num("100.00"), "Cartón", "Caja de 5 kg", supervisor);
        packingService.completarOrden(orden.getId(), supervisor);

        when(senasaClient.validarEstadoSanitario(any())).thenReturn(new RespuestaValidacion(
                ResultadoValidacion.CONFORME, "Dictamen de prueba", "PRUEBA-CF-" + (System.nanoTime() % 100000000L),
                LocalDate.now().plusDays(30), "PRUEBA-CONSULTA", 5));
        certificacionService.emitirCertificado(lote.getId(), tecnico);

        // Rangos de prueba para el producto del lote: 0 a 2 °C y 85 a 95 %.
        protocoloService.guardarRangos(lote.getProducto(), num("0.00"), num("2.00"), num("85.00"), num("95.00"), true);
        return lote;
    }

    /** Le indica al doble de SENASA que estado de vigencia responder (null = sin respuesta). */
    private void vigenciaSera(EstadoCertificadoFito estado) {
        when(senasaClient.consultarVigencia(any())).thenReturn(new RespuestaVigencia(estado, "Respuesta de prueba", 5));
    }

    @Test
    void despachoCompletoGeneraElManifiestoYMarcaElLoteDespachado() {
        LoteCosecha lote = loteCertificado();
        Usuario jefe = datos.crearUsuario(Rol.JEFE_DESPACHO);
        vigenciaSera(EstadoCertificadoFito.VIGENTE);
        List<Long> seleccion = List.of(lote.getId());

        despachoService.verificarVigencia(despachoService.validarSeleccion(seleccion));
        ContenedorReefer contenedor = protocoloService.registrarParametros(lote.getProducto(), "mscu1234567",
                num("1.00"), num("90.00"), precinto());
        ManifiestoCarga manifiesto = despachoService.generarManifiesto(seleccion, contenedor.getId(), jefe);

        assertTrue(manifiesto.getCodigoManifiesto().startsWith("MC-"));
        assertTrue(manifiesto.isBloqueado());
        assertEquals("MSCU1234567", contenedor.getNumeroContenedor());
        assertEquals(1, manifiesto.getTotalLotes());
        assertEquals(0, num("300.00").compareTo(manifiesto.getPesoTotalKg()));
        assertEquals(EstadoLote.DESPACHADO, lote.getEstado());

        // RN-04: el mismo contenedor no admite un segundo manifiesto.
        assertThrows(ReglaNegocioException.class,
                () -> despachoService.generarManifiesto(seleccion, contenedor.getId(), jefe));
        // Un lote despachado ya no admite nuevas ordenes de packing.
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        assertThrows(ReglaNegocioException.class,
                () -> packingService.generarOrden(lote.getId(), num("10.00"), "Caja de 5 kg", null, supervisor));
    }

    @Test
    void certificadoNoVigenteImpideElManifiesto() {
        LoteCosecha lote = loteCertificado();
        vigenciaSera(EstadoCertificadoFito.EXPIRADO);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> despachoService.verificarVigencia(despachoService.validarSeleccion(List.of(lote.getId()))));

        assertTrue(error.getMessage().contains("no se encuentra vigente"));
        CertificadoFitosanitario fito = despachoService.fitosanitarioDe(lote);
        assertEquals(EstadoCertificadoFito.EXPIRADO, fito.getEstado());
        assertEquals(EstadoLote.HABILITADO, lote.getEstado());
    }

    @Test
    void sinRespuestaDeSenasaNoSeGeneraElManifiesto() {
        LoteCosecha lote = loteCertificado();
        vigenciaSera(null);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> despachoService.verificarVigencia(despachoService.validarSeleccion(List.of(lote.getId()))));

        assertTrue(error.getMessage().startsWith("No se pudo verificar la vigencia"));
    }

    @Test
    void seleccionVaciaOLoteSinCertificadoSonRechazados() {
        assertThrows(ReglaNegocioException.class, () -> despachoService.validarSeleccion(List.of()));
        LoteCosecha sinCertificado = datos.crearLote("100.00");
        assertThrows(ReglaNegocioException.class,
                () -> despachoService.validarSeleccion(List.of(sinCertificado.getId())));
    }

    @Test
    void parametrosFueraDeRangoOSinPrecintoSonRechazados() {
        LoteCosecha lote = datos.crearLote("100.00");
        ProtocoloFrio protocolo = protocoloService.guardarRangos(lote.getProducto(),
                num("0.00"), num("2.00"), num("85.00"), num("95.00"), true);

        // Flujo 5.2: humedad fuera de rango.
        assertThrows(ReglaNegocioException.class, () -> protocoloService.validarHumedad(protocolo, num("70.00")));
        // Flujo 5.1: temperatura fuera de rango.
        assertThrows(ReglaNegocioException.class, () -> protocoloService.validarTemperatura(protocolo, num("5.00")));
        // Los limites del rango se aceptan.
        protocoloService.validarHumedad(protocolo, num("85.00"));
        protocoloService.validarTemperatura(protocolo, num("2.00"));
        // Flujo 6.1: precinto obligatorio.
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> protocoloService.validarPrecinto("  "));
        assertEquals("El número de precinto de aduanas es obligatorio para completar el despacho", error.getMessage());
        // El Administrador no puede guardar un minimo mayor que el maximo.
        assertThrows(ReglaNegocioException.class, () -> protocoloService.guardarRangos(lote.getProducto(),
                num("5.00"), num("2.00"), num("85.00"), num("95.00"), true));
    }
}
