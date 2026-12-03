package com.viru.trazabilidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Caja;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.EstadoOrden;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.model.enums.TipoUnidad;
import com.viru.trazabilidad.senasa.SenasaClient;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.LoteService;
import com.viru.trazabilidad.service.PackingService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas de Packing (CU-03 a CU-07). Cada prueba hace rollback al terminar,
 * asi no quedan datos de prueba en Oracle.
 */
@SpringBootTest
@Transactional
class PackingServiceTest {

    @Autowired
    private PackingService packingService;
    @Autowired
    private LoteService loteService;
    @Autowired
    private DatosDePrueba datos;

    @MockitoBean
    private BitacoraService bitacoraService;
    @MockitoBean
    private SenasaClient senasaClient;

    private BigDecimal kg(String valor) {
        return new BigDecimal(valor);
    }

    // ---------- CU-05 Generar Orden ----------

    @Test
    void generarOrdenCreaUnaOrdenPendienteYComprometeStock() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");

        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("600.00"), "Caja de 5 kg", null, supervisor);

        assertEquals(EstadoOrden.PENDIENTE, orden.getEstado());
        assertTrue(orden.getCodigoOrden().startsWith("OP-"));
        // El stock del lote NO se descuenta todavia; solo queda comprometido.
        assertEquals(0, kg("1000.00").compareTo(lote.getStockActualKg()));
        assertEquals(0, kg("400.00").compareTo(loteService.stockNoComprometido(lote)));
    }

    @Test
    void generarOrdenRechazaLaCantidadQueSuperaElStockNoComprometido() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        packingService.generarOrden(lote.getId(), kg("600.00"), "Caja de 5 kg", null, supervisor);

        // Quedan 400 kg no comprometidos: pedir 500 debe fallar (flujo alterno 7.1).
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> packingService.generarOrden(lote.getId(), kg("500.00"), "Caja de 5 kg", null, supervisor));
        assertTrue(error.getMessage().contains("supera el stock disponible no comprometido"));
    }

    @Test
    void generarOrdenRechazaUnLoteInmovilizado() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        lote.inmovilizar("Motivo de prueba");

        assertThrows(ReglaNegocioException.class,
                () -> packingService.generarOrden(lote.getId(), kg("100.00"), "Caja de 5 kg", null, supervisor));
    }

    // ---------- CU-03 Registrar Cajas + CU-04 Codigo ----------

    @Test
    void registrarCajaAsignaCodigoUnicoYPasaLaOrdenAEnProceso() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("500.00"), "Caja de 5 kg", null, supervisor);

        Caja primera = packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("200.00"),
                "Cartón", "Caja de 5 kg", supervisor);
        Caja segunda = packingService.registrarCaja(orden.getId(), TipoUnidad.PALLET, kg("100.00"),
                "Cartón", "Caja de 5 kg", supervisor);

        assertTrue(primera.getCodigoTrazabilidad().startsWith("CJ-"));
        assertFalse(primera.getCodigoTrazabilidad().equals(segunda.getCodigoTrazabilidad()));
        assertFalse(packingService.esUnico(primera.getCodigoTrazabilidad()));
        assertEquals(EstadoOrden.EN_PROCESO, orden.getEstado());
        assertEquals(0, kg("200.00").compareTo(packingService.getSaldo(orden)));
        // CU-03: el stock del lote no se descuenta hasta completar la orden.
        assertEquals(0, kg("1000.00").compareTo(lote.getStockActualKg()));
    }

    @Test
    void registrarCajaRechazaElPesoQueSuperaElSaldoDeLaOrden() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("300.00"), "Caja de 5 kg", null, supervisor);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("300.01"),
                        "Cartón", "Caja de 5 kg", supervisor));
        assertTrue(error.getMessage().contains("supera el saldo restante de la Orden"));
    }

    @Test
    void unSupervisorNoPuedeRegistrarCajasEnLaOrdenDeOtro() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        Usuario otroSupervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("300.00"), "Caja de 5 kg", null, supervisor);

        assertThrows(ReglaNegocioException.class,
                () -> packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("10.00"),
                        "Cartón", "Caja de 5 kg", otroSupervisor));
    }

    // ---------- CU-06 Completar Orden + CU-07 Descontar Inventario ----------

    @Test
    void completarOrdenDescuentaDelLoteSoloElPesoEmpacado() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("500.00"), "Caja de 5 kg", null, supervisor);
        packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("200.00"), "Cartón", "Caja de 5 kg", supervisor);
        packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("100.00"), "Cartón", "Caja de 5 kg", supervisor);

        packingService.completarOrden(orden.getId(), supervisor);

        assertEquals(EstadoOrden.COMPLETADO, orden.getEstado());
        // Se empacaron 300 kg: 1000 - 300 = 700.
        assertEquals(0, kg("700.00").compareTo(lote.getStockActualKg()));
        // Los 200 kg no empacados dejan de estar comprometidos.
        assertEquals(0, kg("700.00").compareTo(loteService.stockNoComprometido(lote)));
    }

    @Test
    void completarOrdenSinCajasEsRechazada() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("500.00"), "Caja de 5 kg", null, supervisor);

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> packingService.completarOrden(orden.getId(), supervisor));
        assertTrue(error.getMessage().contains("no se han registrado cajas/pallets"));
    }

    @Test
    void unaInconsistenciaDeInventarioImpideCompletarLaOrden() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("500.00"), "Caja de 5 kg", null, supervisor);
        packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("300.00"), "Cartón", "Caja de 5 kg", supervisor);

        // Se fuerza la inconsistencia: el lote queda con menos stock que lo empacado.
        lote.setStockActualKg(kg("100.00"));

        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> packingService.completarOrden(orden.getId(), supervisor));
        assertTrue(error.getMessage().contains("No se pudo actualizar el inventario"));
        assertEquals(0, kg("100.00").compareTo(lote.getStockActualKg()));
    }
}
