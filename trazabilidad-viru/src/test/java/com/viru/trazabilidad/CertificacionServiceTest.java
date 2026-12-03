package com.viru.trazabilidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.viru.trazabilidad.dto.ResultadoEmision;
import com.viru.trazabilidad.exception.ReglaNegocioException;
import com.viru.trazabilidad.model.Caja;
import com.viru.trazabilidad.model.LoteCosecha;
import com.viru.trazabilidad.model.OrdenPacking;
import com.viru.trazabilidad.model.Usuario;
import com.viru.trazabilidad.model.enums.ResultadoValidacion;
import com.viru.trazabilidad.model.enums.Rol;
import com.viru.trazabilidad.model.enums.TipoUnidad;
import com.viru.trazabilidad.senasa.RespuestaValidacion;
import com.viru.trazabilidad.senasa.SenasaClient;
import com.viru.trazabilidad.service.BitacoraService;
import com.viru.trazabilidad.service.CertificacionService;
import com.viru.trazabilidad.service.PackingService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas de Certificacion (CU-08 a CU-11). SENASA se reemplaza por un doble
 * para probar "Conforme", "No Conforme" y "Sin Respuesta".
 */
@SpringBootTest
@Transactional
class CertificacionServiceTest {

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

    private BigDecimal kg(String valor) {
        return new BigDecimal(valor);
    }

    /** Le indica al doble de SENASA que responder en la siguiente consulta. */
    private void senasaRespondera(ResultadoValidacion resultado) {
        boolean conforme = resultado == ResultadoValidacion.CONFORME;
        when(senasaClient.validarEstadoSanitario(any())).thenReturn(new RespuestaValidacion(
                resultado,
                "Dictamen de prueba",
                conforme ? "PRUEBA-CF-" + (System.nanoTime() % 100000000L) : null,
                conforme ? LocalDate.now().plusDays(30) : null,
                conforme ? "PRUEBA-CONSULTA" : null,
                5));
    }

    /** Deja un lote con una orden completada de dos cajas (300 kg), listo para certificar. */
    private LoteCosecha loteConOrdenCompletada(Usuario supervisor) {
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("300.00"), "Caja de 5 kg", null, supervisor);
        packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("200.00"), "Cartón", "Caja de 5 kg", supervisor);
        packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("100.00"), "Cartón", "Caja de 5 kg", supervisor);
        packingService.completarOrden(orden.getId(), supervisor);
        return lote;
    }

    @Test
    void respuestaConformeEmiteElCertificadoYAmparaLasCajas() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        Usuario tecnico = datos.crearUsuario(Rol.TECNICO_CALIDAD);
        LoteCosecha lote = loteConOrdenCompletada(supervisor);
        senasaRespondera(ResultadoValidacion.CONFORME);

        ResultadoEmision resultado = certificacionService.emitirCertificado(lote.getId(), tecnico);

        assertTrue(resultado.isCertificadoEmitido());
        assertTrue(resultado.getCertificado().getCodigoCertificado().startsWith("CT-"));
        assertEquals(2, resultado.getCertificado().getTotalCajas());
        assertEquals(0, kg("300.00").compareTo(resultado.getCertificado().getPesoTotalKg()));
        for (Caja caja : certificacionService.listarCajasAmparadas(resultado.getCertificado())) {
            assertTrue(caja.estaAmparada());
        }
        assertNotNull(certificacionService.buscarFitosanitario(lote));

        // Un lote no puede certificarse dos veces.
        assertThrows(ReglaNegocioException.class,
                () -> certificacionService.emitirCertificado(lote.getId(), tecnico));
    }

    @Test
    void respuestaNoConformeInmovilizaElLoteYBloqueaSusOrdenes() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        Usuario tecnico = datos.crearUsuario(Rol.TECNICO_CALIDAD);
        LoteCosecha lote = loteConOrdenCompletada(supervisor);
        // Una segunda orden, todavia activa, que debe quedar bloqueada.
        OrdenPacking ordenActiva = packingService.generarOrden(lote.getId(), kg("100.00"), "Caja de 5 kg", null, supervisor);
        senasaRespondera(ResultadoValidacion.NO_CONFORME);

        ResultadoEmision resultado = certificacionService.emitirCertificado(lote.getId(), tecnico);

        assertFalse(resultado.isCertificadoEmitido());
        assertTrue(resultado.getMensaje().contains("inmovilizado"));
        assertTrue(lote.estaInmovilizado());
        assertTrue(ordenActiva.isBloqueada());
        // Una orden bloqueada no admite nuevas cajas (CU-11, paso 3).
        assertThrows(ReglaNegocioException.class,
                () -> packingService.registrarCaja(ordenActiva.getId(), TipoUnidad.CAJA, kg("10.00"),
                        "Cartón", "Caja de 5 kg", supervisor));

        // Revalidacion conforme: se levanta la inmovilizacion y se emite el certificado (CU-09, paso 9).
        senasaRespondera(ResultadoValidacion.CONFORME);
        ResultadoEmision revalidacion = certificacionService.emitirCertificado(lote.getId(), tecnico);

        assertTrue(revalidacion.isCertificadoEmitido());
        assertFalse(lote.estaInmovilizado());
        assertFalse(ordenActiva.isBloqueada());
    }

    @Test
    void sinRespuestaDeSenasaNoSeEmiteCertificadoNiSeInmovilizaElLote() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        Usuario tecnico = datos.crearUsuario(Rol.TECNICO_CALIDAD);
        LoteCosecha lote = loteConOrdenCompletada(supervisor);
        senasaRespondera(ResultadoValidacion.SIN_RESPUESTA);

        ResultadoEmision resultado = certificacionService.emitirCertificado(lote.getId(), tecnico);

        assertFalse(resultado.isCertificadoEmitido());
        assertTrue(resultado.getMensaje().contains("No se obtuvo respuesta del sistema de SENASA"));
        assertFalse(lote.estaInmovilizado());
        assertNull(certificacionService.buscarFitosanitario(lote));
    }

    @Test
    void unLoteSinOrdenesCompletadasNoPuedeCertificarse() {
        Usuario tecnico = datos.crearUsuario(Rol.TECNICO_CALIDAD);
        LoteCosecha lote = datos.crearLote("1000.00");

        assertThrows(ReglaNegocioException.class,
                () -> certificacionService.emitirCertificado(lote.getId(), tecnico));
    }

    @Test
    void consultarHistorialDevuelveLaCajaConSuCadenaDeOrigen() {
        Usuario supervisor = datos.crearUsuario(Rol.SUPERVISOR_PACKING);
        LoteCosecha lote = datos.crearLote("1000.00");
        OrdenPacking orden = packingService.generarOrden(lote.getId(), kg("300.00"), "Caja de 5 kg", null, supervisor);
        Caja registrada = packingService.registrarCaja(orden.getId(), TipoUnidad.CAJA, kg("50.00"),
                "Cartón", "Caja de 5 kg", supervisor);

        Caja encontrada = certificacionService.consultarHistorial(registrada.getCodigoTrazabilidad().toLowerCase());

        // RN01: caja -> orden -> lote
        assertEquals(orden.getId(), encontrada.getOrden().getId());
        assertEquals(lote.getId(), encontrada.getOrden().getLote().getId());
    }

    @Test
    void consultarHistorialDeUnCodigoInexistenteMuestraElMensajeDelInforme() {
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> certificacionService.consultarHistorial("CJ-NOEXISTE"));
        assertTrue(error.getMessage().contains("no se encuentra en el Registro de Cajas"));
    }
}
